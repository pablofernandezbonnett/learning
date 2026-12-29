# BE-023 · Check whether search returns the right return policy

AI integration · Retrieval evaluation · Learn · 25–35 minutes

## Request

A support assistant sometimes quotes the wrong returns policy. Compare two retrieval configurations on a small labelled set.

## Starting point

Document A covers unopened online items. B covers purchases in store. C covers damaged goods from either channel. Use four queries: q1 unopened online item (expected A), q2 store receipt (B), q3 arrived damaged (C), q4 international shipping fees (none). Top results are q1–q4 respectively: baseline A, A, C, B; candidate A, B, C, no result. A candidate timeout is an additional fixture. Correct citations must point to the supporting policy.

## Learning and work steps

1. **Recall.** What makes a retrieval result useful even before a model writes the answer?
2. **Read · 4 min.** [Build a small evaluation set](../../../topics/ai/02-prompting-and-evaluation.md#build-a-small-evaluation-set) — Which success and failure cases should a repeatable comparison include?
3. **Work.** Score both configurations on expected top result and safe
   abstention. Record the required timeout fallback for the candidate
   separately. Then imagine q2 has no store policy in the corpus and adjust
   its expected case. If interrupted, label one risky failure.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a score table, a cautious recommendation from the small sample and one next case to add.

## Hints and feedback

<details>
<summary>Hint</summary>

An out-of-scope query can be correct with no citation and no policy answer.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

The baseline is correct on q1 and q3, while the candidate matches all four fixture expectations. The timeout should produce a safe fallback without claiming policy support. Evaluate retrieval separately from whether the generated answer actually agrees with the retrieved source. Four fixtures give focused regression evidence, with limited generalisation.

</details>
