# Deployment Documentation

## Scope

This document defines deployment direction only. It does not add production deployment automation.

## Environments

- `local`: developer work with Docker Compose and fake data.
- `dev`: shared unstable testing, resettable, fake data only.
- `staging`: production-like validation, smoke tests, security tests, manual validation.
- `production`: real operations, manual approval, backups, audit logging, monitoring.

## Local Deployment

Local infrastructure:

- PostgreSQL through Docker Compose
- Redis through Docker Compose
- Maven Wrapper for build/test/package

Commands:

```powershell
.\scripts\local-up.ps1
.\scripts\full-local-check.ps1
```

## Hosted Direction

Target hosting direction is AWS.

Candidate services:

- RDS PostgreSQL
- ElastiCache Redis
- S3
- KMS
- Secrets Manager
- CloudWatch
- CloudTrail
- WAF
- SQS/EventBridge where needed

## Production Rules

- Production deploys require manual approval.
- Production secrets must not be committed.
- Backups are required.
- Monitoring and alerting are required.
- No direct database edits except approved emergency procedure.
- Migrations must be validated before production deployment.

## Out of Scope

This repository stage does not include:

- Production deployment automation
- Real secrets
- AWS connections from local CI
- Automatic production deployment
