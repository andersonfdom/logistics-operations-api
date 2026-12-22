# Kafka reliability and observability design

Portfolio module inside `logistics-operations-api`. It demonstrates the patterns a
senior Java backend uses around Apache Kafka, with tests, without pretending a
broker ran in production for this repository.

## Patterns implemented and tested

- **Idempotent consumer** (`IdempotentEventProcessor`): Kafka delivers at least
  once, so a repeated `eventId` is acknowledged as duplicate and the side effect
  runs once. A failed handler releases the id so retry can succeed.
- **Partition key** (`DeliveryEvent.partitionKey`): the aggregate id
  (tracking code) keeps ordering per delivery, not global ordering.
- **Dead-letter policy** (`DeadLetterPolicy`): bounded retries, then
  `<topic>.DLQ` with the failure reason; poison records do not block a partition.
- **Transactional outbox** (`Outbox`): stage the event with the business change,
  relay afterwards in order, stop at first failure. Prevents "committed but
  never published" and "published but rolled back".
- **Metrics** (`EventMetrics`): processed, duplicates, dead-lettered and
  outbox-published counters, shaped to map to Micrometer/Prometheus counters
  exposed through Spring Boot Actuator.

## Production wiring (documented, not faked)

```text
REST API -> DB transaction (business row + outbox row)
         -> relay (polling or CDC) -> Kafka topic delivery.events (key = trackingCode)
         -> consumer group -> idempotent handler (processed_events unique event_id)
         -> retry topic -> delivery.events.DLQ after bounded attempts
Actuator /actuator/prometheus: consumer lag, processed/duplicate/DLQ counters,
outbox pending gauge, handler latency histogram; trace id propagated in headers.
```

Alerts that matter: consumer lag growth, DLQ rate above zero, outbox pending
age, duplicate rate spike after a rebalance/deploy.

## Honest scope

In-memory processed-id set and outbox list, sample data, no broker required to
run tests. Production needs the database-backed versions described above,
schema registry/Avro or JSON Schema, and load/chaos testing before any scale claim.
