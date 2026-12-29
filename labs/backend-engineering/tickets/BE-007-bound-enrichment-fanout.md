# BE-007 · Bound catalog enrichment by the request budget

Technical spike · Java concurrency · Deepen · 25–35 minutes

## Request

Catalog responses slow down whenever the availability API lags. Decide how much parallelism and waiting the endpoint can afford.

## Starting point

One request calls pricing (required), availability (optional), and recommendations (optional). Local work and response writing need 30 ms out of a 200 ms request budget. Observed call durations for a sample are 60, 400 and 70 ms. The downstream connections are shared by all incoming requests. The existing flow waits for each call in order.

## Learning and work steps

1. **Recall.** Which required work must finish before the response, and what can be omitted?
2. **Read · 5 min.** [Bound fan-out to the request budget](../../../topics/java/05-concurrency-in-production.md#3-bound-fan-out-to-the-request-budget) — What deadline and resource limit still matter if blocking work runs concurrently?
3. **Work.** Compare sequential execution with bounded parallel fan-out. Draw completion times for both and define behaviour when pricing or an optional call misses the deadline. If interrupted, write the maximum time available to the calls.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a response timeline, required/optional fallback rules and two checks using controllable delays. State how concurrent pressure on the dependency is bounded.

## Hints and feedback

<details>
<summary>Hint</summary>

A faster way to wait can still exhaust the same connection pool.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Start independent calls together under at most 170 ms of downstream budget, potentially ending optional work earlier. The sample can return with pricing and recommendations, with an explicit missing availability result. Missing pricing makes the response fail according to its contract. Bound calls per dependency across requests, pass the deadline into the client and verify timeout cleanup. Cancellation depends on the client respecting it.

</details>
