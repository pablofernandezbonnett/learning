# BE-015 · Allow old and new order versions to coexist

Migration · Schema compatibility · Deepen · 30–40 minutes

## Request

We need to rename the order status column during rolling releases. Prepare a sequence that keeps old and new application instances working while they overlap.

## Starting point

Version A reads and writes only `orders.state` and cannot be changed after release. Version B should eventually read `fulfillment_status`. Existing rows use the same values for the two names. A and B can overlap for 30 minutes. Assume all writers are application instances and separate deploys are available.

## Learning and work steps

1. **Recall.** What would an old instance do if the column were renamed in one migration?
2. **Read · 5 min.** [Expand and contract](../../../topics/spring-boot/19-flyway-and-schema-migrations.md#5-expand-and-contract) — What must remain available while old writers still exist?
3. **Work.** Draft the expand, transition and contract phases. Trace a version A write during overlap and a rollback before cleanup. If interrupted, write the rule for the canonical value during overlap.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a deployment table showing reads, writes and the rollback boundary. Include a backfill/reconciliation check after the last old writer is retired.

## Hints and feedback

<details>
<summary>Hint</summary>

Dual writing in new instances alone cannot update rows written by old ones.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Add the nullable new column and keep state authoritative during overlap. New code can write both while reading the old value. After retiring A, reconcile the new column and then promote it to the read source while keeping the old column valid during the rollback window. Remove the old column only after all code and rollback plans permit it. A temporary database sync mechanism is another option with operating cost.

</details>
