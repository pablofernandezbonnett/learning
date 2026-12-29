# Message Brokers and Delivery Semantics

Read [sync vs async](./07-sync-vs-async-integration-choice.md) first to decide
whether work belongs outside the request. This note covers what changes when
a queue or event stream carries that work. For Kafka implementation details,
see [Kafka foundations](./06-kafka-practical-foundations.md).

## Why Use a Broker?

A broker can buffer work, let a user request finish without waiting for later
tasks, and let independent consumers react to an event. It also introduces
delayed results, duplicate delivery, backlog, and recovery work. Use it when
that tradeoff solves a real need.

Example: placing an order may require a durable order write now, while email
and analytics can run later. The user should not wait for those follow-ups.

## Queue or Event Stream?

A RabbitMQ exchange routes a publication to queues using bindings, which are
routing rules. Workers on one queue compete for its deliveries. In Kafka,
billing and analytics can read the same retained record using separate
consumer groups, each with its own position.

```mermaid
flowchart LR
    subgraph rabbit["RabbitMQ queue"]
        RP[Publisher] --> EX[Exchange]
        EX -->|Binding| Q[Billing queue]
        Q -->|Example delivery| W[Billing worker A]
        Q -.->|Competing worker| X[Billing worker B]
        W -->|Ack after work| Q
    end
    subgraph kafka["Kafka topic"]
        KP[Publisher] --> P[Retained orders partition]
        P --> B[Billing group]
        P --> A[Analytics group]
    end
```

| Decision | RabbitMQ queue | Kafka topic |
| --- | --- | --- |
| Completion and replay | A consumer ack lets the broker remove that queue's copy. A negative ack can requeue it or dead-letter it if configured. | Committing an offset advances the group's recovery position. A group can seek back while records are retained. |
| Ordering and parallelism | Competing consumers can finish out of order. Redelivery and priority also affect observed order. Prefetch limits unacknowledged deliveries. | Order is per partition. Within a standard consumer group, a partition goes to one consumer at a time. Strictly sequential processing can delay that partition behind a slow record. |
| Publication and durability | Publisher confirms cover the publisher-to-broker handoff. Consumer acks cover processing separately. Quorum queues replicate through Raft and need a majority to make progress. | Producer idempotence and transactional processing address different failure windows. See [Kafka foundations](./06-kafka-practical-foundations.md#processing-safely). |

For a job such as generating an invoice, pick a queue when competing workers,
dead-lettering, or priorities drive the design. Check feature support for the
chosen queue type and version, especially for delay. A per-message TTL
controls expiration. Request/reply uses a separate reply destination and a
correlation ID.

For a fact such as `OrderPlaced`, pick a retained stream when independent
readers or replay drive the design. Kafka can also distribute work within a
consumer group. RabbitMQ Streams also retain records for replay. Check the
retention policy before promising an audit trail.

See [RabbitMQ confirms and acknowledgements](https://www.rabbitmq.com/docs/confirms),
[quorum queues](https://www.rabbitmq.com/docs/quorum-queues), and
[RabbitMQ Streams](https://www.rabbitmq.com/docs/streams).

## Delivery and Duplicate Effects

If a consumer completes a database write but fails before acknowledging a
message, the broker may deliver it again. Prefer a design that tolerates this
retry: a stable event ID, a durable uniqueness claim, and a business transition
that is safe to repeat.

For a local database effect, claim the event ID and apply the business change
in one transaction:

```sql
BEGIN;
INSERT INTO processed_events (event_id)
VALUES (:event_id)
ON CONFLICT DO NOTHING;
-- Only if the insert claimed a new event:
UPDATE orders SET status = 'READY' WHERE id = :order_id AND status = 'NEW';
COMMIT;
```

The sketch requires checking whether the insert actually claimed the ID. A
read-then-write check is unsafe when two consumers run concurrently. If the
effect happens in another service, this local transaction cannot cover it;
give the downstream call its own stable idempotency key or reconciliation
path. See [idempotency and transaction safety](../databases/01-idempotency-and-transaction-safety.md).

Broker features advertised as "exactly once" have a scope. They do not by
themselves make an external payment, email, or database effect happen once.
For many integrations, at-least-once delivery plus idempotent processing is
the practical model.

## Retries and Failed Messages

Retry temporary failures with a limit and backoff. Put messages that cannot be
processed normally into a dead-letter queue or topic (DLQ/DLT), with an owner
to inspect, repair, and replay them. An invalid payload is different from a
temporary outage: retrying it forever blocks progress.

Decide whether later messages for the same entity may pass a failed message.
That choice affects ordering and recovery. Watch backlog age, failure counts,
and dead-letter volume so asynchronous work cannot fail silently.

## Reliable Publication

If a committed database change must reliably produce a broker event, design a
durable handoff. A
[transactional outbox](../architecture/03-distributed-transactions-and-events.md)
is a common choice: save the event with the business change, then publish it
with retries. Change data capture (CDC) can instead relay committed database
changes when its ownership and recovery behavior fit. Broker delivery rules
start after publication; they cannot make a separate database write and
publish atomic by themselves.

## Review Questions

1. Does the caller need a final answer now, or can the work finish later?
2. Is this one owned task or a fact several consumers need?
3. What duplicate effect could a retry cause?
4. Can the business write commit while publication fails?
5. Who owns dead-letter recovery and backlog monitoring?

For concrete Kafka partition, offset, and consumer-group decisions, continue
with [Kafka foundations](./06-kafka-practical-foundations.md).
