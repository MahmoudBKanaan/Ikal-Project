# Public SPA source tree

The implementation follows Knowledge Base section 6.2. Empty reserved directories use
`.gitkeep` until their route, feature, entity, or shared primitive is implemented.

```text
src/
  app/                 App composition, router, providers, error boundaries
  routes/              Home, About, Brands, Brand Detail, Services, Contact,
                       Careers, Job Detail, Job Application, legal, FAQ, Not Found
  features/            Language, navigation, public content, Contact form,
                       job search, CV upload, conditional cookie consent
  entities/            Brand, content, job, legal document, FAQ projections
  shared/
    api/                Generated public client, typed fixtures, future adapters
    config/             Typed public runtime configuration
    i18n/               Centralized interface localization
    ui/ forms/ a11y/    Accessible shared primitives and form infrastructure
    seo/ errors/        Route metadata and normalized public-safe errors
    analytics/          Disabled-by-default consent boundary
    utils/              Domain-neutral utilities only
  assets/               Approved shell assets only
  styles/               Tokens, global rules, bidirectional behavior
  test/                 Shared unit/component-test setup
```

Layer rules remain those of the Knowledge Base: routes do not call low-level fetch;
features own interactions; entities own public projections and query keys; only shared
infrastructure knows API origins, envelopes, configuration, or logging redaction.
