-- Belongs to the vendor stub only, standing in for the vendor's own storage.
create table vendor_stub_message (
    idempotency_key varchar(100) primary key,
    message_id      varchar(100) not null,
    recipient       varchar(200) not null,
    template        varchar(60) not null,
    received_at     timestamp with time zone not null
);
