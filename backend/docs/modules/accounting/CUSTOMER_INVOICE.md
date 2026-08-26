# Customer simplified tax invoice

Development simulator for فاتورة ضريبية مبسطة / Simplified Tax Invoice. This is **not** a
production-certified ZATCA implementation.

## Lifecycle

1. Order creation derives `legal_entity_id` from the brand (and rejects an outlet mismatch).
   Clients cannot supply it.
2. `POST /api/v1/customer/orders/{orderId}/receipt` with `Idempotency-Key` issues at most one
   original `SIMPLIFIED_TAX_INVOICE` per order.
3. The first success persists an immutable snapshot, UBL XML, A4 PDF, QR, and hashes.
4. Later requests return the same invoice. Artifact regeneration uses the snapshot only and
   never allocates a new invoice number.
5. Corrections must be credit/debit notes. Posted totals are not edited.

## Legal-entity derivation

Load the brand in the company scope. Require an active legal entity on the brand. If the
outlet also has a legal entity, it must match. Never infer by name, LUQMA constants, or
“first active legal entity”.

V170 backfills null `orders.legal_entity_id` from `brands.legal_entity_id` without overwriting
existing values. Inspect leftovers with:

```sql
SELECT * FROM invoice_legal_entity_backfill_report
WHERE resolution_status <> 'OK';
```

## Invoice numbering

Format: `SIM-SINV-{yyyy}-{seq}` in Asia/Riyadh. Sequence is locked per legal entity + document
type + year. Gaps can occur if a later transaction commits after an earlier one rolls back.
Numbers are never reused. Production numbering is not enabled until a profile is
`production_approved` (fail closed).

## Calculation and rounding

Totals come only from the order snapshot. Stored scale is `numeric(19,4)`. XML/PDF presentation
uses 2 decimal places, HALF_UP, in `InvoiceRounding`. Line VAT is allocated so line VAT sums
to the order tax total.

## Artifact profile

- PDF 1.7, exact A4, embedded Sada Regular, Arabic-first bilingual layout, simulation watermark.
- PDF/A-3 with embedded UBL is **not** used for simplified B2C receipts. Canonical XML is a
  separate private `CUSTOMER_INVOICE_XML` asset.
- UBL 2.1, customization
  `urn:cen.eu:en16931:2017#compliant#urn:fdc:satusdt:simplified:invoice:1.0`,
  type `388` / subtype `0200000`.
- Official ZATCA XSD/Schematron (XML Implementation Standard 2022-08-24) are not redistributed.
  Drop them under `classpath:zatca/xsd` later. `UblInvoiceValidator` checks required fields.

## QR and signing

TLV tags 1–5 always. Tags 6–8 come from `SimulatorInvoiceSigner` (in-memory P-256). Private keys
are never persisted. Credential reference: `secret-ref:dev/zatca-simulator/...`.

## Endpoints

Customer (SELF):

- `POST /api/v1/customer/orders/{orderId}/receipt`
- `GET /api/v1/customer/orders/{orderId}/receipt`
- `GET /api/v1/customer/orders/{orderId}/receipt/pdf`
- `GET /api/v1/customer/orders/{orderId}/receipt/xml`

Management / simulator:

- `GET/POST/PATCH /api/v1/tax/codes`
- `GET /api/v1/vat/reports`
- `POST /api/v1/vat/reports/generate`
- `GET /api/v1/vat/reports/{id}`
- `POST /api/v1/vat/reports/{id}/finalize`
- `GET /api/v1/tax/invoices`
- `GET/PATCH /api/v1/zatca/profiles`
- `POST /api/v1/zatca/invoices/{id}/validate`
- `POST /api/v1/zatca/invoices/{id}/submit`
- `GET /api/v1/zatca/submissions/{id}`
- `POST /api/v1/dev/zatca-simulator/results`

## Production-readiness checklist

- Qualified Saudi tax/legal review
- Real taxpayer and branch identity
- HSM/keystore production credentials
- Official ZATCA onboarding and clearance
- Official XSD/Schematron validation of generated XML
- Remove simulation watermark only for approved production profiles

Until those exist, every development invoice must remain labeled **SIMULATION / NOT FOR TAX USE**.
