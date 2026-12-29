# BE-021 · Rehearse recovery after an inventory data error

Technical spike · Recovery objectives and restore verification · Learn · 25–35 minutes

## Request

An inventory import corrupted rows without taking the service offline. Decide which restore point the team should try and how to verify it.

## Starting point

The bad import ran at 14:10 and was detected at 14:25. The last full backup is 02:00. A point-in-time restore to 14:09 is available in an isolated environment. RPO is 15 minutes and RTO is 60 minutes from detection. Restore takes 25 minutes, verification 10 minutes and redirect 10 minutes. Writes are paused at detection. Orders may have been accepted in the intervening window.

## Learning and work steps

1. **Recall.** Which objective measures lost data and which measures time to recover?
2. **Read · 5 min.** [Rehearse the full recovery](../../../topics/sre/07-disaster-recovery.md#rehearse-the-full-recovery) — What must you verify before moving users to a restored database?
3. **Work.** Calculate the projected recovery time and write gap for both restore candidates, then consider a 20-minute verification delay. Treat the timestamps as a tabletop rehearsal. If interrupted, record the time gap first.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a timeline, a decision on each objective, and two checks for the restored dataset and orders accepted during the lost window.

## Hints and feedback

<details>
<summary>Hint</summary>

The last good restore point and the moment writes stopped are different timestamps.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Point-in-time restore projects 45 minutes to recover and up to 16 minutes of acknowledged writes between 14:09 and 14:25, so the RPO needs reconciliation or escalation. The 02:00 backup loses much more. An extra 20 minutes exceeds the RTO. Check stock and order invariants and reconcile legitimate orders before redirecting.

</details>
