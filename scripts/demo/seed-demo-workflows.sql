\set ON_ERROR_STOP on
BEGIN;
DO $$ BEGIN
 IF current_database()<>'ikal_ops_demo' THEN RAISE EXCEPTION 'Demo database required'; END IF;
END $$;
INSERT INTO loyalty_rules(id,ikal_company_id,code,rule_version,name_en,name_ar,rule_type,points_per_sar,scope_type,valid_from,status)
VALUES(md5('demo-earn-rule')::uuid,'00000000-0000-0000-0000-000000000001','DEMO-EARN',1,
 'Demo rewards','مكافآت العرض','EARN',1,'IKAL_COMPANY',now()-interval '1 year','ACTIVE') ON CONFLICT DO NOTHING;
INSERT INTO loyalty_tiers(id,ikal_company_id,code,name_en,name_ar,threshold_points)
SELECT md5('demo-tier-'||code)::uuid,'00000000-0000-0000-0000-000000000001',code,en,ar,points
FROM (VALUES('MEMBER','Member','عضو',0),('SILVER','Silver','فضي',500),('GOLD','Gold','ذهبي',2000)) t(code,en,ar,points)
ON CONFLICT DO NOTHING;
INSERT INTO customer_loyalty_accounts(id,ikal_company_id,customer_id)
SELECT md5('demo-loyalty-'||id)::uuid,ikal_company_id,id FROM customers WHERE deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO loyalty_transactions(id,ikal_company_id,account_id,transaction_type,points,source_type,source_id,reason,audit_reference)
SELECT md5('demo-points-'||id)::uuid,ikal_company_id,id,'OPENING_BALANCE',750,'DEMO',id::text,
 'Synthetic opening rewards','DEMO-SEED' FROM customer_loyalty_accounts
WHERE customer_id=md5('dev-customer-1')::uuid ON CONFLICT DO NOTHING;
INSERT INTO wallet_transactions(id,ikal_company_id,account_id,transaction_type,amount,currency,source_type,source_id,reason,audit_reference)
SELECT md5('demo-wallet-credit-'||id)::uuid,ikal_company_id,id,'OPENING_BALANCE',100,'SAR','DEMO',id::text,
 'Synthetic opening wallet balance','DEMO-SEED' FROM wallet_accounts
WHERE customer_id=md5('dev-customer-1')::uuid ON CONFLICT DO NOTHING;

INSERT INTO journal_entries(id,ikal_company_id,legal_entity_id,accounting_period_id,entry_number,entry_date,currency,
 source_type,description,total_debit,total_credit)
SELECT md5('demo-journal-'||p.id)::uuid,p.ikal_company_id,p.legal_entity_id,p.id,'DEMO-OPENING',current_date,'SAR',
 'DEMO','Synthetic demonstration sales journal',1000,1000 FROM accounting_periods p
WHERE p.id IN(SELECT md5('demo-period-'||id)::uuid FROM legal_entities) ON CONFLICT DO NOTHING;
INSERT INTO journal_lines(id,ikal_company_id,journal_entry_id,account_id,line_number,debit,credit,currency,dimensions_json)
SELECT md5('demo-line-'||j.id||a.code)::uuid,j.ikal_company_id,j.id,a.id,
 CASE WHEN a.code='1000' THEN 1 ELSE 2 END,CASE WHEN a.code='1000' THEN 1000 ELSE 0 END,
 CASE WHEN a.code='4000' THEN 1000 ELSE 0 END,'SAR','{}'
FROM journal_entries j JOIN chart_of_accounts a ON a.legal_entity_id=j.legal_entity_id AND a.code IN('1000','4000')
WHERE j.entry_number='DEMO-OPENING' AND j.status='DRAFT' ON CONFLICT DO NOTHING;
UPDATE journal_entries SET status='POSTED',posted_at=now(),posted_by='0828642c-b100-409f-8c91-ca36d21e0c9f'
WHERE entry_number='DEMO-OPENING' AND status='DRAFT';

INSERT INTO purchase_order_lines(id,ikal_company_id,purchase_order_id,inventory_item_id,line_number,quantity,
 unit_price,tax_rate,subtotal,tax_amount,total)
SELECT md5('demo-po-line-'||po.id)::uuid,po.ikal_company_id,po.id,i.id,1,10,20,0.15,200,30,230
FROM purchase_orders po JOIN LATERAL (SELECT id FROM inventory_items WHERE deleted_at IS NULL ORDER BY id LIMIT 1)i ON true
WHERE po.order_number LIKE 'DEMO-PO-%' ON CONFLICT DO NOTHING;
UPDATE purchase_orders SET subtotal=200,tax_total=30,grand_total=230
WHERE order_number LIKE 'DEMO-PO-%' AND status='DRAFT';

INSERT INTO attendance_shifts(id,ikal_company_id,code,name_en,name_ar,start_local_time,end_local_time,timezone,status)
VALUES(md5('demo-day-shift')::uuid,'00000000-0000-0000-0000-000000000001','DEMO-DAY','Demo day shift','وردية العرض',
 '09:00','17:00','Asia/Riyadh','ACTIVE') ON CONFLICT DO NOTHING;
INSERT INTO attendance_raw_events(id,ikal_company_id,employee_id,shift_id,event_type,occurred_at,source,actor_user_id)
SELECT md5('demo-checkin-'||id)::uuid,ikal_company_id,id,md5('demo-day-shift')::uuid,'CHECK_IN',
 ((current_date-1)+time '09:00') AT TIME ZONE 'Asia/Riyadh','IMPORT','0828642c-b100-409f-8c91-ca36d21e0c9f'
FROM employees WHERE deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO attendance_raw_events(id,ikal_company_id,employee_id,shift_id,event_type,occurred_at,source,actor_user_id)
SELECT md5('demo-checkout-'||id)::uuid,ikal_company_id,id,md5('demo-day-shift')::uuid,'CHECK_OUT',
 ((current_date-1)+time '17:00') AT TIME ZONE 'Asia/Riyadh','IMPORT','0828642c-b100-409f-8c91-ca36d21e0c9f'
FROM employees WHERE deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO attendance_records(id,ikal_company_id,employee_id,shift_id,work_date,check_in_event_id,check_out_event_id,
 check_in_at,check_out_at,status)
SELECT md5('demo-attendance-'||e.id)::uuid,e.ikal_company_id,e.id,md5('demo-day-shift')::uuid,current_date-1,
 i.id,o.id,i.occurred_at,o.occurred_at,'CLOSED' FROM employees e
JOIN attendance_raw_events i ON i.id=md5('demo-checkin-'||e.id)::uuid
JOIN attendance_raw_events o ON o.id=md5('demo-checkout-'||e.id)::uuid WHERE e.deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO onboarding_cases(id,ikal_company_id,employee_id,owner_user_id,name_en,name_ar,status,application_accepted)
SELECT md5('demo-onboarding-'||id)::uuid,ikal_company_id,id,'0828642c-b100-409f-8c91-ca36d21e0c9f',
 'Demo onboarding','تهيئة موظف تجريبي','DRAFT',true FROM employees WHERE deleted_at IS NULL ORDER BY id LIMIT 2
ON CONFLICT DO NOTHING;

-- Demo notifications are actual in-app records. No delivery provider is invoked.
INSERT INTO notifications(id,recipient_user_id,type,title_en,title_ar,message_en,message_ar,status)
VALUES(md5('demo-customer-welcome')::uuid,md5('demo-luqma-user')::uuid,'SYSTEM','Welcome to Luqma Demo','مرحباً بك في عرض لقمة',
 'Explore your orders, rewards and the menu.','استكشف طلباتك ومكافآتك والقائمة.','UNREAD') ON CONFLICT DO NOTHING;
INSERT INTO demo_dataset_version(version) VALUES(1) ON CONFLICT DO NOTHING;
COMMIT;
