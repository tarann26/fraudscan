# ADR-001: PostgreSQL over MySQL Aurora and Oracle

## Status
Accepted

## Context

FraudScan requires a relational database for persisting fraud alerts. Three options were evaluated:

1. **PostgreSQL 15** – open-source, widely supported, strong Docker ecosystem
2. **MySQL Aurora** – AWS-managed, production-grade, but introduces cloud vendor lock-in for local dev
3. **Oracle Database** – enterprise-grade, but requires costly licensing unsuitable for an intern project

The team prioritizes local development parity, zero cloud dependency during CI, and no licensing costs for the initial MVP.

## Decision

Use PostgreSQL 15 running in Docker for local development and CI. The official `postgres:15` image is used in `docker-compose.yml`, and Spring Data JPA connects via the standard JDBC URL.

## Consequences

- **Positive:** Docker-based PostgreSQL provides identical behavior locally and in CI. No cloud credentials needed. No licensing costs.
- **Positive:** Aurora (PostgreSQL-compatible mode) is a near drop-in replacement if production scaling requires managed RDS — migration cost is low.
- **Negative:** Oracle is excluded entirely due to licensing restrictions. Any future Oracle requirement would require significant rework.
- **Neutral:** Aurora MySQL dialect differences are avoided by standardizing on PostgreSQL syntax throughout the application.
