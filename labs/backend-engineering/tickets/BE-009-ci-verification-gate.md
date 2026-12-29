# BE-009 · Run the full verification command in CI

Infrastructure · Build and test automation · Learn · 20–30 minutes

## Request

A pull request passed CI with tests skipped. Review the build steps and prepare a gate for regressions.

## Starting point

Existing CI checks out the revision then runs `./gradlew bootJar`. The
[base project](../base/README.md#verify) documents `./gradlew build` as the
verification command, including tests that run against PostgreSQL. The job needs
Java 25 and a Docker-capable runner. The three simulated results are a clean
run (exit 0), a failed test assertion (exit 1), and missing Docker (exit 1).

## Learning and work steps

1. **Recall.** Which step can prove a revision is ready to merge?
2. **Read · 4 min.** [The delivery loop](../../../topics/devops/01-infrastructure-and-devops-basics.md#the-delivery-loop) — What evidence should accompany a build before the artifact is usable?
3. **Work.** Write the workflow steps as pseudocode. Walk the three simulations through the gate and state whether publishing can proceed. If interrupted, write the required check and its failure behaviour.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit the workflow sketch and a pass/fail table for all three runs. Include the runner requirements and where to find the test results.

## Hints and feedback

<details>
<summary>Hint</summary>

An artifact can exist even from a revision whose integration tests would fail.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Check out the PR revision, provision Java 25 on a Docker-capable runner, and require the exit status of the verification command. Save reports even on failure when available. Both failure simulations block publishing. If an optional publishing job is added, give it an explicit dependency on the successful gate.

</details>
