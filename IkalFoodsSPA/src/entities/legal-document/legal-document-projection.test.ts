import {
  buildLegalDocumentProjection,
  extractLegalSectionsFromBody,
  injectHeadingIds,
  relatedPoliciesForType,
} from './legal-document-projection';

describe('legal-document-projection (T-003)', () => {
  it('extracts TOC sections from published headings without inventing titles', () => {
    const body =
      '<p>Intro</p><h2>Data we collect</h2><p>…</p><h3 id="retention">Retention</h3><p>…</p>';
    const sections = extractLegalSectionsFromBody(body);
    expect(sections.map((s) => s.label)).toEqual(['Data we collect', 'Retention']);
    expect(sections[1]?.id).toBe('retention');
  });

  it('injects missing heading ids for deep links', () => {
    const body = '<h2>Overview</h2><p>Text</p>';
    const sections = extractLegalSectionsFromBody(body);
    const withIds = injectHeadingIds(body, sections);
    expect(withIds).toContain('id=');
    expect(withIds).toContain('Overview');
  });

  it('builds projection and related policy routes from type', () => {
    const projection = buildLegalDocumentProjection(
      {
        type: 'PRIVACY_POLICY',
        title: 'Privacy Policy',
        version: 'dev-1.0',
        publishedAt: '2026-08-01T00:00:00Z',
        body: '<h2>Scope</h2><p>Published body.</p>',
      },
      { cookieConsentEnabled: true },
    );
    expect(projection?.title).toBe('Privacy Policy');
    expect(projection?.version).toBe('dev-1.0');
    expect(projection?.inventsBody).toBe(false);
    expect(projection?.toc[0]?.label).toBe('Scope');
    expect(projection?.related.map((r) => r.to)).toEqual(['/terms', '/cookies', '/contact']);
  });

  it('returns null when title or body is missing', () => {
    expect(buildLegalDocumentProjection({ type: 'TERMS_AND_CONDITIONS', title: 'T' })).toBeNull();
  });

  it('related policies never invent body copy', () => {
    expect(relatedPoliciesForType('TERMS_AND_CONDITIONS')).toEqual(
      expect.arrayContaining([
        expect.objectContaining({ to: '/privacy' }),
        expect.objectContaining({ to: '/contact' }),
      ]),
    );
  });
});
