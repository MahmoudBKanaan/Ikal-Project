import { describe, expect, it } from "vitest";
import {
  CategoryIconValidationError,
  describeCategoryIconUploadFailure,
  validateCategoryIcon,
} from "./category-icon-upload";

describe("category icon upload validation", () => {
  it("accepts a WebP file up to one megabyte", () => {
    expect(() => {
      validateCategoryIcon(
        new File([new Uint8Array(1024 * 1024)], "category.webp", {
          type: "image/webp",
        }),
      );
    }).not.toThrow();
  });

  it("rejects predefined alternatives and files over one megabyte with a clear message", () => {
    for (const file of [
      new File(["png"], "category.png", { type: "image/png" }),
      new File([new Uint8Array(1024 * 1024 + 1)], "category.webp", {
        type: "image/webp",
      }),
    ]) {
      try {
        validateCategoryIcon(file);
        throw new Error("Expected category icon validation to fail");
      } catch (error: unknown) {
        expect(error).toBeInstanceOf(CategoryIconValidationError);
        expect(describeCategoryIconUploadFailure(error, "en")).toMatch(
          /WebP|1 MB/,
        );
      }
    }
  });
});
