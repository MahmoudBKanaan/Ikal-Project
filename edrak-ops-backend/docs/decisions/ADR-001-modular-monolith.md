# ADR-001: Use a Modular Monolith

## Status

Accepted

## Context

Edrak Operations Management includes many business domains that share authorization, audit, data ownership, accounting, and reporting requirements.

## Decision

Use a Spring Boot modular monolith as the backend architecture.

## Consequences

Positive:

- One deployable backend in early stages.
- Strong transaction boundaries.
- Lower operational complexity.
- Consistent security and audit model.
- Clear module boundaries for future extraction if needed.

Tradeoffs:

- Requires discipline to preserve module boundaries.
- Requires clear package structure and tests to prevent coupling.
