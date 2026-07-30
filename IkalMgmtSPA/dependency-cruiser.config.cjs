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
      name: "routes-do-not-own-domain-or-state",
      severity: "error",
      from: {
        path: "^src/routes",
      },
      to: {
        path: "^src/app/state",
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
