# Backend Maintenance Roadmap

```mermaid
flowchart TD
    Repo["Learning repository<br/>Topics, examples and practice"]
    Matrix["Skills matrix<br/>Priorities and observed gaps"]
    Lab["Backend Engineering Lab<br/>Independent maintenance tickets"]
    Expat["Expat Admin Copilot<br/>Japanese administrative assistance"]
    Tools["Shared tools and practices<br/>Docker, CI/CD, Terraform, Ollama, local AI, ChatGPT and Codex"]
    Repo --> Matrix
    Matrix --> Lab
    Matrix --> Expat
    Tools -.-> Lab
    Tools -.-> Expat
```

The Lab develops professional fluency through maintenance work. Expat Admin
Copilot develops a product around Japanese administrative sites, contextual
assistance, translation and privacy. Both can reuse knowledge and tooling.
Lab tickets have their own starting points and can use synthetic data and
simulated dependencies.

## Priorities

These weights describe intended technical effort over several tickets. Java
and Spring recur in other areas. AI-assisted work is available throughout the
programme, and model integration gets a case when it serves a business need.

| Area | Focus | Weight |
| --- | --- | --- |
| Architecture and patterns | Deepen | 20% |
| Distributed systems | Deepen | 15% |
| Concurrency | Deepen | 15% |
| Docker and CI/CD | Learn | 20% |
| Cloud and infrastructure | Learn | 15% |
| General Java and Spring | Refresh | 10% |
| AI and emerging technologies | Explore | 5% |

## Candidate topics

Use these topics and exercise seeds when choosing future tickets. Confirm a
learning gap through an attempt or explanation. The links show available
material and help the author find a precise reading for the eventual ticket.

| Topic | What it means in practice | Exercise seeds and reference |
| --- | --- | --- |
| Architecture and domain modelling | Assign business rules and state to a clear owner. Choose module boundaries and decide when layered, modular or hexagonal structure earns its cost. | Refactor a discount policy. Define boundaries for checkout and inventory. [Modular monolith](../../topics/spring-boot/23-practical-modular-monolith-in-spring.md) · [DDD](../../topics/architecture/09-domain-driven-design.md) |
| Distributed workflows and integration | Handle synchronous and asynchronous calls, timeouts, retries and circuit breakers. Reason about partial success, delivery semantics, eventual consistency, outbox, sagas and tracing. | Make order creation idempotent. Handle an uncertain payment result. Compare outbox and a direct publish after a commit. [Integration patterns](../../topics/architecture/README.md) · [Delivery semantics](../../topics/api/02-message-brokers-and-delivery-semantics.md) |
| Concurrency and business correctness | Preserve invariants under competing operations. Use isolation, conditional updates or locks at the data boundary. Compare Java executors and virtual threads when request execution is the concern. | Compete for the last stock unit. Compare optimistic and pessimistic locking. Bound concurrent calls to downstream services. [Database locks](../../topics/databases/02-database-locks-and-concurrency.md) · [Java concurrency](../../topics/java/05-concurrency-in-production.md) |
| Docker and CI/CD | Package and start a service repeatably. Practise images, multi-stage builds, Compose health, networking and volumes, then automate build, verification, artefacts and release. | Containerise the service and run it with PostgreSQL. Build and verify it in CI. Practise release and rollback. [DevOps](../../topics/devops/README.md) · [Safe production change](../../paths/safe-production-change-loop.md) |
| Cloud and infrastructure | Understand compute, networking, storage, managed databases, IAM, configuration, secrets, cost and recovery. Review and repeat infrastructure changes using Terraform. | Review a plan for a small environment. Deploy a small service. Plan a backup and restore check. [Cloud](../../topics/cloud/README.md) · [Terraform workflow](../../topics/cloud/02-infrastructure-as-code-and-platform-boundaries.md) |
| Java, Spring and API fundamentals | Recover fluency in modern Java, collections, generics, streams, exceptions and immutable models. Apply injection, HTTP, validation, error contracts and framework transactions. | Add an order cancellation policy. Model payment outcomes. Check invalid inputs and error responses. [Java](../../topics/java/README.md) · [Spring](../../topics/spring-boot/README.md) · [API design](../../topics/api/01-api-design.md) |
| Relational data and migrations | Model constraints and transactions, inspect generated SQL and query plans, and evolve an existing schema or framework version safely. | Fix an N+1 query. Measure an index or pagination change. Support two app versions during a schema change. Practise a dependency upgrade. [JPA](../../topics/spring-boot/04-jpa-hibernate-performance-traps.md) · [SQL lab](../sql-query-review/README.md) · [Flyway](../../topics/spring-boot/19-flyway-and-schema-migrations.md) |
| Testing, code review and delivery workflow | Use Git and review to surface business risks. Choose unit, contract or integration evidence and use the real database when its behaviour matters. | Review a stock change. Plan a regression check. Check a change against an external API contract. [Testing](../../topics/testing/README.md) · [Git](../../topics/git/01-git-practical-baseline.md) |
| Security | Define access and data boundaries. Verify authentication, authorisation, secret handling and safe logging. | Verify administrator access and order ownership with role and ownership tests. [Spring security baseline](../../topics/spring-boot/24-spring-security-actuator-and-testing-baseline.md) · [Secrets and logging](../../topics/security/07-secrets-logging-and-secure-sdlc.md) |
| Reliability and incidents | Interpret logs, traces and metrics to narrow a production symptom, mitigate impact, verify recovery and record what happened. | Investigate a latency regression after release. Confirm mitigation from supplied signals. [Incident triage](../../topics/sre/04-incident-response-and-triage.md) |
| AI integration and evaluation | Use local models or service adapters for structured extraction, classification, search and document retrieval. Validate outputs and evaluate fallbacks, reliability and privacy. | Extract product attributes with Ollama or a simulated provider. Validate before persistence. Compare a small semantic retrieval set. [AI backend path](../../paths/ai-backend-engineering.md) · [Model boundary examples](../../topics/python/05-llm-application-boundaries.md) |
| System design and interview practice | Explain requirements, constraints, alternatives and failure behaviour. Record a decision you can revisit and defend. | Sketch checkout to fulfillment. Explain a delivery or storage trade-off from a completed ticket. [Checkout case](../../topics/system-design/checkout-to-fulfillment-end-to-end.md) · [Decision records](../../topics/solutions-architecture/05-adrs-and-stakeholder-communication.md) |

The [initial ticket index](./tickets/README.md) orders these cases by learning
stage and puts simpler work first within each topic. Use the
[ticket authoring guide](./ticket-authoring.md) when you turn another seed into
a case.

## Practical sequence

1. Run [BE-001](./tickets/BE-001-stock-reservation-review.md) and use the
   experience to calibrate the reading, feedback and session length.
2. Run the [base project](./base/README.md) and use its small inventory slice
   and verification command to get oriented.
3. Prepare one runnable maintenance case from an identified starting revision.
   A stock correctness case makes a natural first use of the base.
4. Extend the lab when a case needs more support. Practise container packaging
   and CI on the base, then choose bounded cloud, distributed workflow or AI
   cases from the catalog.
