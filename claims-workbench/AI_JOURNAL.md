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

## 2026-12-28: Frontend

**AI output:** one workbench screen: liability tiles, caseload with filters, and claim view with status, reserve, documents, repairer messages and timeline. Four component tests.

**Choices to review:** forms remember the claim version they started from; a message keeps its id until the send succeeds.

**Checked by the AI in a browser:** changed a reserve and sent a repairer message on WB-2001. A flaw was found first and fixed: all claims were loaded before the acting adjuster was known.

## 2026-12-28: The AI's review of its own code

**Found and fixed:** retrying a failed message did not require an adjuster and left no timeline entry; two identical message requests arriving together would have returned a 500. Added a test for simultaneous reserve changes.

## 2026-12-28: README

**AI output:** run and test steps, design decisions and known gaps.

**My review:** pending.

## 2026-12-28: A broken push, caught by a clean clone

**What the AI got wrong:** a `data/` line in the root `.gitignore`, left from the H2 plan, excluded the `data` package. Local builds passed, so the AI committed and pushed a backend that did not compile from a clone. Building a fresh clone showed it, and the ignore rule was removed.
