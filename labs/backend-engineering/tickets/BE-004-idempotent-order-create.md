# BE-004 · Handle a repeated order request

Bug · Idempotency · Deepen · 30–40 minutes

## Request

A shopper retried checkout after a lost response and received two confirmations. Propose a change that is safe under concurrent retries.

## Starting point

Attempt A uses key `k-17` for customer 12 and cart fingerprint `h1`. The database commits order 501, but the response is lost. Attempt B repeats those inputs. Attempt C uses the same key and customer with fingerprint `h2`. The existing flow always inserts an order. Order creation and request records can use one database transaction. The API may return a conflict while a matching request is processing.

## Learning and work steps

1. **Recall.** What identity can the server use across a client retry?
2. **Read · 5 min.** [Commit local work together](../../../topics/databases/01-idempotency-and-transaction-safety.md#commit-local-work-together) — Which durable writes must agree if the response is lost after the commit?
3. **Work.** Trace the current and proposed paths for attempts A–C. Compare check-then-insert with an atomic claim guarded by a unique key. If interrupted, record expected responses for B and C.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a state table with response and order count for A–C and a two-request race check. Include key scope and the behaviour after a rolled-back attempt.

## Hints and feedback

<details>
<summary>Hint</summary>

Two requests can both observe that a key is absent.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Use a unique key scoped to the caller and operation, retain a request fingerprint, and tie the committed result to the order in one transaction. B can return the existing order 501. C conflicts. A rollback leaves the key available if the claim and order share the transaction. A duplicate cannot create a second order even if both requests arrive together.

</details>
