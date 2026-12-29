# Protect Data Under Concurrent Writes

Concurrency becomes a correctness problem when two requests read the same old
state and both act on it. For example, two customers can see one remaining
room. The displayed availability is a past observation; a durable write must
decide which customer gets it.

Start by naming the **invariant**: a business rule that must still hold after
all competing requests finish. For room inventory, confirmed reservations
must never exceed available capacity.

## Make the Final Claim Atomic

Assume one availability row per hotel, room type, and night, protected by a
unique constraint; also constrain `remaining >= 0`. Combine the check and
change in one statement:

```sql
UPDATE room_availability
SET remaining = remaining - 1
WHERE hotel_id = :hotel_id
  AND room_type_id = :room_type_id
  AND stay_date = :stay_date
  AND remaining >= 1;
```

Check the affected-row count. One changed row means the request claimed a
unit; zero means no claim was made, so inspect whether the row is absent or
capacity is gone. Do not read availability in the application and later send
an unconditional update: two callers can both act on the same old value.

For a booking across several nights, claim each night and insert the
reservation in one local transaction. Process nights in a consistent order
to reduce deadlock risk. If any claim fails, roll back every earlier claim in
that attempt. A competing customer receives a conflict and can choose another
option. The [idempotency guide](./01-idempotency-and-transaction-safety.md)
covers a retry of the **same** booking request after an uncertain response.

A unique constraint is another atomic claim when the invariant is one record
per key, such as one booking of a specific seat for a specific event. Let the
database reject a second insert for that key.

## Choose a Control for Richer Changes

| Control | How it works | Good fit | Main cost |
|---|---|---|---|
| Conditional write | Changes a row only while a condition holds | Counter, capacity, or simple state transition | Must check the affected-row count |
| Unique constraint | Rejects a second record with the same business identity | Seat, checkout, or external reference | Conflict must become a domain result |
| Optimistic version | Updates only if the version still matches | Conflicts are uncommon and work can be retried | Caller must re-read and decide after a conflict |
| Pessimistic row lock | Holds a lock until the local transaction ends | Hot row or decision spanning several checks | Waiting, deadlocks, and lower throughput under contention |

### Two Requests for the Last Seat

Suppose two requests try to book seat 12A. Assume one row per flight and seat,
identified here by `flight_seat_id`. Both read version 1. An optimistic
update checks availability and the version together:

```sql
UPDATE flight_seats
SET status = 'TAKEN', version = version + 1
WHERE id = :flight_seat_id
  AND version = :expected_version
  AND status = 'FREE';
```

At PostgreSQL Read Committed, the first successful commit wins. The stale
update affects zero rows. Re-read before deciding whether to retry or return
an availability conflict.

With pessimistic locking, both requests start with `SELECT ... FOR UPDATE`
by seat ID in a short transaction. The second request waits for the row
lock, subject to its timeout. After the first commits, the second sees that
the seat is taken and declines the booking. Acquire locks in a consistent
order when claiming several seats. If payment is required, commit a
short-lived hold before contacting the payment service.

For a single `FREE` to `TAKEN` transition, a conditional update on the
status alone can enforce the rule in one statement. Use a version to detect
intervening changes that matter to the decision. Consider a short locking
transaction when a decision requires several checks under contention.
See the [JPA mapping](../spring-boot/03-transactions-and-isolation.md#map-the-seat-reservation-to-jpa).

## Isolation and Failure Handling

Transaction isolation controls what concurrent transactions can observe and
which combinations of changes may commit. Choose it around the decision your
transaction makes and the rule it must preserve.

| Level | Minimum guarantee to reason from |
|---|---|
| Read uncommitted | A read may see a change that another transaction later rolls back. This is a *dirty read*. |
| Read committed | Reads see committed data. Reading the same row again can return a newer value, a *nonrepeatable read*. |
| Repeatable read | Re-reading a row is protected from nonrepeatable reads. Repeating a search can still yield new or missing matches under the standard's minimum guarantee. These changed matches are *phantoms*. |
| Serializable | Committed transactions have an outcome possible in some one-at-a-time order. The database may make a transaction wait or abort to preserve that guarantee. |

Multiversion concurrency control (MVCC) lets ordinary reads often proceed
while writes occur. Writers can still contend. Engines can provide stronger
guarantees than the table describes. Check what the chosen engine actually
does with snapshots, locking reads, and concurrent writes. For example,
PostgreSQL repeatable read prevents phantom reads and can still allow a
serialization anomaly. See [PostgreSQL transaction isolation](https://www.postgresql.org/docs/current/transaction-iso.html).

### Exercise — Two Channels Sell the Last Room

A web channel and a partner channel each record reservations in their own
rows in the same database. Both count confirmed reservations across the two
channels. There is one room left. Assume each transaction reads the same
stable snapshot and the database allows both inserts into distinct rows.

| Step | Web transaction | Partner transaction |
|---|---|---|
| 1 | Counts confirmed reservations and sees room for one more. | |
| 2 | | Counts confirmed reservations and sees room for one more. |
| 3 | Inserts its own confirmation. | Inserts its own confirmation. |
| 4 | Commits. | Commits. |

Which rule breaks? Redraw the sequence with a guarded write on a shared
capacity row. Then try a design with individually assigned rooms and a unique
constraint, or with both transactions using serializable isolation. For each
design, mark where a request waits, loses its claim, or restarts.

**Check your reasoning.** Two individually valid decisions over the same
snapshot can violate a shared rule when the transactions write different rows.
This is *write skew*. A guard on one shared capacity row gives both writes a
common point of contention. A unique room-and-night claim works when both
channels assign the same physical inventory and use the same business key. A
lock-based design needs a shared lock target and a decision that accounts for
the preceding transaction's committed change. With serializable isolation,
both confirmations cannot commit in this schedule if both transactions read
and enforce the shared rule.

After a serialization failure or a deadlock, retry the **whole** transaction
from fresh state, with a bound on attempts. Re-read capacity before deciding
whether the action is still valid. If the room is gone, return a booking
conflict. Keep external effects such as payments outside the retried database
transaction and [give them a stable identity](./01-idempotency-and-transaction-safety.md).

## Verify the Invariant

Run competing requests against the same capacity or state transition. Check
that one succeeds when one unit remains, the loser receives a useful conflict,
and no confirmed reservation exists without a successful claim. Also test a
rollback after one of several nightly claims and a retry after a deadlock.

For Spring transaction mechanics and repository locking, see
[Transactions and isolation in Spring](../spring-boot/03-transactions-and-isolation.md).

## PostgreSQL References

- [Transaction isolation](https://www.postgresql.org/docs/current/transaction-iso.html)
- [`UPDATE`](https://www.postgresql.org/docs/current/sql-update.html)
- [Explicit locking](https://www.postgresql.org/docs/current/explicit-locking.html)
- [Constraints](https://www.postgresql.org/docs/current/ddl-constraints.html)
