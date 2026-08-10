import {
  Badge,
  Button,
  Card,
  Chip,
  IconButton,
  StatusLabel,
  Surface,
  SurfaceContainer,
} from '@shared/ui';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

describe('M3 primitives M-001–M-006', () => {
  // X-002: buttons, cards, chips, surfaces, badges covered below.

  it('M-001: renders button variants with loading, disabled, and focusable content', async () => {
    const user = userEvent.setup();
    const onClick = vi.fn();
    const { rerender } = render(
      <Button onClick={onClick} variant="filled">
        Save
      </Button>,
    );

    const button = screen.getByRole('button', { name: 'Save' });
    expect(button).toHaveAttribute('data-variant', 'filled');
    expect(button.className).toContain('m3-button--filled');
    expect(button.className).toContain('m3-state-layer');
    await user.click(button);
    expect(onClick).toHaveBeenCalledOnce();

    rerender(
      <Button loading variant="elevated">
        Saving
      </Button>,
    );
    const loading = screen.getByRole('button', { name: 'Saving' });
    expect(loading).toBeDisabled();
    expect(loading).toHaveAttribute('aria-busy', 'true');
    expect(loading.className).toContain('m3-button--loading');

    rerender(
      <Button disabled variant="tonal">
        Offline
      </Button>,
    );
    expect(screen.getByRole('button', { name: 'Offline' })).toBeDisabled();

    rerender(
      <Button fullWidth variant="text">
        Text
      </Button>,
    );
    expect(screen.getByRole('button', { name: 'Text' }).className).toContain(
      'm3-button--full-width',
    );
  });

  it('M-002: maps icon-button purposes and requires accessible labels', () => {
    render(
      <>
        <IconButton label="Switch language" purpose="language" />
        <IconButton label="Open menu" purpose="menu" variant="standard" />
        <IconButton label="Go back" purpose="back" />
        <IconButton label="Share" purpose="share" variant="filled" />
        <IconButton label="Clear search" purpose="clear" />
        <IconButton label="Increase text size" purpose="text-size" />
      </>,
    );

    expect(screen.getByRole('button', { name: 'Switch language' })).toHaveAttribute(
      'data-purpose',
      'language',
    );
    expect(screen.getByRole('button', { name: 'Open menu' })).toHaveAttribute(
      'data-variant',
      'standard',
    );
    expect(screen.getByRole('button', { name: 'Go back' }).querySelector('.material-symbols-rounded'))
      .toHaveTextContent('arrow_back');
    expect(screen.getByRole('button', { name: 'Share' })).toHaveAttribute('data-variant', 'filled');
    expect(screen.getByRole('button', { name: 'Clear search' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Increase text size' })).toBeInTheDocument();
  });

  it('M-003: renders elevated and tonal cards without border classes', () => {
    const { rerender } = render(
      <Card variant="elevated">
        <h2>Brand</h2>
      </Card>,
    );
    const elevated = screen.getByRole('article');
    expect(elevated).toHaveAttribute('data-variant', 'elevated');
    expect(elevated.className).toContain('m3-card--elevated');
    expect(elevated.className).not.toMatch(/border/i);

    rerender(
      <Card variant="tonal">
        <h2>Service</h2>
      </Card>,
    );
    expect(screen.getByRole('article').className).toContain('m3-card--tonal');
  });

  it('M-004: maps Surface and SurfaceContainer to Ikal tonal roles', () => {
    render(
      <>
        <Surface data-testid="surface" tone="surface" />
        <SurfaceContainer data-testid="container" elevation="resting" tone="container-low" />
      </>,
    );
    expect(screen.getByTestId('surface')).toHaveAttribute('data-tone', 'surface');
    expect(screen.getByTestId('surface').className).toContain('m3-surface-tone--surface');
    expect(screen.getByTestId('container')).toHaveAttribute('data-tone', 'container-low');
    expect(screen.getByTestId('container').className).toContain('m3-surface-tone--elev-resting');
  });

  it('M-005: chips support filter selection and non-interactive qualifiers', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(
      <>
        <Chip onClick={onSelect} selected variant="filter">
          Full time
        </Chip>
        <Chip variant="category">Careers</Chip>
        <Chip variant="status">Published</Chip>
        <Chip variant="qualifier">Abha</Chip>
      </>,
    );

    const filter = screen.getByRole('button', { name: /Full time/i });
    expect(filter).toHaveAttribute('aria-pressed', 'true');
    expect(filter.className).toContain('m3-chip--selected');
    await user.click(filter);
    expect(onSelect).toHaveBeenCalledOnce();

    expect(screen.getByRole('button', { name: 'Careers' }).className).toContain('m3-chip--category');
    expect(screen.getByText('Published').closest('[data-variant="status"]')).toHaveAttribute(
      'data-variant',
      'status',
    );
    expect(screen.getByText('Abha').closest('.m3-chip--qualifier')).toBeInTheDocument();
  });

  it('M-006: badges combine text, icon, and semantic tone without color-only status', () => {
    render(
      <>
        <Badge tone="success">Open</Badge>
        <Badge live tone="error">
          Failed
        </Badge>
        <StatusLabel tone="information">Under review</StatusLabel>
        <Badge icon={null} tone="neutral">
          Draft
        </Badge>
      </>,
    );

    const success = screen.getByText('Open').parentElement;
    expect(success).toHaveAttribute('data-tone', 'success');
    expect(success?.querySelector('.material-symbols-rounded')).toHaveTextContent('check_circle');

    const live = screen.getByRole('status');
    expect(live).toHaveTextContent('Failed');
    expect(live).toHaveAttribute('aria-live', 'polite');

    expect(screen.getByText('Under review').parentElement?.className).toContain('m3-status-label');
    expect(screen.getByText('Draft').parentElement?.querySelector('.material-symbols-rounded')).toBeNull();
  });
});
