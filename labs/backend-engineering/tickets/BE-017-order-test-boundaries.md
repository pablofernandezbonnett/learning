# BE-017 · Choose the smallest checks for an order change

Technical spike · Evidence at the correct test boundary · Deepen · 20–30 minutes

## Request

A pull request adds many mocked tests for a change touching pricing, persistence and HTTP. Decide which checks provide useful independent evidence.

## Starting point

Three risks were reported: cents are rounded incorrectly for a discount; PostgreSQL accepts two order attempts with the same reference; the API's conflict response changes its stable error code. The available checks are a unit test around pricing, a repository integration test on PostgreSQL, and an HTTP-level check. The API currently documents code DUPLICATE_ORDER.

## Learning and work steps

1. **Recall.** Which of the risks could be observed without starting Spring or a database?
2. **Read · 5 min.** [Choose the test by risk](../../../topics/testing/01-testing-strategies.md#choose-the-test-by-risk) — Which dependency must each check cross before the assertion means anything?
3. **Work.** Match the checks to risks, then simulate one regression at a time and predict what turns red. If interrupted, fill in one risk/check pair.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a risk-to-test matrix with inputs, assertion and expected failing check for each regression. Identify a mocked assertion you would remove or replace.

## Hints and feedback

<details>
<summary>Hint</summary>

An error-code check proves something different from a database constraint check.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Unit-test the rounding rule with inputs that cross a rounding boundary. Check duplicates on PostgreSQL with the same key written twice. Assert DUPLICATE_ORDER at the HTTP boundary with a controlled conflict. A mocked repository call count does not demonstrate the production constraint.

</details>
