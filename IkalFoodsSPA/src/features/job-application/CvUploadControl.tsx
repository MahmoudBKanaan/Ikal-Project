/**
 * S-008–S-017: CV constraints, local checks, grant → PUT → complete → scan,
 * remove/replace without retaining grants, clean-only attach.
 */

import { runtimeConfig } from '@shared/config/runtime-config';
import {
  recordCaptchaDevModeDiagnostic,
  resolveCaptchaSession,
  resolveCaptchaTokenForSubmit,
} from '@shared/security/captcha-mode';
import { CVUploadField, type CvUploadPhase } from '@shared/ui/recruitment/CVUploadField';
import { useEffect, useMemo, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';

import { useApplicationDraft } from './ApplicationDraftContext';
import { clearedCvAttachment, discardEphemeralGrantState } from './cv-grant-lifecycle';
import { validateCvFileLocally } from './cv-local-validation';
import { runCvUploadPipeline } from './cv-upload-api';
import {
  CV_ACCEPT_ATTRIBUTE,
  CV_MAX_SIZE_MIB,
  CV_UPLOAD_CONSTRAINTS,
  formatCvConstraintsSummary,
} from './cv-upload-constraints';
import { resolveDevScannerScenarioFromFilename } from './dev-scanner-scenarios';

function phaseFromDraft(
  cvFileName: string,
  cvFileId: string,
  cvScanStatus: string,
): CvUploadPhase {
  if (cvFileId && cvScanStatus === 'CLEAN') return 'clean';
  if (cvScanStatus === 'PENDING') return 'scan-pending';
  if (cvScanStatus === 'INFECTED') return 'rejected';
  if (cvScanStatus === 'FAILED') return 'error';
  if (cvFileName) return 'selected';
  return 'idle';
}

export function CvUploadControl() {
  const { t } = useTranslation();
  const { draft, patchDraft } = useApplicationDraft();
  const [phase, setPhase] = useState<CvUploadPhase>(() =>
    phaseFromDraft(draft.cvFileName, draft.cvFileId, draft.cvScanStatus),
  );
  const [errorText, setErrorText] = useState<string | undefined>();
  const [progressPercent, setProgressPercent] = useState<number | undefined>();
  const [lastFile, setLastFile] = useState<File | null>(null);
  const uploadLockRef = useRef(false);
  // S-020: grant/complete use the same captcha session contract as application submit.
  const captchaSession = useMemo(() => resolveCaptchaSession(), []);

  useEffect(() => {
    if (captchaSession.isDevMode) {
      recordCaptchaDevModeDiagnostic(captchaSession);
    }
  }, [captchaSession]);

  const constraintsLabel = t('routes.jobApplication.cvConstraints', {
    summary: formatCvConstraintsSummary(CV_MAX_SIZE_MIB),
    maxMb: CV_MAX_SIZE_MIB,
  });

  const statusLabel = (() => {
    switch (phase) {
      case 'uploading':
        return t('routes.jobApplication.cvUploading');
      case 'scan-pending':
        return t('routes.jobApplication.cvScanPending');
      case 'clean':
        return t('routes.jobApplication.cvClean');
      case 'rejected':
        return t('routes.jobApplication.cvRejected');
      case 'error':
        return errorText ?? t('routes.jobApplication.cvUploadError');
      case 'selected':
        return t('routes.jobApplication.cvSelectedLocal');
      default:
        return undefined;
    }
  })();

  function clearCvState() {
    // S-016: remove/replace drops attachment; no grant tokens retained in draft.
    discardEphemeralGrantState();
    patchDraft(clearedCvAttachment());
    setErrorText(undefined);
    setProgressPercent(undefined);
  }

  async function runUpload(file: File) {
    // S-017: no concurrent pipeline (prevents dual complete / dual grant races).
    if (uploadLockRef.current) return;
    uploadLockRef.current = true;

    try {
      // S-016: replace always discards prior attachment/file id before a new grant.
      clearCvState();
      setLastFile(file);

      const local = validateCvFileLocally(file);
      if (!local.ok) {
        setPhase('error');
        setErrorText(
          local.code === 'too-large'
            ? t('routes.jobApplication.cvLocalTooLarge', { maxMb: CV_MAX_SIZE_MIB })
            : t('validation.invalidFile'),
        );
        patchDraft({
          cvFileName: local.originalFilename,
          cvFileId: '',
          cvScanStatus: '',
          cvAssetStatus: '',
        });
        return;
      }

      void local.securityAccepted;

      // S-014: local/dev diagnostic only — does not invent live scan results.
      if (runtimeConfig.isDevelopment) {
        void resolveDevScannerScenarioFromFilename(local.originalFilename);
      }

      setPhase('uploading');
      setErrorText(undefined);
      setProgressPercent(15);
      patchDraft({
        cvFileName: local.originalFilename,
        cvFileId: '',
        cvScanStatus: '',
        cvAssetStatus: '',
      });

      const captcha = resolveCaptchaTokenForSubmit(
        captchaSession,
        draft.captchaToken.trim() || undefined,
      );
      if (!captcha.ok) {
        setPhase('error');
        setErrorText(t('routes.jobApplication.cvUploadError'));
        setProgressPercent(undefined);
        return;
      }

      setProgressPercent(35);
      const result = await runCvUploadPipeline({
        jobPostId: draft.jobPostId,
        file,
        originalFilename: local.originalFilename,
        contentType: local.contentType,
        sizeBytes: local.sizeBytes,
        // Dev-not-required omits token (backend captcha disabled); provider passes widget token.
        captchaToken: captcha.captchaToken,
      });

      if (!result.ok) {
        setPhase('error');
        setProgressPercent(undefined);
        setErrorText(
          result.stage === 'direct-upload'
            ? t('routes.jobApplication.cvDirectUploadFailed')
            : result.stage === 'grant'
              ? t('routes.jobApplication.cvGrantFailed')
              : result.stage === 'duplicate-complete'
                ? t('routes.jobApplication.cvDuplicateComplete')
                : t('routes.jobApplication.cvCompleteFailed'),
        );
        patchDraft({
          cvFileName: local.originalFilename,
          cvFileId: '',
          cvScanStatus: '',
          cvAssetStatus: '',
        });
        return;
      }

      setProgressPercent(100);
      const { interpretation, safeDisplayFilename } = result;

      if (interpretation.phase === 'clean' && interpretation.usable && interpretation.fileId) {
        setPhase('clean');
        setErrorText(undefined);
        patchDraft({
          cvFileName: safeDisplayFilename,
          cvFileId: interpretation.fileId,
          cvScanStatus: 'CLEAN',
          cvAssetStatus: 'ACTIVE',
        });
        setProgressPercent(undefined);
        return;
      }

      if (interpretation.phase === 'scan-pending') {
        setPhase('scan-pending');
        setErrorText(t('routes.jobApplication.cvNoPublicPoll'));
        patchDraft({
          cvFileName: safeDisplayFilename,
          cvFileId: '',
          cvScanStatus: 'PENDING',
          cvAssetStatus: 'PENDING',
        });
        setProgressPercent(undefined);
        return;
      }

      if (interpretation.phase === 'rejected') {
        setPhase('rejected');
        setErrorText(t('routes.jobApplication.cvRejected'));
        patchDraft({
          cvFileName: safeDisplayFilename,
          cvFileId: '',
          cvScanStatus: interpretation.scanStatus ?? 'INFECTED',
          cvAssetStatus: interpretation.status ?? 'REJECTED',
        });
        setProgressPercent(undefined);
        return;
      }

      setPhase('error');
      setErrorText(t('routes.jobApplication.cvScanFailed'));
      patchDraft({
        cvFileName: safeDisplayFilename,
        cvFileId: '',
        cvScanStatus: interpretation.scanStatus ?? 'FAILED',
        cvAssetStatus: interpretation.status ?? '',
      });
      setProgressPercent(undefined);
    } finally {
      uploadLockRef.current = false;
    }
  }

  return (
    <div
      className="job-application-route__cv"
      data-cv-constraints-source={CV_UPLOAD_CONSTRAINTS.source}
      data-security-claim="false"
      data-testid="application-cv-upload"
    >
      <CVUploadField
        accept={CV_ACCEPT_ATTRIBUTE}
        disabled={phase === 'uploading'}
        errorText={errorText}
        fileName={draft.cvFileName || null}
        helperText={t('routes.jobApplication.cvUsabilityNote')}
        label={t('routes.jobApplication.cvLabel')}
        maxSizeLabel={constraintsLabel}
        onRemove={() => {
          setLastFile(null);
          setPhase('idle');
          clearCvState();
        }}
        onRetry={() => {
          // S-016: retry requests a fresh grant; last file is re-uploaded without old tokens.
          if (lastFile) void runUpload(lastFile);
        }}
        onSelectFile={(file) => {
          void runUpload(file);
        }}
        phase={phase}
        progressPercent={progressPercent}
        removeLabel={t('routes.jobApplication.cvRemove')}
        retryLabel={t('routes.jobApplication.cvRetry')}
        selectLabel={t('routes.jobApplication.cvSelect')}
        statusLabel={statusLabel}
      />
    </div>
  );
}
