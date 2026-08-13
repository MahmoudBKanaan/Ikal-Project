import { access, copyFile, readdir, rm, stat } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import sharp from "sharp";

const scriptDirectory = path.dirname(fileURLToPath(import.meta.url));
const backendDirectory = path.resolve(scriptDirectory, "../..");
const imageDirectory = path.resolve(backendDirectory, "catalog/luqma/images");
const expectedCount = 73;
const expectedNames = Array.from({ length: expectedCount }, (_, index) =>
  String(index + 1).padStart(2, "0"),
);

async function removeWithRetry(targetPath, options = {}) {
  for (let attempt = 1; attempt <= 6; attempt += 1) {
    try {
      await rm(targetPath, options);
      return;
    } catch (error) {
      if (error?.code !== "EBUSY" || attempt === 6) throw error;
      await new Promise((resolve) => setTimeout(resolve, attempt * 250));
    }
  }
}

await access(imageDirectory);
const directoryNames = await readdir(imageDirectory);
const sourceNames = directoryNames
  .filter((name) => name.toLowerCase().endsWith(".png"))
  .sort((left, right) => left.localeCompare(right));

const expectedPngNames = expectedNames.map((name) => `${name}.png`);
const expectedWebpNames = expectedNames.map((name) => `${name}.webp`);
if (sourceNames.length === 0) {
  const webpNames = directoryNames
    .filter((name) => name.toLowerCase().endsWith(".webp"))
    .sort((left, right) => left.localeCompare(right));
  if (JSON.stringify(webpNames) !== JSON.stringify(expectedWebpNames)) {
    throw new Error(`Expected exactly ${expectedCount} WebP files named 01.webp through 73.webp.`);
  }
  let outputBytes = 0;
  for (const webpName of webpNames) {
    const outputPath = path.join(imageDirectory, webpName);
    const metadata = await sharp(outputPath).metadata();
    if (metadata.format !== "webp" || metadata.width !== metadata.height) {
      throw new Error(`${webpName} is not a valid square WebP image.`);
    }
    outputBytes += (await stat(outputPath)).size;
  }
  console.log(`Validated ${webpNames.length} existing square WebP images (${outputBytes} bytes).`);
  process.exit(0);
}
if (JSON.stringify(sourceNames) !== JSON.stringify(expectedPngNames)) {
  throw new Error(
    `Expected exactly ${expectedCount} PNG files named 01.png through 73.png; found ${sourceNames.length}.`,
  );
}

const conversions = [];
for (const baseName of expectedNames) {
  const sourcePath = path.join(imageDirectory, `${baseName}.png`);
  const temporaryPath = path.join(imageDirectory, `.${baseName}.webp.tmp`);
  const finalPath = path.join(imageDirectory, `${baseName}.webp`);
  const metadata = await sharp(sourcePath).metadata();
  if (metadata.width !== metadata.height) {
    throw new Error(`${baseName}.png is not 1:1 (${metadata.width}x${metadata.height}).`);
  }

  await sharp(sourcePath)
    .rotate()
    .webp({ quality: 86, effort: 6, smartSubsample: true })
    .toFile(temporaryPath);

  const outputMetadata = await sharp(temporaryPath).metadata();
  if (
    outputMetadata.format !== "webp" ||
    outputMetadata.width !== metadata.width ||
    outputMetadata.height !== metadata.height
  ) {
    throw new Error(`The converted ${baseName}.webp failed format or dimension validation.`);
  }

  conversions.push({
    sourcePath,
    temporaryPath,
    finalPath,
    sourceBytes: (await stat(sourcePath)).size,
    outputBytes: (await stat(temporaryPath)).size,
  });
}

// Originals are only removed after every converted image passes validation.
for (const conversion of conversions) {
  await removeWithRetry(conversion.finalPath, { force: true });
  await copyFile(conversion.temporaryPath, conversion.finalPath);
  await sharp(conversion.finalPath).metadata();
}
for (const conversion of conversions) {
  await removeWithRetry(conversion.temporaryPath, { force: true });
  await removeWithRetry(conversion.sourcePath);
}

const sourceBytes = conversions.reduce((total, value) => total + value.sourceBytes, 0);
const outputBytes = conversions.reduce((total, value) => total + value.outputBytes, 0);
const reduction = ((1 - outputBytes / sourceBytes) * 100).toFixed(1);
console.log(
  `Converted ${conversions.length} square images to WebP at their original resolution. ` +
    `${sourceBytes} bytes -> ${outputBytes} bytes (${reduction}% smaller).`,
);
