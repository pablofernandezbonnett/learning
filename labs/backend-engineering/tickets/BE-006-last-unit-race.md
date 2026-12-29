# BE-006 · Prevent two successful claims on the last unit

Bug · Atomic stock claims · Deepen · 30–40 minutes

## Request

Two buyers received confirmations for the last unit. Work from the database trace and demonstrate how a corrected transaction changes the outcome.

## Starting point

The trace starts with stock = 1 for SKU A. Under READ COMMITTED, transaction T1 reads 1, T2 reads 1, T1 assigns 0 and commits after inserting its reservation, then T2 assigns 0 and commits after inserting its own reservation. The stock row allows zero; the two reservation IDs differ. The service writes stock and reservation in one transaction.

## Learning and work steps

1. **Recall.** Why can a final stock value of zero coexist with two successful claims?
2. **Read · 5 min.** [Choose a control for richer changes](../../../topics/databases/02-database-locks-and-concurrency.md#choose-a-control-for-richer-changes) — Which control fits a rule about one row and one numeric quantity?
3. **Work.** Replay the trace as a state table, then write an alternative SQL update and a transaction outline. Compare the conditional update with an explicit lock. If interrupted, save the two final states to distinguish in a regression check.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit the update, affected-row handling and a two-session verification plan with one accepted request, one rejection, one committed reservation and zero remaining units. Include the outcome if the winner's insert fails.

## Hints and feedback

<details>
<summary>Hint</summary>

Make the right to insert depend on the result of the stock write.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

A guarded decrement with a sufficient-stock predicate makes the check part of the write. After T1 commits, T2 affects zero rows, so it cannot insert. A row lock can also serialize the decision, at the cost of separate read and write steps. A failed reservation insert must roll back the decrement before another caller can claim.

</details>
