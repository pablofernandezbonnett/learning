# Data Structures for System Design in Java 25

Start with the [collection guide](./07-java-collections-and-modeling-cheatsheet.md)
for lookup, ordering, and queues. Use this note when the workload needs
paths between entities, prefix lookup, a fixed history window, or set
operations over numeric IDs. The examples use Java 25 and Kotlin on the JVM.

[Practise choosing these structures with Java 25 solutions](../../labs/java-modern-features/system-data-structure-exercises.md).

## Graphs for dependency and impact queries

A graph stores entities and the links between them. An adjacency list
stores only the neighbors of each entity. For a dependency graph, store
`consumer → dependencies` for upstream queries and derive the reverse
index `dependency → consumers` for impact queries. The reverse index
turns an otherwise repeated scan of all links into a neighbor lookup.

```mermaid
flowchart LR
    W["Web"] -->|depends on| C["Checkout"]
    C -->|depends on| P["Pricing"]
    R["Reports"] -->|depends on| P
```

Starting at Pricing, walk the incoming links breadth-first with a FIFO
queue. Checkout and Reports are direct dependents. Web is reached through
Checkout. Mark a node visited when you enqueue it so a shared dependency
or cycle never causes repeated work.

```java
static Set<String> impacted(String changed, Map<String, List<String>> consumersByDependency) {
    Set<String> seen = new LinkedHashSet<>();
    Deque<String> pending = new ArrayDeque<>();
    seen.add(changed);
    pending.addLast(changed);

    while (!pending.isEmpty()) {
        String dependency = pending.removeFirst();
        for (String consumer : consumersByDependency.getOrDefault(dependency, List.of())) {
            if (seen.add(consumer)) {
                pending.addLast(consumer);
            }
        }
    }

    seen.remove(changed);
    return seen;
}
```

```kotlin
fun impacted(changed: String, consumersByDependency: Map<String, List<String>>): Set<String> {
    val seen = linkedSetOf(changed)
    val pending = ArrayDeque<String>()
    pending.addLast(changed)

    while (pending.isNotEmpty()) {
        val dependency = pending.removeFirst()
        for (consumer in consumersByDependency[dependency].orEmpty()) {
            if (seen.add(consumer)) {
                pending.addLast(consumer)
            }
        }
    }

    seen.remove(changed)
    return seen
}
```

With `Pricing → [Checkout, Reports]` and `Checkout → [Web]`, the
result iterates as `Checkout, Reports, Web`. This order depends on the
neighbor lists. The traversal takes O(V + E) over reachable nodes and
links with expected constant-time lookups. If you keep both directions
for live updates, publish both indexes together so they describe the
same version. A production reference index can store richer keys and
metadata than this example.
[Netflix's reference index](https://netflixtechblog.com/beyond-api-compatibility-building-a-tool-to-measure-the-blast-radius-of-library-changes-9474f2fd4f90)

## Tries for prefix lookup

A trie stores common prefixes as shared paths. Walk one character per
step to find the node for a prefix. A terminal marker distinguishes a
stored word from a path that exists only because a longer word uses it.

```mermaid
flowchart LR
    R["root"] -->|c| C["c"]
    C -->|a| A["ca"]
    A -->|r| CAR["car · word"]
    A -->|t| CAT["cat · word"]
    CAR -->|t| CART["cart · word"]
```

The example indexes exact strings using Java and Kotlin's UTF-16 code
units. Decide what case, accents, and normalization mean for your search
before indexing user-facing text.

```java
final class PrefixIndex {
    private final Map<Character, PrefixIndex> children = new HashMap<>();
    private boolean word;

    void add(String value) {
        PrefixIndex node = this;
        for (int i = 0; i < value.length(); i++) {
            node = node.children.computeIfAbsent(value.charAt(i), key -> new PrefixIndex());
        }
        node.word = true;
    }

    boolean contains(String value) {
        PrefixIndex node = find(value);
        return node != null && node.word;
    }

    boolean hasPrefix(String prefix) {
        PrefixIndex node = find(prefix);
        return node != null && (node.word || !node.children.isEmpty());
    }

    private PrefixIndex find(String value) {
        PrefixIndex node = this;
        for (int i = 0; i < value.length(); i++) {
            node = node.children.get(value.charAt(i));
            if (node == null) {
                return null;
            }
        }
        return node;
    }
}
```

```kotlin
class PrefixIndex {
    private val children = HashMap<Char, PrefixIndex>()
    private var word = false

    fun add(value: String) {
        var node = this
        for (character in value) {
            node = node.children.getOrPut(character) { PrefixIndex() }
        }
        node.word = true
    }

    fun contains(value: String): Boolean = find(value)?.word == true

    fun hasPrefix(prefix: String): Boolean {
        val node = find(prefix) ?: return false
        return node.word || node.children.isNotEmpty()
    }

    private fun find(value: String): PrefixIndex? {
        var node = this
        for (character in value) {
            node = node.children[character] ?: return null
        }
        return node
    }
}
```

Insert `car`, `cat`, and `cart`. Now `hasPrefix("ca")` is true,
`contains("ca")` is false, and `contains("car")` is true. A lookup
does one map lookup per code unit in the query. Enumerating suggestions
adds subtree traversal and output cost. Per-node maps also cost memory.
For a small or mostly static dictionary, try sorting once and finding
the first matching position with binary search. Use a trie when prefix
operations are common enough to pay for the extra structure.

## Circular buffers for the last N events

A circular buffer reuses fixed array slots. Advance a write cursor on
each append and wrap at the end. For a diagnostic history, overwriting
the oldest element on a full buffer is the intended policy. For accepted
jobs that still need processing, use a [bounded queue with explicit
admission](./02-java-concurrency-and-jmm.md#hand-off-work-with-a-capacity-limit).

```mermaid
flowchart LR
    subgraph Before["Capacity 3 · next write at slot 0"]
        A["0: A"] --- B["1: B"] --- C["2: C"]
    end
    subgraph After["Append D · next write at slot 1"]
        D["0: D"] --- E["1: B"] --- F["2: C"]
    end
    A -->|overwrite| D
    E -->|read oldest first| F --> D
```

Keep the cursor and stored entries under one owner. The snapshot starts
at `next - size`, wrapped into the array with `floorMod`. It walks
`size` slots from there, so taking a snapshot costs O(n) for n retained
events. Appending takes O(1).

```java
final class RecentEvents {
    private final String[] slots = new String[3];
    private int next;
    private int size;

    void remember(String event) {
        slots[next] = Objects.requireNonNull(event);
        next = (next + 1) % slots.length;
        size = Math.min(size + 1, slots.length);
    }

    List<String> snapshot() {
        var events = new ArrayList<String>(size);
        int index = Math.floorMod(next - size, slots.length);
        for (int count = 0; count < size; count++) {
            events.add(slots[index]);
            index = (index + 1) % slots.length;
        }
        return List.copyOf(events);
    }
}
```

```kotlin
class RecentEvents {
    private val slots = arrayOfNulls<String>(3)
    private var next = 0
    private var size = 0

    fun remember(event: String) {
        slots[next] = event
        next = (next + 1) % slots.size
        size = minOf(size + 1, slots.size)
    }

    fun snapshot(): List<String> {
        val events = ArrayList<String>(size)
        var index = Math.floorMod(next - size, slots.size)
        repeat(size) {
            events.add(checkNotNull(slots[index]))
            index = (index + 1) % slots.size
        }
        return java.util.List.copyOf(events)
    }
}
```

Start empty and append `A, B, C, D`. The retained history is
`B, C, D`. An `ArrayDeque` with explicit oldest-entry eviction
also works for a single-owner diagnostic history. Use a fixed array
when reserving all slots up front is part of the requirement.

## Bitmaps for exact set operations

A bitmap assigns one bit to each integer ID. Use it for a known,
reasonably dense ID space, for example feature cohorts with compact
internal user IDs. Combine whole sets with operations such as AND
for intersection or OR for union.

```text
ID            0 1 2 3 4
eligible      0 1 0 1 1
opted in      0 0 1 1 0
intersection  0 0 0 1 0  -> ID 3
```

```java
var eligible = new BitSet();
eligible.set(1);
eligible.set(3);
eligible.set(4);

var optedIn = new BitSet();
optedIn.set(2);
optedIn.set(3);

var recipients = (BitSet) eligible.clone();
recipients.and(optedIn); // {3}
```

```kotlin
val eligible = java.util.BitSet().apply {
    set(1)
    set(3)
    set(4)
}
val optedIn = java.util.BitSet().apply {
    set(2)
    set(3)
}
val recipients = (eligible.clone() as java.util.BitSet).apply { and(optedIn) } // {3}
```

`and` mutates the receiver. Copy first if another part of the program
still needs the original set. Very sparse or high IDs favor a set or a
compressed bitmap after measuring your workload. When approximate
membership suffices to skip expensive lookups, a Bloom filter maps
many keys onto shared bits. It can return false positives, so confirm
positive results in the authoritative store when exactness matters.
Coverage also matters if the filter lags writes.
[Java 25 BitSet](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/BitSet.html) ·
[Bloom filters in username availability](../system-design/username-availability.md#4-add-a-bloom-filter-if-reads-become-a-bottleneck)

## Estimate counts when the exact set is too large

Consider a stream of search events. An exact set gives you both unique
visitors and the visitor IDs. An exact map from term to count gives you
each term's frequency. If the memory cost is too high, choose the sketch
by the question you need to answer.

| Question | Structure | What the answer means |
| --- | --- | --- |
| Could this visitor already be in the indexed population? | Bloom filter | Possible membership. Verify positive results if correctness depends on exact membership. |
| How many distinct visitors appeared this hour? | HyperLogLog | Estimated cardinality. Keep a consistent visitor identity and window definition. |
| How often did this particular search term occur? | Count-Min Sketch | Estimated frequency for a supplied term. With nonnegative increments and counters that do not overflow, collisions can overcount. |

For example, use HyperLogLog for the dashboard's unique visitor estimate
and a Count-Min Sketch to check frequencies for terms from an existing
candidate list. If the feature must discover the most frequent terms,
keep candidates separately. Compare estimates with exact results on a
small representative sample before setting an acceptable error budget.
[Redis HyperLogLog](https://redis.io/docs/latest/develop/data-types/probabilistic/hyperloglogs/) ·
[Redis Count-Min Sketch](https://redis.io/docs/latest/develop/data-types/probabilistic/count-min-sketch/)
