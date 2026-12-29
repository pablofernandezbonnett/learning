# How to Write a Backend Engineering Ticket

Start with a believable request for an engineer joining an existing project.
Choose one decision, diagnosis, or change to practise and define the evidence
that would convince a teammate. A two-line opening can read like Jira. Give the
learner the rest of the context where they need it.

## Build the reading around the work

1. **Name the outcome.** Write what the learner will be able to do, such as
   choosing a check that reaches the boundary where a reservation can fail.
   Choose one primary competency. Add secondary topics when they help explain
   the case.
2. **Check what the learner can recall.** Give them a question or prediction
   before the reading. A gap in repository material calls for finding or adding
   a reference. A gap in recall or application calls for practice and feedback.
3. **Link to the learning repository in the ticket itself.** Start from the
   [candidate topic catalog](./roadmap.md#candidate-topics) and use the topic's
   `Refresh`, `Required`, or `Growth` entry point to find a specific section.
   Every ticket includes at least one repository-relative Markdown link to
   relevant learning material in its learning steps. Prefer heading anchors
   in `topics/` and include one or two short sections for the main attempt.
   Give each link a reading question,
   an approximate time, and an action in the ticket. For example, read
   [Choose the test by risk](../../topics/testing/01-testing-strategies.md#choose-the-test-by-risk)
   and use the table to choose a test for the specific failure you found.
4. **Match the task to the learning goal.** For a **refresh**, recall a familiar
   rule and use it on a new example. To **deepen** a skill, compare two viable
   choices against a failure or constraint and defend your choice. To **learn**
   a foundation, work through one small example and then change one condition
   yourself. If the required context is missing, add a small explanation or a
   version-matched primary reference. Keep reusable explanations in `topics/`
   and link the resulting note from the ticket. Use external references as
   supplements for version-specific behaviour or missing detail.
5. **Check application.** Ask for evidence that someone can inspect. Give staged
   hints when useful, then a rubric or worked reasoning after the attempt. Use a
   short transfer question with one changed condition when it helps reveal
   whether the learner can reuse the idea. Move readings that give away the
   central finding to the feedback or follow-up.

Place new tickets in the [index](./tickets/README.md) under the stage that
matches their learning goal. Within a topic, place a focused local case before
cases that add dependencies, coordination or failure modes. Keep ticket IDs
stable as the suggested order changes.

## Choose the shape of the work

| Type | Useful starting point and evidence |
| --- | --- |
| Feature | Existing behaviour and a new rule. Verify the observable change. |
| Bug | A symptom and a way to reproduce it. Show the failing case and the verified fix. |
| Refactoring | Awkward code with stable behaviour. Show what improved and what preserved the behaviour. |
| Production incident | Alert, timeline, and a few signals. Show the mitigation and how to confirm recovery. |
| Technical spike | A question with constraints. Run a small experiment and record what it supports. |
| Code review | A diff or focused excerpt. Write findings with impact and a check for each substantive risk. |
| Infrastructure | An existing build or runtime entry point. Verify an observable outcome from the environment or pipeline. |
| Migration | Old and new versions or contracts. Show the compatibility window and how to handle failure. |
| Security | An intended policy and representative roles. Verify the allowed and denied behaviour. |
| AI integration | A business task, input examples, and an output contract. Check valid output, invalid output, and dependency failure. |
| System design | A business requirement and constraints. Explain the decision, a trade-off, and behaviour under failure. |

Reuse an existing lab, diff, fixture, or small runnable project. Give runnable
tickets an exact starting revision or workspace and one initial command. Check
the starting state from a clean checkout. A review or design case can start
with an excerpt and explicit assumptions. If you introduce a deliberate fault,
prepare it in a separate starting revision or excerpt and verify the behaviour
before handing it over. Keep the diagnosis in the feedback. Use synthetic data
for supplied fixtures.

## Ticket template

```markdown
# BE-NNN · Title from the team's point of view

Type · Primary competency · Refresh / Deepen / Learn · Total time

## Request
Two lines on what changed, what failed, or what decision is needed.

## Starting point
Revision or excerpt, setup and first command if needed, business rules,
dependencies, and the scope of the exercise.

## Learning and work steps
1. Recall or predict something specific before reading.
2. Link the exact section in learning using a relative Markdown link.
   Give reading time, a question to answer, and where to apply the answer.
3. Do the work. Provide a useful stopping point for a short session.

## What to deliver
Observable acceptance criteria and the evidence to submit.

## Hints and feedback
Offer hints in order. Put the rubric or worked reasoning after the attempt.
Add a short follow-up reading or transfer question when it serves the objective.
```

Count reading and feedback in the advertised time. If a ticket needs more than
two hours, split it into separately useful outcomes. Check the first version by
walking through it in order. Make sure each reading changes a decision, the
starting point supplies the facts the learner needs, and the feedback can
distinguish a guess from a supported conclusion. After the first attempt, adjust
the instructions based on where the learner got stuck and which material helped.
