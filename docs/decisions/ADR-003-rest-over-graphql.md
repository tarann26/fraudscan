# ADR-003: REST over GraphQL for the Alert API

## Status
Accepted

## Context

The FraudScan alert API exposes fraud alert data to downstream consumers. Two API paradigms were considered:

1. **REST** – resource-oriented HTTP endpoints with standard verbs (GET, POST, DELETE); well-understood by Spring MVC and most API clients
2. **GraphQL** – flexible query language allowing clients to specify exact fields and filter criteria; suited for complex, evolving data graphs

The V1 alert API has three well-defined operations:
- `GET /api/alerts` – list recent alerts
- `GET /api/alerts/{id}` – retrieve a specific alert
- `POST /api/alerts` – create a new alert (called internally by the scoring engine)

These operations map cleanly to REST conventions and do not require the dynamic field selection capabilities that GraphQL provides.

## Decision

Implement the alert API as REST endpoints using Spring MVC (`@RestController`). Each endpoint returns JSON-serialized `AlertResponse` DTOs. Standard HTTP status codes are used for success and error responses.

## Consequences

- **Positive:** REST is familiar to the team and integrates naturally with Spring MVC. No additional schema definition or query parsing infrastructure is needed.
- **Positive:** REST endpoints are straightforward to test with `MockMvc` and document with OpenAPI/Swagger.
- **Negative:** Clients cannot request partial field sets; all alert fields are returned on every response. This is acceptable for V1 given the small payload size.
- **Future:** GraphQL could replace or supplement REST if downstream consumers require flexible alert filtering (e.g., filter by severity, date range, merchant category) in a future iteration. The DTO layer would carry over with minimal changes.
