import { readFileSync } from "node:fs";

describe("Ikal Material 3 system", () => {
  const tokens = readFileSync("src/app/design-tokens.css", "utf8");
  const responsive = readFileSync("src/app/responsive-tokens.css", "utf8");
  const pageStyles = readFileSync("src/app/styles.css", "utf8");
  const cashierOrder = readFileSync(
    "src/features/cashier-order/CashierOrderRuntimePage.tsx",
    "utf8",
  );

  it("defines semantic containers, state layers, shapes and every elevation", () => {
    for (const token of [
      "--ikal-container-brand",
      "--ikal-container-neutral",
      "--ikal-container-info",
      "--ikal-container-danger",
      "--md-state-hover-opacity",
      "--md-state-focus-opacity",
      "--md-state-pressed-opacity",
      "--md-shape-extra-small",
      "--md-shape-extra-large",
      "--md-elevation-level-0",
      "--md-elevation-level-5",
    ]) {
      expect(tokens).toContain(token);
    }
  });

  it("mirrors directional icons and isolates structured bidi values", () => {
    expect(tokens).toMatch(/\[dir="rtl"\] \.icon--directional/su);
    expect(tokens).toMatch(/\[data-bidi-kind\]/su);
    expect(tokens).toMatch(/unicode-bidi:\s*isolate/su);
  });

  it("supports compact and mobile layouts at zoom-responsive rem breakpoints", () => {
    expect(responsive).toContain("@media (width < 64rem)");
    expect(responsive).toContain("@media (width < 48rem)");
    expect(tokens).toContain("max-inline-size: 100%");
    expect(tokens).toContain("overflow: auto");
  });

  it("removes delayed navigation spectacle and respects reduced motion", () => {
    expect(tokens).not.toMatch(/nuclear|blast|detonating/iu);
    expect(tokens).toContain("@media (prefers-reduced-motion: reduce)");
    expect(tokens).toContain("transition-duration: 0.01ms !important");
  });

  it("uses semantic card-grid list items without drawing a second card", () => {
    const cardGridWrapperRule =
      /:where\(\[class\$="-card-grid"\]\) > li\s*\{(?<body>[^}]*)\}/su.exec(
        tokens,
      );
    expect(cardGridWrapperRule?.groups?.["body"]).toContain(
      "min-inline-size: 0",
    );
    expect(cardGridWrapperRule?.groups?.["body"]).not.toMatch(
      /background|border-radius|box-shadow|padding/u,
    );
  });

  it("gives search and selector controls the elevated full-radius pattern", () => {
    expect(tokens).toMatch(/input\[type="search"\],\s*select\s*\{/su);
    expect(tokens).toContain("border-radius: var(--radius-full)");
    expect(tokens).toContain("box-shadow: var(--elevation-2)");
    expect(tokens).toContain(".md-search-control");
    expect(tokens).toContain(".md-select-control");
  });

  it("normalizes native checkbox shape without overriding custom indicators or switches", () => {
    const rule =
      /input\[type="checkbox"\]:not\(\[role="switch"\]\):not\(\s*\.item-assignment-checkbox-input\s*\)\s*\{(?<body>[^}]*)\}/su.exec(
        tokens,
      );
    expect(rule?.groups?.["body"]).toContain("appearance: auto");
    expect(rule?.groups?.["body"]).toContain("block-size: 1.5rem");
    expect(rule?.groups?.["body"]).toContain("inline-size: 1.5rem");
    expect(rule?.groups?.["body"]).toContain("padding: 0");
  });

  it("keeps sufficient spacing between menu-detail item cards", () => {
    const menuItemListRule = /\.menu-item-list\s*\{(?<body>[^}]*)\}/su.exec(
      responsive,
    );
    expect(menuItemListRule?.groups?.["body"]).toContain("display: grid");
    expect(menuItemListRule?.groups?.["body"]).toContain("gap: var(--space-4)");
  });

  it("separates menu-detail create actions from the content beneath them", () => {
    const actionHeaderRule =
      /\.menu-detail-section__header\s*\{(?<body>[^}]*)\}/su.exec(responsive);
    expect(actionHeaderRule?.groups?.["body"]).toContain(
      "margin-block-end: var(--space-5)",
    );
    expect(actionHeaderRule?.groups?.["body"]).toContain("gap: var(--space-4)");
  });

  it("keeps the menu search and status filter area neutral", () => {
    const menuFilterRule = /\.menu-filter-bar\s*\{(?<body>[^}]*)\}/su.exec(
      responsive,
    );
    expect(menuFilterRule?.groups?.["body"]).not.toContain(
      "--md-primary-container",
    );
    expect(responsive).not.toMatch(/\.menu-filter-bar :is\(input, select\)/u);
  });

  it("renders the cashier menu search as one Material 3 search surface", () => {
    const containerRule = /\.cashier-search\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );
    const inputRule =
      /\.cashier-search > \.cashier-search-input\s*\{(?<body>[^}]*)\}/su.exec(
        pageStyles,
      );
    const clearButtonRule =
      /\.cashier-search-clear\s*\{(?<body>[^}]*)\}/su.exec(pageStyles);

    expect(containerRule?.groups?.["body"]).toContain(
      "background: var(--md-surface-container-high)",
    );
    expect(containerRule?.groups?.["body"]).toContain(
      "border-radius: var(--radius-full)",
    );
    expect(containerRule?.groups?.["body"]).toContain(
      "box-shadow: var(--elevation-1)",
    );
    expect(inputRule?.groups?.["body"]).toContain("appearance: none");
    expect(inputRule?.groups?.["body"]).toContain(
      "background: transparent !important",
    );
    expect(inputRule?.groups?.["body"]).toContain(
      "box-shadow: none !important",
    );
    expect(inputRule?.groups?.["body"]).toContain("padding: 0 !important");
    expect(clearButtonRule?.groups?.["body"]).toContain("aspect-ratio: 1");
    expect(clearButtonRule?.groups?.["body"]).toContain(
      "border-radius: var(--radius-full)",
    );
  });

  it("keeps the cashier Orders back button content inside its M3 surface", () => {
    const backButtonRule = /\.cashier-back-button\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );

    expect(cashierOrder).toContain('navigateTo("/orders")');
    expect(backButtonRule?.groups?.["body"]).toContain(
      "inline-size: max-content",
    );
    expect(backButtonRule?.groups?.["body"]).toContain("max-inline-size: 100%");
    expect(backButtonRule?.groups?.["body"]).toContain(
      "padding-inline: 1rem 1.125rem",
    );
    expect(backButtonRule?.groups?.["body"]).toContain("white-space: nowrap");
    expect(backButtonRule?.groups?.["body"]).toContain(
      "box-shadow: var(--elevation-1)",
    );
  });

  it("keeps authentication policy hero content inset from its container", () => {
    const heroRule = /\.auth-policy-header\s*\{(?<body>[\s\S]*?)\n\}/u.exec(
      pageStyles,
    );
    expect(heroRule?.groups?.["body"]).toContain(
      "padding-block: clamp(var(--space-6), 2.5vw, var(--space-8))",
    );
    expect(heroRule?.groups?.["body"]).toContain(
      "padding-inline: clamp(var(--space-6), 3.5vw, var(--space-10))",
    );
    expect(heroRule?.groups?.["body"]).not.toContain("--space-7");
  });

  it("keeps cashier quantity buttons perfectly circular", () => {
    const quantityButtonRule =
      /\.cashier-quantity button\s*\{(?<body>[^}]*)\}/su.exec(pageStyles);

    expect(quantityButtonRule?.groups?.["body"]).toContain("aspect-ratio: 1");
    expect(quantityButtonRule?.groups?.["body"]).toContain(
      "block-size: 2.75rem",
    );
    expect(quantityButtonRule?.groups?.["body"]).toContain(
      "inline-size: 2.75rem",
    );
    expect(quantityButtonRule?.groups?.["body"]).toContain(
      "min-block-size: 2.75rem",
    );
    expect(quantityButtonRule?.groups?.["body"]).toContain(
      "min-inline-size: 2.75rem",
    );
    expect(quantityButtonRule?.groups?.["body"]).toContain("padding: 0");
  });

  it("keeps customization headings inside their cards and closes with a circle", () => {
    expect(cashierOrder).not.toContain(
      '<fieldset className="cashier-selection-group">',
    );
    expect(cashierOrder).toContain('className="cashier-selection-heading"');
    expect(cashierOrder).toContain('role="group"');

    const closeButtonRule =
      /\.cashier-customization-dialog > header \.cashier-customization-close\s*\{(?<body>[^}]*)\}/su.exec(
        pageStyles,
      );
    expect(closeButtonRule?.groups?.["body"]).toContain("aspect-ratio: 1");
    expect(closeButtonRule?.groups?.["body"]).toContain(
      "border-radius: var(--radius-full)",
    );
  });

  it("renders delivery orders as elevated Material 3 cards with pill actions", () => {
    const cardRule = /\.delivery-order-card\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );
    const actionRule = /\.delivery-order-action\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );

    expect(cardRule?.groups?.["body"]).toContain(
      "background: var(--md-surface-container-lowest)",
    );
    expect(cardRule?.groups?.["body"]).toContain(
      "border-radius: var(--radius-xl)",
    );
    expect(cardRule?.groups?.["body"]).toContain(
      "box-shadow: var(--elevation-2)",
    );
    expect(actionRule?.groups?.["body"]).toContain(
      "border-radius: var(--radius-full)",
    );
  });

  it("renders cashier payment choices as borderless elevated Material 3 selection cards", () => {
    const groupRule = /\.cashier-payment-methods\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );
    const cardRule =
      /\.cashier-payment-methods label\s*\{(?<body>[^}]*)\}/su.exec(pageStyles);

    expect(groupRule?.groups?.["body"]).toContain(
      "grid-template-columns: repeat(2, minmax(0, 1fr))",
    );
    expect(cardRule?.groups?.["body"]).toContain(
      "background: var(--md-surface-container-low)",
    );
    expect(cardRule?.groups?.["body"]).toContain(
      "border-radius: var(--radius-lg)",
    );
    expect(cardRule?.groups?.["body"]).toContain("border: 0");
    expect(cardRule?.groups?.["body"]).toContain(
      "box-shadow: var(--elevation-1)",
    );
    const selectedRule =
      /\.cashier-payment-methods label\.is-selected\s*\{(?<body>[^}]*)\}/su.exec(
        pageStyles,
      );
    expect(selectedRule?.groups?.["body"]).not.toContain("border:");
    expect(selectedRule?.groups?.["body"]).toContain(
      "box-shadow: var(--elevation-3)",
    );
    expect(pageStyles).toContain(".cashier-payment-methods label:focus-within");
    expect(pageStyles).toContain(
      ".cashier-payment-methods label.is-selected::after",
    );
  });

  it("gives expanded loyalty rule and tier cards responsive internal padding", () => {
    const formCardRule = /\.loyalty-form-grid\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );

    expect(formCardRule?.groups?.["body"]).toContain(
      "padding: clamp(var(--space-5, 1.25rem), 2vw, var(--space-6, 1.5rem))",
    );
    expect(formCardRule?.groups?.["body"]).not.toContain("padding: 0");
    expect(pageStyles).toContain(
      ".loyalty-form-grid {\n    padding: var(--space-4, 1rem);",
    );
  });

  it("stacks order status sections vertically without horizontal scrolling", () => {
    const orderBoardRule = /\.order-board-columns\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );
    expect(orderBoardRule?.groups?.["body"]).toContain("grid-auto-flow: row");
    expect(orderBoardRule?.groups?.["body"]).toContain(
      "grid-template-columns: minmax(0, 1fr)",
    );
    expect(orderBoardRule?.groups?.["body"]).toContain("overflow-x: visible");
  });

  it("bounds elevated order cards instead of stretching them across the screen", () => {
    const orderGridRule = /\.order-card-grid\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );
    const orderCardRule = /\.order-card\s*\{(?<body>[^}]*)\}/su.exec(
      pageStyles,
    );

    expect(orderGridRule?.groups?.["body"]).toContain(
      "repeat(auto-fill, minmax(20rem, 22rem))",
    );
    expect(orderGridRule?.groups?.["body"]).toContain("justify-content: start");
    expect(orderCardRule?.groups?.["body"]).toContain("max-inline-size: 22rem");
    expect(tokens).toMatch(
      /:where\([\s\S]*?\.order-card,[\s\S]*?\)\s*\{[\s\S]*?border-radius: var\(--radius-lg\) !important;[\s\S]*?box-shadow: var\(--elevation-1\)/u,
    );
  });
});
