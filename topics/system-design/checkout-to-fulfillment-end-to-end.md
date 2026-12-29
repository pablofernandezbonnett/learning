# Checkout to Fulfillment: One Complete System Design

This case applies the [general design method](./00-general-system-design-method.md)
to a purchase. The reusable task is to find the promise, its owner, and the
failure paths before choosing components. Checkout makes those questions
concrete because money, limited stock, and physical delivery can disagree.

## 1. Define the Promise

A customer submits a cart and eventually learns whether an order was accepted.
The first response may be `PENDING` if a payment or stock result is unknown.
For this example, protect these rules:

- One purchase intent cannot create two accepted orders or duplicate payment effects.
- A confirmed order has the required payment outcome and a valid stock commitment.
- Limited stock is not promised to two orders at once.
- The customer and support can inspect the same durable order state.

Set product-specific targets too: acceptable checkout latency, how long an
order may remain pending, recovery time for stuck work, expected peak writes,
and the cost of rejecting a sale versus overselling. Those targets decide
whether confirmation can wait in the request or must finish later.

## 2. Name the Owners and Boundaries

| Fact or decision | Owner in this example | Boundary question |
| --- | --- | --- |
| Buyer and cart access | Checkout API | May this actor submit this cart? |
| Final price and terms | Pricing | What offer is valid for this buyer now? |
| Order state | Orders | What was accepted, and what remains pending? |
| Sellable stock | Inventory | Can this quantity be reserved without overselling? |
| Payment outcome | Payment integration | What did the provider actually do? |
| Pick and dispatch progress | Fulfillment | What physical work has completed? |

These are logical responsibilities, not a requirement for six services. A
modular application can own several of them in one database; an external
payment provider still sits outside its transaction. If owners are split,
each keeps its own final write decision. See [service boundaries](../architecture/01-monolith-vs-microservices.md).

## 3. Define the API and Trust Boundary

An example write contract is `POST /checkout/confirm` with a cart reference
and a stable idempotency key. The server verifies the actor's access to the
cart, recalculates the authoritative price, and checks that the requested
terms are still valid. A client-supplied total or order status is not a source
of truth.

Claim the idempotency key **atomically** with a unique constraint, scoped to
the actor or purchase context. Store a request fingerprint and the resulting
order or operation ID. A retry with the same key and payload returns the same
operation; the same key with different payload is a conflict. This prevents
two concurrent requests from both passing a read-before-write check. Use a
stable operation ID for provider calls as well, where the provider supports
idempotent requests. See [API write semantics](../api/01-api-design.md) and
[transaction-safe idempotency](../databases/01-idempotency-and-transaction-safety.md).

The response describes the durable state: confirmed, rejected, or pending.
Provide a way to read the order later. Authenticate provider callbacks,
deduplicate their deliveries, authorize order reads, limit abusive requests,
and avoid storing raw card details or logging secrets. See [webhooks](../api/03-webhooks-basics.md).

## 4. Trace One Purchase

The sequence of stock reservation and payment authorization depends on the
product's cost of holding stock or authorizing funds. This example does not
assume that both can commit in one transaction:

1. In a local transaction, claim the request key and create a `PENDING` order
   with the accepted price and a payment-attempt record.
2. Ask Inventory to reserve stock with a stable reservation ID. Inventory
   performs a guarded write against its sellable quantity. A browse cache may
   show recent availability, but it cannot make this final decision.
3. Ask the payment provider to authorize with a stable attempt ID. Do not
   hold the local database transaction open across this network call.
4. Record each known outcome. Confirm the order only when the required
   payment and stock outcomes are known. If either result is unknown, keep a
   pending state and reconcile it; a timeout is not proof of failure.
5. If a required step clearly fails, release the stock hold or void the
   authorization as appropriate. Track compensation until it succeeds or
   someone resolves it.
6. Commit the confirmed order state with an outbox record in the same local
   transaction. A worker publishes the fulfillment request after commit.

Here, **idempotency** makes repeated commands safe; an **outbox** closes the
gap between a local commit and publishing follow-up work; **compensation**
reverses a completed business step when a later step cannot finish. None
turns the provider and local database into one transaction. See
[cross-service workflow recovery](../architecture/03-distributed-transactions-and-events.md).

## 5. Follow the States, Including Failure

| Observation | Order behavior | Recovery |
| --- | --- | --- |
| Stock unavailable | Reject the purchase | Do not authorize payment, or void an authorization already made. |
| Provider clearly declines | Do not confirm the order | Release the reservation. |
| Provider times out | Stay pending | Query or reconcile using the stable attempt ID before retrying. |
| Duplicate request or callback | Return or preserve the recorded outcome | Do not repeat order, stock, or money effects. |
| Order confirmed; event not published | Keep the confirmed order | Retry the outbox relay; consumers tolerate duplicate events. |
| Warehouse cannot pick | Show a fulfillment exception | Reroute, backorder, substitute, or cancel according to policy. |

The precise names of order, payment, and reservation states may differ. Keep
their transitions explicit and test forbidden moves: for example, a late
`payment declined` callback must not silently undo a confirmed order. If an
external result conflicts with local state, investigate and reconcile it.

Fulfillment acknowledges work and reports pick, pack, dispatch, and exception
progress asynchronously. A repeated work command must not cause a second
physical pick. See [inventory and fulfillment](../architecture/15-retail-inventory-and-fulfillment-systems.md)
for the stock and warehouse decisions.

### Exercise: Authorization Arrives After the Stock Hold Expires

The payment authorization times out at `10:00:20`. The inventory hold expires
at `10:01:00`, and a verified success webhook arrives at `10:01:10`. Another
customer may already have reserved the released units. Assume authorization
and capture are separate, and that checkout does not automatically start a
new reservation after the original hold expires.

What can Orders promise at each point? Who wins if the expiry worker and the
authorization path try to act on the same reservation concurrently?

**Reference resolution.** At the timeout, keep the order `PENDING` and retain
the payment-attempt ID. When authorization is verified, ask Inventory to
convert the hold to a stock commitment before confirming the order. Inventory
atomically converts only an unexpired hold for that order, using its clock.
The expiry path releases only holds that are still held and have reached
their deadline. If conversion won before expiry, the commitment survives the
expiry job. A repeated conversion for the same reservation returns that
recorded outcome. If the conversion call times out, reconcile its result by
reservation ID before confirming or compensating.

In this timeline the hold has expired without conversion. Record the late
authorization, reject the order for lost stock, and persist a pending void
for that authorization in the same transaction as the rejection. No
fulfillment request is published. A worker retries the void with one stable
operation ID and reconciles an unknown result with the provider. If the worker
crashes after the void, the persisted pending operation gives recovery enough
information to resume without starting a new money operation. Duplicate
webhooks resolve to the same payment attempt and the same pending or completed
void. Keep unresolved voids visible to support until the authorization is
released or the case is resolved with the provider.

## 6. Add Reads, Capacity, and Operation

Order history, support screens, and fulfillment queues can start as ordinary
database queries. Add projections when their query shape or load justifies
them; they may lag behind the order write path. Keep the final order decision
with its owner rather than letting a dashboard copy decide it.

Under a sale spike, measure checkout admission, inventory write contention,
payment-provider limits, database latency, and worker backlog. Scale the
browse path separately from the guarded reservation path. Bound retries and
queue growth so a slow dependency does not turn into unbounded work.

Observe pending orders by age, payment outcomes unknown to the local system,
reservation failures, failed compensations, outbox age, and fulfillment
exceptions. Give operators a way to inspect a purchase by stable IDs and
repair a stuck case without issuing a second charge.

## Exercise with a Peak and a Zone Failure

A sale sends 300 checkout attempts per second at peak. Assume one provider
authorization per admitted attempt, so a provider limit of 250 per second
also caps the sustainable checkout rate in this scenario. Three zones each
have measured API capacity of 160 attempts per second. The zones are
**fault domains** because losing one can take down all its instances at once.
The design target is to absorb the peak after losing any one zone, with
capacity at least 25% above peak demand. At a stable 300 admitted attempts
per second, assume a checkout spends 150 ms on average in the API path.

Estimate average in-flight work. Then compare peak demand with provider
capacity and with surviving API capacity. Draw the request path and mark
which dependencies remain shared after traffic moves off a failed zone.
Decide how to protect checkout until the design can meet its target.

**Check your reasoning.** At steady state, rate times average time gives
about 45 in-flight attempts in the API path. Measure bursts and tail latency
before setting a concurrency cap. Losing a zone leaves API capacity of 320
per second, below the target of 375. With equal zones, each must handle at
least 188 per second for the surviving pair to exceed that target. The
provider limit of 250 is already below peak, so adding API capacity alone
leaves work unfinished. Bound admission or use a bounded pending workflow
if the product can wait, and include time to clear the backlog in the plan.

Check that routing can avoid a failed zone and that order storage, payment
access, and messaging still work at the required rate after the move. Three
API zones can still depend on one shared point of failure. Verify the design
with a representative peak and a zone-loss rehearsal. See
[capacity planning](../sre/05-capacity-planning-and-load-shedding.md).

### Variant With Provisioning Unavailable

The payment provider raises its limit to 400 authorizations per second.
During a sale, one zone goes down and the provisioning API stops creating
instances. The load balancer can still send traffic to healthy instances
using its existing configuration. The two surviving zones stay at 160
attempts per second each. Assume order storage and the other dependencies
can handle the target load.

Can checkout handle 300 attempts per second with the required 25% margin?
What happens if traffic briefly jumps to 360? Decide what to provision before
the sale and what you would measure when repeating the failure.

**Check your reasoning.** The surviving API capacity of 320 handles the
stated peak of 300 with 20 attempts per second to spare. It misses the
375 target. During a sustained interval at 360, at least 40 attempts per
second exceed even the measured API capacity. Use an admission limit to
keep latency bounded and either reject excess attempts promptly or queue
them within a tested bound if the product permits waiting. To meet the
original target immediately after losing one zone, have at least 188
attempts per second of tested capacity ready in each of three equal zones
before the sale. That buys headroom at the cost of running spare capacity.

Repeat the test while preventing new instances from starting. Verify that
the load balancer routes around the lost zone and measure checkout success,
tail latency, and rejected attempts. Check that the workload meets those
targets using the capacity already running. See the
[cloud request and management paths](../cloud/01-cloud-basics.md#follow-a-request-and-a-configuration-change).

## Exercise: Contain a Checkout Failure with Cells

The goal is to keep some merchants selling when checkout fails for others.
A **cell** is an independently operated copy of a workload that serves a
subset of traffic. Here, a shared router uses a trusted merchant ID to send
each checkout to its assigned cell. Each cart belongs to one merchant, and
each cell owns its merchants' orders, sellable stock, payment-attempt records,
and workflow queues. All three cells use the same external payment provider
and share its account-level request quota.

A new payment adapter is deployed to cell B. Authorization calls start timing
out after reaching the provider. Cells A and C still run the earlier release.

1. Which merchants see failed or pending checkouts? Where should a customer
   retry if the original checkout timed out?
2. How could retries in cell B affect merchants in cells A and C? What
   controls and measurements would show that the failure is contained?
3. After rolling back cell B, how do you recover purchases whose payment
   outcome is still unknown?

**Check your reasoning.** The faulty release directly affects merchants in
B. Route retries to B with the original idempotency key. A and C lack the
authoritative order, stock, and payment-attempt state for those purchases.
Sending a retry there could start a second order or authorization. After
rollback, reconcile pending attempts with the provider using their stable
attempt IDs. Confirm only when payment and a valid stock commitment are both
known. If a late authorization arrives after stock has been released, void
it using the [earlier exercise's recovery path](#exercise-authorization-arrives-after-the-stock-hold-expires).

Retries in B can consume the shared provider quota and cause throttling in
A and C. Bound retries and cap provider traffic per cell within that quota.
During a rehearsal, verify that A and C still meet their checkout success and
latency targets while B degrades. Track pending-order age and provider
throttling by cell, along with total quota usage. The shared router also
remains a failure point that can affect all merchants.

Cells add separate capacity, data ownership, and rollout work. Start with
bounded retries and concurrency limits for dependency overload. Consider
cells when the business needs a tighter limit on how many merchants a bad
release or overloaded workload can affect. See [resiliency patterns](../architecture/02-resiliency-patterns.md),
[capacity planning](../sre/05-capacity-planning-and-load-shedding.md), and
[cross-service workflow recovery](../architecture/03-distributed-transactions-and-events.md).

## What Transfers to Other Systems

The same method applies to booking a seat, allocating a scarce resource, or
starting a long-running job: name the promise, assign the final decision
owner, make retries safe, represent unknown outcomes honestly, and track work
that continues after the first response.
