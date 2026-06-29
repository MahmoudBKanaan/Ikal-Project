# Access Policy

## Policy Format

Access policies use:

```text
permission_code @ scope_type
```

Examples:

```text
orders.order.read @ LEGAL_ENTITY/BRAND/OUTLET/KITCHEN
payroll.run.approve @ LEGAL_ENTITY/BRAND
accounting.journal.post @ LEGAL_ENTITY
security.user.manage @ EDRAK_COMPANY
```

## Enforcement Points

Access policy enforcement belongs in services and access-policy helpers, not controllers.

Controllers authenticate and validate input, then delegate to services.

## Required Checks

Each protected operation must check:

1. User is authenticated.
2. User has the required permission code.
3. User has the required scope.
4. Target object belongs to the allowed scope.
5. Target object state allows the operation.
6. Field-level access is respected.
7. Sensitive action audit is created where required.

## Repository Rules

Repositories must provide scope-safe methods:

- `findAccessibleById(...)`
- `searchAccessible(...)`
- `existsByIdAndScope(...)`

Business services must not use unscoped `findById` for protected business objects.

## Audit Requirements

Always audit:

- Role changes
- User scope changes
- Sensitive data reads
- Exports
- Payroll approval
- Journal posting
- Invoice submission
- ZATCA submission
- Refund approval
- Stock adjustment
- Waste approval
- Wallet adjustment
- Loyalty adjustment
- Social token changes
- Biometric device registration

## Denial Behavior

Access denial responses must:

- Use standard API error format.
- Avoid revealing whether a protected resource exists if that would leak data.
- Include request ID metadata.
- Record audit/security events for high-risk denied attempts where appropriate.
