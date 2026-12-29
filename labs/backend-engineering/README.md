# Backend Engineering Lab

Practise the work of joining and maintaining an existing backend. Each ticket
gives you a business problem or change to investigate, a starting point, and
a short route into the technical material you need. The first cases use retail
inventory and orders as a shared context.

## Start here

- [BE-001 · Review a stock reservation change](./tickets/BE-001-stock-reservation-review.md)
  takes 20–25 minutes and includes the code excerpt, reading, and feedback.
- [Initial tickets by topic](./tickets/README.md) gives a progression from
  refresh to deeper practice and foundational learning.
- [How to write tickets](./ticket-authoring.md) explains how to choose readings,
  prepare cases, and check whether the exercise taught what it set out to teach.
- [Roadmap and candidate topics](./roadmap.md) preserves the programme map,
  priorities and exercise ideas.
- [Base project](./base/README.md) runs the first inventory endpoint with
  PostgreSQL. See the [stack rationale](./base-project.md) for the design choices.

The [Spring Boot service slice](../spring-boot-sample/README.md) and the
[checkout-to-fulfillment case](../../topics/system-design/checkout-to-fulfillment-end-to-end.md)
provide context for later implementation and design tickets. Each ticket states
what it needs so you can start it independently.

## Work through a ticket

1. Read the request and try to recall the rule or method you need. Write down
   one question or first hypothesis.
2. Read the linked section with that question in mind. Apply it to a concrete
   decision, test, or observation in the ticket.
3. Compare your attempt with the feedback. Explain one outcome in your own
   words and name the evidence you would use on a similar change.

Keep one ticket active. If you get ten minutes, aim for a first hypothesis or
one finding. When interrupted, save one line with the ticket, what you observed,
and the next action. If you have another session, try to recall the rule before
reopening the notes.

Use ticket selection to balance the programme over time. Prioritise architecture,
distributed systems and concurrency for deeper practice, and Docker, CI/CD and
cloud for hands-on foundations. Use Java or Kotlin with Spring and pick a
dedicated refresher when a ticket exposes a gap. AI can help with feedback in any
ticket. Give an AI integration its own ticket when the model's behaviour is part
of the requirement.
