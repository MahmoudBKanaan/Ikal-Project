import { apiSuccess } from "../contracts";

// Mirrors GET /api/v1/security/users. Keep this fixture synchronized with the
// frozen OpenAPI baseline once P0D-017 is approved.
export const emptyUsersResponse = apiSuccess([]);
