# Data Model

| Table | Holds | Notes |
|---|---|---|
| adjuster | id, name | seeded |
| repairer | id, name, market | seeded |
| policy | number, product, sum_insured, currency, valid_from, valid_to | read only |
| claim | market, line, claimant, policy, incident, status, assignee, repairer, reserve, paid, next_action_due, version | currency comes from the policy |
| claim_event | claim_id, type, detail, actor, at | append-only timeline and audit |
| document | id, claim_id, file_name, content_type, size_bytes, storage_key, uploaded_by, uploaded_at | the file itself is on disk |
| repairer_message | id, claim_id, repairer_id, body, sent_by, state, attempts, next_attempt_at, last_error | outbox; id is supplied by the client |

## Rules
- Status and reserve changes check `version` and write a `claim_event` in the same transaction.
- Open claims are all except `SETTLED` and `REJECTED`. Outstanding is reserve minus paid on open claims.
- A repeated message id stores and sends nothing new.
