# API layer

- `generated/`: immutable OpenAPI output from `pnpm api:generate` (`ikal-api.yaml`). Do not edit.
- `adapters/`: handwritten transport-to-domain translations, including generated operation path expansion. Feature modules import adapters, never `generated/`.
- `server-state.ts`: shared TanStack Query ownership and safe defaults.

Feature modules own query keys and operations through their public interface. Server
responses stay in the query cache and are not copied into the app-state store.
