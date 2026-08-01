# IFM Product and Contract Decisions

These decisions are normative for the Ikal Foods Management SPA. They specialize the
project knowledge base without weakening its authority, security, or conflict rules.

Architecture decisions are indexed in [ADR-INDEX.md](ADR-INDEX.md); new records use
[ADR-TEMPLATE.md](ADR-TEMPLATE.md).

## DEC-001: Desktop-first, mobile-friendly product direction

**Priority:** P0  
**Status:** Accepted  
**ADR:** [ADR-001](ADR-001-desktop-first-mobile-friendly.md)

IFM is desktop-first and mobile-friendly. Desktop is the primary productivity surface,
while supported workflows must remain usable through responsive mobile layouts.

## DEC-002: Preserve the authority hierarchy

**Priority:** P0  
**Status:** Accepted

Resolve IFM implementation questions using this order:

1. Approved Ikal business decisions.
2. Applicable law, regulation, provider contracts, employment rules, tax/ZATCA
   obligations, privacy and retention requirements validated by qualified
   professionals.
3. The authoritative project knowledge base.
4. Implemented and tested backend behavior and database migrations.
5. The current OpenAPI contract and backend API documentation.
6. Supporting server and company knowledge sources.
7. Frontend UI prompts and visual files.

Lower-ranked sources cannot expand authorization, change financial truth, bypass
backend validation, or override a higher-ranked source. Visual prompts define screen
scope and intent only.

## DEC-003: Record every contract or behavior conflict

**Priority:** P0  
**Status:** Accepted

Create an ADR before resolving any conflict that changes an API contract, permission,
scope rule, visible workflow, lifecycle transition, financial behavior, publication
behavior, privacy behavior, or other production-observable behavior.

Each conflict ADR must record:

- competing sources and the exact conflict;
- the selected decision and its authority;
- decision owner and approval date;
- security, privacy, financial, data, API, UI, migration, and operational impact;
- rollout, compatibility, testing, and rollback or forward-fix implications;
- unresolved legal, accounting, provider, or product dependencies.

Never silently invent or infer permissions, access scopes, external providers, prices,
discounts, taxes, fees, refund rules, legal terms, retention periods, or workflow
states. Until an authorized decision exists, fail closed and avoid irreversible or
privilege-expanding behavior.

## DEC-004: Backend-authoritative business truth

**Priority:** P0  
**Status:** Accepted

The backend is authoritative for:

- effective permissions, access scopes, resource visibility, and sensitive fields;
- lifecycle eligibility and allowed state transitions;
- order, kitchen, fulfilment, payment, and refund state;
- item prices, discounts, tax, delivery fees, totals, and financial snapshots;
- draft, scheduled, active, published, archived, and other public-content state;
- audit events, security events, actor identity, timestamps, and resolution state.

IFM may render server-provided projections, collect requested actions, and calculate
clearly labelled non-authoritative previews. It must refresh from the server after a
mutation and handle authorization, validation, conflict, and state-transition failures
without presenting local state as committed truth.

## DEC-005: MVP boundary and feature gating

**Priority:** P0  
**Status:** Accepted  
**Specification:** [MVP feature flags](../architecture/MVP_FEATURE_FLAGS.md)

Only active MVP modules with implemented and authorized backend contracts may appear as
functional production features. Post-MVP navigation, routes, actions, dashboards,
reports, and background requests remain unavailable until explicitly activated through
an approved decision, backend capability, permissions, and production configuration.

## DEC-006: Canonical product names

**Priority:** P0

**Status:** Accepted

**ADR:** [ADR-047](ADR-047-canonical-product-aliases.md)

“Bookma” is a legacy alias for the canonical **Brand Ordering App**. “EatalFood SBA”
is a legacy alias for the canonical **Ikal Foods Public SPA**. Code, configuration,
contracts, tests, UI copy, and new documentation use only the canonical names.
