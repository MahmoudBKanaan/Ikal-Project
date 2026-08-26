import { useSyncExternalStore } from 'react';
import type { ComplaintAttachmentAsset } from './commerce-api';

export interface SupportDraft {
  categoryIndex: number;
  subject: string;
  description: string;
  attachments: ComplaintAttachmentAsset[];
}

const emptyDraft = (): SupportDraft => ({
  categoryIndex: 0,
  subject: '',
  description: '',
  attachments: [],
});

let sessionDraft = emptyDraft();
const listeners = new Set<() => void>();

const subscribe = (listener: () => void) => {
  listeners.add(listener);
  return () => listeners.delete(listener);
};

const getSnapshot = () => sessionDraft;

export function useSupportDraft(): SupportDraft {
  return useSyncExternalStore(subscribe, getSnapshot, getSnapshot);
}

export function updateSupportDraft(patch: Partial<SupportDraft>) {
  sessionDraft = { ...sessionDraft, ...patch };
  listeners.forEach((listener) => listener());
}

export function resetSupportDraft() {
  sessionDraft = emptyDraft();
  listeners.forEach((listener) => listener());
}
