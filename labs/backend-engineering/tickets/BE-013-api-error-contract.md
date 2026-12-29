# BE-013 · Preserve useful errors on stock adjustments

Feature · Spring HTTP error mapping · Refresh · 20–30 minutes

## Request

The client needs to distinguish invalid input from an adjustment that
conflicts with stock. Add separate responses for the documented outcomes.

## Starting point

An API contract specifies 400 with INVALID_QUANTITY for nonpositive quantity, 404 with SKU_NOT_FOUND for a missing SKU, and 409 with INSUFFICIENT_STOCK for a valid adjustment that cannot be applied. The controller currently catches RuntimeException around the service call and returns 400 with the exception message. Unexpected failures must return a generic 500.

## Learning and work steps

1. **Recall.** Which outcome belongs to input validation, and which depends on current business state?
2. **Read · 5 min.** [Decide who owns each error](../../../topics/spring-boot/02-exception-handling.md#decide-who-owns-each-error) — Which layer owns each decision and where should the HTTP response be formed?
3. **Work.** Trace the promised response for the three expected cases and an unexpected database failure, then sketch the revised mapping. If interrupted, write the expected status matrix.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit the handler or pseudocode, a mapping table and one HTTP check for the
response most likely to break the client under the current behaviour.

## Hints and feedback

<details>
<summary>Hint</summary>

Distinguish business meaning from the transport status.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Translate expected outcomes deliberately at the HTTP boundary and validate quantity before changing state. Preserve distinct status/code combinations and keep internal exception text out of the response. An unexpected failure follows the generic server error contract. A check for insufficient stock should expect 409 and its stable code.

</details>
