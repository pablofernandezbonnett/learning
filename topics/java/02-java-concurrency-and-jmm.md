# Java Concurrency and the JMM

You do not need to be a JVM concurrency specialist.
You do need to explain shared state, blocking work, and visibility clearly when
backend work goes past normal CRUD.

This note keeps the topic practical:

- what usually goes wrong
- the smallest code examples
- the few Java tools that matter most
- how to explain it clearly

Production follow-up:

- [05-concurrency-in-production.md](./05-concurrency-in-production.md)

Reading rule:

- use the small Kotlin snippets only when they still model the same JVM primitive clearly
- use the Java blocks when you want the direct Java/JMM version

---

## 1. What Concurrency Problem Usually Matters

In backend work, the main problem is usually not "how do I create threads?"

It is:

> two threads touch the same mutable state, and the final result breaks the rule
> the system was supposed to protect

Typical examples:

- a counter ends up too low
- a flag change is not seen by another thread
- two steps that should move together get interleaved
- a thread pool is full of blocked work and latency spikes

Short rule:

> concurrency is mostly about shared mutable state, visibility, and blocking

---

## 1.1 What Good Looks Like In Modern Java

Strong default:

- keep most state request-local or immutable
- use `synchronized` for small critical sections
- use atomics for one independently changing value
- use executors, `CompletableFuture`, or virtual-thread executors instead of hand-made thread management
- treat inventory, money, and shared business truth as durable-boundary problems, not just in-memory locking problems

Bad vs better:

- bad: "modern Java concurrency means I should create threads in a cleverer way"
- better: "modern Java concurrency means I should keep shared state small, choose the right coordination tool, and run blocking work with explicit capacity awareness"

- bad: "virtual threads make the old concurrency problems disappear"
- better: "virtual threads make blocking cheaper, but shared mutable state, locks, downstream bottlenecks, and capacity limits still matter"

Small practical rule:

- first choose the safety model for shared state
- then choose the execution model for waiting and parallel work

---

## 2. The Smallest Broken Example

This is the classic race condition:

```kotlin
class CounterService {
    private var counter = 0

    fun increment() {
        counter++ // read, add, write
    }

    fun get(): Int = counter
}
```

<details>
<summary>Java version</summary>

```java
public final class CounterService {
    private int counter = 0;

    public void increment() {
        counter++; // read, add, write
    }

    public int get() {
        return counter;
    }
}
```

</details>

Why it is broken:

- `counter++` is not one indivisible step
- two threads can both read the same old value
- one update can overwrite the other

That is the first mental model to keep warm.

---

## 3. `synchronized` vs Atomics

### 3.1 `synchronized`

Use it when you need one clear critical section.

```kotlin
class CounterService {
    private var counter = 0

    @Synchronized
    fun increment() {
        counter++ // only one thread can do the read-modify-write at a time
    }

    @Synchronized
    fun get(): Int = counter // read is inside the same synchronized boundary
}
```

<details>
<summary>Java version</summary>

```java
public final class CounterService {
    private int counter = 0;

    public synchronized void increment() {
        counter++; // only one thread can do the read-modify-write at a time
    }

    public synchronized int get() {
        return counter; // read is inside the same synchronized boundary
    }
}
```

</details>

What it gives you:

- only one thread enters the critical section at a time
- visibility is also handled for that protected state

Good fit:

- small shared state
- simple read-modify-write logic

### 3.2 `AtomicInteger`

Use it when one value can change independently.

```kotlin
import java.util.concurrent.atomic.AtomicInteger

class CounterService {
    private val counter = AtomicInteger()

    fun incrementAndGet(): Int =
        counter.incrementAndGet() // atomically add 1 and return the new value

    fun get(): Int = counter.get() // atomic read of the current value
}
```

<details>
<summary>Java version</summary>

```java
import java.util.concurrent.atomic.AtomicInteger;

public final class CounterService {
    private final AtomicInteger counter = new AtomicInteger();

    public int incrementAndGet() {
        return counter.incrementAndGet(); // atomically add 1 and return the new value
    }

    public int get() {
        return counter.get(); // atomic read of the current value
    }
}
```

</details>

Good fit:

- counters
- simple flags
- compare-and-set state changes

Important rule:

> atomics are good for one value; they do not protect a whole multi-step business rule

If two values must stay consistent together, a plain atomic is usually not enough.

---

## 4. `volatile`: Visibility, Not Full Safety

`volatile` is useful when a thread must observe updates to a shared flag or
reference without using a lock for that single value.

Good minimal example:

```kotlin
class Worker {
    @Volatile
    private var stopped = false

    fun stop() {
        stopped = true // publish the stop flag to the worker thread
    }

    fun runLoop() {
        while (!stopped) {
            doWork() // loop keeps running until another thread flips stopped to true
        }
    }

    private fun doWork() {
        // work here
    }
}
```

<details>
<summary>Java version</summary>

```java
public final class Worker {
    private volatile boolean stopped = false;

    public void stop() {
        stopped = true; // publish the stop flag to the worker thread
    }

    public void runLoop() {
        while (!stopped) {
            doWork(); // loop keeps running until another thread flips stopped to true
        }
    }

    private void doWork() {
        // work here
    }
}
```

</details>

Why this works:

- one thread sets `stopped = true`
- the worker thread can see that change promptly

Bad example:

```kotlin
@Volatile
private var counter = 0

fun increment() {
    counter++
}
```

<details>
<summary>Java version</summary>

```java
private volatile int counter = 0;

public void increment() {
    counter++;
}
```

</details>

That is still broken because `counter++` is still read, add, write.

Short rule:

> `volatile` makes writes to that variable visible across threads; it does not make multi-step updates atomic

---

## 5. The JMM In Plain English

The Java Memory Model is the set of rules that says:

- when one thread can see another thread's write
- what ordering Java and the CPU are allowed to change internally
- which synchronization actions create a safe visibility boundary

The two terms worth keeping are:

- `happens-before`: one action is guaranteed to be visible before another
- `safe publication`: an object is shared only after it has been fully constructed

Practical translation:

- entering and leaving `synchronized` creates visibility guarantees
- `volatile` reads and writes create visibility guarantees for that variable
- immutable objects reduce the problem a lot because they stop changing after construction

You do not need the full spec.
You do need to understand this failure:

- thread A builds or updates state
- thread B reads stale or partially visible state
- the bug appears only sometimes under load

---

## 6. Concurrent Collections

Start with ownership. An `ArrayList`, `HashMap`, or `ArrayDeque` works
for state owned by one request or worker. When multiple threads must
observe the same state, publish an immutable snapshot safely, protect
every access with the same lock, or choose a concurrent collection with
the operations you need. A `volatile` reference can publish a complete
immutable snapshot. Atomic updates or locking are needed when multiple
writers derive the next snapshot from the previous one.

| Shared workload | Collection | Contract to check |
| --- | --- | --- |
| Lookup and updates by key | `ConcurrentHashMap` | No null keys or values. Use `putIfAbsent`, `compute` or `merge` for a compound update on one key. |
| Membership with concurrent updates | `ConcurrentHashMap.newKeySet()` | Use the result of `add` to know whether you inserted a new member. |
| Sorted keys and ranges | `ConcurrentSkipListMap`, `ConcurrentSkipListSet` | Expected O(log n) core operations. Concurrent range traversal is a live view of changing state. |
| Frequent traversal, rare changes | `CopyOnWriteArrayList` | Iterators see the backing array as it was at creation. A write that changes contents generally copies O(n) references. Consider it for a small listener list. |
| FIFO or deque access with immediate return | `ConcurrentLinkedQueue`, `ConcurrentLinkedDeque` | Thread-safe, unbounded. For the queue, `size()` traverses entries and cannot enforce capacity. |
| FIFO with a known buffer limit | `ArrayBlockingQueue`, or `LinkedBlockingQueue` with explicit capacity | Supports waiting for space or work. `LinkedBlockingQueue()` without a limit uses `Integer.MAX_VALUE`. |
| Handoff with zero backlog | `SynchronousQueue` | Each transfer pairs a producer and a consumer. It has zero internal capacity. |
| Priority or waiting until due | `PriorityBlockingQueue`, `DelayQueue` | Both are unbounded. `DelayQueue.take()` waits until a head element becomes eligible. |

A weakly consistent iterator, such as one from `ConcurrentHashMap`,
can run while writes occur and may see some of them. It gives no
point-in-time view of the entire collection. `Collections.synchronizedMap`
serializes operations on the wrapper. When iterating its views or composing
a check and update, hold the wrapper's monitor through the whole sequence,
and keep the backing map private. Fail-fast iterators on collections such as
`ArrayList` are for detecting bugs on a best-effort basis.
[Java 25 concurrent collections](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/package-summary.html)
[Java 25 Collections wrappers](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Collections.html)

Smallest code example:

```kotlin
import java.util.concurrent.ConcurrentHashMap

class SessionStore {
    private val sessions = ConcurrentHashMap<String, String>()

    fun put(token: String, userId: String) {
        sessions[token] = userId // thread-safe single map write
    }

    fun findUser(token: String): String? =
        sessions[token] // thread-safe single map read
}
```

<details>
<summary>Java version</summary>

```java
import java.util.concurrent.ConcurrentHashMap;

public final class SessionStore {
    private final ConcurrentHashMap<String, String> sessions = new ConcurrentHashMap<>();

    public void put(String token, String userId) {
        sessions.put(token, userId); // thread-safe single map write
    }

    public String findUser(String token) {
        return sessions.get(token); // thread-safe single map read
    }
}
```

</details>

Important nuance:

> A collection's thread-safety guarantees apply to the operations it documents.

Even with a concurrent map, two threads can read the same count and overwrite
each other's increment.

```mermaid
sequenceDiagram
    participant A as Thread A
    participant M as Concurrent map
    participant B as Thread B
    A->>M: Read count 0
    B->>M: Read count 0
    A->>M: Write count 1
    B->>M: Write count 1
    Note over M: One increment is lost
```

`counters.merge(company, 1, Integer::sum)` makes the increment atomic for
that key. Keep the remapping function short and free of network calls. For
an invariant across multiple values, protect the whole change with one lock
or replace one immutable snapshot atomically.

```java
record InventoryState(int available, int reserved) {
    InventoryState reserve() {
        if (available <= 0) {
            throw new IllegalStateException("Out of stock");
        }
        return new InventoryState(available - 1, reserved + 1);
    }
}

var inventory = new AtomicReference<>(new InventoryState(10, 0));
InventoryState updated = inventory.updateAndGet(InventoryState::reserve);
```

```kotlin
data class InventoryState(val available: Int, val reserved: Int) {
    fun reserve(): InventoryState {
        check(available > 0) { "Out of stock" }
        return InventoryState(available - 1, reserved + 1)
    }
}

val inventory = AtomicReference(InventoryState(10, 0))
val updated = inventory.updateAndGet { it.reserve() }
```

Read the reference once to see both counts from the same snapshot.
`updateAndGet` can call the function again after a competing write, so keep
side effects such as a database insert outside the function. A shared
inventory across service replicas needs a [database boundary](./05-concurrency-in-production.md#5-local-locks-are-not-global-correctness).
See the [Java 25 AtomicReference API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/atomic/AtomicReference.html).

The same ownership rule applies to values. A `ConcurrentHashMap<K, List<V>>`
with `ArrayList` values still needs a policy for list updates. Give each list
one owner, use its own thread-safe operations, or replace it with an
unmodifiable snapshot in a per-key computation. Capture a snapshot under
the same lock as the writes when several keys must agree at one instant.

### Hand off work with a capacity limit

```mermaid
flowchart LR
    P["Producer"] --> A{"offer before timeout"}
    A -->|Accepted| Q["Bounded FIFO buffer"]
    A -->|Full at timeout| R["Return busy"]
    Q -->|take| W["Worker"]
```

The following queue allows 64 pending export IDs. The producer gives
admission up to 20 ms, then gets `false` if no slot opens. The worker waits
for an item with `take`. Both calls can be interrupted. Let the owning
loop handle cancellation or restore the interrupt flag if it catches the
exception and exits without propagating it.

```java
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

final class ExportBuffer {
    private final BlockingQueue<String> pending = new ArrayBlockingQueue<>(64);

    boolean submit(String exportId) throws InterruptedException {
        return pending.offer(exportId, 20, TimeUnit.MILLISECONDS);
    }

    String next() throws InterruptedException {
        return pending.take();
    }
}
```

```kotlin
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.BlockingQueue
import java.util.concurrent.TimeUnit

class ExportBuffer {
    private val pending: BlockingQueue<String> = ArrayBlockingQueue(64)

    fun submit(exportId: String): Boolean =
        pending.offer(exportId, 20, TimeUnit.MILLISECONDS)

    fun next(): String = pending.take()
}
```

On a bounded queue, plain `offer` gives an immediate admission decision,
`put` waits for space, and the timed overload gives the wait a budget.
On the consumer side, `poll` can return null immediately, timed `poll`
waits for an item up to the specified timeout, and `take` waits for work.
Publish a fully built job before enqueueing it. Writes made before enqueue
are visible to the thread that removes or accesses that job through the
queue. Later mutation needs its own coordination. Manage worker shutdown
separately, for example by interrupting a worker waiting in `take` and
choosing whether to drain pending work first. [Java 25 BlockingQueue](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/BlockingQueue.html)

The 64 slots bound pending jobs per process. Bound in-flight work with
worker count or permits. FIFO defines removal order. With two workers,
job B can finish before job A. For per-customer ordering, route by
customer ID and execute each customer's jobs serially. Virtual threads
make waiting cheaper, while downstream connection limits and the need
for admission control still apply. For work that must survive process
failure or move across replicas, design with durable storage or a
broker and handle retries and duplicate delivery.
[Admission control](./05-concurrency-in-production.md#4-admission-control-beats-silent-queue-growth)
[Message brokers and delivery](../api/02-message-brokers-and-delivery-semantics.md)

---

## 7. Thread Pools, Blocking Work, and `CompletableFuture`

Thread pools are not free.

The first question is what kind of work the pool is doing:

- CPU-bound work
- blocking I/O
- mixed work that should probably be separated

Short rule:

> CPU-bound work and blocking I/O should not share sizing assumptions

Minimal `CompletableFuture` example:

```kotlin
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutorService

fun buildCheckout(userId: String, executor: ExecutorService): CompletableFuture<CheckoutView> {
    val cartFuture =
        CompletableFuture.supplyAsync({ cartClient.getCart(userId) }, executor) // start cart fetch in parallel
    val pricingFuture =
        CompletableFuture.supplyAsync({ pricingClient.getPricing(userId) }, executor) // start pricing fetch in parallel

    return cartFuture.thenCombine(pricingFuture, ::CheckoutView) // wait for both results, then build one response
}
```

<details>
<summary>Java version</summary>

```java
import java.util.concurrent.CompletableFuture;

public CompletableFuture<CheckoutView> buildCheckout(String userId) {
    CompletableFuture<Cart> cartFuture =
        CompletableFuture.supplyAsync(() -> cartClient.getCart(userId)); // start cart fetch in parallel
    CompletableFuture<Pricing> pricingFuture =
        CompletableFuture.supplyAsync(() -> pricingClient.getPricing(userId)); // start pricing fetch in parallel

    return cartFuture.thenCombine(pricingFuture, CheckoutView::new); // wait for both results, then build one response
}
```

</details>

Why this is useful:

- independent remote calls can run in parallel
- the code can stay clearer than nested callbacks

What to say carefully:

- do not hide blocking calls inside a fancy async chain
- know which executor runs the work
- timeouts and fallbacks still matter
- `CompletableFuture` helps with composition, but it does not by itself solve overload or pool saturation

---

## 8. Virtual Threads

Virtual threads make blocking Java code scale better.

The practical idea is simple:

- you keep a straightforward blocking style
- the JVM can schedule many lightweight virtual threads on fewer platform threads

Minimal example:

```kotlin
import java.util.concurrent.Executors

fun authorizeCheckout() {
    Executors.newVirtualThreadPerTaskExecutor().use { executor ->
        val payment = executor.submit { paymentClient.authorize() } // one blocking call in one virtual thread
        val inventory = executor.submit { inventoryClient.reserve() } // another call without one heavyweight platform thread per task
        payment.get()
        inventory.get()
    }
}
```

<details>
<summary>Java version</summary>

```java
import java.util.concurrent.Executors;

try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    executor.submit(() -> paymentClient.authorize()); // run one blocking remote call in its own virtual thread
    executor.submit(() -> inventoryClient.reserve()); // run another blocking remote call without tying up a platform thread
}
```

</details>

What virtual threads do help with:

- JDBC-heavy code
- service-to-service calls
- request fan-out with blocking clients

What they do not solve:

- race conditions
- bad locking
- missing backpressure
- finite JDBC or HTTP connection pools
- pinning problems when blocking work holds onto a carrier thread in the wrong places

Short rule:

> virtual threads improve the cost of blocking; they do not remove the need to design correctness

---

## 9. How To Compare Java, Kotlin, and Go Briefly

This note owns Java's memory and locking rules. For the cross-language choice
between platform threads, virtual threads, coroutines, and goroutines, see
[concurrency models](../architecture/08-concurrency-models-comparison.md).

---

## 10. Key Explanations To Keep Ready

- "I start by asking what state is shared and what rule must never be violated."
- "If one value changes alone, an atomic may be enough. If several values must move together, I think about locking or redesigning the state."
- "`volatile` helps with visibility, not with multi-step consistency."
- "For backend systems, concurrency is really about correctness, throughput, and blocking behavior together."

---

## 11. What To Internalize

- the first bug to explain is usually a race on shared mutable state
- `counter++` is not atomic
- `synchronized` is often the simplest correct answer
- atomics help for single-value coordination
- `volatile` is about visibility, not full safety
- concurrent collections help, but they do not replace workflow-level reasoning
- thread-pool sizing depends on workload type
- virtual threads improve scalable blocking I/O, not correctness

---

## 12. Further Reading

- Java Virtual Threads: https://openjdk.org/jeps/444
