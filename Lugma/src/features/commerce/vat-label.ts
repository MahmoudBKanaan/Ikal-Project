export function formatVatPercent(taxRate?: string | number | null): string {
  const rate = Number(taxRate);
  const percent = Number.isFinite(rate) && rate >= 0 ? rate * 100 : 15;
  return String(percent).replace(/(\.\d*?)0+$/, '$1').replace(/\.$/, '');
}

export function vatLabel(rtl: boolean, taxRate?: string | number | null): string {
  const percent = formatVatPercent(taxRate);
  return rtl ? `ضريبة القيمة المضافة ${percent}٪` : `VAT ${percent}%`;
}
