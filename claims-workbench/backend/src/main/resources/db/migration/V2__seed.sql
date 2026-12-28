insert into adjuster values ('adj-1', 'Asha Adjuster'), ('adj-2', 'Ben Adjuster');
insert into repairer values ('rep-sg', 'Lion City Motors', 'SG'), ('rep-au', 'Harbour Builders', 'AU'),
                            ('rep-th', 'Siam Auto Works', 'TH');
insert into policy values
 ('POL-SG-1', 'Motor comprehensive',  80000, 'SGD', date '2026-01-01', date '2027-12-31'),
 ('POL-HK-1', 'Home contents',       500000, 'HKD', date '2026-01-01', date '2027-12-31'),
 ('POL-MY-1', 'Motor comprehensive',  90000, 'MYR', date '2026-01-01', date '2027-12-31'),
 ('POL-TH-1', 'Motor comprehensive', 800000, 'THB', date '2026-01-01', date '2027-12-31'),
 ('POL-AU-1', 'Home building',       650000, 'AUD', date '2026-01-01', date '2027-12-31'),
 ('POL-ID-1', 'Property fire',    900000000, 'IDR', date '2026-01-01', date '2027-12-31');

insert into claim (id, market, line, claimant_name, claimant_email, claimant_phone, policy_number, description,
                   incident_date, lodged_at, status, assignee_id, repairer_id, reserve, paid, next_action_due,
                   version, updated_at) values
 ('WB-2001','SG','MOTOR','Priya N.','priya@example.com','+6500000001','POL-SG-1','Rear collision at a junction',
  current_date - 12, now() - interval '11 days','UNDER_ASSESSMENT','adj-1','rep-sg', 8500, 0, current_date - 2, 0, now()),
 ('WB-2002','AU','PROPERTY','Marcus T.','marcus@example.com',null,'POL-AU-1','Storm damage to roof',
  current_date - 40, now() - interval '38 days','REPAIR_IN_PROGRESS','adj-1','rep-au', 42000, 15000, current_date + 5, 0, now()),
 ('WB-2003','HK','PROPERTY','Elena R.',null,null,'POL-HK-1','Water leak damaged furniture',
  current_date - 9, now() - interval '8 days','AWAITING_DOCUMENTS','adj-1',null, 36000, 0, current_date, 0, now()),
 ('WB-2004','TH','MOTOR','Somchai P.','somchai@example.com','+6600000004','POL-TH-1','Flooded engine',
  current_date - 3, now() - interval '2 days','LODGED','adj-1','rep-th', 120000, 0, current_date + 1, 0, now()),
 ('WB-2005','MY','MOTOR','Aisha K.','aisha@example.com',null,'POL-MY-1','Side mirror and door damage',
  current_date - 70, now() - interval '69 days','SETTLED','adj-1',null, 3200, 3200, null, 0, now()),
 ('WB-2006','ID','PROPERTY','Budi S.','budi@example.com',null,'POL-ID-1','Kitchen fire',
  current_date - 20, now() - interval '19 days','APPROVED','adj-2',null, 150000000, 0, current_date + 3, 0, now());

insert into claim_event (claim_id, type, detail, actor, at)
select id, 'LODGED', 'Claim received', 'system', lodged_at from claim;
