# API layer

- `generated/`: immutable OpenAPI output.
- `adapters/`: handwritten transport-to-domain translations.
- `server-state.ts`: shared TanStack Query ownership and safe defaults.

Feature modules own query keys and operations through their public interface. Server
responses stay in the query cache and are not copied into the app-state store.
