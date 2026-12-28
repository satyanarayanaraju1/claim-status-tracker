# ADR 0004: React with local state, no state library
Status: Accepted
**Decision:** server data is loaded by a small `useResource` hook; form drafts stay in the component.
A draft remembers the claim version it was based on, so a refresh cannot silently approve it.
**Rejected:** Redux or a query library. One screen does not yet justify them; a query library is
the first thing to add if caching across screens is needed.
