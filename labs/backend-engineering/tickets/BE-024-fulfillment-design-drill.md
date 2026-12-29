# BE-024 · Design reliable fulfillment intake

System design · End-to-end design and interview practice · Deepen · 30–40 minutes

## Request

A paid order should become a warehouse task within one minute during normal operation. Explain how fulfillment behaves during an outage.

## Starting point

Checkout emits a durable order-ready event. It can be delivered more than once. The warehouse service is occasionally unavailable for ten minutes. Peak intake is 10 orders/s and normal processing capacity is 25 orders/s after recovery. The same order must produce at most one warehouse task. Assume one warehouse and ignore routing.

## Learning and work steps

1. **Recall.** Which business promise must survive duplicate delivery and temporary unavailability?
2. **Read · 5 min.** [The system design method](../../../topics/system-design/00-general-system-design-method.md#the-method) — Where would you state the owner, capacity constraint and failure handling?
3. **Work.** Compare a synchronous call with durable asynchronous intake. Draw normal flow and outage recovery and estimate backlog and drainage. If interrupted, write the invariant and source of truth.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a one-page design and a 90-second explanation covering the chosen trade-off, idempotency, expected backlog and a recovery signal.

## Hints and feedback

<details>
<summary>Hint</summary>

While the service recovers, new orders keep arriving.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Durable asynchronous intake buffers the outage. At a sustained 10/s, ten minutes adds around 6,000 tasks, then the net drain rate of 15/s gives about 400 seconds. Explain normal versus degraded latency separately and track age of oldest queued order. Enforce one warehouse task per order durably.

</details>
