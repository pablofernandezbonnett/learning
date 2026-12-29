# Java 21 and Later

You do not need to sound like a Java release-notes reader.

This document covers the modern Java topics that are worth knowing after the
baseline set of:

- records
- sealed types
- pattern matching
- virtual threads

These newer topics matter mostly as:

- awareness for newer JVM teams
- design vocabulary for newer JVM teams
- optional tools for future codebases

They are not all "use everywhere now" features.

---

## 1. Virtual Threads Are the Baseline Shift

Virtual threads are already the important production feature to understand.

Keep the practical mental model:

- write straightforward blocking code
- let the JVM schedule many lightweight tasks
- keep thinking about locks, coordination, and bottlenecks

What changes after that is not a new syntax war.
It is better structure around concurrency.

---

## 2. Structured Concurrency

Structured concurrency is about treating a group of related concurrent tasks as
one unit of work.

Why it matters:

- clearer cancellation
- clearer failure handling
- easier reasoning than "spawn tasks and hope they all get joined correctly"
- better observability for concurrent operations

Typical backend use case:

- one request needs 3 independent downstream calls
- if one fails badly, the others should be cancelled
- the whole operation should succeed or fail as one logical unit

That is what `StructuredTaskScope` is trying to make easier.

Practical stance:

- worth knowing
- worth mentioning when discussing modern JVM options
- not yet the same kind of mainstream baseline as virtual threads

Important status note:

- in JDK 25, structured concurrency is a **preview** API

Compile and run the JDK 25 example with preview features enabled. The
enclosing method must handle or declare `InterruptedException`. A failed
subtask surfaces as `StructuredTaskScope.FailedException`, which carries
the original cause.

```java
try (var scope = StructuredTaskScope.open()) {
    var pricing = scope.fork(() -> pricingClient.fetch(productId));
    var stock = scope.fork(() -> stockClient.fetch(productId));
    scope.join(); // throws FailedException if either subtask fails
    return new ProductView(pricing.get(), stock.get());
}
```

Kotlin coroutines express the same request-scoped fan-out when the clients
provide suspending calls.

```kotlin
suspend fun loadProduct(productId: String): ProductView = coroutineScope {
    val pricing = async { pricingClient.fetch(productId) }
    val stock = async { stockClient.fetch(productId) }
    ProductView(pricing.await(), stock.await())
}
```

Preview APIs can change across JDK releases.
Cancellation interrupts the other subtask, but that work must respond to
interruption. A call that ignores it can delay scope closure; keep downstream
deadlines as well.

That is the kind of backend scenario it targets:

- a bounded set of child tasks
- one request scope
- fail or cancel together

Use it when:

- one request fans out to a few downstream calls
- you want cancellation and failure to stay tied to the request
- `CompletableFuture` orchestration is starting to feel too manual

Do not reach for it first when:

- the team is still on a conservative Java baseline
- one blocking call is enough and there is no real need to branch one request into several parallel calls
- the problem is actually queueing, batching, or backpressure

---

## 3. Scoped Values

Scoped values are a safer, more structured alternative to some `ThreadLocal`
use cases.

The key idea:

- bind immutable contextual data for a bounded execution scope
- let callees read it without manually threading parameters everywhere
- avoid some of the lifecycle and leak problems of ad-hoc `ThreadLocal` usage

Typical use cases:

- request context
- correlation IDs
- security or tenant context
- metadata propagated through nested calls

Why they matter with virtual threads:

- they fit the "many lightweight tasks" model better
- they are easier to reason about than mutable thread-local state

Practical stance:

- useful to know
- especially relevant when a team uses virtual threads heavily
- not a reason to redesign everything immediately

Important status note:

- as of JDK 25, scoped values are **finalized**

Tiny mental model:

```java
private static final ScopedValue<String> CORRELATION_ID = ScopedValue.newInstance();

ScopedValue.where(CORRELATION_ID, requestId).run(() -> service.handle());
```

Kotlin can call the same JDK 25 API for synchronous work within the binding.

```kotlin
private val correlationId = ScopedValue.newInstance<String>()

ScopedValue.where(correlationId, requestId).run { service.handle() }
```

That is the simplified "carry context through this bounded execution" model.

Use it when:

- correlation IDs or tenant context need to flow through nested calls
- you would otherwise pass the same context through many method signatures
- you want a cleaner alternative to mutable `ThreadLocal` state

Do not treat it as:

- a replacement for explicit domain parameters everywhere
- a place to hide important business input
- an excuse to make request context global by default

---

## 4. String Templates

String templates looked promising because they could improve:

- interpolation readability
- safer string construction
- templated SQL / JSON / structured text scenarios

But the practical point for now is simple:

- do not build plans around them

Important status note:

- string templates were previewed earlier
- the feature was later **withdrawn**

So for current backend code, the stable tools remain:

- string concatenation where simple
- text blocks
- `formatted`
- proper query parameterization instead of string-building SQL

---

## 5. What Actually Matters for Production Code

If you are refreshing from Java 8 or 11, the priority order is still:

1. records
2. sealed types and pattern matching
3. virtual threads
4. awareness of scoped values
5. awareness of structured concurrency

Everything after that is secondary.

Why this order:

- the first three are already part of the practical stable baseline
- scoped values are now stable in JDK 25 but still optional for many teams
- structured concurrency is promising, but still preview and not yet a default production baseline

One more practical rule:

> Do not confuse "interesting JEP" with "new production baseline". For most
> backend teams, the production baseline is still records, sealed types,
> pattern matching, and virtual threads.

---

## 6. Spring Boot Relevance

The [backend lab](../../labs/backend-engineering/base-project.md) uses Java
25 LTS and Spring Boot 4.2.0. To try virtual threads in a Boot application, use
these settings in a test profile.

```yaml
spring:
  threads:
    virtual:
      enabled: true
  main:
    keep-alive: true
```

Virtual threads are daemon threads. `keep-alive` keeps the JVM running when
only daemon threads remain. With embedded Tomcat and standard Boot
configuration, check the request thread with
`Thread.currentThread().isVirtual()`. Check custom executors and schedulers
where they run. See the [Spring Boot virtual threads guide](https://docs.spring.io/spring-boot/reference/features/spring-application.html#features.spring-application.virtual-threads).

When a virtual thread waits in an operation that supports unmounting, the
JVM can use its carrier, the platform thread running it, for another task.

```mermaid
sequenceDiagram
    participant V as Virtual thread A
    participant C as Carrier thread
    participant B as Virtual thread B
    C->>V: Run A
    V-->>C: Unmount during supported I/O wait
    C->>B: Run B while A waits
    Note over V,C: A can resume on any available carrier
```

On Java 21, blocking inside `synchronized` can keep the virtual thread
mounted and tie up the carrier. Java 24 addressed monitor-related pinning,
though some native or foreign calls can still pin. A monitor still makes
threads wait for exclusive access. Use the JFR event `jdk.VirtualThreadPinned`
to diagnose long pinned waits. See [JEP 491](https://openjdk.org/jeps/491).

A virtual thread per I/O task still needs limits on the resources it calls.
See [concurrent source aggregation](./09-concurrent-source-aggregation.md)
and [JDBC connection pools](../spring-boot/26-jdbc-connection-pools.md).

---

## 7. Key Lines

- "Virtual threads are the main operational shift. Structured concurrency and scoped values are the next concepts to know."
- "Structured concurrency improves how related concurrent tasks fail and cancel together, but it is still a preview API."
- "Scoped values are the more modern answer to some ThreadLocal-style context propagation problems, and they are finalized in JDK 25."
- "String templates are interesting historically, but I would not treat them as part of the stable Java backend baseline."

---

## 8. What To Practice

If you want a practical refresh instead of only awareness:

1. take one use case where one request branches into several parallel calls and sketch it with `StructuredTaskScope`
2. compare that sketch to the same flow with `CompletableFuture` or executors
3. model correlation ID propagation once with `ThreadLocal` and once with `ScopedValue`
4. stop there unless the project genuinely benefits from more modern concurrency structure

The point is not to rewrite existing code.
The point is to understand when these tools are useful.

---

## 9. Further Reading

- [JEP 444: Virtual Threads](https://openjdk.org/jeps/444)
- [JEP 505: Structured Concurrency](https://openjdk.org/jeps/505)
- [JDK 25 `StructuredTaskScope` API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/StructuredTaskScope.html)
- [JEP 506: Scoped Values](https://openjdk.org/jeps/506)
- [JEP 465: String Templates](https://openjdk.org/jeps/465)
