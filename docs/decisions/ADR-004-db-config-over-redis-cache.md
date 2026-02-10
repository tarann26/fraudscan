# ADR-004: DB-backed Configuration over Redis Cache for Scoring Thresholds

## Status
Accepted

## Context

The FraudScan scoring engine applies rule-based thresholds (e.g., high-amount threshold, velocity limit) to each transaction. Two approaches were considered for storing and serving these thresholds:

1. **Application configuration (`application.yml`)** – thresholds defined as Spring Boot properties, optionally backed by a database config table in production; changes require redeployment
2. **Redis in-memory cache** – thresholds stored in Redis and hot-reloaded at runtime; enables zero-downtime rule updates without redeployment

For V1, rule changes are infrequent and require review before deployment. Auditability of threshold changes via Git history is considered more valuable than the ability to update rules without a deployment.

## Decision

Store scoring rule thresholds in `application.yml` as typed Spring Boot `@ConfigurationProperties`. In production environments, values can be overridden via environment variables. The configuration is version-controlled alongside the application code, providing a natural audit trail for every threshold change.

## Consequences

- **Positive:** Threshold changes are reviewed via pull request and recorded in Git history, satisfying auditability requirements.
- **Positive:** No additional infrastructure (Redis broker) is required for V1, reducing operational complexity.
- **Negative:** Rule changes require a deployment. During deployment, a brief window exists where old and new rule versions may run in parallel (mitigated by rolling deploys).
- **Future:** Redis is a well-understood in-memory cache alternative for high-throughput scenarios where rule updates must take effect immediately without redeployment. Migrating would involve replacing `@ConfigurationProperties` bindings with `RedisTemplate` lookups and adding a Redis service to the Docker Compose stack.
