import { clearApiDiagnostics } from '@shared/api/diagnostics';
import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it } from 'vitest';

import { ApiDiagnosticsPanel } from './ApiDiagnosticsPanel';

describe('ApiDiagnosticsPanel', () => {
  beforeEach(() => {
    clearApiDiagnostics();
  });

  it('discloses the safe metadata policy without exposing an empty log', () => {
    render(<ApiDiagnosticsPanel />);
    const toggle = screen.getByRole('button', { name: 'API diagnostics (0)' });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    fireEvent.click(toggle);
    expect(toggle).toHaveAttribute('aria-expanded', 'true');
    expect(
      screen.getByText(/operation name, phase, status, request ID/i),
    ).toBeVisible();
    expect(screen.getByText(/PII are excluded/i)).toBeVisible();
    expect(screen.getByRole('button', { name: 'Clear' })).toBeDisabled();
  });
});
