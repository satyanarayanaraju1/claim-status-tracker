# ADR 0002: Documents on disk, metadata in the database
Status: Accepted
**Decision:** write the file under a generated name, then insert the row. If the insert fails,
delete the file.
**Rejected:** file contents in PostgreSQL. Simpler and atomic, but it bloats the database and backups.
**Cost:** a crash between the two steps leaves an unreferenced file. It is harmless to users;
production would use object storage and a cleanup job.
