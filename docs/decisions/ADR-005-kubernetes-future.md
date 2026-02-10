# ADR-005: Docker Compose Now, Kubernetes Post-MVP

## Status
Accepted

## Context

FraudScan requires container orchestration to coordinate the Spring Boot backend, PostgreSQL database, and Kafka broker. Two approaches were evaluated:

1. **Docker Compose** – single-host orchestration via `docker-compose.yml`; minimal configuration, easy local setup, suitable for development and CI
2. **Kubernetes** – production-grade container orchestration with auto-scaling, service discovery, rolling deployments, and self-healing; requires significant configuration and infrastructure

The project is scoped as an intern MVP with a local development and CI focus. Production deployment requirements are not yet defined, and the team lacks dedicated DevOps bandwidth to maintain a Kubernetes cluster during initial development.

## Decision

Use Docker Compose for all environments in V1 (local development and CI). Services are defined in `docker-compose.yml` at the repository root. The CI pipeline runs `docker-compose build` to verify that all images build correctly.

## Consequences

- **Positive:** Docker Compose is simple to understand and operate. Developers can bring up the full stack with a single `docker-compose up` command.
- **Positive:** No cloud infrastructure or Kubernetes cluster is required, keeping the project self-contained.
- **Negative:** Docker Compose does not support automatic horizontal scaling, health-based pod replacement, or blue/green deployments out of the box.
- **Future:** Kubernetes is the natural next step post-MVP. Key benefits for FraudScan include:
  - **Auto-scaling Kafka consumers:** Horizontal Pod Autoscaler can scale consumer replicas based on consumer group lag.
  - **Blue/green API deployments:** Kubernetes Services and Deployments enable zero-downtime alert API updates.
  - **Managed secrets:** Kubernetes Secrets replace environment variable injection for database credentials and Kafka configuration.
  Migration would involve authoring Deployment, Service, and ConfigMap manifests for each service currently defined in `docker-compose.yml`.
