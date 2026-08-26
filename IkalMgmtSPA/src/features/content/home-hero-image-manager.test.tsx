import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { HomeHeroImageManager } from "./HomeHeroImageManager";

const pageId = "00000000-0000-4000-8000-000000000001";
const blockId = "00000000-0000-4000-8000-000000000002";

const detail = {
  page: { id: pageId, pageType: "HOME" },
  blocks: [
    {
      id: blockId,
      pageId,
      blockKey: "hero-image",
      contentEn: "/catalog/v1/home/hero-en.webp",
      contentAr: "/catalog/v1/home/hero-ar.webp",
      type: "IMAGE",
      sortOrder: 1,
    },
  ],
};

describe("HomeHeroImageManager", () => {
  it("views and updates the backend-owned home hero image", async () => {
    const user = userEvent.setup();
    const onUpdateBlock = vi.fn().mockResolvedValue(undefined);
    render(
      <HomeHeroImageManager
        ar={false}
        canManage
        detail={detail}
        onUpdateBlock={onUpdateBlock}
        submitting={false}
      />,
    );

    expect(
      screen.getByRole("img", { name: "Home hero preview" }),
    ).toHaveAttribute(
      "src",
      expect.stringContaining("/catalog/v1/home/hero-en.webp"),
    );
    const englishPath = screen.getByRole("textbox", {
      name: "English image path",
    });
    await user.clear(englishPath);
    await user.type(englishPath, "/catalog/v1/home/replacement.webp");
    await user.click(screen.getByRole("button", { name: "Update hero image" }));

    expect(onUpdateBlock).toHaveBeenCalledWith(blockId, {
      blockKey: "hero-image",
      contentEn: "/catalog/v1/home/replacement.webp",
      contentAr: "/catalog/v1/home/hero-ar.webp",
      type: "IMAGE",
      sortOrder: 1,
    });
  });

  it("does not render for a non-home content page", () => {
    render(
      <HomeHeroImageManager
        ar={false}
        canManage
        detail={{ page: { id: pageId, pageType: "ABOUT" }, blocks: [] }}
        submitting={false}
      />,
    );
    expect(screen.queryByText("Home page hero image")).toBeNull();
  });
});
