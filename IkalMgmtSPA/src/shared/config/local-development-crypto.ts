import { isLocalDevelopmentHost } from "./local-development-host";

type Uuid = `${string}-${string}-${string}-${string}-${string}`;

export function uuidV4FromRandomBytes(randomBytes: Uint8Array): Uuid {
  if (randomBytes.length !== 16) {
    throw new RangeError("UUID v4 requires exactly 16 random bytes");
  }
  const bytes = new Uint8Array(randomBytes);
  bytes[6] = ((bytes[6] ?? 0) & 0x0f) | 0x40;
  bytes[8] = ((bytes[8] ?? 0) & 0x3f) | 0x80;
  const hexadecimal = [...bytes]
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
  return `${hexadecimal.slice(0, 8)}-${hexadecimal.slice(8, 12)}-${hexadecimal.slice(12, 16)}-${hexadecimal.slice(16, 20)}-${hexadecimal.slice(20)}`;
}

/** Restores the secure-random UUID API omitted by some browsers on LAN HTTP. */
export function installLocalDevelopmentCryptoFallbacks(): void {
  const localCrypto = crypto as unknown as {
    readonly getRandomValues: (array: Uint8Array) => Uint8Array;
    readonly randomUUID?: Crypto["randomUUID"];
  };
  if (localCrypto.randomUUID !== undefined) return;
  if (!isLocalDevelopmentHost(window.location.hostname)) {
    throw new Error(
      "crypto.randomUUID is required outside local development networks",
    );
  }
  Object.defineProperty(crypto, "randomUUID", {
    configurable: false,
    enumerable: false,
    value: () =>
      uuidV4FromRandomBytes(
        localCrypto.getRandomValues.call(crypto, new Uint8Array(16)),
      ),
    writable: false,
  });
}
