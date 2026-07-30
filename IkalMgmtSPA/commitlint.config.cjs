module.exports = {
  extends: ["@commitlint/config-conventional"],
  rules: {
    "header-max-length": [2, "always", 100],
    "scope-enum": [
      2,
      "always",
      [
        "api",
        "app",
        "auth",
        "build",
        "ci",
        "config",
        "content",
        "docs",
        "hr",
        "orders",
        "recruitment",
        "security",
        "ui",
      ],
    ],
  },
};
