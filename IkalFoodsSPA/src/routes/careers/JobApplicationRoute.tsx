import { buildJobDetailProjection } from '@entities/job/job-detail-model';
import {
  isGuessedOrEmptyJobId,
  isJobGenericUnavailableResult,
} from '@entities/job/job-unavailable';
import { usePublicJob } from '@entities/job/use-public-job';
import { APPLICANT_PRIVACY_NOTICE_TYPE } from '@entities/legal-document/public-legal-model';
import { usePublicLegalDocument } from '@entities/legal-document/use-public-legal-document';
import { ApplicantPrivacyAccess } from '@features/careers/ApplicantPrivacyAccess';
import { JobGenericUnavailable } from '@features/careers/JobGenericUnavailable';
import {
  APPLICATION_STEPS,
  hasBackendApprovedCleanCv,
  RECRUITMENT_CONSENT_SCOPE,
} from '@features/job-application/application-draft';
import {
  applicationDetailsSchema,
  personalDetailsSchema,
  reviewConsentDefaults,
  reviewConsentSchema,
} from '@features/job-application/application-form-schema';
import {
  missingRequiredQuestionIds,
  normalizeApplicationQuestions,
  type ApplicationQuestion,
  type ApplicationQuestionAnswers,
} from '@features/job-application/application-questions';
import {
  canSubmitApplication,
  submitJobApplication,
  toSubmittableApplicationBody,
} from '@features/job-application/application-submission';
import {
  ApplicationDraftProvider,
  useApplicationDraft,
} from '@features/job-application/ApplicationDraftContext';
import { CvUploadControl } from '@features/job-application/CvUploadControl';
import { zodResolver } from '@hookform/resolvers/zod';
import { isServedFromCache, type CachedAwarePublicResult } from '@shared/api/cached-query-result';
import { planWriteFailureRecovery } from '@shared/api/write-policy';
import { runtimeConfig } from '@shared/config/runtime-config';
import {
  allowsConsentDependentSubmit,
  resolveLegalNoticeAvailability,
} from '@shared/legal/required-legal-notice';
import {
  recordCaptchaDevModeDiagnostic,
  resolveCaptchaSession,
  resolveCaptchaTokenForSubmit,
} from '@shared/security/captcha-mode';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { CaptchaField } from '@shared/ui/forms/CaptchaField';
import { Checkbox } from '@shared/ui/forms/Checkbox';
import { FilledField } from '@shared/ui/forms/FilledField';
import { FilledTextArea } from '@shared/ui/forms/FilledTextArea';
import { FormErrorSummary } from '@shared/ui/forms/FormErrorSummary';
import {
  ApplicationReview,
  type ApplicationReviewField,
} from '@shared/ui/recruitment/ApplicationReview';
import { ApplicationStepper } from '@shared/ui/recruitment/ApplicationStepper';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { getRouteApi, Link } from '@tanstack/react-router';
import { useCallback, useEffect, useMemo, useRef, useState, type ChangeEvent } from 'react';
import { useForm } from 'react-hook-form';
import { useTranslation } from 'react-i18next';

import type { ApplicationStepId } from '@features/job-application/application-draft';
import type {
  ApplicationDetailsValues,
  PersonalDetailsValues,
} from '@features/job-application/application-form-schema';
import type { PublicJobResponse } from '@shared/api/generated/types.gen';
import type { PublicApiFailure } from '@shared/api/public-result';

const jobApplicationRouteApi = getRouteApi('/careers/$jobId/apply');

function asJobFailure(
  result: CachedAwarePublicResult<PublicJobResponse> | undefined,
): PublicApiFailure | null {
  if (!result) return null;
  if (result.ok) return null;
  return result;
}

function asJobSuccessData(
  result: CachedAwarePublicResult<PublicJobResponse> | undefined,
): PublicJobResponse | null {
  if (!result?.ok) return null;
  return result.data;
}

/**
 * S-001: Outside public bottom nav (FocusedApplicationShell).
 * Reachable from Job Detail Apply only in product flow; deep links revalidate job first.
 */
export function JobApplicationRoute() {
  const { jobId: rawId } = jobApplicationRouteApi.useParams();
  const jobId = rawId.trim();
  const guessed = isGuessedOrEmptyJobId(jobId);

  return (
    <ApplicationDraftProvider jobPostId={guessed ? '' : jobId}>
      <JobApplicationFlow guessedId={guessed} jobId={guessed ? '' : jobId} />
    </ApplicationDraftProvider>
  );
}

function JobApplicationFlow({ jobId, guessedId }: { jobId: string; guessedId: boolean }) {
  const { t, i18n } = useTranslation();
  const { draft, step, setStep, patchDraft, resetDraft } = useApplicationDraft();

  // S-002: revalidate job before application begins / continues
  const jobQuery = usePublicJob(jobId);
  const jobResult = jobQuery.data;
  const loading = !guessedId && (jobQuery.isLoading || jobQuery.isPending);
  const fromCache = isServedFromCache(jobResult);

  const successData = guessedId ? null : asJobSuccessData(jobResult);
  const failureData = guessedId ? null : asJobFailure(jobResult);

  useEffect(() => {
    if (jobId && draft.jobPostId !== jobId) {
      resetDraft(jobId);
    }
  }, [draft.jobPostId, jobId, resetDraft]);

  // Force revalidation on mount (not only cache)
  useEffect(() => {
    if (!jobId) return;
    void jobQuery.refetch();
    // eslint-disable-next-line react-hooks/exhaustive-deps -- intentional mount revalidation
  }, [jobId]);

  const projection = successData ? buildJobDetailProjection(successData) : null;
  const questions = normalizeApplicationQuestions(successData?.questions);
  const unavailable =
    guessedId ||
    (!loading && failureData !== null && isJobGenericUnavailableResult(failureData)) ||
    (!loading && successData !== null && !projection);

  const transportFailure =
    !loading && failureData !== null && !isJobGenericUnavailableResult(failureData)
      ? failureData
      : null;

  const steps = useMemo(
    () =>
      APPLICATION_STEPS.map((entry) => ({
        id: entry.id,
        label: t(`routes.jobApplication.steps.${entry.id}`),
      })),
    [t],
  );

  if (loading) {
    return (
      <PageContainer
        className="job-application-route"
        data-route="job-application"
        data-shell="application"
        lang={i18n.language}
        main={false}
      >
        <section aria-busy="true" aria-label={t('network.loading')}>
          <Skeleton height="8rem" variant="rectangular" />
        </section>
      </PageContainer>
    );
  }

  if (unavailable || !projection) {
    return (
      <PageContainer
        className="job-application-route"
        data-route="job-application"
        data-shell="application"
        lang={i18n.language}
        main={false}
      >
        <JobGenericUnavailable
          failure={
            failureData
              ? {
                  failureKind: failureData.failureKind,
                  status: failureData.status,
                  supportIds: failureData.supportIds,
                  error: failureData.error,
                }
              : null
          }
        />
        <Link className="m3-button m3-button--text m3-state-layer" to="/careers">
          {t('shell.backToCareers')}
        </Link>
      </PageContainer>
    );
  }

  if (transportFailure) {
    return (
      <PageContainer
        className="job-application-route"
        data-route="job-application"
        data-shell="application"
        lang={i18n.language}
        main={false}
      >
        <StatePanel
          description={t('network.error')}
          onRetry={() => {
            void jobQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={transportFailure.failureKind === 'network-offline' ? 'offline' : 'error'}
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer
      className="job-application-route"
      data-ephemeral-draft="memory-only"
      data-public-nav="absent"
      data-route="job-application"
      data-shell="application"
      lang={i18n.language}
      main={false}
    >
      {fromCache ? (
        <p className="job-application-route__stale type-label-large" role="status">
          {t('network.stale')}
        </p>
      ) : null}

      {/* S-007: temporary progress warning */}
      <p
        className="job-application-route__temp-warning type-body-medium"
        data-testid="application-temp-warning"
        role="status"
      >
        {t('routes.jobApplication.temporaryProgressWarning')}
      </p>

      <div className="job-application-route__role">
        <p className="type-label-large">{t('routes.jobApplication.applyingFor')}</p>
        <h1 className="type-headline-small" id="application-role-title">
          {projection.title}
        </h1>
      </div>

      <ApplicationStepper
        currentStep={step}
        progressLabel={t('shell.applicationStep', { current: step, total: 3 })}
        steps={steps}
      />

      {step === 1 ? (
        <PersonalDetailsStep
          onNext={(values) => {
            patchDraft(values);
            setStep(2);
          }}
        />
      ) : null}

      {step === 2 ? (
        <ApplicationDetailsStep
          questions={questions}
          onBack={() => {
            setStep(1);
          }}
          onNext={(values) => {
            patchDraft(values);
            setStep(3);
          }}
        />
      ) : null}

      {step === 3 ? (
        <ReviewStep
          jobTitle={projection.title}
          questions={questions}
          onBack={() => {
            setStep(2);
          }}
          onEdit={(target: ApplicationStepId) => {
            setStep(target);
          }}
        />
      ) : null}

      {/* S-001 marker for tests */}
      <div aria-hidden="true" data-bottom-nav="hidden" hidden />
    </PageContainer>
  );
}

function PersonalDetailsStep({ onNext }: { onNext: (values: PersonalDetailsValues) => void }) {
  const { t } = useTranslation();
  const { draft } = useApplicationDraft();
  const {
    formState: { errors },
    handleSubmit,
    register,
  } = useForm<PersonalDetailsValues>({
    defaultValues: {
      applicantName: draft.applicantName,
      applicantEmail: draft.applicantEmail,
      applicantPhone: draft.applicantPhone,
    },
    resolver: zodResolver(personalDetailsSchema),
    mode: 'onBlur',
  });

  const summary = Object.entries(errors).map(([id, issue]) => ({
    id,
    fieldId: id,
    message:
      issue.message === 'invalidEmail' ? t('validation.invalidEmail') : t('validation.required'),
  }));

  return (
    <form
      className="job-application-route__step job-application-route__personal-details"
      data-testid="application-step-personal"
      noValidate
      onSubmit={(event) => {
        void handleSubmit(onNext)(event);
      }}
    >
      <h2 className="type-title-large">{t('routes.jobApplication.steps.personal')}</h2>
      {summary.length > 0 ? (
        <FormErrorSummary errors={summary} title={t('routes.jobApplication.formErrorsTitle')} />
      ) : null}
      <FilledField
        autoComplete="name"
        errorText={errors.applicantName ? t('validation.required') : undefined}
        helperText={t('routes.jobApplication.nameHelper')}
        label={t('routes.jobApplication.nameLabel')}
        {...register('applicantName')}
      />
      <FilledField
        autoComplete="email"
        errorText={
          errors.applicantEmail
            ? errors.applicantEmail.message === 'invalidEmail'
              ? t('validation.invalidEmail')
              : t('validation.required')
            : undefined
        }
        helperText={t('routes.jobApplication.emailHelper')}
        label={t('routes.jobApplication.emailLabel')}
        type="email"
        {...register('applicantEmail')}
      />
      <FilledField
        autoComplete="tel"
        errorText={errors.applicantPhone ? t('validation.required') : undefined}
        helperText={t('routes.jobApplication.phoneHelper')}
        label={t('routes.jobApplication.phoneLabel')}
        type="tel"
        {...register('applicantPhone')}
      />
      <button className="m3-button m3-button--filled m3-state-layer" type="submit">
        {t('routes.jobApplication.continue')}
      </button>
    </form>
  );
}

function ApplicationDetailsStep({
  onBack,
  onNext,
  questions,
}: {
  onBack: () => void;
  onNext: (
    values: ApplicationDetailsValues & { questionAnswers: ApplicationQuestionAnswers },
  ) => void;
  questions: readonly ApplicationQuestion[];
}) {
  const { t } = useTranslation();
  const { draft } = useApplicationDraft();
  const [questionAnswers, setQuestionAnswers] = useState<ApplicationQuestionAnswers>(
    draft.questionAnswers,
  );
  const [questionErrors, setQuestionErrors] = useState<readonly string[]>([]);
  const {
    formState: { errors },
    handleSubmit,
    register,
  } = useForm<ApplicationDetailsValues>({
    defaultValues: {
      coverLetter: draft.coverLetter,
      cvFileName: draft.cvFileName,
    },
    resolver: zodResolver(applicationDetailsSchema),
    mode: 'onBlur',
  });

  return (
    <form
      className="job-application-route__step"
      data-testid="application-step-details"
      noValidate
      onSubmit={(event) => {
        void handleSubmit((values) => {
          const missing = missingRequiredQuestionIds(questions, questionAnswers);
          setQuestionErrors(missing);
          if (missing.length > 0) return;
          onNext({
            ...values,
            cvFileName: draft.cvFileName,
            questionAnswers,
          });
        })(event);
      }}
    >
      <h2 className="type-title-large">{t('routes.jobApplication.steps.details')}</h2>
      <FilledTextArea
        className="job-application-route__cover-letter-field"
        errorText={errors.coverLetter ? t('validation.fallback') : undefined}
        helperText={t('routes.jobApplication.coverLetterHelper')}
        label={t('routes.jobApplication.coverLetterLabel')}
        optional
        rows={5}
        {...register('coverLetter')}
      />

      {questions.length > 0 ? (
        <section
          aria-labelledby="application-questions-title"
          className="job-application-route__questions"
          data-testid="application-questions"
        >
          <div className="job-application-route__questions-heading">
            <h3 className="type-title-medium" id="application-questions-title">
              {t('routes.jobApplication.questionsTitle')}
            </h3>
            <p className="type-body-medium">{t('routes.jobApplication.questionsHelper')}</p>
          </div>
          {questionErrors.length > 0 ? (
            <p className="job-application-route__question-summary type-body-medium" role="alert">
              {t('routes.jobApplication.requiredQuestionsMissing')}
            </p>
          ) : null}
          {questions.map((question) => (
            <ApplicationQuestionField
              answer={questionAnswers[question.id] ?? []}
              error={questionErrors.includes(question.id)}
              key={question.id}
              onChange={(values) => {
                setQuestionAnswers((current) => ({ ...current, [question.id]: values }));
                setQuestionErrors((current) => current.filter((id) => id !== question.id));
              }}
              question={question}
            />
          ))}
        </section>
      ) : null}

      {/* S-008–S-013: constraints, local usability, grant, signed PUT, complete, scan receipt */}
      <CvUploadControl />

      <div className="job-application-route__actions">
        <button className="m3-button m3-button--text m3-state-layer" onClick={onBack} type="button">
          {t('routes.jobApplication.back')}
        </button>
        <button className="m3-button m3-button--filled m3-state-layer" type="submit">
          {t('routes.jobApplication.continue')}
        </button>
      </div>
    </form>
  );
}

function ApplicationQuestionField({
  answer,
  error,
  onChange,
  question,
}: {
  answer: readonly string[];
  error: boolean;
  onChange: (values: readonly string[]) => void;
  question: ApplicationQuestion;
}) {
  const { t } = useTranslation();
  const label = `${question.prompt}${question.required ? ` — ${t('routes.jobApplication.requiredQuestion')}` : ''}`;
  const errorText = error ? t('routes.jobApplication.questionRequired') : undefined;

  if (question.responseType === 'SHORT_TEXT') {
    return (
      <FilledField
        aria-invalid={error || undefined}
        errorText={errorText}
        label={label}
        maxLength={500}
        onChange={(event) => {
          onChange([event.target.value]);
        }}
        required={question.required}
        value={answer[0] ?? ''}
      />
    );
  }
  if (question.responseType === 'LONG_TEXT') {
    return (
      <FilledTextArea
        aria-invalid={error || undefined}
        errorText={errorText}
        label={label}
        maxLength={4000}
        onChange={(event) => {
          onChange([event.target.value]);
        }}
        optional={!question.required}
        required={question.required}
        rows={4}
        value={answer[0] ?? ''}
      />
    );
  }

  const options =
    question.responseType === 'BOOLEAN'
      ? [
          { label: t('routes.jobApplication.yes'), value: 'true' },
          { label: t('routes.jobApplication.no'), value: 'false' },
        ]
      : question.options.map((option) => ({ label: option, value: option }));
  const multiple = question.responseType === 'MULTIPLE_CHOICE';

  return (
    <fieldset
      aria-describedby={error ? `question-${question.id}-error` : undefined}
      className="job-application-route__question-card"
    >
      <legend className="type-title-small">
        <span className="job-application-route__question-legend-content">
          <span className="job-application-route__question-prompt">{question.prompt}</span>
          {question.required ? (
            <span className="job-application-route__required type-label-medium">
              {t('routes.jobApplication.requiredQuestion')}
            </span>
          ) : null}
        </span>
      </legend>
      <div className="job-application-route__question-options">
        {options.map((option) => {
          const checked = answer.includes(option.value);
          return (
            <label
              className="job-application-route__question-option type-body-medium"
              key={option.value}
            >
              <input
                checked={checked}
                name={`question-${question.id}`}
                onChange={(event) => {
                  if (!multiple) {
                    onChange([option.value]);
                    return;
                  }
                  onChange(
                    event.target.checked
                      ? [...answer, option.value]
                      : answer.filter((value) => value !== option.value),
                  );
                }}
                required={question.required}
                type={multiple ? 'checkbox' : 'radio'}
                value={option.value}
              />
              <span>{option.label}</span>
            </label>
          );
        })}
      </div>
      {errorText ? (
        <p
          className="job-application-route__question-error type-body-small"
          id={`question-${question.id}-error`}
          role="alert"
        >
          {errorText}
        </p>
      ) : null}
    </fieldset>
  );
}

function ReviewStep({
  jobTitle,
  onBack,
  onEdit,
  questions,
}: {
  jobTitle: string;
  onBack: () => void;
  onEdit: (step: ApplicationStepId) => void;
  questions: readonly ApplicationQuestion[];
}) {
  const { t } = useTranslation();
  const { draft, patchDraft } = useApplicationDraft();
  const submitLockRef = useRef(false);
  const [alreadySubmitted, setAlreadySubmitted] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<string | undefined>();
  const [submitSuccess, setSubmitSuccess] = useState(false);
  const [widgetToken, setWidgetToken] = useState<string | null>(null);

  // S-020: same captcha session resolution as public contact (dev-not-required locally).
  const captchaSession = useMemo(() => resolveCaptchaSession(), []);

  // T-006: recruitment consent requires published APPLICANT_PRIVACY_NOTICE.
  const applicantNoticeQuery = usePublicLegalDocument(
    APPLICANT_PRIVACY_NOTICE_TYPE,
    'job-application',
  );
  const applicantNoticeAvail = resolveLegalNoticeAvailability(
    applicantNoticeQuery.data,
    applicantNoticeQuery,
  );
  const legalNoticeReady = allowsConsentDependentSubmit(applicantNoticeAvail);

  useEffect(() => {
    if (captchaSession.isDevMode) {
      recordCaptchaDevModeDiagnostic(captchaSession);
    }
  }, [captchaSession]);

  const onCaptchaTokenChange = useCallback((token: string | null) => {
    // Keep token in local state only until submit — avoid draft patch loops from CaptchaField effect.
    setWidgetToken(token);
  }, []);

  const {
    formState: { errors },
    handleSubmit,
    register,
    setValue,
  } = useForm({
    // S-019: recruitment consent stays unchecked unless the user already checked it this session.
    defaultValues: {
      privacyAcknowledged: draft.privacyAcknowledged || reviewConsentDefaults.privacyAcknowledged,
    },
    resolver: zodResolver(reviewConsentSchema),
  });

  // Prefer draft as source of truth (avoids RHF watch() + React Compiler incompatibility).
  // T-006: consent is not effective until the applicant notice is published.
  const privacyAcknowledged = legalNoticeReady && draft.privacyAcknowledged;
  const cleanCv = hasBackendApprovedCleanCv(draft);
  const submitGate = canSubmitApplication(
    { ...draft, privacyAcknowledged },
    { alreadySubmitted, questions },
  );
  const captchaReady = captchaSession.mode !== 'unavailable';
  const canSubmit = submitGate.ok && !submitting && captchaReady && legalNoticeReady;

  const fields: ApplicationReviewField[] = [
    {
      id: 'name',
      label: t('routes.jobApplication.nameLabel'),
      value: draft.applicantName,
      onEdit: () => {
        onEdit(1);
      },
      editLabel: t('routes.jobApplication.edit'),
    },
    {
      id: 'email',
      label: t('routes.jobApplication.emailLabel'),
      value: draft.applicantEmail,
      kind: 'email' as const,
      onEdit: () => {
        onEdit(1);
      },
      editLabel: t('routes.jobApplication.edit'),
    },
    {
      id: 'phone',
      label: t('routes.jobApplication.phoneLabel'),
      value: draft.applicantPhone,
      kind: 'phone' as const,
      onEdit: () => {
        onEdit(1);
      },
      editLabel: t('routes.jobApplication.edit'),
    },
    {
      id: 'cover',
      label: t('routes.jobApplication.coverLetterLabel'),
      value: draft.coverLetter || t('routes.jobApplication.notProvided'),
      onEdit: () => {
        onEdit(2);
      },
      editLabel: t('routes.jobApplication.edit'),
    },
    ...questions.map((question) => ({
      id: `question-${question.id}`,
      label: question.prompt,
      value:
        (draft.questionAnswers[question.id] ?? [])
          .map((value) =>
            question.responseType === 'BOOLEAN'
              ? value === 'true'
                ? t('routes.jobApplication.yes')
                : t('routes.jobApplication.no')
              : value,
          )
          .join(', ') || t('routes.jobApplication.notProvided'),
      onEdit: () => {
        onEdit(2);
      },
      editLabel: t('routes.jobApplication.edit'),
    })),
  ];

  if (submitSuccess) {
    return (
      <div className="job-application-route__step" data-testid="application-step-success">
        <StatePanel
          description={t('routes.jobApplication.successDescription')}
          title={t('routes.jobApplication.successTitle')}
          variant="success"
        />
        <Link className="m3-button m3-button--tonal m3-state-layer" to="/careers">
          {t('shell.backToCareers')}
        </Link>
      </div>
    );
  }

  return (
    <form
      className="job-application-route__step"
      data-testid="application-step-review"
      noValidate
      onSubmit={(event) => {
        void handleSubmit(async (values) => {
          // S-017: hard lock against duplicate application submission.
          if (submitLockRef.current || alreadySubmitted || submitting) return;
          submitLockRef.current = true;
          setSubmitting(true);
          setSubmitError(undefined);

          try {
            patchDraft({ privacyAcknowledged: values.privacyAcknowledged });
            const nextDraft = {
              ...draft,
              privacyAcknowledged: values.privacyAcknowledged,
            };
            if (!legalNoticeReady) {
              setSubmitError(t('routes.jobApplication.legalNoticeRequired'));
              return;
            }

            const gate = canSubmitApplication(nextDraft, { alreadySubmitted, questions });
            if (!gate.ok) {
              setSubmitError(
                gate.reason === 'missing-clean-cv'
                  ? t('routes.jobApplication.cvRequiredClean')
                  : gate.reason === 'missing-required-questions'
                    ? t('routes.jobApplication.requiredQuestionsMissing')
                    : t('validation.required'),
              );
              return;
            }

            // S-020: resolve captcha via contract path (omit token when dev-not-required).
            const captchaTokenCandidate =
              widgetToken && widgetToken.length > 0 ? widgetToken : undefined;
            const captcha = resolveCaptchaTokenForSubmit(captchaSession, captchaTokenCandidate);
            if (!captcha.ok) {
              setSubmitError(t('routes.jobApplication.submitFailed'));
              return;
            }

            const body = toSubmittableApplicationBody({
              ...nextDraft,
              captchaToken: captcha.captchaToken ?? '',
            });
            if (!body?.cvFileId) {
              // S-015: never submit without a backend-approved clean CV reference.
              setSubmitError(t('routes.jobApplication.cvRequiredClean'));
              return;
            }

            const result = await submitJobApplication({
              ...body,
              captchaToken: captcha.captchaToken,
            });

            if (result.ok) {
              setAlreadySubmitted(true);
              setSubmitSuccess(true);
              setWidgetToken(null);
              // Clear PII from ephemeral draft after successful submit (S-017 / S-021).
              // Do not resetDraft() — that sets step back to 1 and unmounts this success panel.
              patchDraft({
                applicantName: '',
                applicantEmail: '',
                applicantPhone: '',
                coverLetter: '',
                questionAnswers: Object.freeze({}),
                captchaToken: '',
                cvFileId: '',
                cvFileName: '',
                cvScanStatus: '',
                cvAssetStatus: '',
                privacyAcknowledged: false,
              });
              return;
            }

            void planWriteFailureRecovery(result);
            // Discard captcha after failure; safe draft stays in memory (S-021).
            setWidgetToken(null);
            setSubmitError(
              result.failureKind === 'rate-limited'
                ? t('routes.jobApplication.rateLimited')
                : result.failureKind === 'network-offline' || result.failureKind === 'network-error'
                  ? t('network.offline')
                  : t('routes.jobApplication.submitFailed'),
            );
          } finally {
            setSubmitting(false);
            submitLockRef.current = false;
          }
        })(event);
      }}
    >
      <h2 className="type-title-large">{t('routes.jobApplication.steps.review')}</h2>

      <ApplicationReview
        className="job-application-route__review-card"
        cvFileName={draft.cvFileName || null}
        cvStatusLabel={
          cleanCv
            ? t('routes.jobApplication.cvClean')
            : draft.cvScanStatus === 'PENDING'
              ? t('routes.jobApplication.cvScanPending')
              : draft.cvScanStatus === 'INFECTED' || draft.cvScanStatus === 'FAILED'
                ? t('routes.jobApplication.cvRejected')
                : draft.cvFileName
                  ? t('routes.jobApplication.cvSelectedLocal')
                  : t('routes.jobApplication.cvNotAttached')
        }
        fields={fields}
        jobTitle={jobTitle}
        title={t('routes.jobApplication.reviewTitle')}
      />

      {!cleanCv ? (
        <p
          className="job-application-route__cv-gate type-body-medium"
          data-testid="application-clean-cv-gate"
          role="status"
        >
          {t('routes.jobApplication.cvRequiredClean')}
        </p>
      ) : null}

      {/* S-018: published applicant privacy notice (title/version/body when available). */}
      <ApplicantPrivacyAccess />

      {!legalNoticeReady && applicantNoticeAvail.status !== 'loading' ? (
        <p
          className="job-application-route__cv-gate type-body-medium"
          data-testid="application-legal-notice-gate"
          role="alert"
        >
          {t('routes.jobApplication.legalNoticeRequired')}
        </p>
      ) : null}

      {/* S-019: recruitment consent only — unchecked by default, never marketing. */}
      <div
        className="job-application-route__consent"
        data-consent-scope={RECRUITMENT_CONSENT_SCOPE}
        data-legal-notice={applicantNoticeAvail.status}
        data-marketing-opt-in="false"
        data-testid="application-recruitment-consent"
      >
        <Checkbox
          checked={privacyAcknowledged}
          disabled={alreadySubmitted || submitting || !legalNoticeReady}
          errorText={errors.privacyAcknowledged ? t('validation.required') : undefined}
          label={t('routes.jobApplication.privacyConsent')}
          {...register('privacyAcknowledged', {
            onChange: (event: ChangeEvent<HTMLInputElement>) => {
              if (!legalNoticeReady) return;
              setValue('privacyAcknowledged', event.target.checked);
              patchDraft({ privacyAcknowledged: event.target.checked });
            },
          })}
        />
        <p className="type-body-small job-application-route__consent-note">
          {t('routes.jobApplication.consentRecruitmentOnly')}
        </p>
      </div>

      {/* S-020: dev CAPTCHA path matches backend (not required when captcha disabled). */}
      <CaptchaField
        devModeLabel={captchaSession.diagnosticLabel}
        disabled={alreadySubmitted || submitting}
        label={t('routes.jobApplication.captchaLabel')}
        onTokenChange={onCaptchaTokenChange}
        purposeText={t('routes.jobApplication.captchaPurpose')}
        sessionMode={captchaSession.mode}
        siteKey={runtimeConfig.captchaSiteKey}
        unavailableDescription={t('routes.jobApplication.captchaUnavailableDescription')}
        unavailableTitle={t('routes.jobApplication.captchaUnavailableTitle')}
      />
      {captchaSession.isDevMode ? (
        <p className="type-label-medium" data-testid="application-dev-captcha-marker" role="status">
          {captchaSession.diagnosticLabel}
        </p>
      ) : null}

      {submitError ? (
        <p className="type-body-small" data-testid="application-submit-error" role="alert">
          {submitError}
        </p>
      ) : null}

      <div className="job-application-route__actions">
        <button
          className="m3-button m3-button--text m3-state-layer"
          disabled={submitting || alreadySubmitted}
          onClick={onBack}
          type="button"
        >
          {t('routes.jobApplication.back')}
        </button>
        <button
          className="m3-button m3-button--filled m3-state-layer job-application-route__primary"
          data-clean-cv={cleanCv ? 'true' : 'false'}
          data-testid="application-primary-action"
          disabled={!canSubmit}
          type="submit"
        >
          {submitting ? t('network.loading') : t('routes.jobApplication.submit')}
        </button>
      </div>
    </form>
  );
}
