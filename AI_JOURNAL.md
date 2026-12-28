# AI Working Journal

Tool: Claude Code (Claude Sonnet 5.6).

My background: good with Spring Boot, basic with React. I am using AI for the React work.

## 2026-12-28: Analysis and design, before any code

**Asked:** Read the assessment documents, say what has to be built and what to do first.

**AI output:** Found two different briefs (Claims Workbench and Claim Status Tracker). Proposed working to the Claim Status Tracker, a time plan and a list of failure cases. Noted that Appendix C of that brief includes the points the reviewers expect candidates to identify.

**My initial ideas and where they ended up:**

| My proposal | AI challenge | Outcome |
|---|---|---|
| Transactional outbox with retry | Agreed; added idempotency key, backoff, rate limit, ordering | Kept |
| Version check on status change | The client must send the version it saw | Kept |
| User, role and user-role tables with a role dropdown | Authentication is out of scope; a role chosen in the UI secures nothing | Dropped. Seeded adjusters and an "acting as" selector |
| Track claim ownership through `updated_by` | Only shows the last person | Append-only status history |
| Keep status order in the database or backend | It is a graph, not an order | Transition map in Java |
| Message recipient and template in database, backend or UI | The UI must not control them | Backend only |
| UI refresh every 5 seconds | This is the flaw in the Appendix C proposal, and it does not prevent overwrites | Refresh on focus and after save; slower polling |
| Spring Data Envers for audit | Stores snapshots, misses bulk and native updates, needs extra work for who and why | Explicit history table |
| SLF4J logging | Add correlation ID, keep personal data out | Kept |
| Event-based notification instead of REST | The vendor contract is REST | Outbox inside the app, REST to the vendor |
| Plug-and-play notification module, like a commons library | One consumer and a 5 hour cap | Package with clear interfaces, extractable later |

**Where I challenged the AI:** It suggested PostgreSQL in Docker. I proposed H2 with SQL scripts. Accepted: no setup for reviewers. Follow-on points: file mode so pending notifications survive a restart, and Flyway so seed data is applied once. Cost: the design assumes a single application instance.

## 2026-12-28: Contract, data model and ADR

**Asked:** Draft the API contract, data model and first ADR from the agreed design.

**AI output:** `docs/openapi.yaml`, `docs/DATA_MODEL.md`, `docs/adr/0001-transactional-outbox.md`.

**Choices the AI added that we had not discussed:** a 23 hour retry limit, ordering per claim and channel, a seeded acknowledgement for CLM-1001, and an ETag over the whole claim body so that notification changes are picked up.

**My review (2026-12-28):** "Everything is looking good for me." I accepted this without changes.

## 2026-12-28: Challenge on vendor idempotency

**I challenged:** The vendor is a third party. Are we sure it keeps track of the keys?

**AI response:** It is only stated in the brief and cannot be verified without a test account. The AI had presented duplicate protection with more certainty than that. ADR 0001 now records it as an assumption, with fallbacks.

## 2026-12-28: In-memory database

**I decided:** Use in-memory H2 to keep the demo simple, and state PostgreSQL for production. This replaces the file mode the AI had recommended.

**Trade-off the AI raised:** a restart loses pending notifications. Accepted for a demo, and recorded as a known gap.

## 2026-12-28: Backend, status change

**Asked:** Start the backend.

**AI output:** Spring Boot 4.2.1 project, Flyway schema and seed, transition rules, status endpoint with version check and audit history, outbox rows written in the same transaction, read endpoints, tests. The sender and vendor stub are not built yet.

**I overrode:** The AI generated a Maven project. I told it to use the Gradle already installed. The system Gradle turned out to be 4.4.1, too old for Java 21, so the wrapper is pinned to 9.5.1 from the local cache.

## 2026-12-28: Back to PostgreSQL

**I decided:** Use PostgreSQL in Docker instead of in-memory H2. I am more comfortable with it and can inspect the data in DataGrip. This also removes the loss of pending notifications on restart.

**Adjustments:** Database on port 5433 and application on 8081, because 5432 and 8080 were already in use on my machine. Tests run against a real PostgreSQL through Testcontainers. Cost: reviewers need Docker.

## 2026-12-28: Sender and vendor stub

**Asked:** Build the sender and the vendor stub.

**AI output:** Outbox sender with retry, backoff, `Retry-After`, throttle, 23 hour limit and per claim and channel ordering. The stub is an HTTP `POST /stub/messages` endpoint that stores its idempotency keys in PostgreSQL. Tests use a scripted vendor for 503, 429 and timeouts.

**Changed from the earlier sketch:** the sketch had the stub implement the vendor interface in code. It became an HTTP endpoint so that timeouts and status codes are real.

**Checked by running it:** one seeded email failed on its first attempt and was sent on the second. The stub held two messages for two notifications.

## 2026-12-28: Frontend

**Asked:** Build the UI. My React experience is basic, so the AI wrote this code.

**AI output:** React, TypeScript and Vite with no router or state library. Adjuster screen, customer tracker, five component tests.

**Design point added by the AI:** the form remembers the version that was on screen when a status was chosen, so a background refresh cannot silently turn a stale decision into a valid one.

**Checked in a browser by the AI:** a second adjuster changed CLM-1002 before the first saved; the save was refused and the new state shown. The customer page rendered. A layout fault with the Save button was fixed.

**My review (2026-12-28):** "Everything is looking good for me." I accepted this without changes.

## 2026-12-28: README

**Asked:** Write the README.

**AI output:** `README.md` with run and test steps, design decisions, known gaps and next steps.

**My review (2026-12-28):** "Everything is looking good for me." I accepted this without changes.

## 2026-12-28: API documentation page

**Asked:** Where can the API documentation be seen in a browser?

**AI output:** Swagger UI at `/swagger-ui.html`, serving the hand-written `docs/openapi.yaml` rather than a spec generated from code, so there is one contract.

## 2026-12-28: Package layout

**I decided:** Organise the backend by layer: controller, services, handlers, data, experience, enums, configurations, utils, repository.

**Trade-off the AI raised:** the earlier `notification` package was a self-contained module that could be extracted for reuse. Its parts are now spread across layers, so extracting it would take more work. The sender still depends only on the `MessageVendor` interface.

**AI additions:** an `exceptions` package.

## 2026-12-28: Local PostgreSQL by default

**I decided:** Run against the PostgreSQL installed on my machine instead of the Docker container.

**AI output:** Configuration defaults to localhost:5432 with environment overrides, and the README has the setup steps. Docker stays as an option and is still required for the backend tests.

## 2026-12-28: UI styling

**Asked:** Make the screens more colourful and cleaner, with a screenshot of the current one.

**AI output:** Header bar, card layout, a colour per claim status (always with the text label), notification and history styling, on both screens. CSS only, no UI library.

## 2026-12-28: Envers reconsidered

**I asked:** Should we think about Spring Data Envers again?

**AI response:** Keep the history table. It corrected one of its earlier reasons: Envers misses bulk updates, but our status change saves through the entity, so Envers would capture it.

**Outcome:** Recorded in ADR 0002, with Envers as a later step once claim details can be edited.
