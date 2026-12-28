# Claims Workbench

One screen for a claims adjuster: caseload, claim detail, status, reserve and outstanding
liability, documents, and messages to repairers.

This folder is self-contained and separate from the Claim Status Tracker at the repository root.

## Run it

You need Java 21, Node 22.12 or later, and Docker.

```bash
cd claims-workbench
docker compose up -d --wait                # PostgreSQL on localhost:5434
cd backend && ./gradlew bootRun            # API on http://localhost:8082
```

In a second terminal:

```bash
cd claims-workbench/frontend && npm ci && npm run dev     # UI on http://localhost:5174
```

API documentation: http://localhost:8082/swagger-ui.html

To use your own PostgreSQL, set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`. To reset the demo
data, stop the backend and run `docker compose down -v`; uploaded files are in `backend/uploads`.

## Test it

```bash
cd backend && ./gradlew test               # needs Docker
cd frontend && npm test
```

## Demo

| Claim | Shows |
|---|---|
| WB-2001 | Overdue action at the top; change the reserve; upload a PDF; message the repairer |
| WB-2002 | Partly paid claim; the reserve cannot go below what was paid |
| WB-2003 | Awaiting documents; no repairer assigned |
| WB-2005 | Settled: closed, so no status or reserve changes and no outstanding amount |

The repairer stub fails 3 calls in 10, so retries happen. A message is marked failed after 5
attempts and can then be sent again.

## Key design decisions

- **The adjuster's questions drive the screen:** what needs me (overdue first), what happened
  (timeline), and what are we still exposed to (reserve minus paid).
- **Liability is grouped by market and currency.** Without exchange rates, a single total would be wrong.
- **One service** ([ADR 0001](docs/adr/0001-single-service.md)).
- **Documents on disk, metadata in PostgreSQL** ([ADR 0002](docs/adr/0002-documents-on-disk.md)).
- **Repairer messages through an outbox** ([ADR 0003](docs/adr/0003-repairer-outbox.md)).
- **React with local state** ([ADR 0004](docs/adr/0004-frontend-state.md)). React with TypeScript
  is a common choice for this kind of screen and needs no more than a few components here.
- **Synchronous:** reads, status and reserve changes, uploads. **Asynchronous:** repairer messages.

**Failure handling:** stale writes get `409`; a failed upload leaves no database row; a repeated
message request sends nothing twice; if a reply is lost the UI says the outcome is unknown.

More: [scoping note](SCOPING.md), [data model](docs/DATA_MODEL.md),
[API contract](docs/openapi.yaml), [AI working journal](AI_JOURNAL.md).

## Known gaps

- No authentication or authorisation. `X-Adjuster-Id` is trusted, and any adjuster can read and
  change any claim. The server listens on localhost only.
- Settling a claim marks the whole reserve as paid. Real payments are not modelled.
- "Overdue" and policy dates use the server's time zone, not each market's.
- Next action dates are seeded and cannot be edited.
- The policy's validity dates are shown but not checked against the incident date.
- Uploaded files are not virus scanned, encrypted or cleaned up if left unreferenced.
- The repairer integration is a stub, sending is one at a time, and one instance is assumed.
- No replies from repairers.
- No pagination; exposure is calculated in the application, not in SQL.
- Accessibility has not been tested with a screen reader. No end-to-end test.

## Next

1. Authentication, and authorisation by market and assignment.
2. Payments as their own records, so paid and outstanding come from a ledger.
3. Editable next actions, with each market's time zone.
4. Pagination and SQL aggregation for exposure.
5. Repairer replies, virus scanning and object storage for documents.
