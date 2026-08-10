import '@shared/i18n/i18n';

import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';

import { ExternalLink } from './ExternalLink';

describe('ExternalLink', () => {
  it('announces the external destination and applies safe new-tab semantics', () => {
    render(
      <ExternalLink destinationLabel="Ikal partner" href="https://example.test">
        Visit partner
      </ExternalLink>,
    );

    const link = screen.getByRole('link', {
      name: 'Ikal partner — يفتح وجهة خارجية',
    });
    expect(link).toHaveAttribute('target', '_blank');
    expect(link).toHaveAttribute('rel', 'noopener noreferrer');
  });

  it('supports external protocols that should remain in the current context', () => {
    render(
      <ExternalLink
        destinationLabel="Careers email"
        href="mailto:careers@example.test"
        openInNewTab={false}
      >
        Email careers
      </ExternalLink>,
    );

    const link = screen.getByRole('link', {
      name: 'Careers email — يفتح وجهة خارجية',
    });
    expect(link).not.toHaveAttribute('target');
    expect(link).not.toHaveAttribute('rel');
  });
});
