# ADR 0001: Notify through a transactional outbox

Status: Accepted (2026-12-28)

## Context
A status change must notify the customer. The vendor is slow (up to 3 s), fails about
1 call in 5, limits us to 5 requests per second, and must not block the adjuster.

## Decision
Write the notification as a row in the same transaction as the status change. A scheduled
sender delivers pending rows, using the row id as the idempotency key.

## Rejected alternatives
- **Call the vendor in the request.** Couples the adjuster to the vendor. A failure after
  the status is saved returns an error for a change that happened.
- **Spring event after commit.** A crash between commit and delivery loses the message.
- **External broker.** Extra infrastructure, and publishing to it still needs an outbox
  to be atomic with the database write.

## Consequences
- The demo database is in-memory, so a restart loses pending notifications. The no-loss
  guarantee holds only while the application runs. Production needs a durable database
  (PostgreSQL).
- Delivery is at-least-once; duplicates are prevented by the vendor's idempotency key.
- Messages are delayed by up to the polling interval, more during retries.
- One application instance and one sender are assumed. With more, rows need claiming
  (for example `SELECT ... FOR UPDATE SKIP LOCKED`).
- In production: keep the outbox, publish from it to Kafka or SQS.

## Assumption to verify: vendor idempotency
The vendor is a third party. Duplicate protection rests on the behaviour described in the
brief (Appendix B): the same `Idempotency-Key` within 24 hours does not send again. We have
no test account, so this is unverified, and our stub only imitates it.

Verify with the real vendor before go-live, including timeouts and concurrent requests.

If the vendor cannot do this, a timeout or a crash after sending leaves the outcome unknown,
and we must choose:
- look the message up by our reference before retrying, if the vendor offers that;
- retry anyway and accept occasional duplicates (never lose a message);
- do not retry unknown outcomes, and show them to the adjuster (never duplicate).
