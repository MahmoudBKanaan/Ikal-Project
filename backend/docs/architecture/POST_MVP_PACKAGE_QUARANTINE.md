# Post-MVP / Non-MVP Package Quarantine

## Purpose

**Remove or quarantine package placeholders that are not used by MVP if they create confusion.**

Empty top-level packages under `com.ikal.ops` that are **not** active MVP modules can look like unfinished required work. SKB v3 §6.4 allows post-MVP package placeholders for planning, but coding agents must **not** overbuild them before MVP unless explicitly instructed.

This document is the quarantine registry. Packages listed here remain in the tree for the SKB package map, but are **quarantined**: no business implementation until product explicitly starts that module.

The ownership boundary, permitted MVP adjacency, module-specific invariants, and
activation gate are defined in
[Post-MVP Module Boundaries](POST_MVP_MODULE_BOUNDARIES.md).

Authority:

- SKB v3 §6.3 package structure  
- SKB v3 §6.4 module status (active MVP vs post-MVP)  
- SKB v3 §36 coding-agent rules  

## Mandatory statement

**Remove or quarantine package placeholders that are not used by MVP if they create confusion.**

| Field | Value |
|-------|--------|
| **Rule** | Remove **or quarantine** non-MVP package placeholders that create confusion |
| **Default action** | **Quarantine** (keep package map shell + clear package-info) |
| **Remove only when** | Explicit decision that the package is not part of SKB map and must leave the tree |
| **Status** | **ACTIVE** |

## Active MVP modules (not quarantined)

These packages are in scope for MVP work (SKB §6.4):

`common`, `config`, `security`, `audit`, `organization`, `legalentity`, `brand`, `outlet`, `kitchen`, `product`, `menu`, `order`, `payment`, `customer`, `complaint`, `content`, `recruitment`, `hr`, `notification`, `file`, `integration`

Empty MVP shells (e.g. `product` before MVP 2) are **reserved for MVP**, not quarantined.

## Quarantined packages (current registry)

| Package | Classification | Notes |
|---------|----------------|-------|
| `loyalty` | post-MVP | SKB §30.1 |
| `wallet` | post-MVP | SKB §30.2 |
| `coupon` | post-MVP | advanced coupons/promotions |
| `crm` | post-MVP | advanced CRM |
| `delivery` | post-MVP | advanced delivery |
| `marketing` | post-MVP | campaigns |
| `social` | post-MVP | social integrations |
| `analytics` | post-MVP | advanced analytics |
| `bottleneck` | post-MVP | bottleneck analytics |
| `inventory` | post-MVP | SKB §30.4 |
| `purchasing` | post-MVP | SKB §30.4 |
| `waste` | post-MVP | SKB §30.4 |
| `accounting` | post-MVP | SKB §30.5 |
| `vat` | post-MVP | unless legally required earlier |
| `zatca` | post-MVP | unless legally required earlier |
| `payroll` | post-MVP | SKB §30.6 |
| `attendance` | not active MVP | package-map helper; not SKB active MVP list |
| `cashier` | not active MVP | package-map helper |
| `platformorder` | activated | idempotent external-order ingestion explicitly implemented from §29.2 |
| `devproject` | not active MVP | internal tracking placeholder |

## Quarantine rules for coding agents

### Allowed inside a quarantined package

- `package-info.java` stating **POST-MVP / NON-MVP PACKAGE QUARANTINE**
- Empty standard subpackage directories (`domain`, `repository`, …) for layout consistency
- Architecture documentation references

### Forbidden without explicit instruction

- Domain entities, services, controllers, mappers with real business behavior
- Flyway migrations whose primary purpose is this module’s production schema
- Seed data for this module’s business entities
- Public or management REST APIs for this module
- “Fake complete” implementations that pretend the module is live

## No fake business implementation (keep rule)

### Mandatory statement

**Keep post-MVP package placeholders only if they contain no fake business implementation.**

A post-MVP (or otherwise non-active-MVP) package may remain in the repository **only** as a structural placeholder. It must not contain fake, stub, or partial business implementation that looks production-ready.

| Field | Value |
|-------|--------|
| **Rule** | Keep post-MVP package placeholders **only if** they contain **no fake business implementation** |
| **Allowed** | `package-info.java`, empty standard subpackage directories, planning docs |
| **Forbidden** | Fake entities/services/controllers, TODO stubs that compile as “features”, mock domain models, dummy REST APIs |
| **Source** | SKB v3 §6.4 (placeholders OK; do not overbuild before MVP) |
| **Status** | **ACTIVE** |

### What counts as fake business implementation

Any Java type other than `package-info.java` under a quarantined/post-MVP package, including:

- Empty or skeleton `@Entity` / `@Service` / `@RestController` classes  
- “NotImplemented” service methods exposed as beans  
- DTOs/mappers/repositories that imply a live module  
- Hard-coded demo data classes for that module  

If implementation is required, **lift quarantine first** (explicit instruction + registry update), then implement for real.

### Keep vs remove

| Situation | Action |
|-----------|--------|
| Placeholder with only package-info / empty shells | **Keep** (quarantined) |
| Placeholder with fake or real business code before module start | **Remove the fake code** or **lift quarantine** and implement properly — never leave fake features |
| Package not in SKB map and only causes confusion | Prefer **quarantine** or explicit **remove** decision |

### Lifting quarantine

1. Explicit product/todo instruction to start the module  
2. Update this registry (move package out of quarantined table)  
3. Update `package-info.java` to remove quarantine banner  
4. Implement under SKB rules for that module  

## Why quarantine instead of delete

- SKB §6.3 still lists many of these packages in the modular map  
- Deleting them causes churn and conflicts with package-structure architecture tests  
- Clear quarantine messaging removes confusion without rewriting the map  

If a package is **not** in SKB and creates ongoing confusion, prefer an explicit **remove** decision in a later change rather than silent deletion.

## Related

- [`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md)  
- [`PACKAGE_STRUCTURE.md`](PACKAGE_STRUCTURE.md)  
- Architecture test: `PostMvpPackageQuarantineTest`  
