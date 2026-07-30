import { messages } from "../src/shared/localization/messages.ts";

const locales = Object.keys(messages);
const baseline = Object.keys(messages.en).sort();
const failures = [];

for (const locale of locales) {
  const keys = Object.keys(messages[locale]).sort();
  if (JSON.stringify(keys) !== JSON.stringify(baseline)) {
    failures.push(`${locale}: catalog keys differ from English`);
  }
  for (const [key, value] of Object.entries(messages[locale])) {
    if (value.trim().length === 0 || value === key) {
      failures.push(`${locale}:${key}: missing or untranslated value`);
    }
  }
}

if (failures.length > 0) {
  throw new Error(`Localization verification failed:\n${failures.join("\n")}`);
}

process.stdout.write(
  `Verified ${String(baseline.length)} keys across ${String(locales.length)} locales.\n`,
);
