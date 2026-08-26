export const accessChangedEvent = "ikal:access-changed";

export function notifyAccessChanged(): void {
  window.dispatchEvent(new Event(accessChangedEvent));
}
