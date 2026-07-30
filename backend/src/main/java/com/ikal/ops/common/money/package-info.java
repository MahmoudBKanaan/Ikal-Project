/**
 * Money amount and currency helpers (SKB §18.1, §34.4).
 *
 * <p><strong>Add money value validation utilities.</strong>
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong>
 *
 * <p><strong>Add database constraints for nonnegative money values</strong> — amounts default to
 * {@code >= 0} at the DB ({@code ikal_nonnegative_money} domain / {@code ck_*_non_negative}); app
 * helpers {@link com.ikal.ops.common.money.MoneyValues#requireNonNegative} mirror that rule.
 *
 * <p>Owns {@link com.ikal.ops.common.money.MoneyConstants}, {@link
 * com.ikal.ops.common.money.MoneyValues}, {@link com.ikal.ops.common.money.CurrencyCodes}, and
 * {@link com.ikal.ops.common.money.Currencies}. Amounts use {@link java.math.BigDecimal} only
 * ({@code numeric(19, 4)}). Default currency is {@code SAR}.
 */
package com.ikal.ops.common.money;
