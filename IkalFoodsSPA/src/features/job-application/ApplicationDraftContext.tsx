import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useState,
  type ReactNode,
} from 'react';

import {
  createEmptyDraft,
  mergeDraft,
  type ApplicationDraft,
  type ApplicationStepId,
} from './application-draft';

type ApplicationDraftContextValue = Readonly<{
  draft: ApplicationDraft;
  step: ApplicationStepId;
  setStep: (step: ApplicationStepId) => void;
  patchDraft: (patch: Partial<ApplicationDraft>) => void;
  resetDraft: (jobPostId: string) => void;
}>;

const ApplicationDraftContext = createContext<ApplicationDraftContextValue | null>(null);

/**
 * In-memory draft only (S-006). Lost on unmount / navigation away / refresh.
 */
export function ApplicationDraftProvider({
  jobPostId,
  children,
}: {
  jobPostId: string;
  children: ReactNode;
}) {
  const [draft, setDraft] = useState<ApplicationDraft>(() => createEmptyDraft(jobPostId));
  const [step, setStep] = useState<ApplicationStepId>(1);

  const patchDraft = useCallback((patch: Partial<ApplicationDraft>) => {
    setDraft((current) => mergeDraft(current, patch));
  }, []);

  const resetDraft = useCallback((nextJobPostId: string) => {
    setDraft(createEmptyDraft(nextJobPostId));
    setStep(1);
  }, []);

  const value = useMemo(
    () =>
      Object.freeze({
        draft,
        step,
        setStep,
        patchDraft,
        resetDraft,
      }),
    [draft, step, patchDraft, resetDraft],
  );

  return (
    <ApplicationDraftContext.Provider value={value}>{children}</ApplicationDraftContext.Provider>
  );
}

// Hook co-located with provider (context pattern).
// eslint-disable-next-line react-refresh/only-export-components -- intentional context hook export
export function useApplicationDraft(): ApplicationDraftContextValue {
  const value = useContext(ApplicationDraftContext);
  if (!value) {
    throw new Error('useApplicationDraft requires ApplicationDraftProvider.');
  }
  return value;
}
