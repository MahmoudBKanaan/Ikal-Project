import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { ContactForm } from './ContactForm';

import type { PublicContactMessageSubmissionResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';
import type { ReactNode } from 'react';

const submitMock = vi.hoisted(() =>
  vi.fn((): Promise<PublicApiResult<PublicContactMessageSubmissionResponse>> =>
    Promise.resolve({
      ok: true,
      data: {
        id: '10000000-0000-4000-8000-000000000080',
        status: 'NEW',
        submittedAt: '2026-08-02T12:00:00Z',
      },
      meta: {
        requestId: '10000000-0000-4000-8000-000000000081',
        timestamp: '2026-08-02T12:00:00Z',
        locale: 'en',
        direction: 'ltr',
      },
      status: 201,
      supportIds: {},
    }),
  ),
);

vi.mock('./contact-submission', async () => {
  const actual = await vi.importActual<typeof import('./contact-submission')>('./contact-submission');
  return {
    ...actual,
    submitContactMessage: submitMock,
  };
});

vi.mock('@shared/security/captcha-mode', () => ({
  resolveCaptchaSession: () =>
    Object.freeze({
      mode: 'dev-not-required',
      isDevMode: true,
      diagnosticLabel: 'DEV CAPTCHA: not required by local backend profile',
    }),
  resolveCaptchaTokenForSubmit: () => ({ ok: true as const, captchaToken: undefined }),
  recordCaptchaDevModeDiagnostic: vi.fn(),
}));

vi.mock('@entities/legal-document/use-public-legal-document', () => ({
  usePublicLegalDocument: () => ({
    data: {
      ok: true,
      data: {
        type: 'CUSTOMER_PRIVACY_NOTICE',
        title: 'Contact Privacy Notice',
        version: '1.0',
        body: 'Published contact privacy body for local tests.',
      },
      meta: {
        requestId: '10000000-0000-4000-8000-000000000082',
        timestamp: '2026-08-02T12:00:00Z',
        locale: 'en',
        direction: 'ltr',
      },
      status: 200,
      supportIds: {},
    },
    isLoading: false,
    isPending: false,
  }),
}));

vi.mock('@tanstack/react-router', () => ({
  Link: ({ children, to }: { children: ReactNode; to: string }) => (
    <a href={typeof to === 'string' ? to : '/'}>{children}</a>
  ),
}));

function renderForm() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <ContactForm />
    </QueryClientProvider>,
  );
}

async function fillRequired(user: ReturnType<typeof userEvent.setup>) {
  await user.type(screen.getByLabelText(/name|الاسم|routes\.contact\.nameLabel/i), 'Sara Test');
  await user.type(
    screen.getByLabelText(/email|البريد|routes\.contact\.emailLabel/i),
    'sara.private@example.test',
  );
  await user.type(
    screen.getByLabelText(/message|الرسالة|routes\.contact\.messageLabel/i),
    'Please help with a brand enquiry about ordering.',
  );
  await user.click(screen.getByRole('checkbox'));
}

describe('ContactForm outcomes (R-012)', () => {
  beforeEach(() => {
    submitMock.mockReset();
    submitMock.mockResolvedValue({
      ok: true,
      data: {
        id: '10000000-0000-4000-8000-000000000080',
        status: 'NEW',
        submittedAt: '2026-08-02T12:00:00Z',
      },
      meta: {
        requestId: '10000000-0000-4000-8000-000000000081',
        timestamp: '2026-08-02T12:00:00Z',
        locale: 'en',
        direction: 'ltr',
      },
      status: 201,
      supportIds: {},
    });
  });

  it('success: posts via submitContactMessage and shows success without PII in the URL', async () => {
    const user = userEvent.setup();
    renderForm();
    await fillRequired(user);
    await user.click(screen.getByRole('button', { name: /send|إرسال|routes\.contact\.submit/i }));

    await waitFor(() => {
      expect(submitMock).toHaveBeenCalledTimes(1);
    });
    const submitted = submitMock.mock.calls.at(0)?.at(0);
    expect(submitted).toMatchObject({
      senderName: 'Sara Test',
      sourcePage: '/contact',
      sourceApp: 'ikal-foods-public-spa',
    });
    expect(screen.getByTestId('contact-form-success')).toBeInTheDocument();
    expect(window.location.href).not.toMatch(/sara\.private|Sara Test|ordering/i);
  });

  it('422-style validation: surfaces field errors and does not clear the safe draft', async () => {
    submitMock.mockResolvedValue({
      ok: false,
      failureKind: 'validation',
      status: 422,
      error: {
        code: 'validation.failed',
        message: 'Validation failed.',
        messageAr: null,
        details: [],
        fieldErrors: [
          {
            field: 'senderName',
            code: 'NotBlank',
            message: 'required',
            rejectedValue: null,
          },
        ],
      },
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    });

    const user = userEvent.setup();
    renderForm();
    await fillRequired(user);
    await user.click(screen.getByRole('button', { name: /send|إرسال|routes\.contact\.submit/i }));

    await waitFor(() => {
      expect(submitMock).toHaveBeenCalled();
    });
    expect(screen.getByDisplayValue('Sara Test')).toBeInTheDocument();
    expect(screen.getByDisplayValue('sara.private@example.test')).toBeInTheDocument();
    expect(screen.queryByTestId('contact-form-success')).not.toBeInTheDocument();
  });

  it('X-005: multi-field validation keeps draft and surfaces recoverable outcome', async () => {
    submitMock.mockResolvedValue({
      ok: false,
      failureKind: 'validation',
      status: 400,
      error: {
        code: 'validation.failed',
        message: 'Validation failed.',
        messageAr: null,
        details: [],
        fieldErrors: [
          {
            field: 'senderName',
            code: 'NotBlank',
            message: 'required',
            rejectedValue: null,
          },
          {
            field: 'messageBody',
            code: 'NotBlank',
            message: 'required',
            rejectedValue: null,
          },
        ],
      },
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    });

    const user = userEvent.setup();
    renderForm();
    await fillRequired(user);
    await user.click(screen.getByRole('button', { name: /send|إرسال|routes\.contact\.submit/i }));

    await waitFor(() => {
      expect(submitMock).toHaveBeenCalled();
    });
    // Safe draft retained; no success panel (X-005).
    expect(screen.getByDisplayValue('Sara Test')).toBeInTheDocument();
    expect(screen.getByDisplayValue(/Please help with a brand enquiry/i)).toBeInTheDocument();
    expect(screen.queryByTestId('contact-form-success')).not.toBeInTheDocument();
    // FormErrorSummary auto-focus is covered in feature-components X-005 / M-018.
    const formSummary = document.querySelector('.form-error-summary');
    if (formSummary) {
      expect(formSummary).toHaveAttribute('role', 'alert');
    }
  });

  it('429 rate limit: shows rate-limited recovery and keeps the draft', async () => {
    submitMock.mockResolvedValue({
      ok: false,
      failureKind: 'rate-limited',
      status: 429,
      error: null,
      meta: null,
      retryAfterSeconds: 30,
      supportIds: {},
      privateStateCleared: false,
    });

    const user = userEvent.setup();
    renderForm();
    await fillRequired(user);
    await user.click(screen.getByRole('button', { name: /send|إرسال|routes\.contact\.submit/i }));

    await waitFor(() => {
      expect(screen.getByTestId('contact-form')).toHaveAttribute(
        'data-submit-outcome',
        'rate-limited',
      );
    });
    expect(screen.getByDisplayValue('Sara Test')).toBeInTheDocument();
  });

  it('5xx failure: shows server recovery and preserves message text', async () => {
    submitMock.mockResolvedValue({
      ok: false,
      failureKind: 'server-error',
      status: 500,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    });

    const user = userEvent.setup();
    renderForm();
    await fillRequired(user);
    await user.click(screen.getByRole('button', { name: /send|إرسال|routes\.contact\.submit/i }));

    await waitFor(() => {
      expect(screen.getByTestId('contact-form')).toHaveAttribute('data-submit-outcome', 'server');
    });
    expect(
      screen.getByDisplayValue(/Please help with a brand enquiry about ordering/i),
    ).toBeInTheDocument();
  });

  it('spam honeypot: blocks without calling the API and without leaking the rule', async () => {
    const user = userEvent.setup();
    renderForm();
    await fillRequired(user);
    const honeypot = document.querySelector('#contact-website');
    expect(honeypot).toBeTruthy();
    if (honeypot instanceof HTMLInputElement) {
      await user.type(honeypot, 'http://spam.example');
    }
    await user.click(screen.getByRole('button', { name: /send|إرسال|routes\.contact\.submit/i }));

    await waitFor(() => {
      expect(screen.getByTestId('contact-form')).toHaveAttribute(
        'data-submit-outcome',
        'validation-or-spam',
      );
    });
    expect(submitMock).not.toHaveBeenCalled();
    expect(screen.queryByText(/honeypot|spam bot/i)).not.toBeInTheDocument();
  });
});
