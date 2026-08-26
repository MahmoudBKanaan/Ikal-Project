-- Invoice issuance stores a UBL XML artifact as CUSTOMER_INVOICE_XML
-- (simplified-tax-invoice.xml / application/xml). V88's extension/MIME
-- constraint rejected every .xml filename, so POST /customer/orders/{id}/receipt
-- rolled back and the mobile download button appeared to do nothing.

ALTER TABLE file_assets DROP CONSTRAINT IF EXISTS ck_file_assets_content_type_matches_extension;
ALTER TABLE file_assets ADD CONSTRAINT ck_file_assets_content_type_matches_extension CHECK (
        CASE lower(substring(original_filename from '\.([^.]+)$'))
            WHEN 'png' THEN content_type = 'image/png'
            WHEN 'jpg' THEN content_type = 'image/jpeg'
            WHEN 'jpeg' THEN content_type = 'image/jpeg'
            WHEN 'webp' THEN content_type = 'image/webp'
            WHEN 'gif' THEN content_type = 'image/gif'
            WHEN 'pdf' THEN content_type = 'application/pdf'
            WHEN 'doc' THEN content_type = 'application/msword'
            WHEN 'docx' THEN content_type =
                'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
            WHEN 'xls' THEN content_type = 'application/vnd.ms-excel'
            WHEN 'xlsx' THEN content_type =
                'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
            WHEN 'csv' THEN content_type IN ('text/csv', 'application/csv')
            WHEN 'txt' THEN content_type = 'text/plain'
            WHEN 'xml' THEN content_type IN ('application/xml', 'text/xml')
            WHEN 'bin' THEN content_type = 'application/octet-stream'
            ELSE FALSE
        END);
