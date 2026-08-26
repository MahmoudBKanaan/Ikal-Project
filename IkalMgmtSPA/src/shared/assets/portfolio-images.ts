import cheesyPalImageUrl from "@/assets/portfolio/cheesypal.webp?url";
import ikalLogoUrl from "@/assets/portfolio/ikal-logo.webp?url";
import luqmaImageUrl from "@/assets/portfolio/luqma.webp?url";
import shababImageUrl from "@/assets/portfolio/shabab.webp?url";
import shHalaImageUrl from "@/assets/portfolio/shhala.webp?url";

const brandImageUrls: Readonly<Record<string, string>> = Object.freeze({
  CHEESYPAL: cheesyPalImageUrl,
  LUQMA: luqmaImageUrl,
  SHABAB: shababImageUrl,
  SHHALA: shHalaImageUrl,
});

export function portfolioBrandImageUrl(brandCode: string): string | null {
  return brandImageUrls[brandCode.trim().toUpperCase()] ?? null;
}

export { ikalLogoUrl };
