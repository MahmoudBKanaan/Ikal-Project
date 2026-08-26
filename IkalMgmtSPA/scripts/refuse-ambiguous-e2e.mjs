#!/usr/bin/env node
console.error(`IFM Playwright suites are split. Do not run \`pnpm test:e2e\`.

  pnpm test:e2e:synthetic   Chrome/UI journeys (IkalMgmtSPA/e2e). NOT Client DoD.
  pnpm test:e2e:real        Real-backend integrated E2E (IkalMgmtSPA/e2e-real).
  pnpm test                 Vitest unit/component. NOT Client DoD.

Knowledge Base §64: a synthetic pass cannot satisfy an IFM Definition of Done row.
`);
process.exit(1);
