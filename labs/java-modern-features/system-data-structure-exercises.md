# Choosing Data Structures for System Design in Java 25

For each case, identify the frequent operation, the guarantee callers
need, and the tradeoff that would make you switch structures. Use the
[worked diagrams and examples](../../topics/java/10-data-structures-for-system-design.md)
if you need a starting point. Try the cases below before opening the
solutions.

Run the reference implementations and their checks with JDK 25 LTS
from the repository root.

```bash
java --source 25 labs/java-modern-features/SystemDataStructureSolutions.java
```

## 1. Find services affected by a dependency change

A release dashboard repeatedly asks which services depend directly or
indirectly on a changed service. The catalog stores edges from each
consumer to its dependencies. Several queries use the same catalog
snapshot.

| Consumer | Depends on |
| --- | --- |
| Checkout | Pricing |
| Reports | Pricing |
| Web | Checkout, Reports |
| Audit | Web |
| Pricing | Audit |

Return the affected services once each. Exclude the changed service,
including when a cycle leads back to it. Order is unspecified. Changing
Pricing should return Checkout, Reports, Web, and Audit. Searching for a
service with no dependents should give an empty result.

Which lookup would you precompute? When would scanning the input once
per query be adequate?

<details>
<summary>Solution and justification</summary>

Build a reverse adjacency index, a map from each dependency to its
direct consumers. Traverse from the changed service with an
`ArrayDeque` as a FIFO queue. A `HashSet` marks a service as soon as
you discover it. Web is reachable through both Checkout and Reports,
and the cycle returns to Pricing. The visited set prevents both from
being queued again. Remove Pricing from the result after traversal.

Building the index reads the whole snapshot once and stores one reverse
entry per edge. Each later query follows only the reachable services and
edges. For a single query on a small catalog, scanning the source edges
can be adequate. If the catalog changes, rebuild or update the reverse
index as part of publishing the next snapshot.
[Runnable solution](./SystemDataStructureSolutions.java)

</details>

## 2. Suggest catalog names by prefix

A catalog gets repeated autocomplete requests against the same dictionary.
Index `cart`, `camera`, `case`, `cam`, `cable`, `dog`, and `camera`
again. Inputs are lowercase ASCII. Return at most the requested limit
in alphabetical order. A duplicate insertion counts as one term. The exact
prefix is eligible if it was inserted. Zero is a valid limit and returns
an empty list. An empty prefix searches the whole dictionary.

| Request | Expected result |
| --- | --- |
| `ca`, limit 3 | `[cable, cam, camera]` |
| `cam`, limit 5 | `[cam, camera]` |
| `cat`, limit 3 | `[]` |
| Empty prefix, limit 1 | `[cable]` |

What keeps the query from scanning unrelated names? When would you choose
a sorted array instead?

<details>
<summary>Solution and justification</summary>

Index the terms in a trie. Walk down the prefix path first. If the path
exists, visit the subtree in alphabetical order and stop as soon as the
limit is reached. A terminal flag makes `cam` a result in its own right.
Emit a terminal before its descendants so `cam` precedes `camera`.
Store children in a `TreeMap<Character, Node>` to visit them in order.
Insertion repeats only set the terminal flag again.

The index shares prefixes and gives you a bounded output walk, with
memory and update costs for nodes and their ordered children. The limit
caps results, while sparse matches may still require visiting multiple
nodes. For a mostly static dictionary, a sorted array and binary search
can find the start of a contiguous prefix range with less structural overhead.
[Runnable solution](./SystemDataStructureSolutions.java)

</details>

## 3. Keep the last three diagnostic events

A worker records its most recent events in one process. Reserve three
slots once. An append at capacity evicts the oldest event. Return
snapshots from oldest to newest. A snapshot that a caller already holds
must stay stable while the worker appends more events.

Check an empty history, then append A and B and save a snapshot. Append
C, D, E, and F. The current snapshot should contain `[D, E, F]`,
and the saved snapshot should still contain `[A, B]`. Also try a
capacity of one.

Which invariant gives you the first slot to read? How would the design
change if these entries represented jobs still awaiting processing?

<details>
<summary>Solution and justification</summary>

Use a fixed array with a write cursor and a count of retained events.
After each append, advance the cursor modulo capacity and increase the
count up to capacity. The first retained slot is
`Math.floorMod(nextWrite - size, capacity)`. Walk `size` slots from
there to create an independent snapshot. This gives O(1) appends and
O(n) snapshots for n retained items, with a fixed number of backing slots.

A deque with explicit eviction can implement the same history policy when
fixed slot allocation is unnecessary. A queue of pending jobs needs a
different full-buffer policy, such as rejecting or waiting for capacity.
[Runnable solution](./SystemDataStructureSolutions.java) ·
[Bounded queue exercise](./collections-exercises.md#4-admit-export-jobs-from-several-producers)

</details>

## 4. Compute a notification audience

A service reuses membership sets for campaigns. The IDs are compact,
nonnegative internal integers. Each request needs the exact intersection
of eligible and opted-in IDs, minus excluded IDs. Return the result in
ascending ID order. Preserve all three inputs so the same memberships can
be reused for the next request.

| Membership | IDs |
| --- | --- |
| Eligible | 1, 3, 4, 7 |
| Opted in | 2, 3, 4, 7 |
| Excluded | 4, 8 |

The result should be `[3, 7]`. With no exclusions the same eligibility
and opt-in sets should give `[3, 4, 7]`. If nobody opts in, the result
should be empty. What changes if the IDs are sparse and have very large
numeric values?

<details>
<summary>Solution and justification</summary>

Use `BitSet` with one bit position per ID. Clone the eligibility bitmap,
intersect the copy with `and`, and subtract exclusions with `andNot`.
Both operations mutate their receiver. Read set bits in ascending order
to return the result. Copying the bitmap isolates the combination from
the reusable inputs.

Compact IDs make whole-set operations attractive across repeated queries.
A high maximum ID can make the backing bitmap large even with very few
members. A `HashSet<Integer>` is worth considering for sparse IDs,
with sorting added if the caller needs ascending order.
[Runnable solution](./SystemDataStructureSolutions.java) ·
[Java 25 BitSet](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/BitSet.html)

</details>
