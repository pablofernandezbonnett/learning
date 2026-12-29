# Concurrent Source Aggregation

A job aggregator fetches listings from independent sources. One slow feed
should leave listings from healthy feeds available. Start with a bounded batch
of sources and give each source its own result. The batch owns the wait budget
and each client owns the timeout for the operation it runs.

## Fetch in Parallel and Collect Per-Source Results

Fan-out starts independent tasks. Fan-in collects their outcomes. Each worker
fetches and parses outside a database transaction, then calls a Spring
persistence bean for the write.

```mermaid
flowchart TD
    A[Bounded batch of sources] --> B[Submit one task per source]
    B --> C[Fetch and parse source A]
    B --> D[Fetch and parse source B]
    C --> E[Commit a short transaction]
    D --> F[Record source failure]
    E --> G[Collect one outcome per source]
    F --> G
```

This Java 25 example assumes that `processSource` returns a failed outcome for
expected errors such as an invalid feed, propagates interruption, and lets
unexpected errors reach the coordinator. `Fetched` with a count of zero
represents a successful empty feed. A cancelled task may already have
committed a write, so a later attempt must tolerate replay.

```java
sealed interface SourceResult permits Fetched, Failed, TimedOut {}
record Fetched(String source, int jobCount) implements SourceResult {}
record Failed(String source, String reason) implements SourceResult {}
record TimedOut(String source) implements SourceResult {}

List<SourceResult> processBatch(List<String> sources) throws InterruptedException {
    var batch = List.copyOf(sources);
    if (batch.size() > 20) {
        throw new IllegalArgumentException("Process at most 20 sources per batch");
    }

    List<Callable<SourceResult>> tasks = batch.stream()
        .<Callable<SourceResult>>map(source -> () -> processSource(source))
        .toList();
    var results = new ArrayList<SourceResult>(batch.size());

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        var futures = executor.invokeAll(tasks, 10, TimeUnit.SECONDS);
        for (int i = 0; i < futures.size(); i++) {
            var future = futures.get(i);
            var source = batch.get(i);
            try {
                results.add(future.get());
            } catch (CancellationException e) {
                results.add(new TimedOut(source));
            } catch (ExecutionException e) {
                logger.error("Unexpected failure for source {}", source, e.getCause());
                results.add(new Failed(source, "unexpected failure"));
            }
        }
    }
    return List.copyOf(results);
}
```

```kotlin
import java.util.concurrent.Callable
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

sealed interface SourceResult
data class Fetched(val source: String, val jobCount: Int) : SourceResult
data class Failed(val source: String, val reason: String) : SourceResult
data class TimedOut(val source: String) : SourceResult

fun processBatch(sources: List<String>): List<SourceResult> {
    val batch = java.util.List.copyOf(sources)
    require(batch.size <= 20) { "Process at most 20 sources per batch" }

    val tasks = batch.map { source -> Callable<SourceResult> { processSource(source) } }
    return Executors.newVirtualThreadPerTaskExecutor().use { executor ->
        executor.invokeAll(tasks, 10, TimeUnit.SECONDS).mapIndexed { index, future ->
            val source = batch[index]
            try {
                future.get()
            } catch (_: CancellationException) {
                TimedOut(source)
            } catch (error: ExecutionException) {
                logger.error("Unexpected failure for source {}", source, error.cause)
                Failed(source, "unexpected failure")
            }
        }
    }
}
```

Use configured source IDs for logs and outcomes. The sample expects a
`processSource(String)` method and a service logger. The coordinator alone
mutates the result list. Results come back in input order. Use
`ExecutorCompletionService` when the caller needs results as they arrive.
Calling `get()` immediately after each `submit()` would make the loop serial.

Timed `invokeAll` cancels unfinished tasks. Executor closure still waits for
workers to terminate. Use interruption-aware operations and configure HTTP
and SQL timeouts from the remaining budget if a caller has a strict deadline.
See the [Java 25 ExecutorService API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ExecutorService.html).

## Make Repeated Writes Safe

Use the source ID and the listing's external ID as the database identity.
Make both columns `NOT NULL`. Record when the listing was observed and keep
that timestamp across retries of the same observation. The sample uses JDBC
bind parameters and assumes a non-null `observed_at`.

```sql
CREATE UNIQUE INDEX jobs_source_external_id_uq ON jobs (source, external_id);

INSERT INTO jobs (source, external_id, title, observed_at)
VALUES (?, ?, ?, ?)
ON CONFLICT (source, external_id) DO UPDATE
SET title = EXCLUDED.title, observed_at = EXCLUDED.observed_at
WHERE jobs.observed_at < EXCLUDED.observed_at;
```

The unique index protects listing identity across replicas. The time predicate
keeps a late retry from overwriting a newer observation. If the source
provides a reliable revision, use it to order updates. Keep previous listings
when a source fails, and define when a successful feed is authoritative enough
to remove missing listings. See [PostgreSQL INSERT](https://www.postgresql.org/docs/17/sql-insert.html).

## Keep the Limits Separate

- Bound concurrent batches as well as sources per batch. Page large inputs
  so pending tasks stay within a known limit.
- Use a semaphore per dependency to cap calls in flight and a rate limiter to
  control how often new calls start. Ten permits cover roughly 100 calls/s
  at 100 ms per call, or 10 calls/s at one second per call, in an ideal steady
  state. Local limits multiply with replicas.
- Use permitted feeds or APIs and respect their quotas and `Retry-After`.
  Retry eligible transient failures within the same budget, with backoff
  and jitter to avoid sending retries together.
- Test an empty feed, a failed feed, an interrupted batch, and two replicas
  replaying the same observation. Measure rejected work, timeouts, SQL
  acquisition time, and results by source.

See [concurrency in production](./05-concurrency-in-production.md) for
admission control, [load shedding](../sre/05-capacity-planning-and-load-shedding.md)
for overload behavior, and [JDBC pool sizing](../spring-boot/26-jdbc-connection-pools.md)
for the persistence boundary.
