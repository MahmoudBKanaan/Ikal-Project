# ADR-005: Target AWS Hosting

## Status

Accepted

## Context

The backend needs production-grade hosting, managed PostgreSQL, secret management, storage, monitoring, security controls, and auditability.

## Decision

Use AWS as the target hosting direction.

Candidate AWS services:

- RDS PostgreSQL
- ElastiCache Redis
- S3
- KMS
- Secrets Manager
- CloudWatch
- CloudTrail
- WAF
- SQS or EventBridge where integration messaging needs it

## Consequences

Positive:

- Managed database and cache options.
- Strong secret and encryption services.
- Centralized logs and monitoring.
- Clear path to production-grade security controls.

Tradeoffs:

- Requires infrastructure-as-code and operational discipline.
- Local CI must not depend on AWS.
- Production deployments require manual approval and runbooks.
