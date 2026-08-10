# IFM static-hosting contract

Status: **required, provider not approved**

The deployer must publish the exact checksum-identified artifact created by the release
workflow. Rebuilding during deployment is prohibited.

Required hosting behavior:

- HTTPS only, with approved TLS and HSTS policy;
- Brotli or gzip compression for compressible static resources;
- fingerprinted JS/CSS/assets cached as `public, max-age=31536000, immutable`;
- `index.html` and public runtime configuration cached only for the approved short
  release window and revalidated;
- unknown application document routes rewritten to `index.html`;
- API, asset, signed-download and export paths excluded from SPA fallback;
- sensitive API/export/download responses never cached by the CDN;
- approved CSP, frame, referrer, permissions and MIME headers;
- rollback by selecting a previous immutable artifact, not rebuilding source;
- deploy record containing artifact SHA-256, release ID, backend compatibility,
  environment, approver, time and rollback target.

DEP-002 remains blocked until the CDN/static-hosting provider, origins, certificates,
headers, cache rules, access controls and rollout mechanism are approved and verified.

The provider adapter must implement `deploy/cache-policy.json` exactly or document an
approved equivalent. More permissive caching is a contract failure.
