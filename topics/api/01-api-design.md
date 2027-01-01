# API Design: From Use Case to Contract

An API is a promise to a caller: which operation it may request, what result it
receives, and what happens when the call fails, repeats, or changes over time.
Design that promise before choosing endpoints or framework classes. For the
surrounding system, start with the [general system design method](../system-design/00-general-system-design-method.md).

## 1. Define the Caller and the Job

- Who calls: a browser, mobile app, partner, or another service?
- What task must the caller complete, and which data does it need?
- How long must existing clients keep working?
- What traffic, response time, payload size, and availability matter?

Choose an immediate request and response when the caller needs the final answer
now. If work can finish later, define an accepted operation and a way to check
its state. Consider [REST vs GraphQL](./00-rest-vs-graphql.md) when the shape of
client data makes that choice relevant.

## 2. Define Operations and States

Name the resources, valid operations, and business states. Specify which calls
only read, which change state, and which can remain `PENDING`. Keep internal
implementation fields out of the public contract.

For each operation, answer:

| Part | Decision |
| --- | --- |
| Request | Required fields, allowed values, size limits, and validation? |
| Response | Fields and state the caller needs on success or while pending? |
| Errors | Invalid input, denied access, conflict, limit, and temporary failure? |
| Retry | Can the caller repeat the request after losing the response? |
| Change | What can evolve without breaking an existing client? |

HTTP methods and status codes should describe the operation's real behavior.
A pleasant URL cannot compensate for an unclear state transition.

### Choose Between POST, PUT, and PATCH

Use the same profile to see how the request body and the retry contract
change. This API requires `displayName` and `email` and accepts an optional
`nickname`.

| Method | What the client asks for | Effect of repeating the request |
| --- | --- | --- |
| `POST /profiles` | Process the body according to the target endpoint. Here the collection creates a profile and the server assigns its ID. | A repeat can create a second profile. Use an idempotency key if the operation must tolerate retries. |
| `PUT /profiles/42` | Set the complete client-writable state at a known URI. | PUT is idempotent. Repeating the same request has the same intended effect as applying it once. |
| `PATCH /profiles/42` | Apply changes described by a patch document. Its media type defines the rules. | PATCH has no general idempotency guarantee. Check the operations in the patch. |

Create a profile with `POST`. The response is `201 Created` with
`Location: /profiles/42`.

```http
POST /profiles
Content-Type: application/json

{"displayName":"Alex","email":"alex@example.com","nickname":"Al"}
```

Replace the writable state with `PUT`. This contract rejects a missing
required field and clears an omitted `nickname`. Server-managed fields such
as the ID sit outside this request body. An API that supports creation at
the target URI can also return `201 Created` for a successful first PUT.

```http
PUT /profiles/42
Content-Type: application/json

{"displayName":"Alex Rivera","email":"alex@example.com","nickname":"Al"}
```

Change only the email and remove the nickname with JSON Merge Patch.
An omitted member such as `displayName` keeps its current value. An explicit
`null` removes an object member, so this API rejects `"email": null` because
email is required.

```http
PATCH /profiles/42
Content-Type: application/merge-patch+json

{"email":"alex.rivera@example.com","nickname":null}
```

Repeating that merge patch leaves the profile in the same state. A JSON
Patch document that appends an item to an array can append it again on retry.
To protect either PUT or PATCH from overwriting a concurrent edit, send the
strong ETag from the last read in `If-Match`. A stale ETag yields
`412 Precondition Failed`.

[HTTP semantics](https://www.rfc-editor.org/rfc/rfc9110.html#section-9) ·
[PATCH](https://www.rfc-editor.org/rfc/rfc5789.html#section-2) ·
[JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396.html#section-2) ·
[JSON Patch](https://www.rfc-editor.org/rfc/rfc6902.html#section-4.1)

## 3. Bound Reads and Their Cost

For a list or search, define allowed filters and sort orders, maximum page size,
stable ordering, and how fresh the result must be. A page limit bounds the
response; validation and query limits must also bound the work needed to make
it. Derive tenant scope from authenticated identity instead of trusting a
caller-supplied tenant ID.

### Offset or cursor pagination

```http
GET /orders?limit=50&offset=100
GET /orders?limit=50&after=opaque-cursor
```

- **Offset:** simple for modest lists and shallow pages. Deep offsets can cost
  more, and inserts or deletes may shift items between pages.
- **Cursor/keyset:** resume after a stable sort key. It usually handles deep,
  changing lists better, but the cursor must match the original filters and
  ordering. Use a unique tie-breaker such as `created_at + id` when timestamps
  can repeat.

A cursor does not freeze live data. Decide whether later pages show the latest
items or a saved snapshot. A snapshot gives more stable pages but needs stored
state and expiry.

#### One insert between page requests

Orders are sorted by descending ID. The page size is two, and order 106
arrives after the client reads the first page. Each branch shows a different
way to fetch the second page from the same updated list.

```mermaid
flowchart TD
    A["Initial order: 105, 104, 103, 102"] --> B["Page 1 returns 105, 104"]
    B --> C["Insert 106 at the front: 106, 105, 104, 103, 102"]
    C --> D["Offset 2 skips 106 and 105"]
    C --> E["Cursor after 104 resumes at IDs below 104"]
    D --> F["Page 2 returns 104, 103. Order 104 repeats."]
    E --> G["Page 2 returns 103, 102"]
```

The opaque cursor in the API represents the last sort key, 104 in this
example. Order 106 is ahead of that cursor. A fresh first-page request can
show it. Keep the same filters and sort order across pages.

#### Resume after a timestamp tie

A page ends at `(created_at, id) = (12:00, 8)`. If `(12:00, 7)` is
still unread and both keys sort descending, a timestamp-only boundary
would skip it. Use both non-null keys in the opaque cursor. For a
tenant-scoped PostgreSQL feed, the continuation can use this query.

```sql
SELECT id, created_at
FROM orders
WHERE tenant_id = :tenant_id
  AND (created_at, id) < (:last_created_at, :last_id)
ORDER BY created_at DESC, id DESC
LIMIT :page_size;
```

Here colon-prefixed names are application bind parameters. Try an index
on `(tenant_id, created_at DESC, id DESC)` and verify the plan on realistic
data. The opaque token is the client contract. The tuple comparison is
the database seek. Keep authorization and the original filter scope on
every page. A mutable sort key can still move a record across the
boundary during traversal. [PostgreSQL row comparisons](https://www.postgresql.org/docs/current/functions-comparisons.html)

[Practise pagination with a timestamp tie](../../labs/sql-query-review/query-and-id-exercises.md#2-continue-a-feed-through-a-timestamp-tie).

Cache only when a slightly old answer is acceptable and the cache cannot mix
data between callers. Use conditional requests or compression when transfer
cost warrants them; see [HTTP caching](./09-http-caching-etag-and-compression.md).

### Example: hotel offers

An agency searches offers and may later reserve one. The search needs the
authenticated agency's scope, validated dates and occupancy, a capped page,
and an explicit freshness rule. It returns only fields needed to choose an
offer, plus a `nextCursor` if more results exist. A displayed offer is not a
hold: the reservation write must check current price and availability again.
If availability comes from partners, bound their response time and concurrent
calls; decide whether a partial result is useful.

Start with a simple query and measure its cost before adding a separate search
service or cache.

The [worked hotel offer case](./10-hotel-offer-search-case.md) shows the request,
response, paging choice, and reservation boundary together.

## 4. Make Failures Actionable

The client should know whether to fix input, handle a conflict, back off, or
retry later. Use consistent HTTP semantics and a stable error body. The
[RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457.html) format
is one option:

```json
{
  "type": "https://api.example.com/problems/slot-taken",
  "title": "Slot already taken",
  "status": 409,
  "detail": "Choose another appointment slot"
}
```

Common distinctions:

- `400`: malformed request; `422`: understood request with invalid content.
- `401`: authentication is needed; `403`: caller lacks permission.
- `404`: resource is not available to this caller.
- `409`: request conflicts with current state, such as an already claimed slot.
- `429`: caller is rate limited; `503`: service is temporarily unavailable.

Do not return `200 OK` with a hidden error field for a failed operation. Avoid
putting private details in error messages.

## 5. Make Writes Safe Under Retries

A client may time out after the server has already committed a write. If a
second attempt could create another charge or booking, give the operation a
stable business identity or an idempotency key backed by durable state:

```http
POST /payments
Idempotency-Key: payment-attempt-123
```

Define the key's scope and lifetime, what happens when the same key is reused
with different input, and how a repeat gets the original result or current
status. A repeated request is not automatically a `409`; use `409` for a real
conflict, such as incompatible input for an existing operation. See
[idempotency and transaction safety](../databases/01-idempotency-and-transaction-safety.md).

When completion is later, `202 Accepted` can point to a status resource:

```http
HTTP/1.1 202 Accepted
Location: /payments/requests/payment-attempt-123
```

The response means the work was accepted, not that the business action has
finished. Define the possible states and how the caller learns the final
outcome. For an appointment booking, return confirmed success only after the
guarded write claims the slot; send reminders later.

### Example: Export Orders in the Background

The API durably creates an export job before returning `202 Accepted`. A
worker claims pending jobs. The client follows `Location` and reads the
status with bounded polling. Each status read checks that the caller can
access the job. If the initial response is lost, repeating the request with
the same idempotency key and input returns the same job location.

```mermaid
sequenceDiagram
    participant C as Client
    participant A as Export API
    participant J as Job store
    participant W as Worker
    C->>A: POST /exports with Idempotency-Key
    A->>J: Save PENDING job and key together
    A-->>C: 202 Accepted with Location /exports/e42
    C->>A: GET /exports/e42
    A-->>C: 200 OK with PENDING
    W->>J: Claim job and set RUNNING
    alt File is ready
        W->>J: Save SUCCEEDED and download URL
    else Export fails permanently
        W->>J: Save FAILED and error code
    end
    C->>A: GET /exports/e42
    A-->>C: 200 OK with terminal job status
```

The [OpenAPI](https://spec.openapis.org/oas/v3.1.2.html) excerpt describes the
request and success responses for both endpoints. Authentication and HTTP
error responses are omitted from the excerpt. A successful status read can
return a job whose state is `FAILED`.

```yaml
openapi: 3.1.2
info:
  title: Order exports
  version: 1.0.0
paths:
  /exports:
    post:
      parameters:
        - name: Idempotency-Key
          in: header
          required: true
          schema: { type: string }
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [format]
              properties:
                format: { const: csv }
      responses:
        '202':
          description: Export job accepted
          headers:
            Location:
              required: true
              schema: { type: string, format: uri-reference }
  /exports/{exportId}:
    get:
      parameters:
        - name: exportId
          in: path
          required: true
          schema: { type: string }
      responses:
        '200':
          description: Current export status
          content:
            application/json:
              schema:
                type: object
                required: [state]
                properties:
                  state:
                    enum: [PENDING, RUNNING, SUCCEEDED, FAILED]
                  downloadUrl: { type: string, format: uri-reference }
                  errorCode: { type: string }
```

Check that a repeat with the same input returns the original location, a
successful job exposes its download URL, and a failed job exposes a stable
error code. Check that a different caller cannot read the job.

## 6. Protect Each Operation

Authenticate the caller, then authorize the specific action on the specific
resource and workflow state. Check tenant boundaries on the server. Treat
input, object IDs, uploads, and external callbacks as untrusted. Cap payloads,
expensive filters, request rate, and concurrent work where each can exhaust a
shared resource. Keep secrets and private fields out of responses and logs.

See [web and API security](../security/02-web-and-api-security.md) and
[authentication models](../security/01-auth-sessions-vs-jwt.md).

## 7. Define Failure and Capacity Behavior

Set deadlines for dependencies. Retry transient failures only when repetition
is safe. Decide what the caller sees if a dependency is slow or unavailable.
Bound connection pools, in-flight work, and queue size; a rate limit at the
entrance does not protect every internal bottleneck. Measure latency, error
types, rejected work, and dependency pressure.

See [rate limiting](./11-rate-limiting.md),
[resilience patterns](../architecture/02-resiliency-patterns.md), and
[capacity and load shedding](../sre/05-capacity-planning-and-load-shedding.md).

## 8. Evolve and Verify the Contract

Prefer additive changes when old clients can safely ignore new fields. A
breaking change, such as changing a field's meaning or removing a required
field, needs a migration plan. If parallel versions are necessary, choose a
versioning mechanism that clients and operators can use consistently; a URI
version is visible and simple to route, but it is not required for every API.

Test observable responses, authorization across users and tenants, duplicate
and concurrent writes, timeout paths, and query limits. Use contract tests
when clients and providers release independently. See
[contract testing and API evolution](./08-contract-testing-and-api-evolution.md).

## 9. Add Client-Specific Composition When Needed

A backend-for-frontend (BFF) can combine data and tailor payloads when mobile,
admin, and partner clients genuinely need different shapes or latency. It adds
another service boundary, so first check whether the shared API is sufficient.
See [gateway vs BFF vs edge patterns](../architecture/17-gateway-vs-bff-vs-edge-patterns.md).

## Review Questions

1. Can the caller understand success, failure, and pending work?
2. Can one request read, return, or change too much?
3. Can a retry create a duplicate effect?
4. Is access checked on the target resource and workflow state?
5. What happens when a dependency slows down or fails?
6. How will existing clients survive a contract change?
