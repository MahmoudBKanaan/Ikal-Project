import { render, screen } from "@testing-library/react";

import { BidiText } from "./BidiText";
import { applyDocumentLocale, directionForLocale } from "./document-locale";
import {
  assertCompleteMessageCatalogues,
  messageKey,
  messages,
  translate,
} from "./messages";

describe("localization foundation", () => {
  it("keeps stable keys complete across Arabic and English catalogs", () => {
    expect(Object.keys(messages.ar).sort()).toEqual(
      Object.keys(messages.en).sort(),
    );
    expect(translate("ar", "navigation.orders")).toBe("الطلبات");
    expect(translate("en", "navigation.orders")).toBe("Orders");
    expect(() => {
      assertCompleteMessageCatalogues();
    }).not.toThrow();
    expect(messageKey("navigation.orders")).toBe("navigation.orders");
  });

  it("maps locale and backend direction to the document root", () => {
    expect(directionForLocale("ar")).toBe("RTL");
    expect(directionForLocale("en")).toBe("LTR");
    applyDocumentLocale("ar");
    expect(document.documentElement).toHaveAttribute("lang", "ar");
    expect(document.documentElement).toHaveAttribute("dir", "rtl");
    applyDocumentLocale("en", "LTR");
    expect(document.documentElement).toHaveAttribute("lang", "en");
    expect(document.documentElement).toHaveAttribute("dir", "ltr");
  });

  it("isolates mixed-direction content and annotates pronunciation language", () => {
    const mixed =
      "طلب ABC-123 550e8400-e29b-41d4-a716-446655440000 +966500000000 user@example.test ملف طويل جداً.pdf";
    render(<BidiText language="ar">{mixed}</BidiText>);
    const text = screen.getByText(mixed);
    expect(text).toHaveAttribute("dir", "auto");
    expect(text).toHaveAttribute("lang", "ar");
    expect(text).toHaveClass("bidi-isolate");
  });
});
