# ADR 0001: One backend service
Status: Accepted
**Decision:** one Spring Boot service, layered packages, one database.
**Rejected:** separate claim, document and messaging services. They add network failures and
distributed writes, with one team and no scaling need.
**Cost:** a slow part can affect the rest. Repairer calls are therefore made outside requests.
