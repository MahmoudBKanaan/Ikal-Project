const { withDangerousMod } = require('expo/config-plugins');
const fs = require('fs');
const path = require('path');
const sharp = require('sharp');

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

/** Use the supplied locale-specific launcher artwork for Android's native
 * splash, padded to Android's system safe zone. Android selects the Arabic
 * drawable automatically for Arabic devices. */
module.exports = function withAndroidWebpSplash(config) {
  return withDangerousMod(config, [
    'android',
    async currentConfig => {
      const projectRoot = currentConfig.modRequest.projectRoot;
      const drawableDirectory = path.join(projectRoot, 'android', 'app', 'src', 'main', 'res', 'drawable-nodpi');
      const arabicDrawableDirectory = path.join(projectRoot, 'android', 'app', 'src', 'main', 'res', 'drawable-ar-nodpi');
      const englishSource = path.join(projectRoot, 'Assests', 'LauncherIconEnglish.webp');
      const arabicSource = path.join(projectRoot, 'Assests', 'LauncherIconArabic.webp');

      await Promise.all([
        fs.promises.mkdir(drawableDirectory, { recursive: true }),
        fs.promises.mkdir(arabicDrawableDirectory, { recursive: true }),
      ]);
      for (const directory of [drawableDirectory, arabicDrawableDirectory]) {
        await fs.promises.rm(path.join(directory, 'splashscreen_logo.webp'), { force: true });
      }
      await Promise.all([
        writeSplashSafeZone(englishSource, path.join(drawableDirectory, 'splashscreen_logo.png')),
        writeSplashSafeZone(arabicSource, path.join(arabicDrawableDirectory, 'splashscreen_logo.png')),
      ]);
      return currentConfig;
    },
  ]);
};
