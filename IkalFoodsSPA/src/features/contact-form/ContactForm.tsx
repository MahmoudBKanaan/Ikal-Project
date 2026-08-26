import { usePublicLegalDocument } from '@entities/legal-document/use-public-legal-document';
import { zodResolver } from '@hookform/resolvers/zod';
import { bindValidationFromFailure } from '@shared/api/form-errors';
import { allowsAutomaticWriteRetry, planWriteFailureRecovery } from '@shared/api/write-policy';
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
import { SubmitButton } from '@shared/ui/forms/SubmitButton';
import { TopicPicker } from '@shared/ui/forms/TopicPicker';
import { Link } from '@tanstack/react-router';
import { useEffect, useMemo, useRef, useState } from 'react';
import { Controller, useForm } from 'react-hook-form';
import { Trans, useTranslation } from 'react-i18next';

import {
  contactFormDefaults,
  contactFormSchema,
  type ContactFormValues,
} from './contact-form-schema';
import { CONTACT_SAFE_DRAFT_FIELDS, submitContactMessage } from './contact-submission';
import { APPROVED_CONTACT_TOPICS, resolveContactSubject } from './contact-topics';

import type { PublicFailureKind } from '@shared/api/error-mapping';
import type { PublicContactMessageSubmissionResponse } from '@shared/api/generated/types.gen';

type SubmitUiState =
  | { kind: 'idle' }
  | { kind: 'success'; receipt: PublicContactMessageSubmissionResponse }
  | {
      kind: 'recoverable';
      failureKind: PublicFailureKind;
      messageKey: 'network' | 'rateLimited' | 'server' | 'generic';
      showRetry: boolean;
    };

/**
 * Contact form with real local submit (R-003–R-011).
 * R-007/R-008: dev CAPTCHA mode when local backend does not require a provider.
 * R-009: POST via OpenAPI submit_1. R-010: no auto-retry. R-011: preserve safe draft.
 */
export function ContactForm() {
  const { t } = useTranslation();
  const captchaSession = useMemo(() => resolveCaptchaSession(), []);
  const [privacyAcknowledged, setPrivacyAcknowledged] = useState(false);
  const [submitUi, setSubmitUi] = useState<SubmitUiState>({ kind: 'idle' });
  const [widgetToken, setWidgetToken] = useState<string | null>(null);
  const submitLockRef = useRef(false);

  // T-006: consent-dependent contact write requires a published legal notice.
  const customerNotice = usePublicLegalDocument('CUSTOMER_PRIVACY_NOTICE', 'contact');
  const customerAvail = resolveLegalNoticeAvailability(customerNotice.data, customerNotice);
  const shouldLoadPolicyFallback = customerAvail.status === 'unavailable';
  const privacyPolicy = usePublicLegalDocument(
    'PRIVACY_POLICY',
    'contact',
    shouldLoadPolicyFallback,
  );
  const policyAvail = resolveLegalNoticeAvailability(privacyPolicy.data, privacyPolicy);
  const legalNoticeReady =
    allowsConsentDependentSubmit(customerAvail) || allowsConsentDependentSubmit(policyAvail);
  const legalNoticeLoading =
    customerAvail.status === 'loading' ||
    (shouldLoadPolicyFallback && policyAvail.status === 'loading');

  useEffect(() => {
    if (captchaSession.isDevMode) {
      recordCaptchaDevModeDiagnostic(captchaSession);
    }
  }, [captchaSession]);

  const {
    control,
    formState: { errors, isSubmitting },
    handleSubmit,
    register,
    reset,
    setError,
    setValue,
    getValues,
  } = useForm<ContactFormValues>({
    defaultValues: contactFormDefaults,
    mode: 'onBlur',
    resolver: zodResolver(contactFormSchema),
  });

  // T-006: effective consent is forced false when the notice is unavailable (no effect cascade).
  const consentAllowed = legalNoticeReady && !legalNoticeLoading;
  const effectivePrivacyAcknowledged = consentAllowed && privacyAcknowledged;

  const topicOptions = useMemo(
    () =>
      APPROVED_CONTACT_TOPICS.map((topic) => ({
        value: topic.value,
        label: t(`routes.contact.topics.${topic.labelKey}`),
      })),
    [t],
  );

  const fieldError = (key: keyof ContactFormValues): string | undefined => {
    const issue = errors[key];
    if (!issue?.message) return undefined;
    const code = issue.message;
    if (code === 'contactMethodRequired') return t('routes.contact.contactMethodRequired');
    if (code === 'invalidEmail') return t('validation.invalidEmail');
    if (code === 'required') return t('validation.required');
    return t('validation.fallback');
  };

  const summaryItems = useMemo(() => {
    const items: { id: string; fieldId: string; message: string }[] = [];
    for (const key of Object.keys(errors) as (keyof ContactFormValues)[]) {
      const issue = errors[key];
      if (!issue?.message) continue;
      const code = issue.message;
      const message =
        code === 'contactMethodRequired'
          ? t('routes.contact.contactMethodRequired')
          : code === 'invalidEmail'
            ? t('validation.invalidEmail')
            : code === 'required'
              ? t('validation.required')
              : t('validation.fallback');
      items.push({ id: key, fieldId: key, message });
    }
    return items;
  }, [errors, t]);

  const clearCaptchaOnly = () => {
    setWidgetToken(null);
    setValue('captchaToken', '', { shouldValidate: false });
  };

  const onValid = async (values: ContactFormValues) => {
    // R-010: hard client lock in addition to SubmitButton + runPublicWrite coalescing
    if (submitLockRef.current || isSubmitting) return;
    // T-006: never submit when the required legal notice is unavailable.
    if (!consentAllowed || !values.privacyAcknowledged) return;
    submitLockRef.current = true;
    setSubmitUi({ kind: 'idle' });

    try {
      const captchaTokenCandidate =
        values.captchaToken.length > 0
          ? values.captchaToken
          : widgetToken && widgetToken.length > 0
            ? widgetToken
            : undefined;
      const captcha = resolveCaptchaTokenForSubmit(captchaSession, captchaTokenCandidate);
      if (!captcha.ok) {
        setSubmitUi({
          kind: 'recoverable',
          failureKind: 'validation',
          messageKey: 'generic',
          showRetry: true,
        });
        return;
      }

      // Honeypot: if filled, block without network and without revealing the rule (R-012 spam).
      if (values.website.trim()) {
        setSubmitUi({
          kind: 'recoverable',
          failureKind: 'validation',
          messageKey: 'generic',
          showRetry: true,
        });
        // Clear honeypot only; keep safe draft
        setValue('website', '');
        return;
      }

      const subject = resolveContactSubject(values.topic, values.subject);
      const result = await submitContactMessage({
        senderName: values.senderName.trim(),
        senderEmail: values.senderEmail.trim() || undefined,
        senderPhone: values.senderPhone.trim() || undefined,
        subject,
        messageBody: values.messageBody.trim(),
        sourcePage: '/contact',
        sourceApp: 'ikal-foods-public-spa',
        captchaToken: captcha.captchaToken,
        website: '',
      });

      if (result.ok) {
        // Success: clear PII from client state
        reset(contactFormDefaults);
        setPrivacyAcknowledged(false);
        clearCaptchaOnly();
        setSubmitUi({ kind: 'success', receipt: result.data });
        return;
      }

      // R-010: never automatic retry
      if (allowsAutomaticWriteRetry(result.failureKind)) {
        // Defensive — write policy always returns false
      }

      const recovery = planWriteFailureRecovery(result);
      const validation = bindValidationFromFailure(result);

      if (validation) {
        for (const [field, binding] of Object.entries(validation.fieldErrorMap)) {
          if (field in contactFormDefaults) {
            setError(field as keyof ContactFormValues, {
              type: 'server',
              message:
                binding.messageKey === 'validation.invalidEmail' ? 'invalidEmail' : 'required',
            });
          }
        }
      }

      // R-011: preserve safe draft; discard captcha
      if (recovery.preserveSafeDraft) {
        const current = getValues();
        reset({
          ...contactFormDefaults,
          senderName: current.senderName,
          senderEmail: current.senderEmail,
          senderPhone: current.senderPhone,
          topic: current.topic,
          subject: current.subject,
          messageBody: current.messageBody,
          privacyAcknowledged: current.privacyAcknowledged,
          captchaToken: '',
          website: '',
        });
        setPrivacyAcknowledged(current.privacyAcknowledged);
        void CONTACT_SAFE_DRAFT_FIELDS;
      }
      clearCaptchaOnly();

      const messageKey =
        result.failureKind === 'network-offline' || result.failureKind === 'network-error'
          ? 'network'
          : result.failureKind === 'rate-limited'
            ? 'rateLimited'
            : result.failureKind === 'server-error' || result.failureKind === 'contract-error'
              ? 'server'
              : 'generic';

      setSubmitUi({
        kind: 'recoverable',
        failureKind: result.failureKind,
        messageKey,
        showRetry: recovery.showRetryAction,
      });
    } finally {
      submitLockRef.current = false;
    }
  };

  const formDisabled = isSubmitting || submitUi.kind === 'success' || !consentAllowed;

  if (submitUi.kind === 'success') {
    return (
      <div className="contact-form contact-form--success" data-testid="contact-form-success">
        <StatePanel
          description={t('routes.contact.successDescription')}
          title={t('routes.contact.successTitle')}
          variant="success"
        >
          <div className="contact-form__success-actions">
            <Link className="m3-button m3-button--tonal m3-state-layer" to="/">
              {t('routes.unavailable.action')}
            </Link>
            <button
              className="m3-button m3-button--filled m3-state-layer"
              onClick={() => {
                setSubmitUi({ kind: 'idle' });
                reset(contactFormDefaults);
                setPrivacyAcknowledged(false);
                clearCaptchaOnly();
              }}
              type="button"
            >
              {t('routes.contact.submitAnother')}
            </button>
          </div>
        </StatePanel>
      </div>
    );
  }

  return (
    <form
      className="contact-form"
      data-submit-outcome={
        submitUi.kind === 'recoverable'
          ? submitUi.messageKey === 'rateLimited'
            ? 'rate-limited'
            : submitUi.messageKey === 'server'
              ? 'server'
              : submitUi.failureKind === 'validation'
                ? 'validation-or-spam'
                : 'recoverable'
          : 'idle'
      }
      data-testid="contact-form"
      noValidate
      onSubmit={(event) => {
        void handleSubmit(onValid)(event);
      }}
    >
      <h2 className="type-headline-small" id="contact-form-heading">
        {t('routes.contact.formTitle')}
      </h2>

      {summaryItems.length > 0 ? (
        <FormErrorSummary errors={summaryItems} title={t('routes.contact.formErrorsTitle')} />
      ) : null}

      {submitUi.kind === 'recoverable' ? (
        <StatePanel
          description={
            submitUi.messageKey === 'network'
              ? t('network.error')
              : submitUi.messageKey === 'rateLimited'
                ? t('routes.contact.rateLimitedDescription')
                : submitUi.messageKey === 'server'
                  ? t('routes.contact.serverErrorDescription')
                  : t('routes.contact.genericErrorDescription')
          }
          onRetry={
            submitUi.showRetry
              ? () => {
                  // Explicit user retry only — re-enable submit without replaying automatically
                  setSubmitUi({ kind: 'idle' });
                }
              : undefined
          }
          title={t('routes.contact.errorTitle')}
          variant={
            submitUi.failureKind === 'network-offline'
              ? 'offline'
              : submitUi.failureKind === 'rate-limited'
                ? 'rate-limited'
                : 'error'
          }
        />
      ) : null}

      <FilledField
        autoComplete="name"
        className="contact-form__placeholder-field"
        disabled={formDisabled}
        errorText={fieldError('senderName')}
        label={t('routes.contact.nameLabel')}
        placeholder={t('routes.contact.nameLabel')}
        {...register('senderName')}
      />

      <FilledField
        autoComplete="email"
        className="contact-form__placeholder-field"
        disabled={formDisabled}
        errorText={fieldError('senderEmail')}
        label={t('routes.contact.emailLabel')}
        optional
        placeholder={t('routes.contact.emailLabel')}
        type="email"
        {...register('senderEmail')}
      />

      <FilledField
        autoComplete="tel"
        className="contact-form__placeholder-field contact-form__phone-field"
        disabled={formDisabled}
        errorText={fieldError('senderPhone')}
        label={t('routes.contact.phoneLabel')}
        optional
        placeholder={t('routes.contact.phoneLabel')}
        type="tel"
        {...register('senderPhone')}
      />

      <Controller
        control={control}
        name="topic"
        render={({ field }) => (
          <TopicPicker
            className="contact-form__topic-picker"
            disabled={formDisabled}
            expandable
            label={t('routes.contact.topicLabel')}
            name={field.name}
            onChange={field.onChange}
            options={topicOptions}
            optional
            value={field.value}
          />
        )}
      />

      <FilledField
        className="contact-form__placeholder-field"
        disabled={formDisabled}
        errorText={fieldError('subject')}
        label={t('routes.contact.subjectLabel')}
        optional
        placeholder={t('routes.contact.subjectLabel')}
        {...register('subject')}
      />

      <FilledTextArea
        className="contact-form__placeholder-field"
        disabled={formDisabled}
        errorText={fieldError('messageBody')}
        label={t('routes.contact.messageLabel')}
        placeholder={t('routes.contact.messageLabel')}
        rows={5}
        {...register('messageBody')}
      />

      <div aria-hidden="true" className="contact-form__honeypot">
        <label htmlFor="contact-website">
          Website
          <input
            autoComplete="off"
            id="contact-website"
            tabIndex={-1}
            type="text"
            {...register('website')}
          />
        </label>
      </div>

      {!consentAllowed ? (
        <p
          className="type-body-medium contact-form__legal-gate"
          data-testid="contact-legal-notice-gate"
          role="alert"
        >
          {t('routes.contact.legalNoticeRequired')}
        </p>
      ) : null}

      <Controller
        control={control}
        name="privacyAcknowledged"
        render={({ field }) => (
          <Checkbox
            checked={effectivePrivacyAcknowledged}
            disabled={formDisabled || !consentAllowed}
            errorText={fieldError('privacyAcknowledged')}
            label={
              <Trans
                components={{
                  privacyLink: (
                    <a
                      className="contact-form__privacy-link"
                      href="/privacy"
                      onClick={(event) => {
                        event.stopPropagation();
                      }}
                      rel="noopener noreferrer"
                      target="_blank"
                    />
                  ),
                }}
                i18nKey="routes.contact.privacyConsent"
              />
            }
            interactiveLabel
            name={field.name}
            onBlur={field.onBlur}
            onChange={(event) => {
              if (!consentAllowed) return;
              const next = event.target.checked;
              field.onChange(next);
              setPrivacyAcknowledged(next);
            }}
          />
        )}
      />

      <CaptchaField
        devModeLabel={captchaSession.diagnosticLabel}
        disabled={formDisabled}
        label={t('routes.contact.captchaLabel')}
        onTokenChange={(token) => {
          setWidgetToken(token);
          setValue('captchaToken', token ?? '', { shouldValidate: false });
        }}
        purposeText={t('routes.contact.captchaPurpose')}
        sessionMode={captchaSession.mode}
        siteKey={runtimeConfig.captchaSiteKey}
        unavailableDescription={t('routes.contact.captchaUnavailableDescription')}
        unavailableTitle={t('routes.contact.captchaUnavailableTitle')}
      />

      <SubmitButton
        disabled={!effectivePrivacyAcknowledged || captchaSession.mode === 'unavailable'}
        submitting={isSubmitting}
      >
        {t('routes.contact.submit')}
      </SubmitButton>

      {captchaSession.isDevMode ? (
        <p
          className="type-label-medium contact-form__dev-captcha"
          data-testid="contact-dev-captcha-marker"
          role="status"
        >
          {captchaSession.diagnosticLabel}
        </p>
      ) : (
        <p className="type-label-medium contact-form__write-note" data-testid="contact-write-gate">
          {t('routes.contact.writeGateNote')}
        </p>
      )}
    </form>
  );
}
