# Integration, File, Notification, Dev Project Modules

## Purpose

Manage external integration providers, accounts, outbox/inbox events, file assets, notifications, and internal development project tracking if required.

## Main Entities

- IntegrationProvider
- IntegrationAccount
- OutboxEvent
- InboxEvent
- FileAsset
- Notification
- DevProject
- DevTask

## Access Policy

Integration and file actions require owner scope and explicit permissions. Sensitive downloads and token changes are audited.

## Rules

Integrations must support idempotency, retries, raw payload retention, and secret reference storage.
