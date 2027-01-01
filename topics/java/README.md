# Java and JVM

Use this folder as a practical Java refresh when your mental model is strongest
in Java `8` or `11` and needs updating for modern backend work.

Focus:

- JVM memory and garbage collection behavior
- profiling, `JIT`, and retention diagnostics
- concurrency, visibility, and the Java Memory Model (`JMM`)
- language features that matter in day-to-day backend code
- production concurrency issues such as pool saturation and request overload

Working style:

- explain runtime behavior before language trivia
- keep concurrency tied to real backend failure modes instead of academic examples
- use Java `25` LTS as the reference for this refresh
- treat records, sealed types, pattern matching, and virtual threads as the modern stable baseline to reopen first
- treat Java as the main example language for JVM refresh material, using Kotlin comparison only when it clarifies transfer or tradeoff

## Recommended Order

1. [01-jvm-memory-and-gc.md](./01-jvm-memory-and-gc.md): heap, stack, metaspace, allocation, and GC behavior
2. [06-jit-profiling-and-memory-leaks.md](./06-jit-profiling-and-memory-leaks.md): how `JIT`, profiling, and retention thinking help diagnose real JVM problems
3. [02-java-concurrency-and-jmm.md](./02-java-concurrency-and-jmm.md): race conditions, visibility, `volatile`, locks, atomics, executors, and the `JMM`, meaning the rules that decide when one thread can see another thread's writes
4. [03-modern-java-for-backend-engineers.md](./03-modern-java-for-backend-engineers.md): records, sealed types, pattern matching, and modern backend-friendly language features
5. [08-java-backend-engineering-cheatsheet.md](./08-java-backend-engineering-cheatsheet.md): practical Java backend judgment for clean code, side effects, performance, concurrency, scalability, and distributed-system hints
6. [05-concurrency-in-production.md](./05-concurrency-in-production.md): pool saturation, admission control, request budgets, and when local locks stop being enough
7. [Concurrent source aggregation](./09-concurrent-source-aggregation.md) applies fan-out, cancellation, partial results, and idempotent writes in one workflow.
8. [Collections and modeling](./07-java-collections-and-modeling-cheatsheet.md) covers arrays, lists, maps, sets, trees, heaps, queues, stacks, and immutable boundaries.
9. [04-modern-java-21-plus-notes.md](./04-modern-java-21-plus-notes.md): structured concurrency, scoped values, and newer post-21 awareness

## Working Loop

1. refresh one document at a time
2. map each topic to real systems you already know
3. keep one or two short explanations per topic
4. stop when the mental model feels current again

If time is limited:

1. read `03` first
2. read `02` second
3. read `08` third if the gap is practical engineering judgment rather than language syntax
4. read `05` fourth
5. read `07` fifth if collection-choice judgment feels rusty
6. read `01` sixth if JVM/runtime behavior feels rusty
7. read `06` seventh if production diagnostics feel weak
8. treat `04` as awareness material after the stable baseline is warm

## Companion Lab

Use [../../labs/java-modern-features/README.md](../../labs/java-modern-features/README.md)
for small Java `21` exercises focused on records, sealed types, pattern
matching, and virtual threads.

Its second exercise covers request budgets with virtual threads.

For concurrency drills, also use
[Kotlin backend boundary exercises](../../labs/kotlin-backend-examples/README.md),
especially JVM and production concurrency.

For the Kotlin coroutine model, use
[../kotlin/03-kotlin-coroutines-for-backend.md](../kotlin/03-kotlin-coroutines-for-backend.md).

## Stable Modern Baseline

The modern Java backend baseline worth treating as normal and usable today is:

- records
- sealed types
- pattern matching for `switch`
- virtual threads

That is the part to internalize first.

Treat these as secondary awareness until the baseline above feels natural:

- structured concurrency
- scoped values

Why:

- the first group already changes day-to-day modeling and concurrency style
- the second group is useful, but you do not need it before you can write or review modern backend code well

## Judgment Companion

Start with the [collection selection table](./07-java-collections-and-modeling-cheatsheet.md#1-strong-defaults-worth-remembering)
to choose by lookup, order, update cost, and ownership. Then use
[concurrent collections](./02-java-concurrency-and-jmm.md#6-concurrent-collections)
to review atomic updates, iteration under writes, and bounded handoff.
For practice, connect those decisions to
[algorithm drills](../algorithms/README.md) and
[production concurrency](./05-concurrency-in-production.md).

[Data structures for system design](./10-data-structures-for-system-design.md) covers graphs, tries, circular buffers, and bitmaps.

Use [08-java-backend-engineering-cheatsheet.md](./08-java-backend-engineering-cheatsheet.md)
when the gap is broader and you want the typical senior-backend refresh:

- how to shape service methods cleanly
- how to make side effects explicit
- what practical performance work usually means
- what to remember about concurrency without becoming a JVM internals specialist
- what actually makes a system scalable
- which distributed-system hints matter most in day-to-day Java backend work

## If You Are A Spring Boot Engineer

After this folder, reopen these next:

1. [../spring-boot/01-spring-boot-fast-review.md](../spring-boot/01-spring-boot-fast-review.md)
2. [../spring-boot/03-transactions-and-isolation.md](../spring-boot/03-transactions-and-isolation.md)
3. [../spring-boot/04-jpa-hibernate-performance-traps.md](../spring-boot/04-jpa-hibernate-performance-traps.md)

That is where the Java refresh reconnects to:

- request handling
- transactions
- persistence behavior
- runtime tradeoffs in real services

## Core Rule

- prefer depth on a few high-value topics over shallow coverage of everything
- memory, profiling, concurrency, and modern language features give the highest return
- use Java `25` LTS for the collections and concurrency review
