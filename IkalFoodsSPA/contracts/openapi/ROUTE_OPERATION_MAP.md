# Public SPA route-to-operation map

Source contract: `ikal-public-api-v1.json`. Operation IDs below are the exact IDs in
the generated snapshot and corresponding exports in `src/shared/api/generated/sdk.gen.ts`.

| SPA route                | Purpose                   | Generated operation ID(s)             | HTTP contract                                                     | Fixture/gate                                                   |
| ------------------------ | ------------------------- | ------------------------------------- | ----------------------------------------------------------------- | -------------------------------------------------------------- |
| `/`                      | Home                      | `getPage`, `listBrands`               | `GET /pages/{slug}` (`home`); `GET /brands`                       | `successPage`, `emptyJobs` pattern for independent empty state |
| `/about`                 | About                     | `getPage`                             | `GET /pages/{slug}` (`about`)                                     | `successPage`; route-specific content remains backend-owned    |
| `/brands`                | Brands                    | `listBrands`                          | `GET /brands`                                                     | generic success/empty envelope pattern                         |
| `/brands/:brandCode`     | Brand Detail              | `getBrand`, `getBrandMenu`            | `GET /brands/{brandCode}`; `GET /brands/{brandCode}/menu`         | `notFound` for generic unavailable                             |
| `/services`              | Services                  | `getPage`                             | `GET /pages/{slug}` (`services`)                                  | `successPage` shape                                            |
| `/contact`               | Contact content and write | `getPage`, `submit_1`                 | `GET /pages/{slug}` (`contact`); `POST /contact-messages`         | validation, conflict, rate-limit, server-failure fixtures      |
| `/careers`               | Careers                   | `list`                                | `GET /jobs?query=`                                                | `emptyJobs`, server-failure                                    |
| `/careers/:jobId`        | Job Detail                | `get`                                 | `GET /jobs/{id}`                                                  | `notFound` for every unavailable cause                         |
| `/careers/:jobId/apply`  | Application               | `get`, `create`, `complete`, `submit` | revalidate job; request CV grant; complete CV; submit application | all upload-flow fixtures plus write-error fixtures             |
| `/privacy`               | Privacy                   | `getLegalDocument`                    | `GET /legal-documents/PRIVACY_POLICY`                             | success/error envelope patterns                                |
| `/terms`                 | Terms                     | `getLegalDocument`                    | `GET /legal-documents/TERMS_AND_CONDITIONS`                       | success/error envelope patterns                                |
| `/cookies` (conditional) | Cookie policy             | `getLegalDocument`                    | `GET /legal-documents/COOKIE_POLICY`                              | register only when local consent mode is enabled               |
| `/faq`                   | FAQ                       | `getPage`                             | `GET /pages/{slug}` (`faq`)                                       | Page projection only; no dedicated FAQ operation exists        |
| `*`                      | Generic unavailable       | none                                  | no API required                                                   | `notFound` copy pattern; never expose resource state           |

## Contract gaps preserved by the map

- The current OpenAPI operation IDs `submit`, `create`, `complete`, and `submit_1` are
  backend-generated names. Frontend adapters may give them domain names but generated
  files must remain unchanged.
- There is no public CV scan-status query/poll operation in this snapshot. The completion
  response carries the immediate `scanStatus`; route completion remains gated if a
  pending result requires later polling.
- There is no dedicated public FAQ operation. FAQ can only use the approved Page
  projection until the backend contract changes.
- `getMenuItem` exists for contextual menu detail but has no retained standalone SPA route.
