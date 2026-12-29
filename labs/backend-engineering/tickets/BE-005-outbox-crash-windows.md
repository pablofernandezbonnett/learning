# BE-005 · Keep order events recoverable after commit

Technical spike · Reliable publication · Deepen · 25–40 minutes

## Request

Fulfillment occasionally misses an order after checkout restarts. Compare two publication designs by stepping through crash windows.

## Starting point

Checkout commits order 501 to PostgreSQL, then publishes event `e-42` to a broker. The broker can redeliver. Fulfillment must create at most one shipment per order. In the proposed outbox design, the relay marks a row sent after the broker confirms receipt.

## Learning and work steps

1. **Recall.** Where can a crash leave committed state without a published event?
2. **Read · 5 min.** [Publish a committed change reliably](../../../topics/architecture/03-distributed-transactions-and-events.md#publish-a-committed-change-reliably) — Which step becomes recoverable when it shares the order transaction?
3. **Work.** Simulate direct publish and outbox on paper. Stop the process once after the order commit and once after broker confirmation but before the relay records success. Track durable records before and after restart. If interrupted, finish one crash window.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a four-row comparison of design, crash window, restart action and fulfillment effect. Specify the identity used to prevent duplicate shipment creation.

## Hints and feedback

<details>
<summary>Hint</summary>

Record what survives the crash on each side of the network.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Direct publish loses the event if the service stops immediately after commit and has no recovery record. Outbox keeps the event available to relay. If acknowledgement arrives before relay state is saved, republishing can duplicate the event. Fulfillment needs a durable dedupe or unique shipment rule enforced with the shipment write.

</details>
