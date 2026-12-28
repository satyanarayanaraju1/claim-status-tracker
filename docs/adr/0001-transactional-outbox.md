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
- Delivery is at-least-once; duplicates are prevented by the vendor's idempotency key.
- Messages are delayed by up to the polling interval, more during retries.
- One application instance and one sender are assumed. With more, rows need claiming
  (for example `SELECT ... FOR UPDATE SKIP LOCKED`).
- In production: keep the outbox, publish from it to Kafka or SQS.
