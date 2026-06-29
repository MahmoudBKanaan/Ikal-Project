# Accounting, VAT, ZATCA Modules

## Purpose

Manage legal entity accounting books, journal entries, invoices, VAT reporting, and ZATCA e-invoicing.

## Main Entities

- ChartOfAccount
- AccountingPeriod
- JournalEntry
- Invoice
- CreditNote
- DebitNote
- VatCode
- VatReport
- ZatcaProfile
- ZatcaSubmissionLog

## Access Policy

Financial actions require legal entity scope and explicit financial permissions.

## Rules

Posted financial records are immutable. Corrections must use reversal or adjustment flows.
