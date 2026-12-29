# Disaster Recovery for Backend Services

A database may be reachable and still contain damaged data after a faulty
write. A replica can carry the same damage. Recovery means restoring usable
service and establishing which business records are still trustworthy.
Start with one critical user journey and one failure scenario.

## Set Two Objectives

| Objective | What it bounds | Example for checkout |
| --- | --- | --- |
| Recovery point objective (RPO) | The maximum acceptable data-loss window, measured back from the disruption to the latest consistent recovery point. | A five-minute RPO after a disruption at 10:00 requires a usable recovery point at 09:55 or later. |
| Recovery time objective (RTO) | The maximum acceptable time from disruption until the agreed service capability is restored. | A 30-minute RTO means customers can safely place new orders by 10:30. |

Define what counts as recovered before an incident. For checkout, that can
mean accepting a new order, retrieving its state, and avoiding duplicate
charges. Other capabilities, such as rebuilding reports, can have their own
targets. Measure restoration time from the interruption, including detection
and validation. See [disaster recovery objectives](https://docs.aws.amazon.com/wellarchitected/latest/reliability-pillar/disaster-recovery-dr-objectives.html).

## Choose a Recovery Strategy

| Failure | Recovery option | What to verify |
| --- | --- | --- |
| Primary host or site is unavailable | Fail over to a standby, an alternate copy able to take traffic. | Check replication lag, available capacity, and that only one side accepts writes after the switch. |
| Bad writes were copied to replicas | Restore a known-good backup or use point-in-time recovery to replay recorded changes only up to a chosen time before corruption. | Check that the point is clean and identify valid changes lost after it. |
| Recovery infrastructure or credentials are missing | Recreate the environment from repeatable configuration and restore into it. | Include provisioning time, secrets, access, and dependency checks in the drill. |

Start with a restore you can rehearse end to end. Keep a recoverable copy
outside the failure scope you are planning for. For example, a copy accessible
only through the failed environment may also be unavailable. If measured
restore time misses the target for infrastructure loss, consider a standby.
Keep a separate recovery path for logical corruption.

## Rehearse the Full Recovery

```mermaid
flowchart LR
    A[Record outage onset] --> B[Stop affected writes and jobs]
    B --> C[Select a known-good recovery point]
    C --> D[Restore in an isolated environment]
    D --> E[Verify data and reconcile external effects]
    E --> F[Switch traffic and verify checkout]
    F --> G[Record recovery results]
```

Check representative data and the business rules the service enforces. A
payment or shipped order may still exist outside the restored database. Match
those effects using stable order and payment identifiers before replaying
work that can charge or ship again. Confirm how consumers and jobs resume,
then run a checkout check through the same path users take. For periodic
restoration checks, see [verify backup integrity and processes](https://docs.aws.amazon.com/wellarchitected/latest/framework/rel09-bp04.html).

## Exercise — Recover Checkout After a Faulty Write

Checkout stops at 10:00 after a faulty write that has reached the standby.
The recovery objectives are five minutes of data loss and 30 minutes of
interruption. The latest verified clean recovery point is 09:56. The
payment provider shows a charge for an order confirmed at 09:58.

| Time | Drill observation |
| --- | --- |
| 10:04 | The operator identifies the affected write and pauses checkout and its jobs. |
| 10:19 | The database has been restored in an isolated environment. |
| 10:26 | The team finishes checking restored data and accounts for the external charge. |
| 10:32 | Traffic returns and a representative checkout succeeds. |

Walk the flow. Decide which records you would compare for the 09:58 order
and how you would keep the old environment from resuming writes. Calculate
both observed recovery measures and choose one change to test at the next
drill.

**Check your reasoning.** The clean recovery point leaves a four-minute
data-loss window and meets the RPO. Establish the 09:58 order's state using
its stable identifiers and the provider's records. Reconcile or escalate the
charge before allowing any replay that could duplicate it. The service takes
32 minutes to recover and misses the RTO by two minutes. Use the recorded
stages to choose which step to shorten, then repeat the drill and verify
the same checkout and data checks.

## Failover Exercise With Shared Operator Sign-In

At 10:00 the primary region stops serving checkout. The standby in a second
region has capacity and a consistent copy of orders, stock, and payment
attempts through 09:56. Replication stops with the outage. During the same
incident, the identity provider that operators use to sign in is unavailable.
The standby is reachable, but the on-call team cannot sign in to promote it
or redirect checkout. Separate regions protect against a regional outage.
A shared dependency can still block both paths to service. This is a
**common-cause failure** in the recovery design. One identity outage blocks
both promotion and the traffic switch.

This fictional checkout has a **30-minute RTO** and a **five-minute RPO**.
Recovery means customers can safely place and retrieve orders again. Each
confirmed order needs a valid stock reservation and a verified payment.
The payment provider remains reachable. It lists a charge at 09:58 with an
order reference and payment attempt ID that are absent from the standby.

```mermaid
flowchart LR
    Buyer[Customer] --> Route[Traffic router]
    Route -->|Checkout in normal operation| Primary[Primary checkout]
    Route -->|Checkout after traffic switch| Standby[Standby checkout]
    Primary --> PrimaryDB[(Primary order and stock database)]
    PrimaryDB -->|Last replicated data through 09:56| StandbyDB[(Standby database)]
    Standby --> StandbyDB
    Buyer -->|Browse during the outage| Catalog[Independent read-only catalog]
    Operator[On-call operator] --> Identity[Shared operator identity provider]
    Identity -->|Required to change checkout routing| Route
    Identity -->|Required to promote standby for writes| StandbyDB
```

The catalog is already served independently from a published snapshot of
product descriptions and images. The snapshot has no live stock. It stays
reachable throughout the drill. In the initial design, operator sign-in
returns at 10:42 and a customer-path checkout test succeeds at 10:53.

### Work Through the Incident

1. Decide what customers can still do. Write the message you would show in
   the catalog and the response you would give to a checkout retry.
2. Mark what the on-call team must be able to reach to isolate the old
   writer, inspect the standby, check payments, and switch traffic. Which
   steps would a second cloud solve if it used the same operator sign-in?
3. Decide what to do with the 09:58 charge before reopening checkout. What
   evidence would let you confirm the order or reverse the charge safely?
4. Calculate the observed recovery time and data-loss window. Pick one
   change and define a drill that shows whether it meets both targets.

### A Worked Recovery

Keep browsing open and show “You can browse products. Checkout is temporarily
unavailable.” Suppress live availability and delivery promises that depend
on checkout. Reject new checkout attempts with a temporary-unavailable
response. For a retry after an interrupted submission, tell the customer the
previous outcome is unknown. When checkout resumes, look up the original
attempt by its stable ID or reuse its original idempotency key, which identifies
the same operation across retries.

Start with the existing **active-passive** setup. One region accepts writes
and the standby takes over only after the team isolates the old writer.
Rehearse a preconfigured emergency access path that works without the
shared sign-in provider. Limit it to recovery operations, record its use,
and verify that it provides access to each step below. If the team cannot
prove that the primary API and its
background workers have lost access to writes, keep checkout paused. A
primary that returns mid-recovery could otherwise accept orders at the same
time as the standby.

```mermaid
flowchart TD
    Access[Use rehearsed emergency access] --> Fence[Block primary API and workers from writing]
    Fence --> Check{Can the team prove write isolation?}
    Check -->|No| Browse[Keep checkout paused and catalog open]
    Check -->|Yes| Reconcile[Validate standby data and reconcile payments]
    Reconcile --> Verified{Do data and payment checks pass?}
    Verified -->|No| Browse
    Verified -->|Yes| Switch[Enable standby writes and switch checkout traffic]
    Switch --> Test[Verify order creation and lookup through customer routing]
```

Look up the 09:58 charge using its order reference and payment attempt ID.
Compare it with durable order and reservation records and with any fulfillment
already started. Recover the order only if you can verify the original order
and its stock commitment. If the order cannot be reconstructed and you can
establish that fulfillment did not occur, reverse the charge through the
payment provider and record the outcome under the original attempt ID. Keep
ambiguous cases paused for review. A payment record alone cannot tell you
what stock was committed. Before reopening, restore the link between the
original order and payment attempt IDs wherever you can verify it. Keep
affected retries blocked when you cannot establish whether they already
charged the customer. If you cannot identify the affected requests, keep
checkout paused. In a controlled checkout, verify that repeating the same
request creates one order and one charge.

The initial drill takes **53 minutes** (10:00 to 10:53), missing the RTO by
23 minutes. The 09:56 recovery point leaves a **four-minute data-loss window**
(09:56 to 10:00), within the RPO. That window describes the standby's data.
The 09:58 charge still requires reconciliation because it survived in
another system.

Run the drill again with both the primary and shared sign-in unavailable.
Suppose the operator proves write isolation at 10:08, completes verification
and reconciliation at 10:21, and passes the customer-path test at 10:27.
That run meets the 30-minute RTO. With the same verified recovery point, it
also meets the five-minute RPO. Record the actual timestamps and evidence in
a real rehearsal. When the old region returns, keep its writes blocked until
it has caught up with the new primary and any switch back has been tested.

A standby in another cloud is worth comparing if the outage you need to
survive would also take down your second region. For either design, test who
can sign in, how traffic moves, where credentials come from, and how data
and payments are recovered. If neither environment can safely commit an
order, the independent catalog is the available service until recovery.

See the [checkout to fulfillment case](../system-design/checkout-to-fulfillment-end-to-end.md#exercise-contain-a-checkout-failure-with-cells)
for another shared dependency that survives a change in deployment topology.
