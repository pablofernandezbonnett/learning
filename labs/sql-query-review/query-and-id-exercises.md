# SQL and Distributed ID Exercises

For each case, predict the result or name the guarantee first. Open the
solution after you can explain what would make it fail. The first two
exercises have [runnable SQL fixtures and solutions](./query-and-cursor-solutions.sql).
From the repository root, run them with PostgreSQL (`DATABASE_URL` points
to a practice database) or SQLite. The fixture tables are temporary.

```bash
psql -X -v ON_ERROR_STOP=1 "$DATABASE_URL" -f labs/sql-query-review/query-and-cursor-solutions.sql
sqlite3 -header -column :memory: < labs/sql-query-review/query-and-cursor-solutions.sql
```

## 1. Find customers without a matched order

Customers 10, 20, and 30 exist. Two orders reference customer 10, and
one order has a `NULL` customer ID. Every customer ID is non-null.

1. Predict which IDs survive `id NOT IN (SELECT customer_id FROM orders)`.
2. Write an absence check and explain why the two orders for customer 10
   do not change its result.
3. Predict both results if the order table is empty. When could you keep
   the original `NOT IN` form?

<details>
<summary>Solution and justification</summary>

The original query returns zero rows. For 10 there is a known match,
so the predicate is false. For 20 and 30, the comparisons to 10 succeed
but the comparison to `NULL` is unknown. `WHERE` keeps only true.

```sql
SELECT c.id
FROM customers AS c
WHERE NOT EXISTS (
    SELECT 1
    FROM orders AS o
    WHERE o.customer_id = c.id
)
ORDER BY c.id;
```

The answer is `[20, 30]`. The correlated check cares only whether there
is a match for the current customer. If the order table is empty, both
queries return `[10, 20, 30]`. Filtering `NULL` out of the subquery also
gives equivalent results here because the outer ID is non-null.
This report means “no matched order”; unreadable or unlinked customer
references may need their own report.
[PostgreSQL subquery expressions](https://www.postgresql.org/docs/current/functions-subquery.html)

</details>

## 2. Continue a feed through a timestamp tie

Tenant 7 has orders `(12:01, 105)`, `(12:00, 104)`, `(12:00, 103)`,
and `(11:59, 102)`. Tenant 8 has order `(12:00, 106)`. Sort by
`created_at DESC, id DESC`. IDs are unique, both sort keys are non-null
and immutable, and each page holds two rows.

1. Return the first page for tenant 7 and encode its continuation position.
2. Between requests a newer order `(12:02, 107)` arrives for tenant 7.
   Compare a timestamp-only cursor, offset 2, and your corrected cursor.
3. Explain how a cursor from another tenant should be handled, and
   whether page two reads from the same snapshot as page one.

<details>
<summary>Solution and justification</summary>

Page one returns `[105, 104]`. Carry `(12:00, 104)` in the opaque
cursor and keep the same tenant and sort order. The continuation
predicate for this fixture is:

```sql
WHERE tenant_id = 7
  AND (created_at, id) < ('12:00:00', 104)
ORDER BY created_at DESC, id DESC
LIMIT 2
```

Page two returns `[103, 102]`. A timestamp-only boundary skips 103 and
returns `[102]`. Offset 2 after the insert returns `[104, 103]`, repeating
104. A fresh first page can see 107. The continuation position alone
provides no snapshot guarantee.

Bind a cursor to its query scope and reject reuse with a different
tenant or different filters. Derive tenant access from the authenticated
request. If the product needs a stable point-in-time view, define a
separate snapshot contract.
[PostgreSQL row comparisons](https://www.postgresql.org/docs/current/functions-comparisons.html)

</details>

## 3. Choose an ID allocator as order ingestion grows

Choose an ID policy for each requirement. State what happens during a
restart or during an allocator outage. Separately decide which field
the order feed should use for sorting.

| Scenario | Requirement |
| --- | --- |
| A | One database creates all orders. Compact integer keys are desirable. |
| B | Mobile clients create IDs offline and sync later. A 128-bit ID fits, and the ID should carry no creation timestamp. |
| C | Several writers need compact integer IDs and can reach an allocator occasionally. Gaps are acceptable. Writers can keep accepting orders while they still have reserved capacity. |

For C, writer A reserves 1000–1999 and writer B reserves 2000–2999. A
issues 1200, restarts without durable local progress, and cannot reach
the allocator. Can A safely issue 1201? What if a requirement is added
to sort globally by commit order?

<details>
<summary>Solution and justification</summary>

- **A.** Use a database sequence or identity column plus a primary key.
  Allocation can leave gaps. Concurrent transactions may commit in a
  different order from the one in which IDs were allocated.
- **B.** Generate UUID v4 locally using a standard library. This gives
  probabilistic uniqueness and carries no timestamp field. Enforce
  uniqueness when accepting an ID and distinguish an upload retry
  from a conflicting record. UUID v7 is worth considering if an
  allocation-time prefix becomes useful and exposing a timestamp is
  acceptable. [RFC 9562](https://www.rfc-editor.org/rfc/rfc9562.html)
- **C.** Allocate disjoint ranges through a durable allocator. During an
  outage, a running writer can use its remaining reserved IDs. After
  losing progress, A lacks proof that 1201 is unused. Abandon the remaining
  range and wait for a new one. The allocator keeps previously issued
  ranges reserved even when some values went unused. Durable local
  progress can support resumption if it is advanced before issuance.

Use an explicit stable business sort key with a unique tie-breaker for
an ordinary feed. A strict global commit order requires an explicit
ordering mechanism at the commit boundary. Locally allocated IDs and
wall-clock timestamps cannot give that guarantee on their own.
[ID allocation policies](../../topics/databases/05-database-scaling.md#choose-an-id-allocation-policy)

</details>
