# BE-018 · Verify customer and support order access

Security · Authorisation policy · Refresh · 20–30 minutes

## Request

Support needs cross-customer order lookup. Review the intended access policy and give QA a regression matrix.

## Starting point

The endpoint reads a single order. Alice owns order 501 and Bob owns 502. A CUSTOMER may read only their own orders. A SUPPORT user may read either. The contract uses 401 for unauthenticated requests and 404 for a customer's lookup of someone else's order or a missing order. Use the policy and fixtures as input to a defensive test plan.

## Learning and work steps

1. **Recall.** Where does being authenticated stop being enough for this request?
2. **Read · 5 min.** [Test the boundary that matters](../../../topics/spring-boot/24-spring-security-actuator-and-testing-baseline.md#test-the-boundary-that-matters) — Which check proves the ownership rule at the application boundary?
3. **Work.** Complete a role-and-ownership matrix and write one service-level policy case and one HTTP case. If interrupted, record Alice's two expected outcomes.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit expectations for Alice reading 501 and 502, a SUPPORT user reading both, an unauthenticated request and a missing order. Include whether a denied response contains order data.

## Hints and feedback

<details>
<summary>Hint</summary>

A role alone cannot distinguish Alice reading her own order from reading Bob's.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Alice gets her order and a 404 for Bob's. Support gets either existing order. An unauthenticated request gets 401. A permitted caller checking a missing order gets 404. Assert both the status and absence of protected order details on denied responses.

</details>
