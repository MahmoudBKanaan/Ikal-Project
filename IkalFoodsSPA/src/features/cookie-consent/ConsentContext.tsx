/**
 * Cookie consent provider (T-007–T-010).
 * Renders nothing and never loads analytics when consent mode is disabled.
 */

import { runtimeConfig } from '@shared/config/runtime-config';
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';

import {
  acceptAllConsentChoices,
  createDefaultConsentChoices,
  hasUserDecided,
  rejectOptionalConsentChoices,
  saveConsentChoices,
  type ConsentChoices,
} from './consent-model';
import { readConsentChoices, writeConsentChoices } from './consent-storage';
import { syncLocalAnalyticsWithConsent } from './local-analytics';

type ConsentContextValue = Readonly<{
  enabled: boolean;
  choices: ConsentChoices;
  decided: boolean;
  acceptAll: () => void;
  rejectOptional: () => void;
  saveChoices: (patch: Readonly<{ analytics: boolean; preferences: boolean }>) => void;
  openPreferences: () => void;
  preferencesOpen: boolean;
  setPreferencesOpen: (open: boolean) => void;
}>;

const ConsentContext = createContext<ConsentContextValue | null>(null);

export function ConsentProvider({ children }: { children: ReactNode }) {
  const enabled = runtimeConfig.cookieConsentEnabled;
  const [choices, setChoices] = useState<ConsentChoices>(() =>
    enabled ? readConsentChoices() : createDefaultConsentChoices(),
  );
  const [preferencesOpen, setPreferencesOpen] = useState(false);

  useEffect(() => {
    if (!enabled) {
      // T-007 / T-010: consent off → never load optional analytics.
      syncLocalAnalyticsWithConsent(createDefaultConsentChoices());
      return;
    }
    syncLocalAnalyticsWithConsent(choices);
  }, [choices, enabled]);

  const acceptAll = useCallback(() => {
    if (!enabled) return;
    const next = acceptAllConsentChoices();
    writeConsentChoices(next);
    setChoices(next);
    setPreferencesOpen(false);
  }, [enabled]);

  const rejectOptional = useCallback(() => {
    if (!enabled) return;
    const next = rejectOptionalConsentChoices();
    writeConsentChoices(next);
    setChoices(next);
    setPreferencesOpen(false);
  }, [enabled]);

  const saveChoices = useCallback(
    (patch: Readonly<{ analytics: boolean; preferences: boolean }>) => {
      if (!enabled) return;
      const next = saveConsentChoices(patch);
      writeConsentChoices(next);
      setChoices(next);
      setPreferencesOpen(false);
    },
    [enabled],
  );

  const value = useMemo(
    () =>
      Object.freeze({
        enabled,
        choices,
        decided: enabled && hasUserDecided(choices),
        acceptAll,
        rejectOptional,
        saveChoices,
        openPreferences: () => {
          if (enabled) setPreferencesOpen(true);
        },
        preferencesOpen: enabled && preferencesOpen,
        setPreferencesOpen: (open: boolean) => {
          if (enabled) setPreferencesOpen(open);
        },
      }),
    [acceptAll, choices, enabled, preferencesOpen, rejectOptional, saveChoices],
  );

  return <ConsentContext.Provider value={value}>{children}</ConsentContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components -- context hook
export function useConsent(): ConsentContextValue {
  const value = useContext(ConsentContext);
  if (!value) {
    // Safe fallback when provider is absent (tests): consent disabled.
    return Object.freeze({
      enabled: false,
      choices: createDefaultConsentChoices(),
      decided: false,
      acceptAll: () => undefined,
      rejectOptional: () => undefined,
      saveChoices: () => undefined,
      openPreferences: () => undefined,
      preferencesOpen: false,
      setPreferencesOpen: () => undefined,
    });
  }
  return value;
}
