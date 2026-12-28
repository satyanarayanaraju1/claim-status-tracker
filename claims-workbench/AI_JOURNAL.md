# AI Working Journal: Claims Workbench

Tool: Claude Code (Claude Sonnet 5.6).

My background: good with Spring Boot, basic with React.

## 2026-12-28: How this was built

**Asked:** "Play my role, step by step do the change and commit." I asked the AI to finish and push this while I was away.

**What that means for this journal:** the design decisions, code, tests and documents here were made by the AI without my input or review at the time. They are not my judgement until I have reviewed them and recorded that below.

**Carried over from my Claim Status Tracker work,** where I did give direction: Gradle, PostgreSQL, layered packages, YAML configuration, a version check on status changes, an outbox for outbound messages, and linking adjusters to their claims.

## 2026-12-28: Scoping

**AI output:** `SCOPING.md`: priorities, cuts and assumptions.

## 2026-12-28: Backend

**AI output:** caseload, claim detail, status and reserve changes, exposure, document upload and download, repairer messages with an outbox and retry, and integration tests against PostgreSQL.

**Choices to review:** caseload ordered by next action date; outstanding excludes closed claims; settling marks the reserve as paid; file type decided from the content; message ids supplied by the client so that a repeated request sends nothing twice.

**Checked by running it:** the caseload, exposure, upload, oversize upload (413), a repairer message and an invalid status.
