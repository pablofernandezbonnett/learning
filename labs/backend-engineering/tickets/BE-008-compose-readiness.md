# BE-008 · Make local startup wait for the database

Infrastructure · Compose readiness · Learn · 20–30 minutes

## Request

The application fails on a clean local startup and works after a restart. Review the supplied Compose and startup trace.

## Starting point

The supplied excerpt uses `app.depends_on: [database]`. The database container starts at t=0, accepts connections at t=8s, and the app's only migration attempt runs at t=2s. The app currently connects to `database:5432` over the Compose network. This case uses the excerpt and timeline as a simulation.

## Learning and work steps

1. **Recall.** What does the app actually need to observe before migrating?
2. **Read · 5 min.** [Smallest useful Compose shape](../../../topics/devops/07-docker-compose-local-stacks.md#smallest-useful-shape) — Which field links startup to a check that PostgreSQL is accepting connections?
3. **Work.** Sketch the relevant YAML changes, then replay startup with database readiness at 8s and at 18s under a health-check window that covers both. If interrupted, identify the failed readiness assumption.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit the YAML excerpt, both timelines, and a smoke check that verifies one app request after migration.

## Hints and feedback

<details>
<summary>Hint</summary>

Container creation and connection readiness are different observations.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Define a PostgreSQL health check and depend on the healthy condition. At t=2s the health condition has not passed, so migration waits until readiness in either timeline. Observe migration completion and a response using the DB. A later database outage needs separate application behaviour.

</details>
