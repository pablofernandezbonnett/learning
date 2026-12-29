# Backend Engineering Lab Tickets

Start with refresh cases, deepen the skills you already use, then close gaps
with the foundational exercises. Within each topic, read left to right from
the narrower case to the one with more conditions or boundaries. Ticket IDs
stay stable. Each case has its own starting point, so you can skip ahead when
a particular skill is relevant.

## Refresh

Start with bounded cases on familiar ground.

| Candidate topic | Suggested order |
| --- | --- |
| Security | [BE-019 Keep payment failures diagnosable without sensitive fields](./BE-019-safe-payment-logging.md) → [BE-018 Verify customer and support order access](./BE-018-order-access-matrix.md) |
| Testing, code review and delivery workflow | [BE-001 Review a stock reservation change](./BE-001-stock-reservation-review.md) |
| JVM, Spring and API fundamentals | [BE-013 Preserve useful errors on stock adjustments](./BE-013-api-error-contract.md) → [BE-012 Make payment outcomes explicit in Java and Kotlin](./BE-012-payment-outcome-types.md) |

## Deepen

Move from a local decision to cases with more state, boundaries or failure modes.

| Candidate topic | Suggested order |
| --- | --- |
| Testing, code review and delivery workflow | [BE-016 Protect shipment clients from a response change](./BE-016-carrier-contract-tests.md) → [BE-017 Choose the smallest checks for an order change](./BE-017-order-test-boundaries.md) |
| Architecture and domain modelling | [BE-002 Extract an order discount policy](./BE-002-discount-policy.md) → [BE-003 Give inventory ownership of reservations](./BE-003-inventory-module-boundary.md) |
| Relational data and migrations | [BE-014 Remove repeated item queries from the order list](./BE-014-order-query-count.md) → [BE-015 Allow old and new order versions to coexist](./BE-015-expand-contract-status.md) |
| Concurrency and business correctness | [BE-006 Prevent two successful claims on the last unit](./BE-006-last-unit-race.md) → [BE-007 Bound catalog enrichment by the request budget](./BE-007-bound-enrichment-fanout.md) |
| Distributed workflows and integration | [BE-004 Handle a repeated order request](./BE-004-idempotent-order-create.md) → [BE-005 Keep order events recoverable after commit](./BE-005-outbox-crash-windows.md) |
| Reliability and incidents | [BE-020 Mitigate a checkout latency regression](./BE-020-latency-incident.md) |
| System design and interview practice | [BE-025 Record a decision on inventory visibility](./BE-025-availability-adr.md) → [BE-024 Design reliable fulfillment intake](./BE-024-fulfillment-design-drill.md) |

## Learn

Start with local tooling, then work through infrastructure and unfamiliar failure modes.

| Candidate topic | Suggested order |
| --- | --- |
| Docker and CI/CD | [BE-008 Make local startup wait for the database](./BE-008-compose-readiness.md) → [BE-009 Run the full verification command in CI](./BE-009-ci-verification-gate.md) |
| Cloud and infrastructure | [BE-010 Review an infrastructure plan before approval](./BE-010-terraform-plan-review.md) → [BE-011 Sketch a first cloud deployment for inventory](./BE-011-cloud-deployment-boundaries.md) |
| Reliability and incidents | [BE-021 Rehearse recovery after an inventory data error](./BE-021-restore-window.md) |
| AI integration and evaluation | [BE-022 Validate model-generated catalog attributes](./BE-022-catalog-output-contract.md) → [BE-023 Check whether search returns the right return policy](./BE-023-retrieval-evaluation.md) |

Use the [roadmap](../roadmap.md) for topic definitions and other exercise ideas.
Use the [authoring guide](../ticket-authoring.md) when adding a case.
