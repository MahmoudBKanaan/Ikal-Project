import {
  readLocalePreference,
  writeLocalePreference,
} from "./locale-preference";

describe("safe locale preference", () => {
  it("persists only an allowlisted locale and defaults invalid values to Arabic", () => {
    const values = new Map<string, string>();
    const storage = {
      getItem: (key: string) => values.get(key) ?? null,
      setItem: (key: string, value: string) => values.set(key, value),
    };
    writeLocalePreference("en", storage);
    expect(readLocalePreference(storage)).toBe("en");
    values.set("ikal-ifm.preference.locale", "unexpected");
    expect(readLocalePreference(storage)).toBe("ar");
  });
});
