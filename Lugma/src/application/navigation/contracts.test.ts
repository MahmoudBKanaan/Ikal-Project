import { describe, expect, it } from 'vitest';
import { screenContracts } from './contracts';

describe('mobile screen contracts', () => {
  it('defines each canonical screen exactly once', () => {
    expect(screenContracts).toHaveLength(23);
    expect(new Set(screenContracts.map(screen => screen.id)).size).toBe(23);
    expect(new Set(screenContracts.map(screen => screen.path)).size).toBe(23);
  });
  it('protects checkout and all order self-service screens', () => {
    expect(screenContracts.filter(screen => screen.path.startsWith('/orders') || screen.path === '/checkout').every(screen => screen.access === 'customer')).toBe(true);
  });
});
