import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { BrandContactManager } from "./BrandContactManager";

const contact = {
  id: "00000000-0000-4000-8000-000000000301",
  brandId: "00000000-0000-4000-8000-000000000104",
  brandCode: "LUQMA",
  phone: "+966172268400",
  email: "hello.luqma@ikal.sa",
  googleMapsUrl: "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
  instagramUrl: "https://www.instagram.com/luqma.ikal",
  tiktokUrl: "https://www.tiktok.com/@luqma.ikal",
  snapchatUrl: "https://www.snapchat.com/add/luqma.ikal",
  version: 0,
};

const saveBrandContact = vi.fn();

vi.mock("@shared/api/use-backend-resource", () => ({
  useBackendResource: () => ({ kind: "success", value: contact }),
}));

vi.mock("./api", () => ({
  loadBrandContact: vi.fn(),
  saveBrandContact: (...args: unknown[]) => saveBrandContact(...args),
}));

describe("BrandContactManager", () => {
  it("renders backend contact fields and saves an edited phone", async () => {
    saveBrandContact.mockResolvedValue(contact);
    render(
      <BrandContactManager
        brandId={contact.brandId}
        canManage
        canRead
        locale="en"
      />,
    );

    expect(screen.getByDisplayValue("+966172268400")).toBeVisible();
    expect(screen.getByDisplayValue("hello.luqma@ikal.sa")).toBeVisible();
    expect(screen.getByDisplayValue(contact.googleMapsUrl)).toBeVisible();
    fireEvent.change(screen.getByDisplayValue("+966172268400"), {
      target: { value: "+966172268411" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Save contact" }));

    await waitFor(() => {
      expect(saveBrandContact).toHaveBeenCalledWith(
        "en",
        contact.brandId,
        expect.objectContaining({ phone: "+966172268411" }),
      );
    });
  });

  it("asks for a brand scope when none is selected", () => {
    render(
      <BrandContactManager brandId={null} canManage canRead locale="ar" />,
    );
    expect(
      screen.getByText("اختر علامة تجارية لعرض بيانات التواصل."),
    ).toBeVisible();
  });
});
