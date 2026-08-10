import {
  Checkbox,
  ConsentCategory,
  Dialog,
  FilledField,
  FilledTextArea,
  FocusedTaskHeader,
  Menu,
  PageContainer,
  ProgressIndicator,
  Select,
  Skeleton,
  Switch,
  TopicPicker,
} from '@shared/ui';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';

import type { ReactNode } from 'react';

function withQueryClient(ui: ReactNode) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={client}>{ui}</QueryClientProvider>;
}

function TopicHarness() {
  const [value, setValue] = useState('general');
  return (
    <TopicPicker
      label="Topic"
      onChange={setValue}
      options={[
        { label: 'General enquiry', value: 'general' },
        { label: 'Careers', value: 'careers', description: 'Jobs and applications' },
      ]}
      value={value}
    />
  );
}

function SwitchHarness() {
  const [checked, setChecked] = useState(false);
  return (
    <Switch
      checked={checked}
      label="Analytics cookies"
      onCheckedChange={setChecked}
    />
  );
}

function DialogHarness() {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button
        onClick={() => {
          setOpen(true);
        }}
        type="button"
      >
        Open dialog
      </button>
      <Dialog
        closeLabel="Close dialog"
        onClose={() => {
          setOpen(false);
        }}
        open={open}
        title="Confirm"
      >
        <p>Leave this page?</p>
      </Dialog>
    </>
  );
}

function MenuHarness() {
  const [open, setOpen] = useState(true);
  return (
    <Menu
      anchorLabel="Actions"
      items={[
        { id: 'share', label: 'Share', onSelect: () => undefined },
        { id: 'copy', label: 'Copy link', onSelect: () => undefined },
      ]}
      onClose={() => {
        setOpen(false);
      }}
      open={open}
      trigger={
        <button
          aria-expanded={open}
          aria-haspopup="menu"
          onClick={() => {
            setOpen(true);
          }}
          type="button"
        >
          Actions
        </button>
      }
    />
  );
}

describe('M3 forms, overlays, and shell (M-007–M-010)', () => {
  // X-002 / X-005: fields, dialogs, navigation shell structures.
  it('M-007: filled controls use explicit labels and no outline borders', () => {
    render(
      <>
        <FilledField helperText="Public name" label="Full name" name="name" />
        <FilledTextArea errorText="Required" label="Message" name="message" />
        <Select
          label="City"
          options={[
            { label: 'Abha', value: 'abha' },
            { label: 'Riyadh', value: 'riyadh' },
          ]}
        />
        <TopicHarness />
      </>,
    );

    expect(screen.getByLabelText('Full name')).toHaveClass('m3-field__control');
    expect(screen.getByLabelText('Full name')).not.toHaveStyle({ borderWidth: '1px' });
    expect(screen.getByLabelText('Message')).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByLabelText('City').tagName).toBe('SELECT');
    expect(screen.getByRole('radiogroup', { name: 'Topic' })).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /General enquiry/i })).toBeChecked();
  });

  it('X-005: field helper and error ids are programmatically associated', () => {
    render(
      <>
        <FilledField helperText="Visible helper" id="name-field" label="Full name" name="name" />
        <FilledTextArea errorText="Required message" id="msg-field" label="Message" name="message" />
      </>,
    );

    const name = screen.getByLabelText('Full name');
    expect(name).toHaveAttribute('id', 'name-field');
    const nameDescribedBy = name.getAttribute('aria-describedby');
    expect(nameDescribedBy).toBeTruthy();
    expect(document.getElementById(nameDescribedBy!.split(/\s+/u)[0]!)).toHaveTextContent(
      'Visible helper',
    );

    const message = screen.getByLabelText('Message');
    expect(message).toHaveAttribute('aria-invalid', 'true');
    const errorId = message.getAttribute('aria-describedby');
    expect(errorId).toBeTruthy();
    expect(document.getElementById(errorId!)).toHaveTextContent('Required message');
  });

  it('M-008: checkbox, switch, and consent category keep explicit labels', async () => {
    const user = userEvent.setup();
    render(
      <>
        <Checkbox label="I agree to the privacy notice" />
        <SwitchHarness />
        <ConsentCategory
          checked
          description="Required for the site to function."
          essential
          label="Essential"
        />
        <ConsentCategory
          checked={false}
          description="Optional measurement."
          label="Analytics"
          onCheckedChange={() => undefined}
        />
      </>,
    );

    expect(screen.getByLabelText('I agree to the privacy notice')).toHaveAttribute(
      'type',
      'checkbox',
    );
    const analyticsSwitch = screen.getByRole('switch', { name: 'Analytics cookies' });
    expect(analyticsSwitch).toHaveAttribute('aria-checked', 'false');
    await user.click(analyticsSwitch);
    expect(analyticsSwitch).toHaveAttribute('aria-checked', 'true');
    expect(screen.getByText('Always on')).toBeInTheDocument();
    expect(screen.getByRole('switch', { name: 'Analytics' })).toBeInTheDocument();
  });

  it('M-009: dialog, menu, progress, and skeleton expose accessible structure', async () => {
    const user = userEvent.setup();
    render(
      <>
        <DialogHarness />
        <MenuHarness />
        <ProgressIndicator currentStep={2} label="Application progress" totalSteps={3} />
        <Skeleton variant="card" />
        <Skeleton lines={3} variant="text" />
      </>,
    );

    expect(screen.getByRole('menu', { name: 'Actions' })).toBeInTheDocument();
    expect(screen.getByRole('menuitem', { name: 'Share' })).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Open dialog' }));
    const dialog = screen.getByRole('dialog', { name: 'Confirm' });
    expect(dialog).toHaveFocus();
    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog', { name: 'Confirm' })).not.toBeInTheDocument();

    const progress = screen.getByRole('progressbar', { name: 'Application progress' });
    expect(progress).toHaveAttribute('aria-valuenow', '2');
    expect(progress).toHaveAttribute('aria-valuemax', '3');

    expect(document.querySelector('.m3-skeleton--card')).toHaveAttribute('aria-hidden', 'true');
    expect(document.querySelectorAll('.m3-skeleton-stack .m3-skeleton')).toHaveLength(3);
  });

  it('M-010: page container and focused task header provide shell structure', () => {
    render(
      withQueryClient(
        <>
          <PageContainer>
            <h1>Home</h1>
          </PageContainer>
          <FocusedTaskHeader
            backControl={<button type="button">Back</button>}
            currentStep={1}
            progressLabel="Step 1 of 3"
            title="Job application"
            totalSteps={3}
          />
        </>,
      ),
    );

    expect(screen.getByRole('main')).toHaveAttribute('id', 'main-content');
    expect(screen.getByRole('main')).toHaveClass('page-container');
    expect(screen.getByText('Job application')).toBeInTheDocument();
    expect(screen.getByRole('progressbar', { name: 'Step 1 of 3' })).toHaveAttribute(
      'aria-valuenow',
      '1',
    );
  });
});
