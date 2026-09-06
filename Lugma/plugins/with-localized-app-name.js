const fs = require('fs');
const path = require('path');
const { withDangerousMod } = require('expo/config-plugins');
const sharp = require('sharp');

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

/**
 * Keeps the Android launcher name and icon localized across Expo prebuilds.
 * The default app identity remains English, while Arabic devices use لقمة
 * and the supplied Arabic launcher artwork.
 * All other device locales intentionally fall back to the English name.
 */
module.exports = function withLocalizedAppName(config) {
  return withDangerousMod(config, [
    'android',
    async currentConfig => {
      const resourceDirectory = path.join(
        currentConfig.modRequest.platformProjectRoot,
        'app',
        'src',
        'main',
        'res',
        'values-ar',
      );

      fs.mkdirSync(resourceDirectory, { recursive: true });
      fs.writeFileSync(
        path.join(resourceDirectory, 'strings.xml'),
        '<?xml version="1.0" encoding="utf-8"?>\n' +
          '<resources>\n' +
          `  <string name="app_name">${config.extra?.environment === 'demo' ? 'لقمة التجريبي' : 'لقمة'}</string>\n` +
          '</resources>\n',
        'utf8',
      );

      const projectRoot = currentConfig.modRequest.projectRoot;
      const englishIcon = path.join(projectRoot, 'Assests', 'LauncherIconEnglish.webp');
      const arabicIcon = path.join(projectRoot, 'Assests', 'LauncherIconArabic.webp');
      const densities = {
        mdpi: { legacy: 48, adaptive: 108 },
        hdpi: { legacy: 72, adaptive: 162 },
        xhdpi: { legacy: 96, adaptive: 216 },
        xxhdpi: { legacy: 144, adaptive: 324 },
        xxxhdpi: { legacy: 192, adaptive: 432 },
      };

      for (const [density, sizes] of Object.entries(densities)) {
        const defaultIconDirectory = path.join(
          currentConfig.modRequest.platformProjectRoot,
          'app',
          'src',
          'main',
          'res',
          `mipmap-${density}`,
        );
        const iconDirectory = path.join(
          currentConfig.modRequest.platformProjectRoot,
          'app',
          'src',
          'main',
          'res',
          `mipmap-ar-${density}`,
        );
        fs.mkdirSync(defaultIconDirectory, { recursive: true });
        fs.mkdirSync(iconDirectory, { recursive: true });
        await Promise.all([
          sharp(englishIcon)
            .resize(sizes.legacy, sizes.legacy)
            .webp()
            .toFile(path.join(defaultIconDirectory, 'ic_launcher.webp')),
          writeAdaptiveLayer(
            englishIcon,
            path.join(defaultIconDirectory, 'ic_launcher_layer.webp'),
            sizes.adaptive,
          ),
          sharp(arabicIcon)
            .resize(sizes.legacy, sizes.legacy)
            .webp()
            .toFile(path.join(iconDirectory, 'ic_launcher.webp')),
          writeAdaptiveLayer(
            arabicIcon,
            path.join(iconDirectory, 'ic_launcher_layer.webp'),
            sizes.adaptive,
          ),
        ]);
      }

      const resourceRoot = path.join(
        currentConfig.modRequest.platformProjectRoot,
        'app',
        'src',
        'main',
        'res',
      );
      const adaptiveDirectory = path.join(resourceRoot, 'mipmap-anydpi-v26');
      const arabicAdaptiveDirectory = path.join(resourceRoot, 'mipmap-ar-anydpi-v26');
      const drawableDirectory = path.join(resourceRoot, 'drawable');
      fs.mkdirSync(adaptiveDirectory, { recursive: true });
      fs.mkdirSync(arabicAdaptiveDirectory, { recursive: true });
      fs.mkdirSync(drawableDirectory, { recursive: true });
      const adaptiveIconXml =
        '<?xml version="1.0" encoding="utf-8"?>\n' +
          '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n' +
          '  <background android:drawable="@mipmap/ic_launcher_layer" />\n' +
          '  <foreground android:drawable="@drawable/ic_launcher_foreground_empty" />\n' +
          '</adaptive-icon>\n';
      fs.writeFileSync(path.join(adaptiveDirectory, 'ic_launcher.xml'), adaptiveIconXml);
      fs.writeFileSync(path.join(arabicAdaptiveDirectory, 'ic_launcher.xml'), adaptiveIconXml);
      fs.writeFileSync(
        path.join(drawableDirectory, 'ic_launcher_foreground_empty.xml'),
        '<?xml version="1.0" encoding="utf-8"?>\n' +
          '<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">\n' +
          '  <solid android:color="#00000000" />\n' +
          '</shape>\n',
      );

      return currentConfig;
    },
  ]);
};
