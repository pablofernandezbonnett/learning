# Safe Deployments Without Planned Interruption

Keeping traffic available during a release requires compatible old and new
behavior while versions overlap, enough capacity, useful health checks, and a
way to stop a bad rollout. A rolling deployment alone does not guarantee
zero user impact.

## Choose a Rollout Shape

| Shape | How it works | Main cost or risk |
| --- | --- | --- |
| Rolling | Replace instances gradually while both versions serve traffic. | Mixed-version compatibility and slower rollback. |
| Canary | Send a small portion of real traffic to the new version, then expand. | Needs reliable comparison signals and traffic control. |
| Blue/green | Prepare a separate new environment and switch traffic. | Extra capacity and a shared-data compatibility problem. |

Start with a rolling update when overlapping versions are safe and the
platform has spare capacity. Use a canary when limiting blast radius and
observing business outcomes is worth the added routing work. Blue/green can
make traffic switching simpler, but it does not make shared database changes
reversible or guarantee instantaneous recovery.

Before rollout, decide which signal stops promotion: request failure,
latency, and a user journey such as completed checkout may all matter.
Test the rollback path, not only the forward deployment.

## Make Contracts Survive Version Overlap

During a rollout, old and new application instances may use the same API,
events, and database. A client may also keep an older version much longer
than a server rollout lasts. Prefer additive changes until consumers have
moved; do not rename a field or change its meaning in one step.

For a database column replacement:

1. **Expand:** add the new nullable column or table without removing the old.
2. **Bridge:** deploy code that can read both shapes and writes the values
   needed by still-running versions.
3. **Backfill:** copy historical data in bounded batches and verify counts
   and correctness.
4. **Switch:** move reads to the new shape after data and consumers are ready.
5. **Contract:** stop old writes, then remove the old shape only after old
   versions and the rollback window are gone.

The exact bridge depends on who writes the data and whether concurrent writes
can race with backfill. Test mixed-version behavior with representative data.
A migration tool makes changes repeatable; it does not make an incompatible
schema change safe by itself.

## Readiness, Shutdown, and Capacity

**Readiness** answers whether an instance can receive new traffic.
**Liveness** answers whether the process is stuck badly enough that restarting
it could help. A short failure of a shared dependency can call for temporary
degradation or removal from routing. Restarting healthy processes during
that failure can make recovery slower.

During shutdown, remove the instance from routing, account for the time it
takes that change to reach the routers, then drain work already accepted
within a defined grace period. Keep enough ready instances to cover the load
while others are starting or leaving.

### Exercise with an In-Flight Checkout

A new instance starts while the old instance is processing a checkout. It
takes up to two seconds for routing changes to propagate. Payment finishes
at the provider, but the old instance shuts down before replying. Sketch the
rollout and name what happens when the buyer retries. Repeat the sketch for a
brief outage of the payment provider during the rollout.

**Check your reasoning.** Wait for the replacement to be ready and verify
spare capacity before removing the old instance from traffic. Allow for the
routing delay within the drain budget, and let already accepted requests
finish where possible. The retry uses the original request identity. Read
the durable order and reconcile the original payment attempt if its outcome
is unknown. A brief provider outage alone is a poor reason to restart every
checkout process. Check the user-facing completion rate before continuing
the rollout.

See [Kubernetes basics](./04-kubernetes-crash-course.md) for one platform's
readiness and rollout mechanics.

## Release Check

- Can old and new code both use the current contracts and database?
- Is the new version ready before it receives traffic?
- Which user-facing signal stops the rollout?
- Can we roll back the application without rolling back shared data?
- What happens to in-flight requests and background work?

For ongoing service targets and incident response, see
[reliability and operations](../sre/README.md).
