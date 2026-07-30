# ADR-008: Legal Entity Selector readiness and scope gate

Status: Proposed

The task labels `/scope/legal-entities` READY and the backend implements
`GET /api/v1/legal-entities` with `legal_entity.read`. P0D-009 still blocks approval of
the operating hierarchy, and the frozen OpenAPI/session scope projection is absent.

The lazy route, backend-verified handwritten adapter, responsive cards, and state
presentations may be implemented. The `legalEntitySelector` flag defaults false, so
navigation, functional direct access, and requests remain disabled until P0D-009,
OpenAPI, and frontend session permission/scope loading are approved.

The selector adapter includes city because SCR-06-020 requires it, but excludes
commercial registration, VAT registration, national address, and country because the
selection screen does not need them.
