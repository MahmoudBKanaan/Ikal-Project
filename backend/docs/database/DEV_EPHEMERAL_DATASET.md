# Public SPA development dataset

The Public SPA local baseline is fake, deterministic, resettable, and restricted to
the isolated `ikal_ops_dev` database or the Docker local-compose default `ikal_ops` database. Production data, provider credentials, applicant files,
messages, and secrets are prohibited.

## Creation mechanism and IFM boundary

IFM publication APIs are preferred for lifecycle acceptance after the local system is
running. They are not practical for initial bootstrap because the database, Dev
administrator, permissions, and published test content must exist before IFM can
authenticate and operate. Clean setup therefore uses guarded backend fixtures:

- `scripts/dev/seed-dev-dataset.sql`
- `scripts/dev/seed-dev-complete-dataset.sql`
- `scripts/dev/seed-dev-delivery-couriers.sql`
- `scripts/dev/apply-business-portfolio.sql`
- `scripts/dev/apply-business-public-content.sql`
- `scripts/dev/Seed-DevDataset.ps1`

Both SQL files abort unless the database name is `ikal_ops_dev` or `ikal_ops`, the two names reserved by this repository's development configurations. They use deterministic
UUIDs and upserts and must never be added to production Flyway migrations.

After bootstrap, exercise content, brand, and recruitment lifecycle changes through
authenticated IFM/management operations whenever that client is required by the
acceptance scenario. Anonymous Public SPA APIs remain unchanged.

## Deterministic clean reset

From the backend repository:

```powershell
.\scripts\dev\Reset-PublicSpaDevBaseline.ps1 -ConfirmReset
.\scripts\dev\Start-PublicSpaDevBackend.ps1
.\scripts\dev\Smoke-PublicSpaBackend.ps1
```

The reset command validates and stops only the Java backend listening on the configured
Dev port, destroys the fake database/cache/object-storage volumes, recreates healthy
infrastructure and the private bucket, applies Flyway, and reapplies both fixture files.
Stopping the backend also clears deterministic in-memory scanner state.

## Fixture and acceptance register

| Fixture                                            |                                                                                                                                                                    Deterministic identity/count | Acceptance scenarios                                                                |
| -------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------: | ----------------------------------------------------------------------------------- |
| Dev administrator and identity                     |                                                                                                                                                     fixed administrator UUID, `admin@ikal.test` | IFM Dev authentication, permissions, publication workflows                          |
| Dev full-access role, permissions and scopes       |                                                                                                                                                               deterministic role/assignment IDs | IFM authorization and scope selectors without production credentials                |
| Internal directory users                           |                                                                                                                                                                               6 synthetic users | user, role, scope, and inactive-access scenarios                                    |
| Canonical Ikal brands                              |                                                                                                                                                        `SHHALA`, `SHABAB`, `CHEESYPAL`, `LUQMA` | backend-owned dynamic brand portfolio and bilingual projection                      |
| Public brand edge cases                            |                                                                                                                                                        `DEVNOMEDIA`, `DEVNOMENU`, `DEVINACTIVE` | active list growth, missing media, empty menu preview, inactive exclusion           |
| Legal entities, outlets, kitchens, links           |                                                                                                                                                                                       4 of each | organization selectors and scope relationships                                      |
| Menus, categories, items and prices                |                                                                                                                                        canonical brands: 4 menus, 8 categories, 12 items/prices | actual public brand-menu projection and menu variability                            |
| No-media menu                                      |                                                                                                                                                                             `dev-menu-no-media` | active menu projection with no media, category, or item artifact                    |
| Product catalogue and variants                     |                                                                                                                                            deterministic synthetic categories/products/variants | IFM catalogue states without frontend constants                                     |
| Modifiers, specifications, combos and availability |                                                                                                                                                                  deterministic development rows | complex menu component and optional-data states                                     |
| Customers and blacklist                            |                                                                                                                                                                  12 customers, 4 blacklist rows | list/search/status/privacy tests using fake PII only                                |
| Orders and status history                          |                                                                                                                                                            12 orders plus deterministic history | operational lifecycle and delivery-like history without inventing a delivery domain |
| Complaints                                         |                                                                                                                                                                   8 varied synthetic complaints | list/status/assignment/resolution states                                            |
| Published jobs                                     |                                                                                                                                                                 `dev-job-1` through `dev-job-5` | all supported job types: full-time, part-time, contract, internship, temporary      |
| Unavailable jobs                                   |                                                                                                 `dev-job-closed`, `dev-job-draft`, reserved missing UUID `ffffffff-ffff-ffff-ffff-ffffffffffff` | identical generic unavailable response                                              |
| Applications                                       |                                                                                                                                                                          6 synthetic applicants | management queue states; never use real applicant data                              |
| Employees and HR requests                          |                                                                                                                                                                                       8 of each | HR lists and lifecycle states using fake identities                                 |
| Public pages                                       | `home`, `about`, `services`, `contact`, `faq`; the business-content overlay replaces About/Services/Contact/FAQ placeholders with bilingual copy sourced from IKAL Business Knowledge Base v1.0 | anonymous localized published-page routes                                           |
| FAQ records                                        |                                                                                                                                                                        `dev-faq-1`, `dev-faq-2` | bilingual FAQ content and disclosure/search fixtures                                |
| Privacy and Terms                                  |                                                                                                                                                       published `dev-1.0`, retained Terms draft | current-version selection and draft isolation                                       |
| Applicant notice                                   |                                                                                                                                                              `APPLICANT_PRIVACY_NOTICE/dev-1.0` | recruitment consent and notice availability                                         |
| Contact notice                                     |                                                                                                                                                       `CUSTOMER_PRIVACY_NOTICE/dev-contact-1.0` | Contact privacy notice using the current backend type catalogue                     |
| Contact messages                                   |                                                                                                                                                      one NEW and one RESOLVED synthetic message | IFM queue and status scenarios without real correspondence                          |
| Customer consent/history/ratings/comments          |                                                                                                                                                                    deterministic synthetic rows | privacy, status, and engagement management views                                    |
| Files and upload tickets                           |                                                                                                                                                         opaque metadata only; no object payload | file metadata, expiry, scan status; never treated as a real CV                      |
| Organization departments/cost centres              |                                                                                                                                                          deterministic rows per canonical brand | organization selectors and scope filtering                                          |
| Integrations, inbox/outbox and platform payload    |                                                                                                                                                       synthetic identifiers and payload markers | operational state views without real providers or credentials                       |
| Payments and notifications                         |                                                                                                                                                                     synthetic lifecycle records | IFM operational views without real payment or messaging providers                   |
| MFA, OTP, reset and refresh lifecycle records      |                                                                                                                                                               expired/revoked synthetic records | security-state inspection; not authentication secrets                               |
| Audit and security events                          |                                                                                                                                                                  20 audit and 8 security events | safe operational evidence and filtering                                             |

## Public lifecycle acceptance

For an authenticated IFM run, publish/deactivate through management APIs and confirm:

1. Published/active content returns from the anonymous public operation.
2. Draft, archived, closed, or inactive content is removed after a fresh request.
3. Detail requests use generic non-enumerating behavior.
4. Re-run `Seed-DevDataset.ps1` to restore the deterministic baseline.

Direct SQL lifecycle mutation is permitted only for deterministic backend-fixture
verification when IFM is not running. It must target the fixed Dev IDs, remain inside
`ikal_ops_dev`, and always restore the baseline in a `finally` step or by rerunning the
seed command.

### Recorded backend-fixture verification

Verified locally on 2026-08-02 against a freshly reset Dev database:

| Fixture transition                          | Fresh anonymous result after revalidation       | Restored result |
| ------------------------------------------- | ----------------------------------------------- | --------------- |
| `home`: `PUBLISHED` to `DRAFT`              | page detail `404`                               | `200`           |
| `DEVNOMEDIA`: `ACTIVE` to `INACTIVE`        | absent from brand list; detail/menu non-success | `200`           |
| `dev-job-1`: `OPEN` to `CLOSED`             | job detail `404`                                | `200`           |
| `PRIVACY_POLICY`: `PUBLISHED` to `ARCHIVED` | legal detail `404`                              | `200`           |

The current inactive-brand detail and menu operations return `400 request.invalid`
rather than the desired generic `404`. The record is still removed from successful
anonymous projections, so exclusion is confirmed; the response-shape mismatch remains
a backend contract item and must not be hidden by frontend-specific inference.

After restoration, the Arabic and English smoke runs each passed health, Home, brands,
jobs, and Privacy checks (five checks per locale).

## Contract boundaries

The fixture does not invent loyalty, wallet, dedicated delivery, or monolithic settings
domains. Missing contracts remain gated. Media absence means no backend media reference;
the current public brand projection itself has no brand-media field.
