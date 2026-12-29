# BE-020 · Mitigate a checkout latency regression

Production incident · Production triage · Deepen · 20–35 minutes

## Request

Checkout latency spiked after a canary release. Decide whether to roll back and write the recovery update.

## Starting point

Synthetic timeline: 09:50 overall p95 is 220 ms. At 10:00 the new version gets 10% of traffic. At 10:04 checkout p95 is 1,800 ms on the canary and 230 ms on the old version. Canary database pool wait is 1,200 ms, with downstream payment latency flat. At 10:08 errors are rising on the canary. Canary rollback is available without a schema change.

## Learning and work steps

1. **Recall.** Which evidence would separate a global dependency issue from a release-associated regression?
2. **Read · 5 min.** [Diagnose while containing impact](../../../topics/sre/04-incident-response-and-triage.md#diagnose-while-containing-impact) — What reversible action buys time while keeping the causal claim tentative?
3. **Work.** Choose a mitigation, write the team update and list the post-mitigation signals. If interrupted, note one observation and one proposed action.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a three-line incident update with impact, action and next check. Include what would falsify the release hypothesis after rollback.

## Hints and feedback

<details>
<summary>Hint</summary>

The divergence between versions is more informative than the overall p95 alone.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Stop or roll back the canary, then compare error rate, p95 and pool wait against the prior baseline under similar traffic. Flat payment latency and high pool wait warrant investigation at the database boundary. Recovery supports the release association without identifying the exact code cause.

</details>
