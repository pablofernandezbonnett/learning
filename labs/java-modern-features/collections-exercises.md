# Choosing Collections in Java 25

For each exercise, name the operation that happens most, the order callers
can rely on, and one requirement that would make you change your choice.
Implement the behavior, then compare your reasoning and edge cases with
the solution. The [collection selection table](../../topics/java/07-java-collections-and-modeling-cheatsheet.md#1-strong-defaults-worth-remembering)
is a reference if you get stuck.

Copy or reimplement the exercises in a scratch file. To run all reference
solutions and their checks with JDK 25 LTS, run this from the repository root.

```bash
java --source 25 labs/java-modern-features/CollectionSolutions.java
```

## 1. Look up stock by SKU

One thread loads stock counts. Process `B → 4`, `A → 9`, then `B → 6`.
A lookup for `B` should return 6 and the map should contain two entries.
A lookup for `C` should signal absence. The service may do many SKU
lookups. No caller depends on iteration order.

<details>
<summary>Solution and justification</summary>

Use a `HashMap<String, Integer>` behind a `Map` reference. `put` replaces
the previous count and `get` gives typically constant-time lookup with
well-distributed hashes. Use a stable key, here an immutable SKU string.
Keep null values out of this map so a null lookup unambiguously means
the SKU is absent. A request for repeatable encounter order would make
`LinkedHashMap` useful. A request for SKU ranges would make `TreeMap`
useful. [Runnable solution](./CollectionSolutions.java)
[Java 25 HashMap](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/HashMap.html)

</details>

## 2. Count orders in first-seen order

Process the SKU sequence `B, A, B, C`. Produce a report ordered
`B → 2, A → 1, C → 1`. Updating the count for `B` must preserve its
original position. Check the order as well as the counts. What would
change if the report asked for alphabetical order only at export time?

<details>
<summary>Solution and justification</summary>

Use an insertion-order `LinkedHashMap<String, Integer>` and call
`merge(sku, 1, Integer::sum)` on each occurrence. It combines lookup
by SKU with first-seen order. Compare the keys as a list because
`Map.equals` checks mappings without regard to iteration order.
If alphabetical order only matters for one export, count in a
`HashMap` and sort the output once. Keep a `TreeMap` when sorted
traversal or ranges are needed repeatedly between updates.
[Runnable solution](./CollectionSolutions.java)
[Java 25 LinkedHashMap](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/LinkedHashMap.html)

</details>

## 3. Find the pricing tier and its neighbors

Insert thresholds `100 → wholesale`, `1 → standard`, and `50 → volume`
in that order. For an order of 75 units, choose the tier with the highest
threshold at or below 75. A zero-unit lookup has no matching tier. A
100-unit order qualifies for wholesale. During a threshold review, return
the thresholds in the half-open interval `[50, 100)` in sorted order.
Thresholds can change between reviews.

<details>
<summary>Solution and justification</summary>

Use a `TreeMap<Integer, String>` behind a `NavigableMap` reference.
`floorEntry(75)` gives `50 → volume`. `subMap(50, true, 100, false)`
includes 50 and excludes 100. The map maintains sorted keys through
updates, with logarithmic lookup and writes. A range view reflects
changes to the source. Copy inside the owner's consistency boundary if
the review needs a stable result. A second tier at the exact same
threshold replaces the entry, so establish whether unique thresholds are
a valid business rule. [Runnable solution](./CollectionSolutions.java)
[Java 25 NavigableMap](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/NavigableMap.html)

</details>

## 4. Admit export jobs from several producers

Three producers submit two unique job IDs each to one worker. The queue
has room for two pending jobs. Each submission may wait up to 25 ms for
space. Report a timeout as a rejected job and allow the producer to try
its next job. Every accepted job must be consumed exactly once in this
run. Within a producer, the worker must see its accepted jobs in their
submission order. The order between producers depends on which enqueue
wins. Stop the worker once all producers are done and accepted work has
been drained.

Run the exercise twice. First, start the worker after all submissions
finish and check that exactly two were accepted and four were rejected.
Then start it before producers begin and check that the set of consumed
IDs equals the set of accepted IDs, with no repetitions. The second run's
admission count depends on scheduling.

<details>
<summary>Solution and justification</summary>

Use an `ArrayBlockingQueue<String>(2)`. In the solution, virtual
threads run the producers and consumer. A start gate lets producers
contend at the same time. Timed `offer` decides admission in one
operation. Given a separate capacity check, two producers can observe the
same free slot. The worker calls `take` so an empty queue suspends it
until work arrives.

In the first run, a second gate keeps the worker from taking any jobs until
all producers have finished. In both runs, enqueue a reserved stop marker after
all producers finish. FIFO removal puts the marker after every accepted
job. The checks compare sorted ID lists to catch both missing items and
duplicates, and check order within each producer. Worker interruption and
bounded future waits let the harness stop if a task fails.

The two slots limit pending work. One consumer separately limits processing
to one active job. If you added a second consumer, FIFO would still govern
removal, while completion order could vary. The in-memory handoff and its
checks apply to this process run. Durable exports need a persistence and
retry policy. [Runnable solution](./CollectionSolutions.java)
[Java 25 ArrayBlockingQueue](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ArrayBlockingQueue.html)

</details>
