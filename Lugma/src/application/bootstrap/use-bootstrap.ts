import { useEffect, useState } from 'react';
import { loadSession } from '@/shared/auth/session-store';
import { initializeI18n } from '@/shared/i18n';

export type BootstrapState = 'loading' | 'ready' | 'failed';
export function useBootstrap(): BootstrapState {
  const [state, setState] = useState<BootstrapState>('loading');
  useEffect(() => { Promise.all([initializeI18n(), loadSession()]).then(() => setState('ready')).catch(() => setState('failed')); }, []);
  return state;
}
