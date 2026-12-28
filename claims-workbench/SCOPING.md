# Claims Workbench: Scoping Note

## The problem
Adjusters work across legacy screens, spreadsheets and email. They need one place to answer:
what needs my attention, what is the story of this claim, and what are we still exposed to?

## Building, in this order
1. **My caseload:** claims assigned to me, with overdue actions first.
2. **Claim view:** claimant, policy, incident, reserve, documents, messages and a timeline.
3. **Status change** with server-side rules, conflict detection and audit.
4. **Outstanding liability:** reserve minus paid on open claims, per market and currency.
5. **Documents:** upload, list and download.
6. **Repairer messages:** a thread per claim, sent asynchronously through an outbox to a stub.

## Not building
Authentication and roles, claim intake, policy administration, payments, currency conversion,
a real repairer integration, deployment pipeline.

## Assumptions
- One backend service; nothing here justifies more.
- Six markets with their own currencies. Amounts are never added across currencies.
- A claim has one assigned adjuster.
- The reserve is the current estimate of the total cost. It cannot be below what has been paid
  or above the policy's sum insured, and it is frozen once a claim is closed.
- The lifecycle is an assumption, as the brief gives none: Lodged, Under assessment,
  Awaiting documents, Approved, Repair in progress, Settled, Rejected.

## Stack
Java 21, Spring Boot, Gradle, PostgreSQL with Flyway, React with TypeScript.
