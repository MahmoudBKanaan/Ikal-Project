# Organization feature

Owns company, legal-entity, brand, outlet, and kitchen management presentation. It
cannot infer effective scope from selected IDs.

Canonical organization controls (KB §61.13):

| Operation              | Path                                                     | Permission                       |
| ---------------------- | -------------------------------------------------------- | -------------------------------- |
| List departments       | `GET /api/v1/organization/departments`                   | `organization.department.read`   |
| Department detail      | `GET /api/v1/organization/departments/{id}`              | `organization.department.read`   |
| Create department      | `POST /api/v1/organization/departments`                  | `organization.department.manage` |
| Update department      | `PATCH /api/v1/organization/departments/{id}`            | `organization.department.manage` |
| Activate department    | `POST /api/v1/organization/departments/{id}/activate`    | `organization.department.manage` |
| Deactivate department  | `POST /api/v1/organization/departments/{id}/deactivate`  | `organization.department.manage` |
| List cost centres      | `GET /api/v1/organization/cost-centres`                  | `accounting.cost_center.read`    |
| Cost centre detail     | `GET /api/v1/organization/cost-centres/{id}`             | `accounting.cost_center.read`    |
| Create cost centre     | `POST /api/v1/organization/cost-centres`                 | `accounting.cost_center.manage`  |
| Update cost centre     | `PATCH /api/v1/organization/cost-centres/{id}`           | `accounting.cost_center.manage`  |
| Activate cost centre   | `POST /api/v1/organization/cost-centres/{id}/activate`   | `accounting.cost_center.manage`  |
| Deactivate cost centre | `POST /api/v1/organization/cost-centres/{id}/deactivate` | `accounting.cost_center.manage`  |
