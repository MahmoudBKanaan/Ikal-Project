import { render, screen } from '@testing-library/react';

import { NotFoundRoute } from './NotFoundRoute';

import type { ReactNode } from 'react';

vi.mock('@tanstack/react-router', () => ({
  Link: ({ children, to }: { children: ReactNode; to: string }) => (
    <a href={typeof to === 'string' ? to : '/'}>{children}</a>
  ),
}));

describe('NotFoundRoute T-015–T-016', () => {
  it('renders generic unavailable copy and noindex robots meta', () => {
    render(<NotFoundRoute />);
    expect(screen.getByTestId('generic-unavailable')).toBeInTheDocument();
    expect(screen.getByTestId('generic-unavailable')).toHaveAttribute(
      'data-unavailable',
      'generic',
    );
    expect(document.querySelector('meta[name="robots"]')?.getAttribute('content')).toMatch(
      /noindex/i,
    );
  });
});
