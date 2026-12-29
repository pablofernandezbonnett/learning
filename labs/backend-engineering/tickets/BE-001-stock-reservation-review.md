# BE-001 · Review a stock reservation change

Code review · Business correctness · Refresh · 20–25 minutes

## Request

> Checkout can now reserve a quantity of a SKU. Please review the change
> before it ships. The author checked one successful reservation.

Practise tracing a business rule through the code and asking for evidence that
would catch a regression at the right boundary.

## Starting point

Review the Java excerpt below as a proposed change to an existing Spring
service. The excerpt and the following assumptions are enough for the review.

- A reservation must request a positive quantity. The service is responsible
  for rejecting invalid quantities, without changing stock or creating a record.
- Each successful call must persist a reservation and reduce available stock
  by exactly that quantity. Requests that cannot claim enough stock return
  `OUT_OF_STOCK`. Requests here refer to existing SKUs.
- Callers enter `reserve` through the Spring bean. The stock update and
  reservation insert share one PostgreSQL transaction. The database uses
  `READ COMMITTED`. `findAvailable` is an ordinary read and `setAvailable`
  replaces the current value for the SKU. The stock row rejects negative
  values and has no version check. The reservations table assigns distinct
  IDs and leaves quantity validation to the service.

```java
@Transactional
public ReservationResult reserve(String sku, int quantity) {
    int available = stock.findAvailable(sku);
    if (available < quantity) {
        return ReservationResult.OUT_OF_STOCK;
    }

    stock.setAvailable(sku, available - quantity);
    reservations.insert(sku, quantity);
    return ReservationResult.RESERVED;
}
```

```kotlin
@Transactional
fun reserve(sku: String, quantity: Int): ReservationResult {
    val available = stock.findAvailable(sku)
    if (available < quantity) {
        return ReservationResult.OUT_OF_STOCK
    }

    stock.setAvailable(sku, available - quantity)
    reservations.insert(sku, quantity)
    return ReservationResult.RESERVED
}
```

The supplied happy-path check starts with five units and asks for two. It
expects `RESERVED`, three units left, and one reservation for two units.

## Learning and work steps

1. **Recall · 2 min.** In one sentence, state what a successful reservation
   promises about the response and the stored data.
2. **Read with a question · 5 min.** Spend three minutes on
   [Trace the change](../../../topics/testing/02-clean-code-and-code-review.md#trace-the-change).
   Where is the decision made, and which writes make it durable? Mark them in
   the excerpt. Spend two minutes on the table in
   [Choose the test by risk](../../../topics/testing/01-testing-strategies.md#choose-the-test-by-risk).
   Which test reaches the boundary where your suspected failure could occur?
3. **Review · 10–13 min.** Trace the happy path once, then look for inputs or
   request timings that the supplied check leaves untested. If you only have ten
   minutes, save one finding or a suspected scenario and the next step you
   would take to check it.
4. **Compare · 3–5 min.** After writing your review, open the feedback below.
   Revise one comment if you find a better way to make it actionable.

## What to deliver

- Two review comments about distinct correctness risks. For each, point to the
  affected line or operation, describe a concrete scenario and its impact,
  and ask for a specific change or verification.
- One regression check for the risk you would address first. State the starting
  data, the action, and the expected response and stored state. Name the test
  boundary and explain why it is sufficient for this claim.

## Hints and feedback

<details>
<summary>Hint 1 · Try a different input</summary>

Keep one SKU and one caller. What is the smallest quantity the service accepts?
Follow it through the comparison, subtraction, and insert.

</details>

<details>
<summary>Hint 2 · Try a different order of operations</summary>

Put two calls side by side. Write down what each sees if both reads happen
before either stock update commits.

</details>

<details>
<summary>Feedback · Open after the review</summary>

- **Invalid quantity.** With five units and a request for `-1`, the comparison
  lets the request through and the subtraction attempts to write six. A request
  for zero also passes the comparison. Ask for an explicit check before the
  writes. A service-level test can verify rejection and that neither write is
  invoked.
- **Competing requests.** With one unit left, two calls for one unit can both
  read `1`. The first updates to `0` and commits its reservation. The second
  can then also write `0` and commit its own reservation. The nonnegative-stock
  constraint accepts both writes. Ask for the capacity check to be enforced
  at the database write boundary and for the service to handle a failed claim.

For the second finding, a regression check should use PostgreSQL and arrange
for two independent transactions to contend for the same SKU. Assert one
`RESERVED`, one `OUT_OF_STOCK`, one persisted reservation, and stock of zero
after both complete. A test that only checks the final stock can pass even when
two reservations were created. A mocked repository cannot demonstrate the
database behaviour.

**Apply it again.** If three units remain and two callers each request two,
what outcomes and final stored state should you expect? Explain why the
transaction around each call is only part of the guarantee. For a later
session, compare your proposed change with [Make the Final Claim Atomic](../../../topics/databases/02-database-locks-and-concurrency.md#make-the-final-claim-atomic)
and [Verify the Invariant](../../../topics/databases/02-database-locks-and-concurrency.md#verify-the-invariant).

</details>
