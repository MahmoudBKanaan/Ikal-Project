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
      "playwright-report*",
      "test-results",
      "node_modules",
      "eslint.config.js",
      "dependency-cruiser.config.cjs",
      "src/shared/api/generated/**",
      "src/shared/permissions/generated/**",
      "src/shared/scope/generated/**",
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
          paths: [
            {
              name: "msw/browser",
              message:
                "MSW browser workers are prohibited. Isolated Vitest may use msw/node from src/test only.",
            },
            {
              name: "msw/native",
              message:
                "MSW native workers are prohibited in IFM application startup paths.",
            },
          ],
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
            {
              group: [
                "@shared/permissions/generated",
                "@shared/permissions/generated/*",
              ],
              message:
                "UI and features consume generated permission constants through @shared/permissions/permission-catalogue.",
            },
            {
              group: ["@shared/scope/generated", "@shared/scope/generated/*"],
              message:
                "UI and features consume generated scope constants through @shared/scope/scope-catalogue.",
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
      "@typescript-eslint/restrict-template-expressions": [
        "error",
        { allowNumber: true },
      ],
      "@typescript-eslint/switch-exhaustiveness-check": "error",
      "security/detect-object-injection": "off",
    },
  },
  {
    files: ["src/features/**/*.{ts,tsx}"],
    ignores: ["src/**/*.test.ts", "src/**/*.test.tsx"],
    rules: {
      "no-restricted-syntax": [
        "error",
        {
          selector:
            "BinaryExpression[left.type='CallExpression'][left.callee.name='translate'], BinaryExpression[right.type='CallExpression'][right.callee.name='translate']",
          message:
            "Branch on a stable MessageKey or domain code, never on translated display text.",
        },
        {
          selector: "Literal[value=/\\/api\\/v1\\//]",
          message:
            "Feature modules must use generatedOperationPath from @shared/api/adapters/generated-operations, not handwritten /api/v1/ paths.",
        },
        {
          selector: "TemplateElement[value.raw=/\\/api\\/v1\\//]",
          message:
            "Feature modules must use generatedOperationPath from @shared/api/adapters/generated-operations, not handwritten /api/v1/ paths.",
        },
      ],
    },
  },
  {
    files: [
      "**/*.test.{ts,tsx}",
      "e2e/**/*.{ts,tsx}",
      "e2e-real/**/*.{ts,tsx}",
    ],
    rules: {
      "@typescript-eslint/no-misused-promises": "off",
      "@typescript-eslint/no-confusing-void-expression": "off",
      "@typescript-eslint/no-non-null-assertion": "off",
      "@typescript-eslint/no-unsafe-argument": "off",
      "@typescript-eslint/no-unsafe-assignment": "off",
      "@typescript-eslint/no-unsafe-call": "off",
      "@typescript-eslint/no-unsafe-member-access": "off",
      "@typescript-eslint/no-unsafe-return": "off",
      "@typescript-eslint/require-await": "off",
      "import-x/no-unresolved": "off",
      "no-control-regex": "off",
      "security/detect-non-literal-fs-filename": "off",
      "security/detect-non-literal-regexp": "off",
      "security/detect-unsafe-regex": "off",
    },
  },
  {
    files: ["src/**/*.{ts,tsx}"],
    ignores: [
      "src/**/*.test.ts",
      "src/**/*.test.tsx",
      "src/test/**",
      "src/**/*.stories.ts",
      "src/**/*.stories.tsx",
    ],
    rules: {
      "no-restricted-imports": [
        "error",
        {
          paths: [
            {
              name: "msw",
              message:
                "MSW is restricted to isolated Vitest files under src/test and *.test.*. Application startup cannot mock the business API.",
            },
            {
              name: "msw/node",
              message:
                "msw/node is restricted to isolated Vitest setup. The SPA must not start a mock server.",
            },
            {
              name: "msw/browser",
              message:
                "MSW browser workers are prohibited in application source.",
            },
            {
              name: "msw/native",
              message:
                "MSW native workers are prohibited in application source.",
            },
          ],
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
            {
              group: [
                "@shared/permissions/generated",
                "@shared/permissions/generated/*",
              ],
              message:
                "UI and features consume generated permission constants through @shared/permissions/permission-catalogue.",
            },
            {
              group: ["@shared/scope/generated", "@shared/scope/generated/*"],
              message:
                "UI and features consume generated scope constants through @shared/scope/scope-catalogue.",
            },
          ],
        },
      ],
    },
  },
  {
    files: ["src/shared/api/adapters/**/*.{ts,tsx}"],
    rules: {
      "no-restricted-imports": [
        "error",
        {
          paths: [
            {
              name: "msw",
              message:
                "MSW is restricted to isolated Vitest files under src/test and *.test.*. Application startup cannot mock the business API.",
            },
            {
              name: "msw/node",
              message:
                "msw/node is restricted to isolated Vitest setup. The SPA must not start a mock server.",
            },
            {
              name: "msw/browser",
              message:
                "MSW browser workers are prohibited in application source.",
            },
            {
              name: "msw/native",
              message:
                "MSW native workers are prohibited in application source.",
            },
          ],
          patterns: [
            {
              group: ["@features/*/internal", "@features/*/internal/*"],
              message:
                "Import another feature through its public index, never its private internals.",
            },
          ],
        },
      ],
    },
  },
  {
    files: [
      "src/app/**/*.{ts,tsx}",
      "src/features/**/*.{ts,tsx}",
      "src/routes/**/*.{ts,tsx}",
      "src/shared/**/*.{ts,tsx}",
    ],
    ignores: ["src/shared/api/client/**", "src/**/*.test.*", "src/test/**"],
    rules: {
      "no-restricted-properties": [
        "error",
        {
          object: "window",
          property: "confirm",
          message: "Use the accessible shared confirmation flow.",
        },
        {
          object: "window",
          property: "prompt",
          message: "Use an accessible shared form or text-input flow.",
        },
      ],
      "no-restricted-globals": [
        "error",
        {
          name: "fetch",
          message:
            "Network access must use the shared generated transport layer; direct fetch is prohibited.",
        },
      ],
      "no-restricted-syntax": [
        "error",
        {
          selector:
            "BinaryExpression[left.type='CallExpression'][left.callee.name='translate'], BinaryExpression[right.type='CallExpression'][right.callee.name='translate']",
          message:
            "Branch on a stable MessageKey or domain code, never on translated display text.",
        },
        {
          selector: "ImportDeclaration[source.value=/^axios/]",
          message:
            "Axios is prohibited outside the shared generated transport layer.",
        },
        {
          selector: "Literal[value=/\/api\/v1\//]",
          message:
            "Application modules must use generated operation paths, not handwritten /api/v1/ paths.",
        },
        {
          selector: "TemplateElement[value.raw=/\/api\/v1\//]",
          message:
            "Application modules must use generated operation paths, not handwritten /api/v1/ paths.",
        },
      ],
    },
  },
  {
    files: [
      "src/app/**/*.tsx",
      "src/features/**/*.tsx",
      "src/routes/**/*.tsx",
      "src/shared/ui/**/*.tsx",
    ],
    ignores: ["src/**/*.test.tsx", "src/test/**"],
    rules: {
      "no-restricted-syntax": [
        "error",
        {
          selector:
            "CallExpression[callee.object.name='JSON'][callee.property.name='parse']",
          message:
            "Components must consume reviewed transport-to-UI adapters, not parse arbitrary JSON.",
        },
        {
          selector: "CallExpression[callee.property.name='json']",
          message:
            "Components must consume reviewed transport-to-UI adapters, not response.json().",
        },
        {
          selector: "ImportDeclaration[source.value=/^axios/]",
          message:
            "Axios is prohibited outside the shared generated transport layer.",
        },
        {
          selector: "Literal[value=/\/api\/v1\//]",
          message:
            "Application modules must use generated operation paths, not handwritten /api/v1/ paths.",
        },
        {
          selector: "TemplateElement[value.raw=/\/api\/v1\//]",
          message:
            "Application modules must use generated operation paths, not handwritten /api/v1/ paths.",
        },
      ],
    },
  },
);
