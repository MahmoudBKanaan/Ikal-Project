import { describe, expect, it } from "vitest";

import { uuidV4FromRandomBytes } from "./local-development-crypto";

describe("local-development crypto fallbacks", () => {
  it("formats secure random bytes as an RFC 4122 version 4 UUID", () => {
    const uuid = uuidV4FromRandomBytes(
      Uint8Array.from([
        0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0xff, 0x99, 0xaa, 0xbb,
        0xcc, 0xdd, 0xee, 0xff,
      ]),
    );
    expect(uuid).toBe("00112233-4455-4677-bf99-aabbccddeeff");
  });

  it("rejects incorrectly sized random input", () => {
    expect(() => uuidV4FromRandomBytes(new Uint8Array(15))).toThrow(
      "exactly 16 random bytes",
    );
  });
});
