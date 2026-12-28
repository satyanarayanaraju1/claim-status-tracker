# Claim Status Tracker

> This repository also contains a second, separate solution for a different brief:
> [Claims Workbench](claims-workbench/README.md).

An adjuster moves a claim through its lifecycle, the customer is notified, and the customer
can see where the claim stands.

## Run it

You need Java 21, Node 22.12 or later, and PostgreSQL 15 or later running on your machine.
Gradle is not needed (`./gradlew` is included). Docker is needed only for the backend tests.

Create the login and database once:

```bash
sudo -u postgres psql -c "create role admin login password 'postgres';"
sudo -u postgres createdb -O admin claims
```

To use an existing login instead, set `DB_USERNAME` and `DB_PASSWORD` (and `DB_URL` if the
server or database differs). The tables and seed data are created at startup.

```bash
cd backend && ./gradlew bootRun            # API on http://localhost:8081
```

In a second terminal:

```bash
cd frontend && npm ci && npm run dev       # UI on http://localhost:5173
```

| What | Where |
|---|---|
| Adjuster screen | http://localhost:5173 |
| API documentation | http://localhost:8081/swagger-ui.html |
| Customer tracker | "Open customer view" on a claim |
| Database | `localhost:5432`, database `claims`, user `admin`, password `postgres` |

The password is for this local demo only.

To reset the demo data, stop the backend, recreate the database and start again:

```bash
sudo -u postgres dropdb claims && sudo -u postgres createdb -O admin claims
```

### Without a local PostgreSQL

```bash
docker compose up -d --wait                # PostgreSQL on localhost:5433
cd backend && DB_URL=jdbc:postgresql://localhost:5433/claims ./gradlew bootRun
```

## Test it

```bash
cd backend && ./gradlew test               # needs Docker: tests start their own PostgreSQL
cd frontend && npm test
```

Covered: every lifecycle transition pair, stale and simultaneous updates, outbox writing,
`503`, `429`, timeout, expiry, message ordering, the stub's duplicate and rate-limit
behaviour, and the main screen states.

## Demo script

| Claim | Try |
|---|---|
| CLM-1001 | Its acknowledgement is sent shortly after startup. The stub fails about 1 call in 5, so you may see a retry. Move it on and open the customer view. |
| CLM-1002 | Open it in two tabs as different adjusters and save in both. The second is refused. |
| CLM-1003 | No contact details: the notification shows as undeliverable to the adjuster. |

## Key design decisions

- **Transactional outbox.** The status, the audit row and the notification commit together.
  A separate sender calls the vendor, so a vendor outage never fails the adjuster's request.
  See [ADR 0001](docs/adr/0001-transactional-outbox.md).
- **Version check on every change.** The client sends the version it saw; a stale one gets
  `409` with the current claim. A database version column covers two requests arriving together.
- **Rules live on the server** (`ClaimStatus`). The UI offers only what the API returns.
- **Command endpoint** (`POST /claims/{id}/status`), not a whole-object `PUT`.
- **Explicit history table**, not Envers: each row says who, when, from, to and why.
  See [ADR 0002](docs/adr/0002-audit-history-table.md).
- **PostgreSQL**, because pending notifications must survive a restart and tests run against
  the same database as the application.
- **React with TypeScript and Vite**, a common choice for a two-screen single-page app.
  Component state and `fetch` were enough, so there is no router or state library.
- **Freshness by polling.** The customer page refreshes every 30 s while visible and stops
  for closed claims. The adjuster screen refreshes on focus, and every 5 s only while a
  notification is pending. `ETag` makes unchanged responses cheap to transfer. Server-sent
  events would be the next step if customers needed live updates.

## Backend layout

| Package (under `com.insuretech.claims`) | Holds |
|---|---|
| `controller` | API endpoints, error responses, the vendor stub |
| `services` | Status change and read logic |
| `handlers` | Notification queueing, sending and the vendor client |
| `repository` | Database access |
| `data` | Entities |
| `experience` | Request and response classes |
| `enums` | Claim status and its rules, notification state and channel |
| `exceptions` | Application exceptions |
| `configurations` | Web filters |
| `utils` | Customer wording |

## Contract and data

- [API contract](docs/openapi.yaml), including who owns it and how it may change
- [Data model](docs/DATA_MODEL.md)
- [Scoping note and assumptions](SCOPING.md)
- [AI working journal](AI_JOURNAL.md)

## Messaging in production

Keep the outbox and publish from it to a broker such as Kafka or SQS, with a separate
consumer calling the vendor. The broker adds buffering, scaling and dead-letter handling.
The outbox is still needed to keep the database write and the publish consistent.

## Known gaps

- **No authentication.** Anyone who can reach the API can read and change claims. The
  `X-Adjuster-Id` header is trusted.
- **`SENT` means the vendor accepted the message**, not that the customer received it.
  Delivery webhooks are not built.
- **Duplicate protection depends on the vendor** honouring `Idempotency-Key`. This is taken
  from the brief and is unverified.
- **One application instance is assumed.** Two senders could pick up the same row.
- **One message is sent at a time**, so a slow vendor call delays the others.
- **A failed or undeliverable notification cannot be resent** from the UI.
- **Personal data** is stored unencrypted, including in the outbox.
- **The vendor stub runs inside the application** under `/stub` and must not be deployed.
- **No pagination** on the claim list.
- **Accessibility is basic:** labels, keyboard operation and live regions. It has not been
  tested with a screen reader or audited for contrast.
- **No automated end-to-end test** across UI, API, sender and stub.

## Next

1. Authentication and authorisation.
2. Claim outbox rows with `FOR UPDATE SKIP LOCKED`, then send concurrently within the rate limit.
3. Delivery webhooks, handling late, repeated and out-of-order callbacks.
4. Resend for failed notifications, and alerts on the oldest pending one.
5. An end-to-end test and an accessibility audit.
