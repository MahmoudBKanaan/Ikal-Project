import { BidiText } from '@shared/i18n/BidiText';
import { BottomSheet } from '@shared/ui/BottomSheet/BottomSheet';
import { Icon } from '@shared/ui/Icon/Icon';
import { Snackbar } from '@shared/ui/Snackbar/Snackbar';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';

function SheetHarness() {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button
        onClick={() => {
          setOpen(true);
        }}
        type="button"
      >
        Open filters
      </button>
      <BottomSheet
        closeLabel="Close filters"
        onClose={() => {
          setOpen(false);
        }}
        open={open}
        purpose="filters"
        title="Filters"
      >
        <button type="button">Apply</button>
      </BottomSheet>
    </>
  );
}

describe('Material 3 mobile patterns', () => {
  // X-002: sheets (and snackbar) mobile patterns.
  it('labels, traps and dismisses a bottom sheet while restoring focus', async () => {
    const user = userEvent.setup();
    render(<SheetHarness />);
    const trigger = screen.getByRole('button', { name: 'Open filters' });
    await user.click(trigger);

    const dialog = screen.getByRole('dialog', { name: 'Filters' });
    expect(dialog).toHaveAttribute('data-purpose', 'filters');
    expect(dialog).toHaveFocus();
    expect(document.body).toHaveStyle({ overflow: 'hidden' });

    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(trigger).toHaveFocus();
  });

  it('announces snackbar content without using an alert', async () => {
    const user = userEvent.setup();
    const onDismiss = vi.fn();
    render(
      <Snackbar
        action={
          <button onClick={onDismiss} type="button">
            Dismiss
          </button>
        }
        message="Saved locally"
        onDismiss={onDismiss}
        open
        purpose="transient-confirmation"
      />,
    );

    const status = screen.getByRole('status');
    expect(status).toHaveTextContent('Saved locally');
    expect(status).toHaveAttribute('data-purpose', 'transient-confirmation');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Dismiss' }));
    expect(onDismiss).toHaveBeenCalledOnce();
  });

  it('requires labels for informative icons and hides decorative icons', () => {
    const { rerender } = render(<Icon label="Careers" name="work" />);
    expect(screen.getByRole('img', { name: 'Careers' })).toHaveTextContent('work');

    rerender(<Icon decorative name="work" />);
    expect(screen.queryByRole('img')).not.toBeInTheDocument();
  });

  it('mirrors only directional icons and isolates structured values', () => {
    const { rerender } = render(<Icon decorative name="back" />);
    expect(document.querySelector('[data-directional-icon="true"]')).toBeInTheDocument();

    rerender(<Icon decorative name="business" />);
    expect(document.querySelector('[data-directional-icon]')).not.toBeInTheDocument();

    rerender(<BidiText kind="email">careers@example.test</BidiText>);
    expect(document.querySelector('bdi')).toHaveAttribute('dir', 'ltr');
    expect(document.querySelector('bdi')).toHaveAttribute('data-bidi-kind', 'email');

    rerender(<BidiText kind="filename">سيرة-CV.pdf</BidiText>);
    expect(document.querySelector('bdi')).toHaveAttribute('dir', 'auto');
  });
});
