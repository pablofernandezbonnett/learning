# DesignGurus Reading Map

Pick a design decision, read the linked reference, and explain what you
would measure or verify before applying it. These DesignGurus resources
are publicly readable. The GitHub guide is the free companion to their
course.

- Work through building blocks, practice questions, and distributed-system case studies. [Grokking System Design on GitHub](https://github.com/design-gurus/grokking-system-design)
- Review worker competition, fan-out, and replay before designing a message flow. [Messaging patterns](https://www.designgurus.io/blog/message-patterns)
- Use the public cheat sheet to name a candidate algorithm, then justify it from the constraints. [Coding patterns cheat sheet](https://www.designgurus.io/course-play/grokking-the-coding-interview/doc/coding-patterns-a-cheat-sheet)
- Browse short explainers for a topic you want to revisit. [System Design Nuggets archive](https://designgurus.substack.com/)

## Connect the topics to this repository

| Topic | What to decide | Read here |
| --- | --- | --- |
| Load balancing, forward and reverse proxies, gateways, CDNs and rate limiting | Who owns the policy, which work should be skipped, and where does excess traffic go? | [Networking](../architecture/04-networking-fundamentals.md), [gateway roles](../architecture/17-gateway-vs-bff-vs-edge-patterns.md), [rate limits](../api/11-rate-limiting.md) |
| Queue, pub/sub, stream | Who gets a copy, how is progress tracked, and can a new consumer replay retained data? A worker can see redeliveries after a failure. | [Broker delivery semantics](../api/02-message-brokers-and-delivery-semantics.md) |
| Caching layers and circuit breakers | Which work can a hit avoid, how stale can it be, and what happens when a dependency slows down? | [Caching](../architecture/07-caching-strategies.md), [resilience](../architecture/02-resiliency-patterns.md) |
| Replication, partitioning, sharding and consistent hashing | Identify whether you need redundant copies, a smaller scan, or distributed data ownership. Check skew and cross-shard queries before choosing a key. | [Database scaling](../databases/05-database-scaling.md), [consistent hashing](../architecture/10-consistent-hashing.md) |
| MongoDB or DynamoDB | Write the chat queries first. Compare conversation history, a hot conversation, and a new moderation query. Work out keys, indexes, and fan-out for each. | [MongoDB](../databases/07-mongodb-in-depth.md), [DynamoDB](../databases/09-dynamodb.md) |
| Monolith or services | Which component actually needs independent rollout, capacity, or failure isolation? | [Deployment boundaries](../architecture/01-monolith-vs-microservices.md) |
| OAuth, OpenID Connect, JWT and SSO | Separate user identity, API authorization, token format, and the sign-in session. | [OAuth and OIDC](../appsec/06-oauth2-and-openid-connect.md), [JWT](../appsec/05-jwt.md) |
| QPS, throughput, p99, SLOs, RPO and RTO | Estimate average and peak load separately, then name the user-visible latency and recovery targets. | [Capacity planning](../sre/05-capacity-planning-and-load-shedding.md), [SLOs](../sre/02-sli-slo-and-error-budgets.md), [disaster recovery](../sre/07-disaster-recovery.md) |
| SQL evaluation, missing matches, indexes, plans and isolation | Predict the returned rows before checking the plan. Explain what a concurrent writer can change. | [SQL refresh](../databases/03-sql-refresh-for-backend-engineers.md), [query plans](../databases/08-query-optimization.md), [isolation and locks](../databases/02-database-locks-and-concurrency.md) |
| Pagination and identifiers | Decide the order, tie-breaker, visibility during paging, and whether writers can allocate IDs independently. | [API pagination](../api/01-api-design.md#offset-or-cursor-pagination), [ID allocation](../databases/05-database-scaling.md#choose-an-id-allocation-policy) |
| Data structures and complexity | Identify whether you need exact answers or estimates. Compare the operation count, memory, and worst case under the actual limits. | [Algorithm patterns](../algorithms/01-core-patterns.md), [data structures](../java/10-data-structures-for-system-design.md) |
| Saga, outbox, CQRS, event sourcing, bulkheads, backpressure, 2PC and leader election | Name which operation can fail halfway, who decides recovery, and how retries or stale leaders are handled. | [Workflow choices](../architecture/16-distributed-workflow-pattern-choice.md), [resilience](../architecture/02-resiliency-patterns.md), [leader election](../architecture/12-consensus-and-leader-election.md) |

## Read the database decisions in context

Compare the workload, migration constraints, and operational costs in the
original accounts. These cases describe a particular system and period.

- **Discord.** Compare data layout, hot partitions, and tail latency before and after the message-store migration. [How Discord stores trillions of messages](https://discord.com/blog/how-discord-stores-trillions-of-messages)
- **Slack.** Look at what the routing layer adds when scaling MySQL. [Scaling datastores with Vitess](https://slack.engineering/scaling-datastores-at-slack-with-vitess/)
- **Uber.** Read the historical engine choice against the team's write workload and operational constraints. [Postgres to MySQL migration](https://www.uber.com/us/en/blog/postgres-to-mysql-migration/)
- **Notion.** Explain why keeping workspace data together helps and what migration work it creates. [Sharding Postgres at Notion](https://www.notion.com/blog/sharding-postgres-at-notion)
- **Figma.** Trace the stages used to grow database capacity and isolate load. [How Figma scaled its databases](https://www.figma.com/blog/how-figmas-databases-team-lived-to-tell-the-scale/)
