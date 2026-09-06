\set ON_ERROR_STOP on
BEGIN;
DO $$ BEGIN
  IF current_database() <> 'ikal_ops_demo' THEN RAISE EXCEPTION 'Demo database required'; END IF;
END $$;
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- The application preloads this exact trusted text into private object storage.
-- Replace the base fixture's metadata-only PDF with a real downloadable asset.
UPDATE file_assets SET original_filename='demo-employment-record.txt',
 safe_display_filename='demo-employment-record.txt',content_type='text/plain',
 size_bytes=octet_length(pg_read_binary_file('/seed/demo-assets/sample-contract.txt')),
 sha256=encode(digest(pg_read_binary_file('/seed/demo-assets/sample-contract.txt'),'sha256'),'hex'),
 legal_entity_id=(SELECT id FROM legal_entities WHERE status='ACTIVE' AND deleted_at IS NULL ORDER BY id LIMIT 1),
 brand_id='00000000-0000-0000-0000-000000000104'
WHERE id=md5('dev-file-employee')::uuid;

-- Keep fixture ownership and history stable while giving the two demo identities
-- explicit credentials. Other directory records have no usable password login.
UPDATE app_users SET email='manager@demo.ikal.test', display_name='Demo Manager',
 normalized_search_text='demo manager مدير العرض', mfa_enabled=false,
 failed_login_attempts=0, login_locked_until=NULL
WHERE id='0828642c-b100-409f-8c91-ca36d21e0c9f';
UPDATE user_identities SET email='manager@demo.ikal.test'
WHERE user_id='0828642c-b100-409f-8c91-ca36d21e0c9f' AND provider='LOCAL_PASSWORD';
UPDATE password_credentials SET password_hash=crypt('IkalDemo!2026', gen_salt('bf',12)), force_reset=false
WHERE user_id='0828642c-b100-409f-8c91-ca36d21e0c9f';

INSERT INTO app_users(id,ikal_company_id,email,display_name,phone,status,user_type,mfa_enabled,normalized_search_text)
VALUES(md5('demo-luqma-user')::uuid,'00000000-0000-0000-0000-000000000001',
 'customer@demo.ikal.test','Demo Customer','+966500000001','ACTIVE','CUSTOMER',false,'demo customer عميل العرض') ON CONFLICT DO NOTHING;
INSERT INTO user_identities(id,user_id,provider,provider_subject,email,verified,linked_at)
VALUES(md5('demo-luqma-identity')::uuid,md5('demo-luqma-user')::uuid,'LOCAL_PASSWORD',
 (md5('demo-luqma-user')::uuid)::text,'customer@demo.ikal.test',true,now()) ON CONFLICT DO NOTHING;
INSERT INTO password_credentials(user_id,password_hash,changed_at,force_reset)
VALUES(md5('demo-luqma-user')::uuid,crypt('LuqmaDemo!2026',gen_salt('bf',12)),now(),false) ON CONFLICT DO NOTHING;
UPDATE customers SET app_user_id=md5('demo-luqma-user')::uuid, email='customer@demo.ikal.test',
 full_name='Demo Customer', phone='+966500000001', status='ACTIVE', normalized_search_text='demo customer عميل العرض'
WHERE id=md5('dev-customer-1')::uuid;

-- Exact scope grants remain explicit, including every outlet and physical kitchen.
INSERT INTO user_access_scopes(id,user_id,access_scope_id)
SELECT md5('demo-manager-scope-'||id)::uuid,'0828642c-b100-409f-8c91-ca36d21e0c9f',id
FROM access_scopes WHERE deleted_at IS NULL
ON CONFLICT DO NOTHING;
-- Simulator controls are never assigned to the demo account.
DELETE FROM role_permissions WHERE permission_id IN (SELECT id FROM permissions WHERE code='system.dev.simulate');
UPDATE roles SET code='demo.manager',name_en='Demo Manager',name_ar='مدير العرض'
WHERE id=md5('dev-full-access-role')::uuid;

-- Populate dedicated operational tables; older generic fixture documents are
-- history and cannot substitute for these actual domain aggregates.
-- The approved portfolio archives three legacy fixture entities. Keep their
-- fictional employees usable under the one active Luqma employing entity.
UPDATE employees e SET legal_entity_id=active.id,
 brand_id='00000000-0000-0000-0000-000000000104',updated_at=now()
FROM legal_entities old, legal_entities active
WHERE e.legal_entity_id=old.id AND e.deleted_at IS NULL
 AND (old.deleted_at IS NOT NULL OR old.status<>'ACTIVE')
 AND active.ikal_company_id=e.ikal_company_id AND active.status='ACTIVE' AND active.deleted_at IS NULL;

INSERT INTO salary_profiles(id,ikal_company_id,employee_id,currency,base_salary,allowances,deductions,effective_from,status)
SELECT md5('demo-salary-'||id)::uuid,ikal_company_id,id,'SAR',5000,750,0,current_date-365,'ACTIVE'
FROM employees WHERE deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO payroll_runs(id,ikal_company_id,legal_entity_id,period_start,period_end,currency,prepared_by)
SELECT md5('demo-payroll-'||id)::uuid,ikal_company_id,id,date_trunc('month',current_date)::date,
 (date_trunc('month',current_date)+interval '1 month - 1 day')::date,'SAR','0828642c-b100-409f-8c91-ca36d21e0c9f'
FROM legal_entities WHERE deleted_at IS NULL AND status='ACTIVE' ON CONFLICT DO NOTHING;

INSERT INTO inventory_items(id,ikal_company_id,product_variant_id,code,name_en,name_ar,base_unit,reorder_level)
SELECT md5('demo-stock-'||v.id)::uuid,p.ikal_company_id,v.id,'DEMO-'||left(v.id::text,8),
 p.name_en,p.name_ar,'EA',20 FROM product_variants v JOIN products p ON p.id=v.product_id
WHERE v.deleted_at IS NULL AND p.deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO storage_locations(id,ikal_company_id,outlet_id,code,name_en,name_ar,location_type)
SELECT md5('demo-store-'||o.id)::uuid,b.ikal_company_id,o.id,'DEMO-'||left(o.id::text,8),
 'Demo outlet store','مخزن الفرع التجريبي','OUTLET_STORE'
FROM outlets o JOIN brands b ON b.id=o.brand_id WHERE o.deleted_at IS NULL AND b.deleted_at IS NULL
ON CONFLICT DO NOTHING;
INSERT INTO stock_movements(id,ikal_company_id,inventory_item_id,storage_location_id,movement_type,
 quantity_delta,source_type,reason,occurred_at,actor_user_id,idempotency_key)
SELECT md5('demo-opening-'||i.id||s.id)::uuid,i.ikal_company_id,i.id,s.id,'ADJUSTMENT',250,
 'DEMO_OPENING','Synthetic demo opening stock',now(),'0828642c-b100-409f-8c91-ca36d21e0c9f',
 'demo-opening-'||i.id||s.id FROM inventory_items i JOIN storage_locations s ON s.ikal_company_id=i.ikal_company_id
WHERE i.deleted_at IS NULL AND s.deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO purchasing_suppliers(id,ikal_company_id,legal_entity_id,code,name_en,name_ar,status)
SELECT md5('demo-supplier-'||id)::uuid,ikal_company_id,id,'DEMO-'||left(id::text,8),
 'Demo Food Supplier','مورد الأغذية التجريبي','ACTIVE' FROM legal_entities
WHERE deleted_at IS NULL AND status='ACTIVE' ON CONFLICT DO NOTHING;
INSERT INTO purchase_orders(id,ikal_company_id,legal_entity_id,supplier_id,order_number,currency,order_date)
SELECT md5('demo-po-'||id)::uuid,ikal_company_id,legal_entity_id,id,'DEMO-PO-'||left(id::text,8),
 'SAR',current_date FROM purchasing_suppliers WHERE deleted_at IS NULL ON CONFLICT DO NOTHING;
INSERT INTO accounting_periods(id,ikal_company_id,legal_entity_id,code,start_date,end_date,status)
SELECT md5('demo-period-'||id)::uuid,ikal_company_id,id,to_char(current_date,'YYYY-MM'),
 date_trunc('month',current_date)::date,(date_trunc('month',current_date)+interval '1 month - 1 day')::date,'OPEN'
FROM legal_entities WHERE deleted_at IS NULL AND status='ACTIVE' ON CONFLICT DO NOTHING;
INSERT INTO chart_of_accounts(id,ikal_company_id,legal_entity_id,code,name_en,name_ar,account_type,status)
SELECT md5('demo-account-'||e.id||a.code)::uuid,e.ikal_company_id,e.id,a.code,a.en,a.ar,a.kind,'ACTIVE'
FROM legal_entities e CROSS JOIN (VALUES
 ('1000','Cash','النقد','ASSET'),('2000','Payables','الدائنون','LIABILITY'),
 ('4000','Sales','المبيعات','REVENUE'),('5000','Operating expenses','مصروفات التشغيل','EXPENSE')) a(code,en,ar,kind)
WHERE e.deleted_at IS NULL AND e.status='ACTIVE' ON CONFLICT DO NOTHING;
INSERT INTO wallet_accounts(ikal_company_id,customer_id,currency)
SELECT ikal_company_id,id,'SAR' FROM customers WHERE deleted_at IS NULL ON CONFLICT DO NOTHING;

CREATE TABLE IF NOT EXISTS demo_dataset_version(version integer PRIMARY KEY, seeded_at timestamptz NOT NULL DEFAULT now());
COMMIT;
