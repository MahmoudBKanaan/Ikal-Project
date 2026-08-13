let cleanup: (() => void | Promise<void>) | undefined;

export function setPrivateStateCleanup(handler: (() => void | Promise<void>) | undefined): void {
  cleanup = handler;
}

export async function clearPrivateClientState(): Promise<void> {
  await cleanup?.();
}
