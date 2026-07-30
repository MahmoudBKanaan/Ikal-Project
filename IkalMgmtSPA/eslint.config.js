import eslint from "@eslint/js";
import importX from "eslint-plugin-import-x";
import jsxA11y from "eslint-plugin-jsx-a11y";
import reactHooks from "eslint-plugin-react-hooks";
import reactRefresh from "eslint-plugin-react-refresh";
import security from "eslint-plugin-security";
import globals from "globals";
import tseslint from "typescript-eslint";

export default tseslint.config(
  {
    ignores: [
      "dist",
      "coverage",
      "storybook-static",
      "playwright-report",
      "test-results",
      "node_modules",
      "public/mockServiceWorker.js",
      "eslint.config.js",
      "dependency-cruiser.config.cjs",
    ],
  },
  eslint.configs.recommended,
  ...tseslint.configs.strictTypeChecked.map((config) => ({
    ...config,
    files: ["**/*.{ts,tsx}"],
  })),
  ...tseslint.configs.stylisticTypeChecked.map((config) => ({
    ...config,
    files: ["**/*.{ts,tsx}"],
  })),
  {
    files: ["scripts/**/*.mjs"],
    languageOptions: {
      globals: globals.node,
    },
  },
  {
    files: ["**/*.{ts,tsx}"],
    languageOptions: {
      ecmaVersion: "latest",
      globals: globals.browser,
      parserOptions: {
        projectService: true,
        tsconfigRootDir: import.meta.dirname,
      },
    },
    plugins: {
      "react-hooks": reactHooks,
      "react-refresh": reactRefresh,
      "import-x": importX,
      "jsx-a11y": jsxA11y,
      security,
    },
    settings: {
      "import-x/resolver": {
        typescript: {
          project: "tsconfig.app.json",
        },
      },
    },
    rules: {
      ...importX.flatConfigs.recommended.rules,
      ...jsxA11y.flatConfigs.recommended.rules,
      ...reactHooks.configs.flat.recommended.rules,
      ...reactRefresh.configs.vite.rules,
      ...security.configs.recommended.rules,
      "import-x/no-cycle": "error",
      "no-restricted-imports": [
        "error",
        {
          patterns: [
            {
              group: ["@features/*/internal", "@features/*/internal/*"],
              message:
                "Import another feature through its public index, never its private internals.",
            },
            {
              group: ["@shared/api/generated", "@shared/api/generated/*"],
              message:
                "UI and features consume generated contracts through handwritten adapters.",
            },
          ],
        },
      ],
      "import-x/no-restricted-paths": [
        "error",
        {
          zones: [
            {
              target: "./src/shared",
              from: "./src/features",
              message: "Shared modules cannot depend on feature modules.",
            },
            {
              target: "./src/shared",
              from: "./src/app",
              message:
                "Shared modules cannot depend on the app composition layer.",
            },
            {
              target: "./src/features",
              from: "./src/app",
              message: "Features cannot depend on the app composition layer.",
            },
          ],
        },
      ],
      "@typescript-eslint/consistent-type-imports": [
        "error",
        {
          fixStyle: "inline-type-imports",
        },
      ],
      "@typescript-eslint/no-floating-promises": "error",
      "@typescript-eslint/no-misused-promises": "error",
      "@typescript-eslint/switch-exhaustiveness-check": "error",
      "security/detect-object-injection": "off",
    },
  },
);
