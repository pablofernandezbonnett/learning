# BE-014 · Remove repeated item queries from the order list

Bug · JPA query shape · Deepen · 25–35 minutes

## Request

A paged order list got slower as page size increased. Find the query pattern and choose a fetch strategy that keeps pagination correct.

## Starting point

The supplied SQL trace for a 20-order page contains one ordered limit query on orders and 20 item queries of the form `where order_id = ?`. The endpoint must preserve stable order by created time and ID and show orders with no items. Total-count queries are outside this trace. A separate sample with five orders shows one order query and five item queries.

## Learning and work steps

1. **Recall.** What evidence distinguishes repeated per-order SQL from one slow query?
2. **Read · 5 min.** [Count queries across a whole use case](../../../topics/spring-boot/04-jpa-hibernate-performance-traps.md#count-queries-across-a-whole-use-case) — Where does traversing the association change the number of round trips?
3. **Work.** Explain the current counts and compare one joined data query with paging order IDs before fetching items for those IDs. If interrupted, record the expected count at page size 20.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit the proposed query shape and a before/after verification table for both page sizes. Include a check for an order with zero items and stable page order.

## Hints and feedback

<details>
<summary>Hint</summary>

Think about what gets paginated when one order occupies multiple rows.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Page orders first, then load items for all page IDs in one query and assemble results in page order. A nonempty page then takes two scoped data queries. Keep empty item lists and verify no order disappears on either page. A direct collection join can multiply rows and complicate paging.

</details>
