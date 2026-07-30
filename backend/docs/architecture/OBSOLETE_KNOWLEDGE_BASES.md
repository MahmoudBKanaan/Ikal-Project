# Obsolete Knowledge Bases and Conflicting Documents

## Authority

| Source | Status | Role |
|--------|--------|------|
| **Server Knowledge Base v3** (`Server knowledge base V3.txt`) | **ACTIVE** | Authoritative backend implementation guide for architecture, modules, security, APIs, brands, and legal-entity rules |
| **SKB v3 alignment map** ([`SKB_V3_ALIGNMENT.md`](SKB_V3_ALIGNMENT.md)) | **ACTIVE** | Architecture entry point for SKB v3 authority, brand/legal-entity corrections, and doc status |
| Company Knowledge Base (CKB) | Active for business facts when present | Overrides SKB on pure business facts when they conflict (SKB §1.1) |
| Older Server Knowledge Base versions (pre-v3) | **OBSOLETE** | Must not be used to generate, extend, or review backend code |
| Architecture docs with pre-v3 brand/legal-entity facts | **PARTIALLY OBSOLETE** | Technical sections may remain; conflicting business facts are void |

When implementation guidance conflicts:

1. **Company Knowledge Base** wins for business facts (brands, products, scope).  
2. **SKB v3** wins for backend implementation over older SKB versions and over obsolete statements in `docs/`.  
3. Legal, tax, payment, and privacy requirements need qualified professional validation before production (SKB §1.1).

## Why this registry exists

SKB v3 explicitly corrects older assumptions:

- **Current brands only:** SH’Hala, SHabab, CheesyPal, Luqma  
- **Not current brands:** LasTapas, Papel, Tillit (may be added later only as normal Brand records; never hard-coded)  
- **Legal entity ≠ brand:** a legal entity may own one or many brands; brand→legal entity is optional  

Any document that still asserts the six-brand model or “every brand is its own legal entity” is obsolete for those claims.

## Obsolete / conflicting documents in this repository

| Document | Status | Conflicting content | Action for agents |
|----------|--------|---------------------|-------------------|
| `docs/architecture/SYSTEM_OVERVIEW.md` | **Partially obsolete** | Six brands including LasTapas/Papel/Tillit; every brand is its own legal entity | Obey SKB v3 for brands and legal entities; use technical stack sections only if consistent with SKB |
| `docs/architecture/DOMAIN_MAP.md` | **Partially obsolete** | Lists LasTapas/Papel/Tillit as current; rigid Legal Entity → Brand hierarchy | Obey SKB v3 ownership model; do not seed obsolete brands |
| Any pre-v3 Server Knowledge Base file (if reintroduced) | **Obsolete** | Entire document | Delete or keep only under an archive path with an obsolete banner; never implement from it |
| External old SKB / CKB copies outside this tree | **Obsolete if pre-v3 or conflicting** | Brand portfolio / legal-entity assumptions | Prefer `Server knowledge base V3.txt` in this repo |

## Documents not marked fully obsolete

Most `docs/` technical standards (API envelope, Flyway, money columns, soft delete, security model patterns, testing strategy) remain useful **unless** they reintroduce obsolete brand hard-coding or legal-entity 1:1 rules. When in doubt, **SKB v3 wins**.

## Marker convention

Conflicting docs must include a visible banner near the top:

```markdown
> **OBSOLETE (business facts) — do not implement from this document’s brand/legal-entity statements.**
>
> **Authority:** Server Knowledge Base (SKB) v3
```

Strikethrough (`~~text~~`) may mark individual voided statements until the document is fully rewritten under SKB v3 alignment.

## Coding-agent obligations

- Do **not** reintroduce LasTapas, Papel, or Tillit as confirmed current brands.  
- Do **not** assume every brand is a separate legal entity.  
- Do **not** hard-code brands in Java enums, controllers, services, routes, or permissions.  
- Prefer seed data and admin/setup flows for brand records.  
- When a `docs/` file conflicts with SKB v3, implement SKB v3 and treat the doc section as obsolete.
