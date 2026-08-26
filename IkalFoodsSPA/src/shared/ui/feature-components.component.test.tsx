import {
  ApplicationReview,
  ApplicationStepper,
  CaptchaField,
  CVUploadField,
  FAQAccordion,
  FAQSearch,
  FormErrorSummary,
  JobCard,
  JobSearchField,
  JobStatusBadge,
  LegalDocumentReader,
  SubmitButton,
  TextSizeControls,
} from '@shared/ui';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';

vi.mock('@tanstack/react-router', () => ({
  Link: ({
    children,
    className,
    to,
  }: {
    children: React.ReactNode;
    className?: string;
    to: string;
  }) => (
    <a className={className} href={typeof to === 'string' ? to : '/'}>
      {children}
    </a>
  ),
}));

function SearchHarness() {
  const [value, setValue] = useState('chef');
  return (
    <JobSearchField
      clearLabel="Clear search"
      label="Search jobs"
      onChange={setValue}
      placeholder="Search Jobs by title or keywords"
      value={value}
    />
  );
}

function FaqHarness() {
  const [value, setValue] = useState('');
  return (
    <>
      <FAQSearch clearLabel="Clear" label="Search FAQ" onChange={setValue} value={value} />
      <FAQAccordion
        items={[
          {
            id: 'q1',
            question: 'Contact path',
            answerHtml: '<p>Use Contact.</p>',
          },
        ]}
      />
    </>
  );
}

describe('feature components M-016–M-019', () => {
  it('M-016: job search, status badge, and card expose labeled controls', async () => {
    const user = userEvent.setup();
    render(
      <>
        <SearchHarness />
        <JobStatusBadge label="Open" status="OPEN" />
        <JobCard
          job={{
            id: 'job-1',
            title: 'Barista',
            description: 'Cafe role',
            jobType: 'PART_TIME',
            publishedAt: '2026-08-01T10:00:00Z',
          }}
          status="OPEN"
          statusLabel="Open"
          viewLabel="View role"
        />
      </>,
    );

    expect(screen.getByLabelText('Search jobs')).toHaveValue('chef');
    expect(screen.getByLabelText('Search jobs')).toHaveAttribute(
      'placeholder',
      'Search Jobs by title or keywords',
    );
    expect(document.querySelector('.job-search > .m3-field__label')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Clear search' }));
    expect(screen.getByLabelText('Search jobs')).toHaveValue('');
    expect(screen.getAllByText('Open').length).toBeGreaterThan(0);
    // Router Link may render parametric paths in unit harnesses; assert careers detail shape.
    expect(screen.getByRole('link', { name: 'View role' }).getAttribute('href')).toMatch(
      /\/careers\//u,
    );
  });

  it('M-017: stepper, CV upload, and review render phases and summary', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(
      <>
        <ApplicationStepper
          currentStep={1}
          progressLabel="Step 1 of 3"
          steps={[
            { id: 'a', label: 'Personal' },
            { id: 'b', label: 'Application' },
            { id: 'c', label: 'Review' },
          ]}
        />
        <CVUploadField
          label="CV"
          onSelectFile={onSelect}
          phase="idle"
          removeLabel="Remove"
          retryLabel="Retry"
          selectLabel="Select file"
        />
        <ApplicationReview
          fields={[
            {
              id: 'name',
              label: 'Name',
              value: 'Amina',
              editLabel: 'Edit',
              onEdit: () => undefined,
            },
          ]}
          jobTitle="Barista"
          title="Review application"
        />
      </>,
    );

    expect(screen.getByRole('progressbar', { name: 'Step 1 of 3' })).toHaveAttribute(
      'aria-valuenow',
      '1',
    );
    expect(screen.getByText('Personal').closest('li')).toHaveAttribute('aria-current', 'step');
    await user.click(screen.getByRole('button', { name: 'Select file' }));
    expect(screen.getByLabelText('CV')).toBeInTheDocument();
    expect(screen.getByText('Review application')).toBeInTheDocument();
    const reviewContent = screen.getByText('Amina').closest('.application-review__content');
    const editButton = screen.getByRole('button', { name: 'Edit' });
    expect(reviewContent?.parentElement).toHaveClass('application-review__value--editable');
    expect(editButton.parentElement).toBe(reviewContent?.parentElement);
  });

  it('X-005 / M-018: error summary receives focus and links field associations', async () => {
    render(
      <FormErrorSummary
        errors={[
          { id: 'e1', fieldId: 'senderName', message: 'Name is required' },
          { id: 'e2', fieldId: 'messageBody', message: 'Message is required' },
        ]}
        title="Fix the following"
      />,
    );

    const summary = screen.getByRole('alert');
    expect(summary).toHaveFocus();
    expect(summary).toHaveAttribute('tabindex', '-1');
    const nameLink = screen.getByRole('link', { name: 'Name is required' });
    expect(nameLink).toHaveAttribute('href', '#senderName');
    expect(screen.getByRole('link', { name: 'Message is required' })).toHaveAttribute(
      'href',
      '#messageBody',
    );
  });

  it('M-018: error summary, captcha unavailable, and submit lock', async () => {
    const user = userEvent.setup();
    const onSubmitClick = vi.fn();
    render(
      <>
        <FormErrorSummary
          errors={[{ id: '1', fieldId: 'name', message: 'Name is required' }]}
          title="Please fix"
        />
        <CaptchaField
          label="Verification"
          purposeText="Protects the form"
          unavailableDescription="Not configured"
          unavailableTitle="Unavailable"
        />
        <SubmitButton onClick={onSubmitClick} submitting>
          Send
        </SubmitButton>
      </>,
    );

    const summary = screen.getByRole('alert');
    expect(summary).toHaveFocus();
    expect(screen.getByRole('link', { name: 'Name is required' })).toHaveAttribute('href', '#name');
    expect(screen.getByText('Unavailable')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Send' })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Send' }));
    expect(onSubmitClick).not.toHaveBeenCalled();
  });

  it('M-019: legal reader, text size, FAQ search and accordion', async () => {
    const user = userEvent.setup();
    const onSize = vi.fn();
    render(
      <>
        <LegalDocumentReader
          decreaseLabel="Smaller"
          document={{
            title: 'Terms',
            version: '2',
            body: '<p>Body</p><h2>Section</h2>',
            publishedAt: '2026-08-01T00:00:00Z',
          }}
          increaseLabel="Larger"
          onTextSizeChange={onSize}
          resetLabel="Reset size"
          textSizeLevel={1}
          toc={[{ id: 's1', label: 'Section' }]}
          tocLabel="Contents"
        />
        <FaqHarness />
      </>,
    );

    await user.click(screen.getByRole('button', { name: 'Larger' }));
    expect(onSize).toHaveBeenCalled();
    expect(screen.getByRole('heading', { level: 1, name: 'Terms' })).toBeInTheDocument();
    expect(screen.getByRole('navigation', { name: 'Contents' })).toBeInTheDocument();
    expect(screen.getByRole('group', { name: 'Reset size' })).toBeInTheDocument();

    const trigger = screen.getByRole('button', { name: 'Contact path' });
    expect(trigger).toHaveAttribute('aria-expanded', 'false');
    await user.click(trigger);
    expect(trigger).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByText('Use Contact.')).toBeInTheDocument();
    expect(screen.getByLabelText('Search FAQ')).toBeInTheDocument();
  });

  it('X-008: text size controls clamp and FAQ disclosure uses button + region semantics', async () => {
    const user = userEvent.setup();
    const onSize = vi.fn();
    render(
      <>
        <TextSizeControls
          decreaseLabel="Smaller"
          increaseLabel="Larger"
          level={0}
          onChange={onSize}
          resetLabel="Reset size"
        />
        <FaqHarness />
      </>,
    );

    // At level 0, decrease is disabled; increase advances.
    expect(screen.getByRole('button', { name: 'Smaller' })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Larger' }));
    expect(onSize).toHaveBeenCalledWith(1);
    await user.click(screen.getByRole('button', { name: 'Reset size' }));
    expect(onSize).toHaveBeenCalledWith(0);

    const trigger = screen.getByRole('button', { name: 'Contact path' });
    const controlsId = trigger.getAttribute('aria-controls');
    expect(controlsId).toBeTruthy();
    expect(trigger).toHaveAttribute('aria-expanded', 'false');
    await user.click(trigger);
    expect(trigger).toHaveAttribute('aria-expanded', 'true');
    const panel = document.getElementById(controlsId!);
    expect(panel).toHaveAttribute('role', 'region');
    expect(panel).not.toHaveAttribute('hidden');
    // Collapse again — no keyboard trap; panel hides.
    await user.click(trigger);
    expect(trigger).toHaveAttribute('aria-expanded', 'false');
    expect(panel).toHaveAttribute('hidden');
  });
});
