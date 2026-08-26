/** @type {import('dependency-cruiser').IConfiguration} */
module.exports = {
  forbidden: [
    {
      name: "no-circular",
      severity: "error",
      from: {},
      to: {
        circular: true,
      },
    },
    {
      name: "shared-does-not-depend-on-features-or-app",
      severity: "error",
      from: {
        path: "^src/shared",
      },
      to: {
        path: "^src/(features|app)",
      },
    },
    {
      name: "features-do-not-depend-on-app",
      severity: "error",
      from: {
        path: "^src/features",
      },
      to: {
        path: "^src/app",
      },
    },
    {
      name: "generated-api-is-leaf-contract-code",
      severity: "error",
      from: {
        path: "^src/shared/api/generated",
      },
      to: {
        path: "^src/(?!shared/api/generated)",
      },
    },
    {
      name: "features-consume-generated-api-through-adapters",
      comment:
        "Feature, app, and route modules must use reviewed adapters rather than importing generated OpenAPI artifacts.",
      severity: "error",
      from: {
        path: "^src/(features|app|routes)",
      },
      to: {
        path: "^src/shared/api/generated",
      },
    },
    {
      name: "generated-permissions-are-leaf-contract-code",
      severity: "error",
      from: {
        path: "^src/shared/permissions/generated",
      },
      to: {
        path: "^src/(?!shared/permissions/generated)",
      },
    },
    {
      name: "features-consume-generated-permissions-through-adapters",
      comment:
        "Feature, app, and route modules must use permission-catalogue rather than importing generated permission constants.",
      severity: "error",
      from: {
        path: "^src/(features|app|routes)",
      },
      to: {
        path: "^src/shared/permissions/generated",
      },
    },
    {
      name: "generated-scopes-are-leaf-contract-code",
      severity: "error",
      from: {
        path: "^src/shared/scope/generated",
      },
      to: {
        path: "^src/(?!shared/scope/generated)",
      },
    },
    {
      name: "features-consume-generated-scopes-through-adapters",
      comment:
        "Feature, app, and route modules must use scope-catalogue rather than importing generated scope constants.",
      severity: "error",
      from: {
        path: "^src/(features|app|routes)",
      },
      to: {
        path: "^src/shared/scope/generated",
      },
    },
    {
      name: "routes-do-not-own-domain-or-state",
      severity: "error",
      from: {
        path: "^src/routes",
      },
      to: {
        path: "^src/app/state",
      },
    },
    {
      name: "no-runtime-msw",
      comment:
        "MSW may be used only by isolated Vitest. Application startup cannot intercept the business API.",
      severity: "error",
      from: {
        path: "^src",
        pathNot: "(\\.test\\.(ts|tsx)$|^src/test/)",
      },
      to: {
        path: "node_modules/msw",
      },
    },
  ],
  options: {
    doNotFollow: {
      path: "node_modules",
    },
    tsConfig: {
      fileName: "tsconfig.app.json",
    },
    enhancedResolveOptions: {
      exportsFields: ["exports"],
      conditionNames: ["import", "types", "default"],
    },
    reporterOptions: {
      text: {
        highlightFocused: true,
      },
    },
  },
};
