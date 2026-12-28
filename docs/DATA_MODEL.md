# Data Model

## claim
| Column | Notes |
|---|---|
| id | `CLM-1001`, primary key |
| customer_name, email, phone | email and phone may be null |
| email_opt_in, sms_opt_in | decide which channels are used |
| status | current status |
| version | incremented on every change; used for conflict detection |
| tracking_token | random UUID, unique; used in the customer link |
| updated_at | |

## status_history (append-only)
| Column | Notes |
|---|---|
| id | identity; gives the order of changes |
| claim_id | |
| from_status | null for the first entry |
| to_status | |
| note | |
| changed_by | adjuster id |
| changed_at | |

## notification (outbox)
| Column | Notes |
|---|---|
| id | UUID; sent as the vendor `Idempotency-Key` |
| claim_id, history_id | unique on (history_id, channel) |
| channel | EMAIL or SMS; null when undeliverable |
| recipient, template, payload | fixed when the row is written |
| state | PENDING, SENT, FAILED, UNDELIVERABLE |
| attempts, next_attempt_at, last_error | retry bookkeeping |
| vendor_message_id | |
| correlation_id | ties the request's logs to the sender's logs |
| created_at, sent_at | |

## adjuster
`id`, `name`. Seeded only.

## Rules
- Claim update, history row and notification rows are written in one transaction.
- A row is sent only when no earlier PENDING row exists for the same claim and channel.
- A row still unsent 23 hours after creation becomes FAILED, inside the vendor's 24-hour idempotency window.
- The seed data includes a PENDING acknowledgement for CLM-1001, because claims cannot be created through the API.
