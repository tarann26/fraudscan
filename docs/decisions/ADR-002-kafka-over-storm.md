# ADR-002: Apache Kafka over Apache Storm

## Status
Accepted

## Context

FraudScan ingests transaction events and applies fraud scoring rules in near real-time. Two streaming frameworks were considered:

1. **Apache Kafka** – durable log-based messaging with a simple consumer model; integrates directly with Spring via `spring-kafka`
2. **Apache Storm** – distributed stream processing with stateful bolt topology; suited for complex multi-stage transformations

The fraud scoring logic for V1 is stateless: each transaction event is scored independently using threshold rules loaded from configuration. There is no need for windowed aggregations or stateful topologies at this stage.

## Decision

Use Apache Kafka as the event ingestion layer. Transactions are published to a `transactions` topic, and a Spring Kafka `@KafkaListener` consumer reads events and delegates to the scoring engine. The `spring-kafka` library provides seamless integration with Spring Boot's autoconfiguration.

## Consequences

- **Positive:** Kafka's consumer group model is simple to reason about and operationalize. `spring-kafka` reduces boilerplate significantly.
- **Positive:** Kafka retains messages for a configurable retention window, enabling replay and debugging of past events.
- **Negative:** Kafka requires a running broker (Zookeeper or KRaft), adding infrastructure complexity compared to an in-process queue.
- **Future:** Apache Storm remains a viable alternative if the scoring engine evolves to require stateful multi-stage topologies at higher throughput. Migration would involve replacing the `@KafkaListener` with Storm bolt wiring.
