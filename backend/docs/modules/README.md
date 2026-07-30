# Module Documentation Index

## Active MVP module README files

**Add module README files for each active MVP module.**

Each active MVP package under `com.ikal.ops` has a dedicated README:

| Module | README |
|--------|--------|
| `common` | [common/README.md](common/README.md) |
| `config` | [config/README.md](config/README.md) |
| `security` | [security/README.md](security/README.md) |
| `audit` | [audit/README.md](audit/README.md) |
| `organization` | [organization/README.md](organization/README.md) |
| `legalentity` | [legalentity/README.md](legalentity/README.md) |
| `brand` | [brand/README.md](brand/README.md) |
| `outlet` | [outlet/README.md](outlet/README.md) |
| `kitchen` | [kitchen/README.md](kitchen/README.md) |
| `product` | [product/README.md](product/README.md) |
| `menu` | [menu/README.md](menu/README.md) |
| `order` | [order/README.md](order/README.md) |
| `payment` | [payment/README.md](payment/README.md) |
| `customer` | [customer/README.md](customer/README.md) |
| `complaint` | [complaint/README.md](complaint/README.md) |
| `content` | [content/README.md](content/README.md) |
| `recruitment` | [recruitment/README.md](recruitment/README.md) |
| `hr` | [hr/README.md](hr/README.md) |
| `notification` | [notification/README.md](notification/README.md) |
| `file` | [file/README.md](file/README.md) |
| `integration` | [integration/README.md](integration/README.md) |

Each active MVP module README should cover:

- Business purpose  
- Java package / source tree  
- MVP status  
- Ownership  
- API surface  
- Database  
- Access policy and audit expectations  
- Standard package layout  
- Tests  

Update the module README whenever module behavior changes.

## Legacy / grouped module notes

Broader topic docs (may span multiple packages or predate per-module READMEs):

- [Foundation](foundation.md)
- [Security and Audit](security-and-audit.md)
- [Organization (family + split notes)](organization.md)
- [Product, Menu, Recipe](product-menu-recipe.md)
- [Orders and Kitchen](orders-and-kitchen.md)
- [Inventory, Purchasing, Waste](inventory-purchasing-waste.md)
- [Accounting, VAT, ZATCA](accounting-vat-zatca.md)
- [HR, Attendance, Payroll](hr-attendance-payroll.md)
- [CRM, Loyalty, Wallet, Coupons](crm-loyalty-wallet-coupons.md)
- [Marketing, Social, Complaints](marketing-social-complaints.md)
- [Analytics and Bottlenecks](analytics-bottlenecks.md)
- [Integration, File, Notification, Dev Project](integration-file-notification-devproject.md)

When grouped docs conflict with SKB v3 or a per-module README, **SKB v3 wins**, then the per-module README for that package.

## Module ownership (coding agents)

**Add module ownership documentation for coding agents.**

Cross-module ownership map (where coding agents must place domain types, services, and APIs):

- [Module ownership documentation](../architecture/MODULE_OWNERSHIP.md)

Each active MVP module README § **Owns** and each module `package-info.java` should stay consistent with that map.

## Related

- [SKB v3 alignment](../architecture/SKB_V3_ALIGNMENT.md)
- [Package structure](../architecture/PACKAGE_STRUCTURE.md)
- [Module ownership](../architecture/MODULE_OWNERSHIP.md)
- [Post-MVP package quarantine](../architecture/POST_MVP_PACKAGE_QUARANTINE.md)
