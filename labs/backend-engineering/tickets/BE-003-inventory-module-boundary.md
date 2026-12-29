# BE-003 · Give inventory ownership of reservations

System design · Module boundaries · Deepen · 25–35 minutes

## Request

A checkout change bypassed a stock rule. Review how checkout should request a reservation from inventory next time.

## Starting point

Checkout and inventory run in one Java process and use one PostgreSQL instance. Checkout currently calls `StockRepository` directly. Inventory owns physical stock and reservations. Checkout owns order state. The caller needs a definitive accepted or rejected answer before marking the order confirmed. On this path both changes can share one local transaction.

## Learning and work steps

1. **Recall.** Which module should decide that stock can be reserved?
2. **Read · 5 min.** [Module interaction rules](../../../topics/spring-boot/23-practical-modular-monolith-in-spring.md#3-module-interaction-rules) — Which dependency can be replaced with an explicit module contract?
3. **Work.** Sketch direct synchronous invocation and a queued request. Walk one rejected reservation through both and choose based on the response requirement. If interrupted, save the ownership map.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a diagram or call sequence, an inventory operation with its result types, and the order state after success, rejection and a failed commit.

## Hints and feedback

<details>
<summary>Hint</summary>

A message can acknowledge receipt before inventory has an answer.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

A synchronous inventory operation returning Reserved or InsufficientStock fits the immediate decision. Inventory makes its own write. Checkout records confirmation only on success and only exposes it after the shared commit. A failed commit leaves no confirmed order or durable reservation. A queue is viable if the API can represent an order awaiting inventory.

</details>
