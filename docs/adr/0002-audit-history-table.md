# ADR 0002: Audit status changes in an explicit history table

Status: Accepted (2026-12-28)

## Context
Every status change must record who, what, when, from and to. The adjuster screen and the
customer tracker both read this history.

## Decision
Write one append-only `status_history` row per change, in the same transaction as the change.

## Rejected for now: Spring Data Envers
Envers would capture our status changes, because they are saved through the entity. But it
stores snapshots of the entity per revision, so "from" means comparing revisions, and the
adjuster and note need a custom revision entity. We would likely still want a simple table
for the two screens.

## Consequences
- The audit question is answered by reading one row.
- Changes to other claim fields are not recorded. None can be made through the API today.
- A direct change to the database is not recorded, and nothing stops a row being altered.

## Revisit when
Claim details such as email, phone or opt-in become editable. Then add Envers alongside
this table for field-level history.
