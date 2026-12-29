# JDBC Connection Pools in Spring Boot

When a request needs SQL, HikariCP lends it a JDBC connection. A virtual
thread waiting for a connection is cheap to schedule, but the database still
has a finite number of sessions and finite CPU and I/O. Size the pool across
replicas, then measure how much time requests spend borrowing and holding
connections.

```mermaid
flowchart LR
    Work[Concurrent requests] --> Pool[HikariCP pool]
    Pool -->|Connection available| DB[(PostgreSQL)]
    Pool -->|All connections borrowed| Wait[Wait up to acquisition timeout]
```

## Budget Connections Across Replicas

If PostgreSQL allows 100 sessions and the service has a budget of 60 after
reserving capacity for other workloads and administration, six simultaneous
replicas can each have at most ten connections. Count pools across services,
autoscaling limits, and overlapping replicas during rolling deployments.
PostgreSQL's `max_connections` is a session ceiling. Query throughput can
saturate much earlier. See [PostgreSQL connection settings](https://www.postgresql.org/docs/17/runtime-config-connection.html).

For a first estimate, multiply throughput by average connection hold time.
At a steady 200 transactions/s and 30 ms of hold time per transaction,
about six connections are busy on average, assuming one connection per
transaction. Use a load test to account for bursts and slow queries.

## Separate Connection Wait from Query Execution

This documentation example uses the lab's
[Spring Boot baseline](../../labs/backend-engineering/base-project.md) and
assumes a Boot-managed Hikari data source. The values illustrate a pool
budget and an acquisition timeout in milliseconds.

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 10
      connection-timeout: 500
```

`maximum-pool-size` includes borrowed and idle connections.
`connection-timeout` limits how long callers wait for a connection.
Set the query or statement timeout separately and fit both phases into
the request budget. Check the driver and database behavior for socket
timeouts and cancellation. See [HikariCP configuration](https://github.com/brettwooldridge/HikariCP#configuration-knobs-baby).

## Borrow Late and Release Early

Read a remote feed and parse it before entering the write transaction. Once
the connection is checked out, an HTTP wait inside the transaction can keep it
unavailable to other requests. Use a Spring-managed persistence bean so the
call goes through the transaction proxy.

```mermaid
sequenceDiagram
    participant W as Source worker
    participant H as Feed API
    participant P as Persistence bean
    participant D as PostgreSQL
    W->>H: Fetch feed
    H-->>W: Feed response
    Note over W: Parse and normalize listings
    W->>P: saveJobs through proxy
    P->>D: Execute writes in transaction
    D-->>P: Commit
    P-->>W: Return and release connection
```

In this sketch, `JobStore` executes the JDBC batch and is supplied as a
Spring bean. The caller passes normalized snapshots after the fetch.

```java
@Service
public class JobPersistenceService {
    private final JobStore store;

    public JobPersistenceService(JobStore store) {
        this.store = store;
    }

    @Transactional
    public void saveJobs(List<JobSnapshot> jobs) {
        store.upsertAll(jobs);
    }
}
```

```kotlin
@Service
class JobPersistenceService(private val store: JobStore) {
    @Transactional
    fun saveJobs(jobs: List<JobSnapshot>) {
        store.upsertAll(jobs)
    }
}
```

The imperative Spring transaction belongs to the worker thread that starts
it. A second virtual thread opens its own transaction when it calls the
persistence bean. With `REQUIRES_NEW`, an outer transaction can still hold a
connection as the inner transaction borrows another. See
[Spring transaction boundaries](./03-transactions-and-isolation.md).

## Diagnose Pool Saturation

Compare active connections, pending borrowers, acquisition latency, and
connection hold time with query duration, locks, and database CPU and I/O.
If the pool is full while PostgreSQL is saturated, investigate expensive
queries and long transactions first. If queries stay fast and PostgreSQL
has spare capacity, test a small increase within the replica budget and
compare tail latency and throughput. A separate concurrency limit can
reserve capacity for interactive requests when batch work shares the pool.
