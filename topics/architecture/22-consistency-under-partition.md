# Consistency When Replicas Lose Contact

Two regions sell from the same stock. If they lose contact, each can still
receive requests, but one can no longer tell whether the other sold the last
unit. Decide what each operation promises before deciding what each region
does during the outage.

## Choose the Guarantee by Operation

| Guarantee | What the caller can rely on | Example |
| --- | --- | --- |
| Linearizability | Each operation appears to take effect at one instant between request and response. A read that starts after a write completes reflects that write or a later one. | An authoritative stock read must reflect a completed reservation. |
| Read-your-writes | A caller can see their own completed change on a subsequent read. Other callers may still see older data. | A buyer can open their new order from its confirmation page. |
| Eventual consistency | If updates stop and replicas can exchange and reconcile them, they converge. The guarantee alone gives no deadline for convergence. | A regional catalog view can lag and catch up after replication resumes. |

Use the freshness and correctness promise of the operation. A catalog hint
can tolerate stale data with a defined fallback. A confirmed reservation needs
an authoritative claim that enforces the stock rule.

## What CAP Says During a Partition

A **network partition** separates replicas that can still serve requests
locally but cannot exchange the messages needed to coordinate. In the CAP
theorem, consistency is linearizability, and availability requires each
operation received by a non-failing node to complete with a valid response.
For a replicated read/write object, arbitrary message loss prevents a
guarantee of both. A response that says the requested operation is unavailable
can serve the API contract while giving up availability in the theorem's
sense. See [Gilbert and Lynch's CAP paper](https://www.cs.princeton.edu/courses/archive/fall22/cos418/papers/cap.pdf).

## Exercise with One Unit and Two Regions

East owns the only unit of a product. West has a replicated copy from before
the partition. East confirms a sale. Ask West for a catalog page, then try a
reservation there. Decide what each request returns and what West checks
before resuming normal service.

**Check your reasoning.** West may show a stale catalog hint if the product
contract permits it. West cannot safely confirm against its old copy. Route
the reservation only if the authoritative owner can be reached, or return a
temporary failure. If the API accepts a durable pending request, tell the
buyer that stock remains unconfirmed. After reconnection, catch up the view
and process pending requests through the authoritative claim using stable
request identities. Separately allocated regional stock can support local
confirmation during a partition, within each region's preassigned allowance.

See [database scaling](../databases/05-database-scaling.md) for replica lag
and [database locks and concurrency](../databases/02-database-locks-and-concurrency.md)
for the authoritative claim.
