# BE-025 · Record a decision on inventory visibility

System design · Decision records and stakeholder communication · Deepen · 20–30 minutes

## Request

The storefront wants faster stock displays. Write a short architecture decision record that preserves checkout correctness.

## Starting point

The catalog renders stock hints 1,000 times per second. Checkout must use authoritative stock when reserving. Product accepts storefront hints that may be stale for up to 30 seconds, with a clear fallback if freshness cannot be proven. Compare live reads and a derived read model. No vendor choice is required.

## Learning and work steps

1. **Recall.** What is the difference between an availability hint and a promise to reserve?
2. **Read · 4 min.** [A simple ADR shape](../../../topics/solutions-architecture/05-adrs-and-stakeholder-communication.md#4-a-simple-adr-shape) — Which constraint and downside belong in the decision record?
3. **Work.** Draft an ADR and explain it aloud in 90 seconds, first for engineers, then in two sentences for Product. If interrupted, record the constraint that would change your decision.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit one decision, the alternative, two consequences, a degraded-mode behaviour and a signal that would trigger review.

## Hints and feedback

<details>
<summary>Hint</summary>

Protection of the final write can stay in inventory even if the storefront uses a separate read model.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

A derived read model can reduce query traffic if the team can enforce a freshness bound and show unknown availability when it cannot. Checkout still reserves against the source of truth. Live reads simplify freshness at the cost of sustained read load. Monitor update lag and revisit on sustained breaches or changing demand.

</details>
