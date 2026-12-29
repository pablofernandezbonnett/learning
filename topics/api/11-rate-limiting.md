# Rate Limiting and Burst Control

One client can send enough requests to consume capacity needed by everyone
else. A rate limit decides how much work to admit for a key over time. Pick
the operation, who shares the limit, and how much short-term burst the system
can absorb before choosing an algorithm.

## Define the Policy

- **Scope.** Limit an expensive operation separately when its cost differs
  from ordinary reads. For example, link creation uses database writes while
  redirects may be served from a cache.
- **Key.** Use an account or tenant for a quota that follows that identity.
  An IP address can be a starting point for anonymous traffic. People behind
  the same public IP share its allowance.
- **Action.** Reject excess work with `429 Too Many Requests` for a caller
  limit. Include `Retry-After` when the system can give useful guidance.
  Delaying requests can smooth a burst when the operation can wait. Bound the
  queue and the wait so delayed work fits the caller's deadline.

A rate limit bounds admissions over time. Also bound work already in flight
when each request can hold a worker or connection for a long time. See
[capacity and load shedding](../sre/05-capacity-planning-and-load-shedding.md).

## Choose the Burst Behavior

| Algorithm | How it admits work | When to use it |
| --- | --- | --- |
| Fixed window | Count requests in aligned intervals, such as each clock minute. Reset at the boundary. | Simple quotas where two bursts on either side of a reset are acceptable. |
| Sliding window | Count admissions in the trailing interval up to the current decision. An exact timestamp log retains each admission for that interval. | A ceiling that must hold across window boundaries. Exact counting costs more state per active key. |
| Token bucket | Refill tokens at a steady rate up to a maximum. Spend a token per admitted request. | A sustained rate with an explicit instant burst allowance. Capacity and refill rate are separate decisions. |
| Leaky bucket as a shaping queue | Enqueue arrivals up to a bound and release work at a steady pace. Reject when full or when the wait would exceed the deadline. | A downstream dependency needs smooth arrivals, and callers can tolerate bounded waiting. |

A fixed window of 10 per minute can admit 10 requests just before the reset
and 10 just after it. An exact sliding window of 10 admits at most 10 in the
trailing minute. A token bucket with 20 available tokens can admit 20 at once
by design. A shaping queue can accept a burst into the queue while spacing
out when that work reaches the dependency.

## Apply the Same Quota Across Replicas

If any replica can serve a request for the same key, independent buckets
give that key multiple allowances. For a strict quota, send decisions for a
key to one authoritative owner or use shared state with an atomic decision
and update. When two requests race for one token, that owner admits one.

Shared state adds latency and another dependency. Decide what happens if
the owner is unreachable or the result is uncertain. During an outage,
rejecting protects a hard quota at the cost of availability. A conservative
local allowance can keep an operation available when bounded overshoot is
acceptable. If a hard global quota is required, any local allowance must
come from a budget already reserved for that replica.

Compare admitted and rejected requests, limiter latency and errors, and
downstream saturation. Those signals help distinguish a quota that is too
tight from a dependency that still receives more work than it can handle.
Practise with the [URL shortener exercise](../../labs/system-design-exercises/url-shortener.md#compare-rate-limits-across-two-replicas).
