# Java Collections and Modeling Cheat Sheet

Start with the operation that must work well and the rule the data must
preserve. A checkout keeps line order in a list, looks up products by ID in a
map, and checks allowed roles in a set. The same choices apply in other
languages. Pick the implementation after you know whether the state has
one owner, is shared by threads, or must survive a restart.

The examples use Java **25 LTS** and Kotlin on the JVM. For shared state,
see [Concurrent collections](./02-java-concurrency-and-jmm.md#6-concurrent-collections).
[Oracle Java SE support roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)

## 1. Strong Defaults Worth Remembering

- expose the interface that carries the operations callers need, such as `List`, `Set`, `Map`, or `NavigableMap`
- prefer `ArrayList` over `LinkedList` for normal list work
- prefer `HashMap` when the real need is lookup by key
- prefer `HashSet` when the real need is uniqueness or membership checks
- prefer `ArrayDeque` for stack or queue behavior
- prefer `int` over `Integer` unless `null`, generics, or frameworks require the wrapper
- prefer unmodifiable structural snapshots at API boundaries with `List.copyOf`, `Set.copyOf`, and `Map.copyOf`
- prefer `BigDecimal` for money amounts and other exact decimal business values

If you remember only one sentence:

> Pick the structure by the operation you need most, and make mutation someone
> else's problem only when it truly must be shared.

---

| When the workload needs | Start with | Cost or constraint to remember |
| --- | --- | --- |
| Fixed-size indexed storage or lots of primitive values | `int[]`, `byte[]`, `T[]` | Index access O(1). Changing length requires a new array. |
| Growing sequence and frequent indexed reads | `ArrayList` | Index access O(1), append amortized O(1), middle insert or removal O(n). |
| Lookup by key or membership | `HashMap`, `HashSet` | Basic lookup and update typically O(1) with well-distributed hashes. Iteration order is unspecified. |
| Stable order of arrival | `LinkedHashMap`, `LinkedHashSet` | Maintains insertion order by default, with extra links per entry. |
| Sorted keys, neighbors or key ranges | `TreeMap`, `TreeSet` | Lookup, insertion and removal O(log n). Comparator defines key equality for the collection. |
| FIFO, LIFO or both ends | `ArrayDeque` | Most end operations amortized O(1). Searching by value is O(n). |
| Repeatedly take the best item | `PriorityQueue` | `peek` O(1), `offer` and `poll` O(log n), search or removal by value O(n). |
| Enum keys or enum membership | `EnumMap`, `EnumSet` | Compact for a single enum type. Iterates in enum declaration order. |
| Dense nonnegative integer membership or flags | `BitSet` | Compact when indices cluster. A high index can grow the backing storage even if few bits are set. |

Amortized O(1) means the total for a long run of operations grows linearly.
A single append may still copy the backing array as it grows.
[Java 25 Collections Framework](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/package-summary.html)

### Arrays and resizable lists

Use `byte[]` for a binary payload and `long[]` for a fixed block of counters
when storing primitives directly matters. `List<Long>` stores boxed values.
Use `ArrayList` for a variable number of items with frequent scans and
indexed reads. Its size is the number of elements. Its capacity is the
space reserved for them. A capacity estimate can reduce copying on append.
Shifting to insert or remove near the front still costs O(n).

```java
int[] samples = {12, 18};
int[] independent = Arrays.copyOf(samples, samples.length);
var orderIds = new ArrayList<String>(32); // size is 0
orderIds.add("order-1");
```

```kotlin
val samples = intArrayOf(12, 18)
val independent = samples.copyOf()
val orderIds = ArrayList<String>(32) // size is 0
orderIds.add("order-1")
```

`Arrays.asList(objectArray)` is a fixed-size, array-backed view. `set`
writes through, and insertion and removal are unsupported. With `int[]`,
`Arrays.asList` produces a one-element list containing the array. Use
`Arrays.equals` to compare the contents of one-dimensional arrays and
`Arrays.deepEquals` for nested object arrays. Kotlin uses `contentEquals`
and `contentDeepEquals`.
[Java 25 Arrays](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Arrays.html)

## 2. Bad Mental Model vs Better Mental Model

Bad mental model:

> `ArrayList` is the normal container, so I start there unless performance forces something else.

Better mental model:

> First ask whether I need lookup by key, uniqueness, order, queueing, stack behavior, sorted access, or only iteration.

Bad mental model:

> Returning `ArrayList` is fine because callers also want a list.

Better mental model:

> Returning the `List` interface hides implementation details and makes it easier to keep the result immutable.

Bad mental model:

> `Integer` is just `int` with extra syntax.

Better mental model:

> `Integer` is an object wrapper. Use it when object semantics are required, not as a default for ordinary arithmetic state.

---

## 3. `HashMap` vs `ArrayList`

Use `HashMap<K, V>` when the primary question is:

- "give me the value for this key"
- "update the value for this key"
- "check whether this key already exists"

Use `ArrayList<E>` when the primary question is:

- "keep these items in sequence"
- "append items and iterate over them"
- "access by index"

Do not replace a keyed lookup problem with a list scan unless the collection is
tiny and that tradeoff is deliberate.

Example:

- product by `productId` -> `HashMap<String, Product>`
- ordered line items in a checkout request -> `ArrayList<LineItem>` or just `List<LineItem>`

Short rule:

> If you keep searching a list to find one item by ID, the data probably wants a
> map.

### Hashing, encounter order and sorted keys

- **`HashMap`.** A key's hash selects a bucket and `equals` identifies the
  matching key among collisions. Equal keys must have equal hashes. Use
  keys whose identity stays stable while stored, such as an immutable
  order ID. A record containing a mutable list can still be a bad key.
  Iteration costs O(size + capacity), so avoid grossly oversizing a map
  you scan frequently. `HashMap` permits a null key and null values.
  If you allow null values, use `containsKey` to distinguish a missing
  entry from one mapped to null. [Java 25 HashMap](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/HashMap.html)
- **`LinkedHashMap`.** Maintains insertion order by default, including
  when `put` updates an existing entry. Iteration costs O(size). Good for
  stable response grouping and first-seen deduplication. Access-order mode
  moves accessed entries toward the most-recent end, so even a `get` can
  modify the iteration order. A local LRU cache can use this order with an
  explicit eviction rule. Also decide capacity, ownership, and expiry if
  needed. [Java 25 LinkedHashMap](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/LinkedHashMap.html)
- **`TreeMap`.** A balanced search tree keeps keys sorted as writes happen.
  Use `NavigableMap` when callers need range or neighbor operations.
  `floorEntry` finds the greatest key at or below a bound, and
  `ceilingEntry` finds the smallest key at or above it. They may return
  null. `subMap` returns a live range view. Two keys whose comparison
  returns zero occupy the same slot. Keep the ordering consistent with
  `equals`, and add a stable tie-breaker when the primary sort key alone
  would merge distinct records. [Java 25 TreeMap](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/TreeMap.html)

For pricing tiers, find the last threshold that applies at 75 units. To
inspect thresholds in a range, state which endpoints are included.

```java
NavigableMap<Integer, String> tiers = new TreeMap<>();
tiers.put(1, "standard");
tiers.put(50, "volume");
tiers.put(100, "wholesale");

var tier = tiers.floorEntry(75); // 50=volume
var window = tiers.subMap(50, true, 100, false); // [50, 100)
```

```kotlin
val tiers: java.util.NavigableMap<Int, String> = java.util.TreeMap()
tiers[1] = "standard"
tiers[50] = "volume"
tiers[100] = "wholesale"

val tier = tiers.floorEntry(75) // 50=volume
val window = tiers.subMap(50, true, 100, false) // [50, 100)
```

If you only need sorted output once, sort a snapshot when producing it.
Keep a tree index when updates and range queries both happen repeatedly.
If multiple replicas need this index over durable data, design the range
query and index in the owning datastore.
[Query optimization](../databases/08-query-optimization.md)

---

## 4. `Set` vs `List`

Use `Set<E>` when duplicates are not meaningful and membership matters.

Good uses:

- processed webhook IDs
- allowed roles
- visited nodes in a graph traversal

Use `List<E>` when duplicates and order both matter.

Good uses:

- ordered response items
- cart lines
- event timeline entries

Practical question:

> If I add the same item twice, should the meaning change?

If the answer is no, a `Set` is often the better fit.

Common defaults:

- `HashSet` for membership and uniqueness
- `LinkedHashSet` when insertion order matters too
- `TreeSet` when sorted uniqueness matters. Its comparator decides whether
  two elements count as duplicates, just as it does for `TreeMap` keys.

A set can deduplicate within a batch or process. For webhook IDs that must
survive restarts and be unique across replicas, enforce uniqueness at the
write boundary, for example with a database unique constraint.
[Idempotency and transaction safety](../databases/01-idempotency-and-transaction-safety.md)

---

## 5. `Queue`, `Deque`, and "Stack" In Modern Java

Use the abstraction that matches the behavior:

- `Queue`: process the head under the implementation's ordering rule.
  `ArrayDeque` used as a queue gives FIFO, first in, first out.
- `Deque`: add and remove at both ends
- stack behavior: usually model with `Deque`, not with legacy `Stack`

Good backend fits:

- job intake buffer -> `Queue`
- producer-consumer handoff -> `BlockingQueue`
- breadth-first traversal -> `Queue`
- depth-first traversal or expression parsing -> `Deque` used as a stack

| Operation | On a queue | On a stack backed by `Deque` |
| --- | --- | --- |
| Insert | `offer` returns false if capacity prevents insertion, while `add` throws | `push` adds at the front |
| Take | `poll` returns null if empty, while `remove()` throws | `pop` removes from the front and throws if empty, while `pollFirst` returns null |
| Inspect without removal | `peek` returns null if empty, while `element` throws | `peek` inspects the front and returns null if empty |

```java
Deque<String> stack = new ArrayDeque<>();
stack.push("first");
stack.push("second");
var newest = stack.pop(); // second

Queue<String> queue = new ArrayDeque<>();
queue.offer("first");
queue.offer("second");
var oldest = queue.poll(); // first
```

```kotlin
val stack = ArrayDeque<String>()
stack.addFirst("first")
stack.addFirst("second")
val newest = stack.removeFirst() // second

val queue = ArrayDeque<String>()
queue.addLast("first")
queue.addLast("second")
val oldest = queue.removeFirstOrNull() // first
```

Java's `ArrayDeque` rejects null elements, grows as needed and expects
single-owner access or external synchronization. Use it for local buffering
and stack behavior in place of legacy `Stack`. A growth policy or the
queue's initial capacity does not impose a maximum.
[Java 25 Queue](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Queue.html)
[Java 25 ArrayDeque](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/ArrayDeque.html)

### Read Both Ends of an Ordered Collection

A list of job IDs has a defined encounter order. Use the operations that
name the end you need. `reversed()` returns a view with the encounter order
inverted. With this `ArrayList`, updating the view writes through to the
source. Handle empty lists before calling either endpoint method.

```java
var jobs = new ArrayList<>(List.of("job-1", "job-2", "job-3"));
var oldest = jobs.getFirst();       // job-1
var newest = jobs.getLast();        // job-3
var newestFirst = jobs.reversed();  // job-3, job-2, job-1
```

```kotlin
val jobs = mutableListOf("job-1", "job-2", "job-3")
val oldest = jobs.first()            // job-1
val newest = jobs.last()             // job-3
val newestFirst = jobs.asReversed()  // job-3, job-2, job-1
```

[Sequenced collections in Java](https://docs.oracle.com/en/java/javase/25/core/creating-sequenced-collections-sets-and-maps.html)

### Group a Stream Into Fixed-Size Batches

Use fixed windows to split an ordered stream into consecutive batches before
processing them. For five IDs and a batch size of two, the final batch
contains one ID. Handle it with the same processing path if the downstream
operation accepts smaller batches.

```java
import java.util.stream.Gatherers;

var batches = List.of("job-1", "job-2", "job-3", "job-4", "job-5")
    .stream()
    .gather(Gatherers.windowFixed(2))
    .toList();
// [[job-1, job-2], [job-3, job-4], [job-5]]
```

```kotlin
val batches = sequenceOf("job-1", "job-2", "job-3", "job-4", "job-5")
    .chunked(2)
    .toList()
// [[job-1, job-2], [job-3, job-4], [job-5]]
```

Both examples materialize the result with `toList()`. To process a large
input incrementally, consume each batch as it arrives.
[Java Gatherers](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/Gatherers.html) ·
[Kotlin Sequence.chunked](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.sequences/chunked.html)

## 6. Why `LinkedList` Is Rarely The Right Default

`LinkedList` sounds attractive because inserts and deletes at known node
positions are cheap in theory.

But in ordinary application code, what usually dominates is not theoretical
pointer surgery.
It is:

- traversal cost
- allocation overhead
- cache-unfriendly access
- the fact that most code does not already hold the target node reference

That is why the normal default is still:

- `ArrayList` for list behavior
- `ArrayDeque` for queue or stack behavior

Use `LinkedList` only when you truly need that specific linked structure and
can explain why.

Short rule:

> If you are reaching for `LinkedList` by reflex, stop and ask whether you
> really mean `ArrayList` or `ArrayDeque`.

---

## 7. Trees, Heaps, Queues, and Stacks In Plain English

A domain tree stores parent-child relationships, such as categories and
subcategories. Model the children explicitly and choose breadth-first
traversal with a FIFO queue for level order, or depth-first traversal with
a stack to follow a branch first. When a node can have multiple parents or
links can form cycles, model a graph, typically with a map from node ID to
its neighbors. Track visited nodes with a set when traversal can revisit
them. A `TreeMap` uses a tree internally to index sorted keys. An index by
category ID can live alongside the domain tree.

A heap keeps the next item at the head according to its comparator. With
`PriorityQueue`, that is the smallest item by default. Poll to get
priority order. Iteration can visit items in a different order. Define an
explicit tie-breaker when simultaneous jobs need deterministic ordering.
Keep fields used for comparison stable while an entry is queued. To
change priority, remove and reinsert the entry or use an indexed design
if reprioritization is frequent.

```java
record Retry(long dueAt, long sequence, String id) {}
var retries = new PriorityQueue<>(
    Comparator.comparingLong(Retry::dueAt).thenComparingLong(Retry::sequence));
retries.offer(new Retry(200, 0, "later"));
retries.offer(new Retry(100, 1, "first"));
retries.offer(new Retry(100, 2, "second"));
var next = retries.poll(); // first
```

```kotlin
data class Retry(val dueAt: Long, val sequence: Long, val id: String)
val retries = java.util.PriorityQueue(compareBy(Retry::dueAt, Retry::sequence))
retries.offer(Retry(200, 0, "later"))
retries.offer(Retry(100, 1, "first"))
retries.offer(Retry(100, 2, "second"))
val next = retries.poll() // first
```

This example selects the next retry. To run only when due, inspect the head
and check the clock before polling, or use a local scheduled executor or a
`DelayQueue` for waiting. Retry schedules that must survive process failure
need durable storage. For a running top-k, keep the weakest retained item
at the head of a heap of size k so you can replace it when a better candidate
arrives.
[Java 25 PriorityQueue](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/PriorityQueue.html)
[Heap exercises](../algorithms/03-heap-solutions.md)

---

## 8. `int` vs `Integer`

Prefer `int` when:

- the value is required
- there is no valid `null` meaning
- you are doing ordinary arithmetic or counters

Use `Integer` when:

- a framework or generic type requires an object
- `null` is a meaningful state
- the value must live inside a collection like `List<Integer>`

Weak default:

```java
Integer retryCount = 0;
```

```kotlin
val retryCount: Int? = 0
```

Stronger default:

```java
int retryCount = 0;
```

```kotlin
val retryCount: Int = 0
```

Use `Integer` deliberately, not decoratively.

One practical caution:

- if `null` really means "unknown" or "not provided yet", model that intentionally
- if `null` only means "we did not choose a sensible default", fix the model

---

## 9. Immutable Return Types At API Boundaries

Bad habit:

```java
public ArrayList<OrderLine> lines() { ... }
```

```kotlin
fun lines(): ArrayList<OrderLine> = lines
```

Why this is weak:

- callers now know the concrete implementation
- callers may assume mutation is allowed and meaningful
- you tie your API to one storage choice

Stronger boundary:

```java
public List<OrderLine> lines() {
    return List.copyOf(lines);
}
```

```kotlin
fun lines(): List<OrderLine> = java.util.List.copyOf(lines)
```

Why this is better:

- the signature exposes the abstraction, not the storage detail
- callers receive a snapshot they should not mutate
- internal representation can change later without breaking the API contract

Good rule:

> Return the narrowest useful abstraction and copy when you need a stable
> immutable boundary.

A `final` reference still points to the same object if that object changes.
An unmodifiable view blocks writes through the view, while a structural
snapshot also keeps later additions to the original list out of the result.

```java
var original = new ArrayList<>(List.of("Java"));
var view = Collections.unmodifiableList(original);
var snapshot = List.copyOf(original);
original.add("SQL");
// view contains Java and SQL. snapshot contains Java.
```

```kotlin
val original = mutableListOf("Java")
val view = java.util.Collections.unmodifiableList(original)
val snapshot = java.util.List.copyOf(original)
original.add("SQL")
// view contains Java and SQL. snapshot contains Java.
```

A record also needs a defensive copy when it takes a collection from a caller.

```java
record JobSnapshot(String title, List<String> technologies) {
    JobSnapshot {
        technologies = List.copyOf(technologies);
    }
}
```

```kotlin
class JobSnapshot(val title: String, technologies: List<String>) {
    val technologies: List<String> = java.util.List.copyOf(technologies)
}
```

The snapshot is deeply immutable because its elements are strings. With
mutable elements, map them to immutable values too. Copy while the source is
stable or protected by its owner. `List.copyOf` rejects null elements. For an
array component, copy on input and output and define content-based
`equals` and `hashCode` when the array represents a value.
See the [Java 25 List API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/List.html).

Useful factory methods worth keeping ready:

- `List.of(...)`
- `Set.of(...)`
- `Map.of(...)`
- `List.copyOf(existing)`
- `Set.copyOf(existing)`
- `Map.copyOf(existing)`

---

The same shallow-copy rule applies to sets and maps. The `of` and
`copyOf` factories reject nulls. `Set.of` and `Map.of` reject duplicate
elements or keys respectively. `Set.copyOf` collapses duplicates.
`Set.copyOf` and `Map.copyOf` give no iteration-order guarantee. When the
map's encounter order is part of the contract, take a private ordered
copy and expose it through an unmodifiable wrapper.

```java
SequencedMap<String, String> snapshot =
    Collections.unmodifiableSequencedMap(new LinkedHashMap<>(source));
```

```kotlin
val snapshot: java.util.SequencedMap<String, String> =
    java.util.Collections.unmodifiableSequencedMap(LinkedHashMap(source))
```

Java's `SequencedMap` makes encounter order and both ends available to the
caller. Choose `NavigableMap` if the contract also requires range queries.
In Kotlin, a read-only collection interface can still point to a mutable
collection owned elsewhere. Establish who can write and whether the
caller needs a stable result before choosing the API type.
[Java 25 Map](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Map.html)
[Java 25 Collections](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Collections.html)

## 10. Why `BigDecimal` For Money

Money logic usually wants exact decimal behavior, explicit rounding, and stable
business rules.

That is why `BigDecimal` exists in backend code for:

- prices
- taxes
- discounts
- settlements
- ledger-style calculations

Why `double` is a weak default for money:

- binary floating-point is good for many numeric tasks
- it is a poor fit when the business meaning is exact decimal value plus explicit rounding policy

Good rule:

> For money, the important question is not only "number". It is "exact decimal
> value with explicit rounding semantics".

Small example:

```java
record PriceLine(String sku, BigDecimal amount) {}
```

```kotlin
data class PriceLine(val sku: String, val amount: BigDecimal)
```

Practical cautions:

- define rounding mode where business rules require it
- keep currency explicit in the model when multiple currencies exist
- avoid constructing business-critical decimal values from imprecise floating-point input

---

## 11. Small Modern Java Shapes Worth Using

For data carriers:

```java
public record ProductView(String id, String name, BigDecimal price) {}
```

```kotlin
data class ProductView(val id: String, val name: String, val price: BigDecimal)
```

For immutable small collections:

```java
List<String> roles = List.of("ADMIN", "OPS");
Map<String, Integer> limits = Map.of("search", 20, "checkout", 5);
```

```kotlin
val roles = listOf("ADMIN", "OPS")
val limits = mapOf("search" to 20, "checkout" to 5)
```

For stack or queue behavior:

```java
Deque<Long> stack = new ArrayDeque<>();
Queue<Long> queue = new ArrayDeque<>();
```

```kotlin
val stack = ArrayDeque<Long>()
val queue = ArrayDeque<Long>()
```

For a safe return boundary:

```java
return List.copyOf(results);
```

```kotlin
return java.util.List.copyOf(results)
```

These are the kinds of modern Java defaults that improve both readability and
review quality.

---

## 12. Optional Kotlin Comparison

If Kotlin helps you reopen the idea faster:

- Java `record` maps roughly to a Kotlin `data class` for simple immutable data carriers
- Java `List.of` is close in spirit to Kotlin `listOf`
- Java `int` maps roughly to Kotlin non-null `Int`
- Java `Integer` is closer to Kotlin nullable `Int?` at the modeling level, though the runtime details are not identical

Do not let the comparison become the main topic.
The important part is still the data-shape decision.

---

## 13. Short Takeaways

- `ArrayList` for ordinary ordered lists
- `HashMap` for lookup by key
- `HashSet` for uniqueness and membership
- `ArrayDeque` for stack and queue behavior
- `LinkedList` rarely as the first choice
- `int` when nullability is not part of the model
- `Integer` when object or nullable semantics are required
- `BigDecimal` for exact decimal business values such as money
- return `List`, `Set`, `Map`, not concrete mutable implementation types
- copy at boundaries when mutation should stop there

### Apply the same choices in a design review

- **Catalog response.** Build an ordered list to render the response and a
  map by SKU for repeated lookups. If both describe the same catalog,
  publish them from one immutable snapshot so callers see the same version.
- **Availability by date.** Use a sorted map for in-process date ranges.
  Multiple offers on the same day need a bucket per date or a composite key.
  Use a durable index when the datastore owns the query.
- **Export workers.** Decide pending capacity, maximum active work, what
  happens on saturation, and which ordering the customer observes. Ask
  what happens to accepted jobs if the process exits.
  [Concurrent collection choice](./02-java-concurrency-and-jmm.md#6-concurrent-collections)

In another language, carry over the operation and the guarantee. Check
whether its map guarantees insertion order, its slice or list is a view,
and its queue can reject or wait when full. Also check whether a
read-only type prevents all writers or just limits the current caller.

[Practise collection selection with Java 25 solutions](../../labs/java-modern-features/collections-exercises.md).

[Data structures for system design](./10-data-structures-for-system-design.md) covers dependency graphs, tries, circular buffers, and bitmaps.

## 14. Further Reading

- Java `java.util` package overview: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/package-summary.html
- Java `List` API: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/List.html
- Java `Map` API: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Map.html
- Java `Queue` API: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Queue.html
- Java `Stack` API: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Stack.html
- Java `BigDecimal` API: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/BigDecimal.html
