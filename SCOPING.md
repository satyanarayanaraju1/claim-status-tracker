# Claim Status Tracker: Scoping Note

## Building
1. Status change API with server-enforced transitions, conflict detection and an audit history.
2. Notifications through a transactional outbox, with retries, idempotency and visible delivery state, against a local vendor stub.
3. Adjuster screen: find a claim, view history and notifications, change status.
4. Customer tracker: progress and latest status in plain language.
5. Tests on transitions, concurrency and vendor failures (503, 429, duplicates), plus key UI states.

## Not building
- Authentication, roles and permissions
- Claim creation or editing, documents, repairer messaging
- Reopening rejected or settled claims
- Vendor delivery webhooks (stretch goal)
- External message broker, deployment pipeline

## Assumptions
- Any adjuster may change any claim. Identity comes from a request header and is trusted.
- Rejected and Settled are final.
- Rejection needs a reason, and Awaiting Documents needs a list of what is required. The customer sees both.
- A notification problem never blocks a status change. With no valid contact details, it is marked undeliverable for the adjuster to follow up.
- Customers with email and SMS opt-in get both; each is tracked separately.
- Messages for one claim are sent in order, so a stuck message delays later ones until it is sent or marked failed.
- Retries stop within the vendor's 24-hour idempotency window.
- The customer page is reached by an unguessable link, not the claim ID.
- A customer view up to 60 seconds old is acceptable.

## Stack
Java 21, Spring Boot, H2 (in-memory, demo only; PostgreSQL in production) with Flyway SQL scripts, React with TypeScript.
