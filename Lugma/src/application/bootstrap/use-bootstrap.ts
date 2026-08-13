import { useEffect, useState } from 'react';
import { initializeI18n } from '@/shared/i18n';

export type BootstrapState = 'loading' | 'ready' | 'failed';
export function useBootstrap(): BootstrapState {
  const [state, setState] = useState<BootstrapState>('loading');
  useEffect(() => {
    // SplashScreen owns session restoration because it validates the stored
    // credential with the backend before choosing a protected destination.
    void initializeI18n().then(() => setState('ready')).catch(() => setState('failed'));
  }, []);
  return state;
}
