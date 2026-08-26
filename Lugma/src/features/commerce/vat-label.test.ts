import { describe, expect, it } from 'vitest';
import { formatVatPercent, vatLabel } from './vat-label';

describe('vatLabel', () => {
  it('formats the Saudi 15% VAT rate from the backend quote', () => {
    expect(formatVatPercent('0.15')).toBe('15');
    expect(formatVatPercent(0.15)).toBe('15');
    expect(vatLabel(false, '0.15')).toBe('VAT 15%');
    expect(vatLabel(true, '0.15')).toBe('ضريبة القيمة المضافة 15٪');
  });

  it('defaults to 15% when the quote omits the rate', () => {
    expect(formatVatPercent(undefined)).toBe('15');
    expect(vatLabel(false)).toBe('VAT 15%');
  });
});
