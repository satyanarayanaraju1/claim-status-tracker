insert into adjuster (id, name) values ('adj-1', 'Asha Adjuster'), ('adj-2', 'Ben Adjuster');

insert into claim values
 ('CLM-1001', 'Priya N.', 'priya@example.com', '+6500000001', true, true, 'LODGED', 0,
  '7b0c2f4e-1a55-4c7e-9d0a-3f6a1e2b1001', current_timestamp),
 ('CLM-1002', 'Marcus T.', 'marcus@example.com', null, true, false, 'UNDER_ASSESSMENT', 0,
  '7b0c2f4e-1a55-4c7e-9d0a-3f6a1e2b1002', current_timestamp),
 ('CLM-1003', 'Elena R.', null, null, false, false, 'AWAITING_DOCUMENTS', 0,
  '7b0c2f4e-1a55-4c7e-9d0a-3f6a1e2b1003', current_timestamp);

insert into status_history (claim_id, from_status, to_status, note, changed_by, changed_at) values
 ('CLM-1001', null, 'LODGED', null, 'system', current_timestamp),
 ('CLM-1002', null, 'UNDER_ASSESSMENT', null, 'system', current_timestamp),
 ('CLM-1003', null, 'AWAITING_DOCUMENTS', 'Photos of the damage', 'system', current_timestamp);

insert into notification (id, claim_id, history_id, status, channel, recipient, template, payload,
                          state, attempts, next_attempt_at, created_at)
select gen_random_uuid(), c.claim_id, h.id, 'LODGED', c.channel, c.recipient, 'claim-status-lodged',
       '{"claimId":"CLM-1001","status":"LODGED"}', 'PENDING', 0, current_timestamp, current_timestamp
from status_history h
join (values ('CLM-1001', 'EMAIL', 'priya@example.com'),
             ('CLM-1001', 'SMS', '+6500000001')) c (claim_id, channel, recipient)
  on c.claim_id = h.claim_id;

insert into notification (id, claim_id, history_id, status, template, payload, state, attempts,
                          last_error, created_at)
select gen_random_uuid(), claim_id, id, 'AWAITING_DOCUMENTS', 'claim-status-awaiting_documents',
       '{"claimId":"CLM-1003","status":"AWAITING_DOCUMENTS","note":"Photos of the damage"}',
       'UNDELIVERABLE', 0, 'No valid contact details', current_timestamp
from status_history where claim_id = 'CLM-1003';
