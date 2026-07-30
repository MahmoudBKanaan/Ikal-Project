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

### Money value validation utilities (mandatory)

**Add money value validation utilities.**

Shared helpers live under `com.ikal.ops.common.money` and Bean Validation under
`com.ikal.ops.common.validation`:

| Piece | Role |
|-------|------|
| `MoneyConstants` | `SCALE = 4`, `PRECISION = 19`, `DEFAULT_ROUNDING = HALF_UP`, canonical `ZERO` |
| `MoneyValues` | `isValid` / `requireValid` / `requireNonNegative` / `requireSigned` / `normalize` / `parse` / `fitsNumeric19_4` / arithmetic helpers; rejects `double`/`float` |
| `@ValidMoney` | Bean Validation on `BigDecimal` request fields (`allowNegative` optional) |

Rules enforced by utilities:

- At most **4** decimal places (no silent truncation without `normalize` rounding path)
- Fits **`numeric(19, 4)`** precision
- **Non-negative** by default; signed amounts only when explicitly allowed
- Parse from decimal **strings** or `BigDecimal` — never from `double`/`float`

```java
BigDecimal price = MoneyValues.requireNonNegative(request.price());
// or on DTOs:
public record CreatePriceRequest(@NotNull @ValidMoney BigDecimal price) {}
```

### Currency validation for SAR-first behavior (mandatory)

**Add currency validation for SAR-first behavior.**

| Piece | Role |
|-------|------|
| `CurrencyCodes` | `SAR` / `DEFAULT`, well-formed check, ISO 4217 lookup, `SAR_FIRST_SUPPORTED` |
| `Currencies` | `resolve` (blank → SAR), `requireValidIso`, `resolveSarFirst`, `requireSar`, `requireSame` |
| `@ValidCurrency` | Bean Validation on currency string fields (`sarOnly`, `sarFirstSupportedOnly`) |
| `MoneyConstants.DEFAULT_CURRENCY` | Alias of `SAR` |

SAR-first rules:

- Default operational currency is **`SAR`** (SKB §18.1 company default)
- Optional/missing currency on money flows → resolve to **`SAR`** via `Currencies.resolve`
- Codes are stored uppercase, length 3, valid ISO 4217
- MVP supported set for SAR-first settlement is **SAR only** (`resolveSarFirst` / `sarFirstSupportedOnly`)
- Multi-currency ISO codes may be accepted via `requireValidIso` when a domain explicitly enables them

```java
String currency = Currencies.resolve(request.currency()); // blank → SAR
// DTO:
@NotBlank @ValidCurrency String currency
@ValidCurrency(sarOnly = true) String settlementCurrency
```

## Database Standard

Use PostgreSQL `numeric` for money and precise quantities.

Quantity counts (order lines, capacity) use integer types with nonnegative CHECKs —
see [Database Constraints Strategy](DATABASE_CONSTRAINTS_STRATEGY.md) § *Add database
constraints for nonnegative quantity values* and migration **V33**.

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

For Ikal's Saudi operations, the default currency is `SAR` (**SAR-first**), but records should still store currency where the amount may cross accounting, integration, or reporting boundaries. Validate with `Currencies` / `@ValidCurrency` (see above).

## Constraint Standard

Use check constraints for simple money invariants:

```sql
amount >= 0
char_length(currency) = 3
```

Negative amounts are allowed only when the business meaning explicitly requires them, such as accounting journal lines or adjustment entries.

### Add database constraints for nonnegative money values

**Add database constraints for nonnegative money values.**

| Rule | Behavior |
|------|----------|
| **Default** | Money amount columns are **non-negative**: `CHECK (<column> >= 0)` |
| **Storage** | `NUMERIC(19, 4)` (precision 19, scale 4) |
| **Naming** | `ck_<table>_<column>_non_negative` (e.g. `ck_menu_item_prices_amount_non_negative`) |
| **Nullable amounts** | `CHECK (<column> IS NULL OR <column> >= 0)` when the column is optional |
| **Reusable domain** | `ikal_nonnegative_money` — `NUMERIC(19, 4)` with `VALUE >= 0` (V32) |
| **Currency companion** | `ikal_currency_code` — `VARCHAR(3)` with `char_length = 3` (V32) |
| **Table CHECK vs domain** | Prefer either column type `ikal_nonnegative_money` **or** plain `NUMERIC(19,4)` + named `ck_*_non_negative` |
| **Signed exception** | Journal lines / adjustments may allow negatives — do **not** use `ikal_nonnegative_money`; document why signed |
| **App** | `MoneyValues.requireNonNegative` / `@ValidMoney` mirror DB defaults |
| **Current tables** | None with money amounts yet (menu/order/payment not created) — domain ships first |
| **SKB** | §34.4 money |

**Migration:** `V32__add_nonnegative_money_value_constraints.sql`

Example future table column:

```sql
amount NUMERIC(19, 4) NOT NULL,
currency VARCHAR(3) NOT NULL,
CONSTRAINT ck_example_amount_non_negative CHECK (amount >= 0),
CONSTRAINT ck_example_currency_length CHECK (char_length(currency) = 3)
-- or: amount ikal_nonnegative_money NOT NULL, currency ikal_currency_code NOT NULL
```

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
