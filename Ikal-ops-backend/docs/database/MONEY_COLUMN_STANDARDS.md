# Money Column Standards

## Purpose

Money values affect orders, refunds, inventory valuation, supplier bills, payroll, accounting, VAT, ZATCA, wallet balances, coupons, loyalty adjustments, and executive reporting. They must be stored and calculated with decimal precision.

## Java Standard

Use `java.math.BigDecimal` for money and precise quantities.

Do not use floating-point types for money:

- `double`
- `Double`
- `float`
- `Float`

Use explicit rounding and scale rules inside business services when calculations are introduced. Do not rely on implicit floating-point behavior.

## Database Standard

Use PostgreSQL `numeric` for money and precise quantities.

Default money pattern:

```sql
amount numeric(19, 4) not null
currency varchar(3) not null
```

Use more specific names where helpful:

- `subtotal_amount numeric(19, 4) not null`
- `tax_amount numeric(19, 4) not null`
- `discount_amount numeric(19, 4) not null`
- `net_amount numeric(19, 4) not null`
- `gross_amount numeric(19, 4) not null`

## Currency Standard

Currency columns use ISO 4217 currency codes:

```sql
currency varchar(3) not null
```

For Ikal's Saudi operations, the default currency is `SAR`, but records should still store currency where the amount may cross accounting, integration, or reporting boundaries.

## Constraint Standard

Use check constraints for simple money invariants:

```sql
amount >= 0
char_length(currency) = 3
```

Negative amounts are allowed only when the business meaning explicitly requires them, such as accounting journal lines or adjustment entries.

## Naming Standard

Money column names should end with `_amount` unless the business meaning is already unambiguous:

- `amount`
- `tax_amount`
- `discount_amount`
- `wallet_balance_amount`

Currency columns should be named:

- `currency`
- `<amount_context>_currency` where a table stores multiple currencies

## API Standard

DTOs expose money as decimal JSON numbers or strings according to the endpoint contract. They must not expose binary floating-point semantics.

## Testing Standard

Money behavior must include tests for:

- Scale and rounding
- Tax/VAT calculations
- Discounts and coupons
- Refunds and reversals
- Payroll calculations
- Wallet debit/credit behavior
- Accounting postings
