# BE-010 · Review an infrastructure plan before approval

Infrastructure · Terraform plan review · Learn · 20–30 minutes

## Request

A staging infrastructure change was submitted as a disk increase. Check the plan for actions that need an explicit decision.

## Starting point

Synthetic plan summary for staging:
```text
~ app disk_size: 20 -> 30
-/+ managed database: instance identifier changes; replacement required
+ backup storage bucket
Plan: 2 to add, 1 to change, 1 to destroy.
```
Finance has approved the increase in app disk. Staging database snapshots are daily and the data is useful for QA. No restore has been rehearsed.

## Learning and work steps

1. **Recall.** What does a plan reveal that the change title can hide?
2. **Read · 5 min.** [Terraform's core loop](../../../topics/cloud/02-infrastructure-as-code-and-platform-boundaries.md#terraforms-core-loop) — Which step is for inspecting state changes and raising a replacement before it happens?
3. **Work.** Mark in-place changes, creation and replacement. Replay the decision for a second plan in which the database replacement has been removed. If interrupted, record the highest-impact action.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a short review with disposition for both plans, verification needed before any replacement, and one potential cost of the added resource.

## Hints and feedback

<details>
<summary>Hint</summary>

The destroy count can belong to a replacement.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Hold the original plan pending confirmation of intent, recoverability and an accepted downtime/data-loss window. Check backup storage lifecycle, access and cost even in the second plan. With replacement removed, assess what remains against the approved intent rather than approving automatically.

</details>
