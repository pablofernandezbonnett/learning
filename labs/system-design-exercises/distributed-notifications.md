# Distributed Order Notifications

## Exercise

Design email and push confirmations for a customer whose order has been
confirmed. The checkout response can finish before either message is sent.
Use the confirmed state from the [checkout design](../../topics/system-design/checkout-to-fulfillment-end-to-end.md).
Assume one email address and one push endpoint per recipient for this exercise.
Each eligible recipient should get one logical confirmation per channel. The
provider may accept a message even when its response is lost.

Draw the handoff from the committed order to both channels. Explain what
happens when the broker redelivers the event, when an email worker crashes after
making its provider call, and when email slows down while push stays healthy.

## Reference Design

### Give Each Decision One Owner

- **Orders** owns whether an order is confirmed. In the same transaction as
  the order, it saves `OrderConfirmed` in its outbox, a table of events waiting
  to be published. A background worker publishes it after commit. If the
  worker crashes after publishing but before marking the row sent, it may
  publish again. See [workflow recovery](../../topics/architecture/03-distributed-transactions-and-events.md).
- **Notifications** owns channel eligibility, the delivery records, and
  their recovery. It acknowledges the broker event after committing the
  delivery records for all eligible channels in a single transaction.
- **Channel workers** claim due rows, call their provider outside the database
  transaction, and record the outcome. Email and push have independent
  concurrency and rate budgets so one channel cannot exhaust the other.
  Enforce each provider-wide rate budget across all of its workers.

```mermaid
flowchart LR
    Orders[Orders] -->|One commit| Outbox[(Order and outbox)]
    Outbox --> Relay[Outbox relay]
    Relay --> Broker[Broker]
    Broker --> Intake[Notification consumer]
    Intake -->|Commit before acknowledgment| Deliveries[(Delivery records)]
    Deliveries --> Email[Email workers]
    Deliveries --> Push[Push workers]
    Email --> MailProvider[Email provider]
    Push --> PushProvider[Push provider]
```

### Persist One Delivery per Intended Message

Use `(order_id, recipient_id, channel)` as the unique key in this exercise,
where confirmation is the only notification type. If more message types are
supported, add the notification kind to that key. The broker's event ID helps
trace a message. The delivery key also covers two event IDs representing the
same business confirmation.

This is the write for a single eligible channel. `delivery_id` is generated
by the database for new rows. The worker reads the existing ID on each claim
and uses it as the provider idempotency key where the provider supports it.

```sql
-- Requires UNIQUE (order_id, recipient_id, channel).
INSERT INTO notification_deliveries (order_id, recipient_id, channel, status)
VALUES (:order_id, :recipient_id, :channel, 'PENDING')
ON CONFLICT (order_id, recipient_id, channel) DO NOTHING;
```

Run the insert for all eligible channels before committing. If the consumer
crashes after commit and before acknowledgement, the repeated inserts leave
the existing deliveries and their outcomes intact. Persist the resolved
destination and message data on the first insert, or store immutable
references to them, so retries under one delivery ID use the same request.

### Handle Unknown Provider Outcomes

A worker claims a due delivery in one database operation, so two workers
cannot claim it at the same time. The claim is a *lease*: it gives the worker
until a deadline to report a result. Each claim also gets a new attempt number.
When saving the result, check that the lease is still valid and the attempt
number still matches. An old worker's late response then cannot overwrite a
newer result. If the lease expires first, the outcome is unknown because the
worker may already have sent the request.

| Observation | Action |
| --- | --- |
| Provider confirms acceptance | Mark `ACCEPTED` and retain the provider reference when available. This records handoff to the provider. |
| Provider explicitly rejects with a retryable error and confirms it did not accept the message | Return to `PENDING` with capped backoff, jitter and a next-attempt timestamp. Honor provider throttling. |
| Invalid endpoint or other permanent rejection | Mark `FAILED` for inspection. |
| Timeout or worker disappears during a call | Enter `UNKNOWN`. Reconcile through a provider lookup if available. Replay with the same delivery ID only while the provider guarantees deduplication, or after authoritative confirmation that the original request was never accepted and can no longer take effect. |
| Outcome stays unknown and there is no safe retry | Keep it visible for review. This example prioritizes avoiding a second confirmation when acceptance cannot be determined. |

Set a delivery deadline and a retry budget for each channel. Keep expired or
exhausted work visible with the delivery ID and failure reason. An operator
retry uses the same delivery record and follows the same reconciliation rules.

### Scale by Channel

Start with one delivery store. Each worker pool polls only due work for its
channel, and an index on channel and next-attempt time for pending rows keeps
polling bounded. This uses the delivery store as the work queue. It makes
status and recovery easy to inspect, with polling and claims adding database
load. If those writes or scans become a bottleneck, publish work to separate
channel queues via a delivery outbox. Queues let the channels buffer and
scale independently, with another handoff to operate and duplicate messages
to handle. Keep the same delivery IDs in either design.

At an illustrative peak of 100 orders per second with both channels eligible,
email and push each receive 100 deliveries per second. With an email provider
cap of 80 per second, the email backlog grows by at least 20 per second, or
6,000 in five minutes. Additional email workers cannot raise that cap. If
arrivals then drop to 50 per second, the backlog takes about 200 seconds to
drain at 80 per second, assuming no retries. Push can keep up if its own
capacity is at least 100 per second during the peak.

Track oldest pending delivery age, backlog, provider acceptances, throttling,
and unknown or failed deliveries by channel. Log successful handoffs and
failures with the delivery ID, channel and outcome. Keep addresses, device
tokens and message bodies out of routine logs.
