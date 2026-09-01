package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.money.MoneyValues;
import com.ikal.ops.customer.dto.CustomerLoyaltyResponse;
import com.ikal.ops.security.CurrentUser;
import java.sql.Timestamp;
import java.util.Locale;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerLoyaltyService {
    private final JdbcTemplate jdbc;

    public CustomerLoyaltyService(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc is required");
    }

    @Transactional
    public CustomerLoyaltyResponse get(CurrentUser user, String locale) {
        Objects.requireNonNull(user, "user is required");
        jdbc.update("""
                INSERT INTO customer_loyalty_accounts (ikal_company_id, customer_id)
                SELECT c.ikal_company_id, c.id
                FROM customers c
                WHERE c.app_user_id = ? AND c.ikal_company_id = ?
                  AND c.status = 'ACTIVE' AND c.deleted_at IS NULL
                ON CONFLICT (customer_id) DO NOTHING
                """, user.userId(), user.ikalCompanyId());
        jdbc.update("""
                INSERT INTO wallet_accounts (ikal_company_id, customer_id, currency)
                SELECT c.ikal_company_id, c.id, company.default_currency
                FROM customers c
                JOIN ikal_companies company ON company.id = c.ikal_company_id
                WHERE c.app_user_id = ? AND c.ikal_company_id = ?
                  AND c.status = 'ACTIVE' AND c.deleted_at IS NULL
                ON CONFLICT (customer_id, currency) DO NOTHING
                """, user.userId(), user.ikalCompanyId());
        var rows = jdbc.query("""
                SELECT la.id, balance.points_balance, balance.lifetime_points_earned,
                       balance.lifetime_points_redeemed,
                       wallet.currency wallet_currency, wallet.balance wallet_balance,
                       COALESCE(tier.code,la.tier_code) tier_code,
                       COALESCE(tier.name_en,la.tier_name_en) tier_name_en,
                       COALESCE(tier.name_ar,la.tier_name_ar) tier_name_ar,
                       next_tier.threshold_points next_tier_points,
                       COALESCE(expiry.points_expiring,0) points_expiring,
                       expiry.points_expiry_at
                FROM customer_loyalty_accounts la
                JOIN customers c ON c.id = la.customer_id
                JOIN loyalty_account_balances balance ON balance.account_id=la.id
                JOIN ikal_companies company ON company.id=c.ikal_company_id
                JOIN wallet_account_balances wallet
                  ON wallet.customer_id=c.id
                 AND wallet.ikal_company_id=c.ikal_company_id
                 AND wallet.currency=company.default_currency
                LEFT JOIN LATERAL (
                  SELECT t.code,t.name_en,t.name_ar
                  FROM loyalty_tiers t
                  WHERE t.ikal_company_id=la.ikal_company_id AND t.status='ACTIVE'
                    AND t.threshold_points<=balance.lifetime_points_earned
                  ORDER BY t.threshold_points DESC LIMIT 1
                ) tier ON true
                LEFT JOIN LATERAL (
                  SELECT t.threshold_points FROM loyalty_tiers t
                  WHERE t.ikal_company_id=la.ikal_company_id AND t.status='ACTIVE'
                    AND t.threshold_points>balance.lifetime_points_earned
                  ORDER BY t.threshold_points LIMIT 1
                ) next_tier ON true
                LEFT JOIN LATERAL (
                  SELECT sum(credit.points-COALESCE(used.points,0))::bigint points_expiring,
                         min(credit.expires_at) points_expiry_at
                  FROM loyalty_transactions credit
                  LEFT JOIN LATERAL (
                    SELECT sum(allocation.points) points
                    FROM loyalty_point_allocations allocation
                    WHERE allocation.credit_transaction_id=credit.id
                  ) used ON true
                  WHERE credit.account_id=la.id AND credit.points>0
                    AND credit.expires_at IS NOT NULL
                    AND credit.points-COALESCE(used.points,0)>0
                ) expiry ON true
                WHERE c.app_user_id = ? AND c.ikal_company_id = ?
                  AND c.status = 'ACTIVE' AND c.deleted_at IS NULL
                """, (result, rowNumber) -> {
                    String tierEn = result.getString("tier_name_en");
                    String tierAr = result.getString("tier_name_ar");
                    Timestamp expiry = result.getTimestamp("points_expiry_at");
                    long balance = result.getLong("points_balance");
                    return new CustomerLoyaltyResponse(
                            result.getObject("id", java.util.UUID.class), balance, balance,
                            result.getString("wallet_currency").trim(),
                            MoneyValues.normalize(result.getBigDecimal("wallet_balance"))
                                    .toPlainString(),
                            result.getLong("lifetime_points_earned"),
                            result.getLong("lifetime_points_redeemed"),
                            result.getString("tier_code"),
                            isArabic(locale) ? tierAr : tierEn, tierEn, tierAr,
                            (Long) result.getObject("next_tier_points"),
                            result.getLong("points_expiring"),
                            expiry == null ? null : expiry.toInstant());
                }, user.userId(), user.ikalCompanyId());
        if (rows.isEmpty()) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return rows.getFirst();
    }

    private static boolean isArabic(String locale) {
        return locale != null && locale.toLowerCase(Locale.ROOT).startsWith("ar");
    }
}
