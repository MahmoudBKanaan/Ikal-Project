export function catalogCardImageSize(pixelRatio: number): 320 | 640 {
  return pixelRatio > 1 ? 640 : 320;
}
