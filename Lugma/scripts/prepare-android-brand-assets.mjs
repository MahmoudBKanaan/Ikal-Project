import path from 'node:path';
import fs from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import sharp from 'sharp';

const projectRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const androidResourceRoot = path.join(projectRoot, 'android', 'app', 'src', 'main', 'res');
const englishIcon = path.join(projectRoot, 'Assests', 'LauncherIconEnglish.webp');
const arabicIcon = path.join(projectRoot, 'Assests', 'LauncherIconArabic.webp');
const densities = {
  mdpi: { legacy: 48, adaptive: 108 },
  hdpi: { legacy: 72, adaptive: 162 },
  xhdpi: { legacy: 96, adaptive: 216 },
  xxhdpi: { legacy: 144, adaptive: 324 },
  xxxhdpi: { legacy: 192, adaptive: 432 },
};

for (const source of [englishIcon, arabicIcon]) {
  const metadata = await sharp(source).metadata();
  if (!metadata.width || !metadata.height) throw new Error(`Could not read launcher icon: ${source}`);
}

async function writeAdaptiveLayer(source, destination, size) {
  const pixel = await sharp(source).ensureAlpha().extract({ left: 0, top: 0, width: 1, height: 1 }).raw().toBuffer();
  const safeSize = Math.round(size * (2 / 3));
  const safeArtwork = await sharp(source).resize(safeSize, safeSize).png().toBuffer();
  await sharp({
    create: {
      width: size,
      height: size,
      channels: 4,
      background: { r: pixel[0], g: pixel[1], b: pixel[2], alpha: pixel[3] / 255 },
    },
  })
    .composite([{ input: safeArtwork, gravity: 'center' }])
    .webp()
    .toFile(destination);
}

async function writeSplashSafeZone(source, destination) {
  const metadata = await sharp(source).metadata();
  if (!metadata.width || !metadata.height) throw new Error(`Could not read splash source: ${source}`);
  const canvasSize = Math.max(metadata.width, metadata.height);
  const artworkSize = Math.round(canvasSize * (2 / 3));
  const pixel = await sharp(source).ensureAlpha().extract({ left: 0, top: 0, width: 1, height: 1 }).raw().toBuffer();
  const artwork = await sharp(source).resize(artworkSize, artworkSize).png().toBuffer();
  await sharp({
    create: {
      width: canvasSize,
      height: canvasSize,
      channels: 4,
      background: { r: pixel[0], g: pixel[1], b: pixel[2], alpha: pixel[3] / 255 },
    },
  })
    .composite([{ input: artwork, gravity: 'center' }])
    .png()
    .toFile(destination);
}

for (const [density, sizes] of Object.entries(densities)) {
  const defaultDirectory = path.join(androidResourceRoot, `mipmap-${density}`);
  const arabicDirectory = path.join(androidResourceRoot, `mipmap-ar-${density}`);
  await Promise.all([
    fs.mkdir(defaultDirectory, { recursive: true }),
    fs.mkdir(arabicDirectory, { recursive: true }),
  ]);

  await Promise.all([
    sharp(englishIcon).resize(sizes.legacy, sizes.legacy).webp().toFile(path.join(defaultDirectory, 'ic_launcher.webp')),
    sharp(arabicIcon).resize(sizes.legacy, sizes.legacy).webp().toFile(path.join(arabicDirectory, 'ic_launcher.webp')),
    writeAdaptiveLayer(englishIcon, path.join(defaultDirectory, 'ic_launcher_layer.webp'), sizes.adaptive),
    writeAdaptiveLayer(arabicIcon, path.join(arabicDirectory, 'ic_launcher_layer.webp'), sizes.adaptive),
  ]);
}

const adaptiveDirectory = path.join(androidResourceRoot, 'mipmap-anydpi-v26');
const arabicAdaptiveDirectory = path.join(androidResourceRoot, 'mipmap-ar-anydpi-v26');
const drawableDirectory = path.join(androidResourceRoot, 'drawable');
await Promise.all([
  fs.mkdir(adaptiveDirectory, { recursive: true }),
  fs.mkdir(arabicAdaptiveDirectory, { recursive: true }),
  fs.mkdir(drawableDirectory, { recursive: true }),
]);
const adaptiveIconXml = `<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
  <background android:drawable="@mipmap/ic_launcher_layer" />
  <foreground android:drawable="@drawable/ic_launcher_foreground_empty" />
</adaptive-icon>
`;
await Promise.all([
  fs.writeFile(path.join(adaptiveDirectory, 'ic_launcher.xml'), adaptiveIconXml),
  fs.writeFile(path.join(arabicAdaptiveDirectory, 'ic_launcher.xml'), adaptiveIconXml),
]);
await fs.writeFile(path.join(drawableDirectory, 'ic_launcher_foreground_empty.xml'), `<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
  <solid android:color="#00000000" />
</shape>
`);

const splashDirectory = path.join(androidResourceRoot, 'drawable-nodpi');
const arabicSplashDirectory = path.join(androidResourceRoot, 'drawable-ar-nodpi');
await Promise.all([
  fs.mkdir(splashDirectory, { recursive: true }),
  fs.mkdir(arabicSplashDirectory, { recursive: true }),
]);
await Promise.all([
  writeSplashSafeZone(englishIcon, path.join(splashDirectory, 'splashscreen_logo.png')),
  writeSplashSafeZone(arabicIcon, path.join(arabicSplashDirectory, 'splashscreen_logo.png')),
]);

console.log('Prepared English default and Arabic locale Android launcher and splash assets.');
