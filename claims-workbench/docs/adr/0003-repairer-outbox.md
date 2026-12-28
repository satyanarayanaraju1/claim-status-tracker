# ADR 0003: Repairer messages through an outbox
Status: Accepted
**Decision:** store the message, send it from a scheduled sender, retry with backoff, mark it
`FAILED` after 5 attempts and let the adjuster retry.
**Rejected:** calling the repairer in the request, which ties the adjuster to the partner's uptime.
**Cost:** delivery is at least once. The message id is passed to the partner so that it can
ignore repeats; a real partner's support for this would need checking. One instance is assumed.
