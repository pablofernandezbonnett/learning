# Choosing a Cache Strategy

A cache avoids repeated work by keeping a copy of data near a read path. It
trades lower latency and origin load for staleness, invalidation work, and a
new failure mode. Decide what may be stale before choosing Redis, an
in-process cache, or an annotation.

## Start With the Business Read

For each candidate, answer:

1. Which system owns the authoritative value?
2. How old may the copy be, including after a write?
3. Who can change the value, and how will each cache entry be invalidated?
4. What happens on a miss or cache outage at peak traffic?
5. Does the key include every input and access scope that changes the result?

Example: product descriptions may tolerate a short delay; checkout stock
reservation must check the authoritative write path. A cached availability
hint can help browsing but cannot confirm the final reservation.

## Choose the Read and Write Flow

| Pattern | Flow | Cost to plan for |
| --- | --- | --- |
| Cache-aside | Application reads cache, loads from owner on miss, then stores a copy | Miss latency, invalidation, and a possible miss surge |
| Read-through | Cache layer loads from owner on miss | Loading and failure policy are hidden behind the cache layer |
| Write-through | Write path updates owner and cache | Two systems still need failure and ordering rules |
| Write-behind | Write path updates the cache and acknowledges the write before a worker persists it to the owner | The owner can lag, and a failed non-durable buffer can lose acknowledged writes |

Cache-aside is a practical starting point when the application owns the read
path. After an authoritative write commits, invalidate affected keys. A
time-to-live (TTL) expires entries after a bounded period and helps recover
from missed invalidations. Neither step makes the database and cache one
atomic transaction. A concurrent read can repopulate an old value during an
invalidation race; use versioned entries or a stronger read path when that
window is unacceptable.

Write-through can make recent writes visible sooner, but writing the database
and cache in one application flow does not guarantee they agree after a
crash. Read-through moves miss handling into a cache library or service; it
does not remove the need to define behavior when that layer fails.

### Write-Behind in Practice

Suppose a service records each user's latest activity timestamp. It updates
the cached value and records the pending write in a buffer. The request
returns once that work is accepted. A background worker can coalesce updates
for the same user and persist the newest timestamp in a batch. Reads from the
database can return an older timestamp while the worker catches up.

If acknowledged updates must survive a restart, record them durably before
acknowledging and remove them from the buffer only after the database commits.
Make replay safe. For this example, persist the greater of the stored and
incoming timestamps so a late retry cannot overwrite a newer value. Monitor
how old the oldest pending write is and bound the backlog so a database
outage cannot grow the buffer indefinitely. Keep writes that require an
immediate authoritative decision, such as stock reservations, on the
database write path.

## Keep a Miss From Becoming an Outage

A **stampede** happens when a popular entry expires and many callers rebuild
it at once. Choose how callers behave during a refresh and how many loaders
may run at the same time.

| Strategy | What callers do | Scope and tradeoff |
|---|---|---|
| Coalesce requests | Share the first caller's in-flight load for the key | An in-process implementation groups requests within one instance. Bound the wait and share failures with the waiting callers. |
| Use a shared lock | One instance acquires a short lease and reloads the value | After acquiring the lease, check the cache again. Other instances wait briefly or serve eligible stale data. |
| Serve stale while refreshing | Return an older value within a defined age limit and trigger one background refresh | Reads stay fast. Keep the value available until the stale-serving limit and define what happens if refresh fails. |
| Refresh early | Refresh a popular key while its current value is still fresh | Hits keep using the current value. Trigger once per key and spread refresh times to avoid synchronized load. |

With a shared lease, use a unique ownership token and release the lease only
if the token still matches. A slow loader can outlive its lease and overlap a
second loader. If late refreshes can overwrite newer data, guard publication
with a version check. Keep a global refresh limit as well as per-key
coordination, so cache outages or many distinct misses cannot overwhelm the
database.
[Redis lock guidance](https://redis.io/docs/latest/develop/clients/patterns/distributed-locks/)

### When Two Instances Refresh the Same Key

The menu has passed its freshness limit but can still be served stale.
Instance A starts the refresh. Instance B serves the cached menu while A
holds the lease. A slow database response can arrive after a newer refresh.

```mermaid
sequenceDiagram
    participant A as Instance A
    participant B as Instance B
    participant C as Shared cache
    participant D as Database
    A->>C: Acquire refresh lease and recheck menu
    A->>D: Load menu
    B->>C: Read stale menu and try to acquire lease
    C-->>B: Return stale menu and deny lease
    Note over B: Serve stale within the allowed window
    Note over A,C: A's lease expires before its load returns
    B->>C: On another read, acquire new lease and recheck menu
    B->>D: Load menu
    D-->>B: Return version 12
    B->>C: Publish version 12
    D-->>A: Return delayed version 11
    A->>C: Attempt to publish version 11
    C-->>A: Reject older version
```

The version comparison and cache update must be atomic. Lease expiry
allows recovery while the version check protects the entry from a late
write.

For a menu cached for five minutes, try an early refresh after four minutes
and allow stale reads for at most 30 more seconds. Keep the entry available
through the stale-serving window. This policy only selects a read path.
For either background refresh path, the caller must acquire the per-key
refresh slot before scheduling a load. For a hard miss, bound the wait and
origin load. Keep final stock and payment decisions on the authoritative path.

```java
import java.time.Duration;

enum CacheRead { FRESH, FRESH_AND_REFRESH, STALE_AND_REFRESH, MISS }

static CacheRead menuRead(Duration age) {
    if (age.compareTo(Duration.ofMinutes(4)) < 0) return CacheRead.FRESH;
    if (age.compareTo(Duration.ofMinutes(5)) < 0) return CacheRead.FRESH_AND_REFRESH;
    if (age.compareTo(Duration.ofSeconds(330)) < 0) return CacheRead.STALE_AND_REFRESH;
    return CacheRead.MISS;
}
```

```kotlin
import java.time.Duration

enum class CacheRead { FRESH, FRESH_AND_REFRESH, STALE_AND_REFRESH, MISS }

fun menuRead(age: Duration): CacheRead = when {
    age < Duration.ofMinutes(4) -> CacheRead.FRESH
    age < Duration.ofMinutes(5) -> CacheRead.FRESH_AND_REFRESH
    age < Duration.ofSeconds(330) -> CacheRead.STALE_AND_REFRESH
    else -> CacheRead.MISS
}
```

Under load, measure origin calls per hot key and check what happens when
the loader fails, a lease expires mid-refresh, or a wave of keys becomes
eligible for refresh together.

Cache keys must include normalized filters and the caller's authorized scope.
Otherwise a reused search result can expose one tenant's data to another.
Caching identical queries reduces repeated work; it does not replace request
limits or make unlimited concurrent connections cheap. See [capacity and load
shedding](../sre/05-capacity-planning-and-load-shedding.md).

## Pick the Cache Location

- An in-process cache avoids a network hop but each application instance has
  its own copy. Invalidation across instances needs a plan.
- A shared cache lets instances reuse entries but adds a network dependency
  and shared capacity limit.
- An HTTP cache reuses responses in clients or intermediaries. Its headers,
  validation, and private/public scope are covered in [HTTP caching](../api/09-http-caching-etag-and-compression.md).

For Spring annotations and Redis configuration, see [Spring caching and
Redis](../spring-boot/12-caching-and-redis.md). For distributing keys across
cache nodes, see [consistent hashing and hash slots](./10-consistent-hashing.md).

### Follow a Product Page Through the Web Stack

| Layer | What a hit reuses | What governs freshness or reuse |
| --- | --- | --- |
| UI memoization | A computed value, such as sorted variants | Input values or dependencies change. |
| Client data cache | Previously fetched product data keyed by query | Staleness policy and invalidation after a mutation. Cached data can be shown during revalidation. |
| Service worker cache | A stored response or offline page | The worker's fetch and update policy. A cached product page can load with no connection. |
| Browser HTTP cache | A response in the browser's HTTP cache | HTTP freshness and validators. A fresh response may be reused locally. Revalidation with an ETag still requires a request. |
| CDN cache | A shared response near the reader | Cache key, sharing policy, freshness, and purge. |
| Origin-side response cache | Generated HTML or an API response at the reverse proxy or server | Cache key and application or HTTP policy. A hit can skip rendering. |
| Server data cache | An object or query result in process or in a store such as Redis | Data key, TTL, and invalidation policy. A hit can skip a database query. |
| Database buffer cache | Data or index pages in memory | The storage engine manages reuse and eviction. The query still executes. |

These are possible reuse points along a read. Pick the one that avoids
expensive work within the freshness and access rules. For a personalized
checkout response, check the user scope before allowing any shared cache to
serve it. A cached product page may display inventory, but the booking
decision still belongs to the [atomic database write](../databases/02-database-locks-and-concurrency.md#make-the-final-claim-atomic).

## Decision Rule

Cache repeated reads only when their staleness and access scope are explicit.
Keep final business writes with their owner, bound miss traffic, and test
invalidation races and cache failure before relying on the latency gain.
