# Choosing a Concurrency Model

Concurrency lets work overlap. The useful choice is about what the work does
while it waits, how tasks are cancelled, and which state they share. A lighter
task model can support more waiting operations; it does not make a database,
CPU, or remote provider faster.

## Start With the Work and What It Shares

- **Concurrency** means several tasks can make progress over the same
  period, even if one CPU core takes turns running them. **Parallelism**
  means work runs at the same instant, for example on several cores.
- A **process** has its own memory address space. **Threads** within a
  process can share memory. A **thread pool** reuses workers and controls
  how many tasks can occupy those workers at once. Bound its pending queue
  as well if arrivals can outpace completions.
- A **synchronous** operation returns its result before the caller continues
  past the call. An **asynchronous** operation lets the caller continue and
  receive the result later. **Blocking I/O** occupies the calling thread
  while it waits. With **non-blocking I/O**, the runtime can use the thread
  for other work while waiting for readiness or completion. An asynchronous
  interface can still delegate to a worker that blocks.

Shared mutable state needs a rule for concurrent access. A **race condition**
occurs when correctness depends on the order in which work happens. A counter
increment can lose an update when two tasks read the same value before either
writes. An **atomic** operation makes a change indivisible to competing
operations. A **mutex** gives one task exclusive access to a section that
must run together. A **semaphore** gives out a limited number of permits,
for example to cap active outbound calls. Thread safety means the documented
behavior holds under concurrent use. Check how several operations compose
when they must protect one rule together.

A **deadlock** happens when tasks wait on each other in a cycle. If two tasks
need the same two locks, use a consistent acquisition order where possible.
Keep lock scopes short, especially around slow I/O.

### Diagnose a Lack of Progress

| Symptom | What to look for | What helps |
| --- | --- | --- |
| **Livelock** | Two workers repeatedly release a lock and retry in sync. Both are active and neither finishes. | Break symmetry with an ordering rule or bounded retries with randomized backoff. |
| **Starvation** | Work completes, but a particular task keeps losing access to CPU time or a shared resource. | Use a fair admission policy or aging, which raises the priority of work as it waits. |
| **Priority inversion** | A high-priority task waits for a lock held by a low-priority task while medium-priority work delays the holder. | Keep critical sections short. Where supported, priority inheritance temporarily raises the holder's priority so it can finish and release the lock. |

## Ask Three Questions First

1. Is the workload mostly waiting for I/O or using CPU?
2. Which mutable state can several tasks touch, and where is its real owner?
3. How many tasks may be in flight, and what happens when the request is
   cancelled or its deadline expires?

| Model | Useful fit | Main caution |
| --- | --- | --- |
| Platform threads and bounded pools | Modest concurrency, blocking libraries, or CPU work | Blocked threads and queued work consume finite capacity |
| Java virtual threads | Many concurrent blocking-style I/O tasks | They do not speed up one task or increase downstream capacity |
| Kotlin coroutines | Coroutine-aware I/O and structured asynchronous composition | A blocking call still occupies a thread unless handled appropriately |
| Go goroutines | Concurrent workers or pipelines in a Go service | Channels do not remove shared-state races or the need for cancellation |

These models are options within a language and runtime, not architectural
labels for whole systems. Go code can use shared memory and mutexes; Java or
Kotlin code can pass messages between workers. Choose the model that fits the
libraries and operational limits already present.

## Bound Fan-Out Regardless of Model

Suppose one request asks 100 stores for stock. Launching 100 lightweight
tasks may reduce thread pressure, but it can still overload the HTTP client,
stores, or database. Set an overall deadline, limit concurrent calls, and
decide whether a partial result is acceptable. Cancel or stop unnecessary
work when the caller leaves, where the libraries support it.

### Exercise with a Bounded Work Queue

A producer schedules stock lookups and four workers pull them from a queue.
The stock service slows down and the queue fills. Draw the handoff and mark
the maximum number of calls in flight, what the producer does when the queue
is full, and what happens to lookups waiting past their deadline.

**Check your reasoning.** With one call per worker, four calls can be in
flight in this pool. Bound the queue separately. When it fills, slow the
producer if it can wait or reject work promptly if the deadline rules out a
wait. This feedback is *backpressure*. Skip jobs whose deadline already
expired and request cancellation of active work where the dependency supports
it. If the limit applies across replicas, account for the combined calls.

For production pool limits, request budgets, and admission control, see
[concurrency in production](../java/05-concurrency-in-production.md).
For Java memory visibility and locks, see [Java concurrency and the
JMM](../java/02-java-concurrency-and-jmm.md). For Kotlin's suspending calls
and structured cancellation, see [coroutines for
backend](../kotlin/03-kotlin-coroutines-for-backend.md).

## Separate Local Coordination From Shared Truth

A mutex protects state inside one process. It cannot stop another replica
from updating the same stock row. Put the final inventory or payment rule at
the shared write boundary, often using a conditional database update or
transaction. See [database locks and
concurrency](../databases/02-database-locks-and-concurrency.md).

If the question is which *instance* should perform a background task, use
[leader election and leases](./12-consensus-and-leader-election.md). Choosing
one worker is a different problem from choosing a thread or coroutine model.

## Decision Rule

Choose the simplest task model supported by the stack, then bound in-flight
work and protect shared state at its owner. Higher concurrency is useful only
while downstream capacity and correctness hold.

## Further Reading

- [Java virtual threads](https://docs.oracle.com/en/java/javase/26/core/virtual-threads.html).
- [Kotlin coroutines basics](https://kotlinlang.org/docs/coroutines-basics.html).
