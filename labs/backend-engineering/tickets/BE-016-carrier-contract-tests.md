# BE-016 · Protect shipment clients from a response change

Code review · Consumer contract tests · Deepen · 20–30 minutes

## Request

The carrier adapter's pull request renames a field. Identify what an existing consumer needs and specify a check for compatibility.

## Starting point

The previous JSON is `{"trackingNumber":"JP-71","status":"IN_TRANSIT"}`. The proposed JSON is `{"trackingId":"JP-71","status":"IN_TRANSIT","carrier":"North"}`. The existing consumer requires a nonempty `trackingNumber`, checks the known `status`, and ignores unknown fields. Both services deploy independently.

## Learning and work steps

1. **Recall.** Which fields and values does the consumer actually rely on?
2. **Read · 5 min.** [What contract testing actually solves](../../../topics/api/08-contract-testing-and-api-evolution.md#1-what-contract-testing-actually-solves) — Which expectation can the provider verify before deploying?
3. **Work.** Evaluate the old payload, the proposed payload and a candidate payload containing both names. Sketch the contract assertions. If interrupted, record the first payload that breaks the old consumer.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a compatibility table, a review comment, and at least one contract assertion expressed as input and result.

## Hints and feedback

<details>
<summary>Hint</summary>

Check the consumer's required fields before deciding whether adding a field is safe.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Adding carrier is safe for this consumer. Removing trackingNumber is breaking. Keep its value during rollout and assert it alongside an accepted status at the producer boundary. Retire it only once consumers have moved. An assertion against the entire JSON would unnecessarily forbid harmless additions.

</details>
