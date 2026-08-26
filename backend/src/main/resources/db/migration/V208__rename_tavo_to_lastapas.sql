-- Keep the public About history bilingual after the former concept rename.
UPDATE content_blocks
SET content_en = replace(content_en, 'Tavo', 'LasTapas'),
    content_ar = replace(content_ar, 'تافو', 'لاس تاباس'),
    updated_at = now(),
    version = version + 1
WHERE content_en LIKE '%Tavo%'
   OR content_ar LIKE '%تافو%';
