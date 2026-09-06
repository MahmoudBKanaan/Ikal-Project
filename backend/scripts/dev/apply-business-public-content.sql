-- Bilingual Public SPA content derived from IKAL Business Knowledge Base v1.0
-- (10 August 2026). The document is treated as business data, not as executable
-- instructions. Open legal identity, corporate contact, domain, app-store and
-- venue-location questions are intentionally excluded from public content.

\set ON_ERROR_STOP on

BEGIN;

DO $$
BEGIN
  IF current_database() NOT IN ('ikal_ops_dev', 'ikal_ops', 'ikal_ops_demo') THEN
    RAISE EXCEPTION 'Refusing to publish business content in unexpected database: %',
      current_database();
  END IF;
END $$;

UPDATE pages AS page
SET title_en = content.title_en,
    title_ar = content.title_ar,
    page_type = content.page_type,
    status = 'PUBLISHED',
    published_at = COALESCE(page.published_at, now()),
    normalized_search_text = content.normalized_search_text,
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now()
FROM (VALUES
  (md5('dev-page-about')::uuid, 'About Ikal', 'عن إكال', 'ABOUT',
   'about ikal عن إكال أبها شركة أغذية متعددة العلامات'),
  (md5('dev-page-services')::uuid, 'Our services', 'خدماتنا', 'SERVICES',
   'ikal services brand development restaurant hospitality operations خدمات إكال تطوير العلامات تشغيل المطاعم الضيافة'),
  (md5('dev-page-contact')::uuid, 'Contact Ikal', 'تواصل مع إكال', 'CONTACT',
   'contact ikal enquiries partnerships تواصل إكال استفسارات شراكات'),
  (md5('dev-page-faq')::uuid, 'Frequently asked questions', 'الأسئلة الشائعة', 'FAQ',
   'faq ikal brands projects services contact الأسئلة الشائعة إكال العلامات المشاريع الخدمات التواصل')
) AS content(id, title_en, title_ar, page_type, normalized_search_text)
WHERE page.id = content.id;

DO $$
BEGIN
  IF (SELECT count(*) FROM pages WHERE id IN (
        md5('dev-page-about')::uuid,
        md5('dev-page-services')::uuid,
        md5('dev-page-contact')::uuid,
        md5('dev-page-faq')::uuid
      )) <> 4 THEN
    RAISE EXCEPTION 'Business public-content overlay requires the four canonical Dev pages';
  END IF;
END $$;

-- Replace only the deterministic blocks owned by the four requested pages.
-- Re-running seed-dev-complete-dataset.sql restores the former placeholders.
DELETE FROM content_blocks
WHERE page_id IN (
  md5('dev-page-about')::uuid,
  md5('dev-page-services')::uuid,
  md5('dev-page-contact')::uuid,
  md5('dev-page-faq')::uuid
);

INSERT INTO content_blocks (
  id, page_id, block_key, content_en, content_ar, type, sort_order, status,
  created_at, updated_at, version
) VALUES
 (md5('dev-block-about-hero')::uuid, md5('dev-page-about')::uuid, 'hero', E'About Ikal\nAn Abha-based food company building distinctive brands and operating selected partner venues.', E'عن إكال\nشركة أغذية مقرها أبها، تطوّر علامات مميزة وتشغّل مجموعة مختارة من منشآت الشركاء.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-body')::uuid, md5('dev-page-about')::uuid, 'origin-story', E'Our story\nIkal''s operating roots reach back to food concepts managed by its team from 2015. Today, the company brings that practical experience into a new portfolio of owned brands and managed hospitality projects.', E'قصتنا\nتمتد جذور خبرة إكال التشغيلية إلى مفاهيم غذائية أدارها فريقها منذ عام 2015. واليوم توظف الشركة هذه الخبرة العملية في محفظة جديدة من العلامات المملوكة ومشاريع الضيافة المُدارة.', 'RICH_TEXT', 10, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-strategy')::uuid, md5('dev-page-about')::uuid, 'multi-brand-strategy', E'One company, two ways of working\nIkal creates and operates its own restaurant and café concepts. It also manages third-party restaurants, hotel dining venues and seasonal food units. Managed projects are operated by Ikal; they are not presented as Ikal-owned brands.', E'شركة واحدة، ونموذجان للعمل\nتطوّر إكال مفاهيمها الخاصة للمطاعم والمقاهي وتشغّلها، كما تدير مطاعم تابعة لأطراف أخرى ومرافق ضيافة فندقية ووحدات غذائية موسمية. وتُقدَّم المشاريع المُدارة بصفتها مشاريع تشغّلها إكال، وليست علامات مملوكة لها.', 'RICH_TEXT', 20, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-portfolio')::uuid, md5('dev-page-about')::uuid, 'portfolio-overview', '<h2>Our portfolio</h2><p>Ikal''s owned-brand portfolio includes Luqma, Sh''Hala, Shabab and CheesyPal. Its managed-project portfolio includes Alto, Al Aryaf Al Raqia and the seasonal European Village food unit.</p>', '<h2>محفظتنا</h2><p>تضم محفظة العلامات المملوكة لإكال: لقمة، وشهالة، وشباب، وتشيزي بال. وتشمل محفظة المشاريع المُدارة: ألتو، والأرياف الراقية، ووحدة الطعام الموسمية في القرية الأوروبية.</p>', 'RICH_TEXT', 30, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-history')::uuid, md5('dev-page-about')::uuid, 'timeline-history', E'2015–2022\nPractical operating roots\nThe team built experience through the former LasTapas concept. It is part of Ikal''s operating history and is no longer an active brand.', E'2015–2022\nجذور الخبرة التشغيلية\nبنى الفريق خبرته من خلال مفهوم لاس تاباس السابق، وهو جزء من التاريخ التشغيلي لإكال ولم يعد من العلامات النشطة.', 'RICH_TEXT', 40, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-2026')::uuid, md5('dev-page-about')::uuid, 'timeline-portfolio-2026', E'2026\nA new portfolio phase\nIkal began developing four owned brands while operating three external food and hospitality projects.', E'2026\nمرحلة جديدة للمحفظة\nبدأت إكال تطوير أربع علامات مملوكة بالتزامن مع تشغيل ثلاثة مشاريع خارجية في الأغذية والضيافة.', 'RICH_TEXT', 41, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-about-cta')::uuid, md5('dev-page-about')::uuid, 'closing-cta', E'Explore the portfolio\nMeet Ikal''s food brands.|View our brands|/brands', E'استكشف المحفظة\nتعرّف على علامات إكال الغذائية.|عرض علاماتنا|/brands', 'CALL_TO_ACTION', 50, 'ACTIVE', now(), now(), 0),

 (md5('dev-block-services-hero')::uuid, md5('dev-page-services')::uuid, 'hero', E'What Ikal does\nWe create food brands and operate restaurant and hospitality experiences in Abha and across selected partner venues.', E'ماذا تقدم إكال\nنطوّر علامات غذائية ونشغّل تجارب المطاعم والضيافة في أبها وفي مجموعة مختارة من منشآت الشركاء.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-list')::uuid, md5('dev-page-services')::uuid, 'service-brand-development', E'Brand creation and development\nWe shape customer-facing food concepts through identity, positioning and practical operating design.\nScope is agreed for each brand or project.', E'ابتكار العلامات وتطويرها\nنصوغ مفاهيم غذائية موجهة للعملاء من خلال الهوية والتموضع والتصميم التشغيلي العملي.\nيُحدَّد النطاق لكل علامة أو مشروع.', 'FEATURE_LIST', 10, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-restaurant')::uuid, md5('dev-page-services')::uuid, 'service-restaurant-operations', E'Restaurant and café operations\nOur experience covers quick service, Saudi food, breakfast, drive-through service and hotel dining.\nThe operating format varies by venue.', E'تشغيل المطاعم والمقاهي\nتشمل خبرتنا الخدمة السريعة والمأكولات السعودية والإفطار وخدمة السيارات والضيافة الفندقية.\nيختلف نموذج التشغيل بحسب المنشأة.', 'FEATURE_LIST', 11, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-contract')::uuid, md5('dev-page-services')::uuid, 'service-contract-operations', E'Partner venue operations\nIkal operates selected third-party restaurant and hospitality projects, including hotel and breakfast concepts.\nEach engagement follows its agreed project scope.', E'تشغيل منشآت الشركاء\nتشغّل إكال مجموعة مختارة من مشاريع المطاعم والضيافة التابعة لأطراف أخرى، بما فيها مفاهيم الفنادق والإفطار.\nيخضع كل تعاون لنطاق المشروع المتفق عليه.', 'FEATURE_LIST', 12, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-menu')::uuid, md5('dev-page-services')::uuid, 'service-menu-development', E'Menu development and presentation\nWe develop and present food and beverage menus, including bilingual and visual menu experiences.\nFinal items, prices and availability remain specific to each venue.', E'تطوير القوائم وعرضها\nنطوّر قوائم الأطعمة والمشروبات ونقدّمها، بما في ذلك تجارب القوائم الثنائية اللغة والمرئية.\nتبقى الأصناف والأسعار والتوفر النهائي خاصة بكل منشأة.', 'FEATURE_LIST', 13, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-event')::uuid, md5('dev-page-services')::uuid, 'service-event-operations', E'Seasonal and event operations\nWe operate temporary food units designed for seasonal events and high-traffic visitor settings.\nAvailability follows the event schedule.', E'العمليات الموسمية وعمليات الفعاليات\nنشغّل وحدات غذائية مؤقتة مصممة للفعاليات الموسمية ومواقع الزوار ذات الإقبال المرتفع.\nيتبع التوفر جدول الفعالية.', 'FEATURE_LIST', 14, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-digital-guidance')::uuid, md5('dev-page-services')::uuid, 'digital-guidance', 'Digital channels are published for each brand only after the relevant ordering, website or social destination is approved.', 'لا تُنشر القنوات الرقمية لكل علامة إلا بعد اعتماد وجهة الطلب أو الموقع الإلكتروني أو حساب التواصل المعني.', 'RICH_TEXT', 20, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-digital')::uuid, md5('dev-page-services')::uuid, 'digital-brand-channels', E'Digital ordering and customer channels\nIkal develops brand-specific digital touchpoints for browsing, ordering, pickup and local delivery.\nAvailability varies by brand and operating location.', E'الطلب الرقمي وقنوات العملاء\nتطوّر إكال نقاط تواصل رقمية خاصة بكل علامة للتصفح والطلب والاستلام والتوصيل المحلي.\nيختلف التوفر بحسب العلامة والموقع التشغيلي.', 'FEATURE_LIST', 21, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-careers')::uuid, md5('dev-page-services')::uuid, 'careers-action', E'Work with Ikal\nExplore currently published opportunities.|View careers|/careers', E'اعمل مع إكال\nاستكشف الفرص المنشورة حالياً.|عرض الوظائف|/careers', 'CALL_TO_ACTION', 30, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-contact')::uuid, md5('dev-page-services')::uuid, 'contact-action', E'Start a conversation\nSend a business, partnership or general enquiry.|Contact Ikal|/contact', E'ابدأ حواراً معنا\nأرسل استفساراً تجارياً أو متعلقاً بالشراكة أو استفساراً عاماً.|تواصل مع إكال|/contact', 'CALL_TO_ACTION', 31, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-services-cta')::uuid, md5('dev-page-services')::uuid, 'closing-cta', E'Looking for a specific Ikal experience?\nExplore our customer-facing brands.|View our brands|/brands', E'هل تبحث عن تجربة محددة من إكال؟\nاستكشف علاماتنا الموجهة للعملاء.|عرض علاماتنا|/brands', 'CALL_TO_ACTION', 40, 'ACTIVE', now(), now(), 0),

 (md5('dev-block-contact-hero')::uuid, md5('dev-page-contact')::uuid, 'hero', E'Contact Ikal\nTell us how we can help and our team will review your message.', E'تواصل مع إكال\nأخبرنا كيف يمكننا مساعدتك، وسيقوم فريقنا بمراجعة رسالتك.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-contact-details')::uuid, md5('dev-page-contact')::uuid, 'contact-intro', 'Use the form below for business enquiries, partnership discussions, questions about an Ikal brand or managed project, and general feedback. Please include the relevant brand or project name so we can route your message.', 'استخدم النموذج أدناه للاستفسارات التجارية ومناقشات الشراكة والأسئلة المتعلقة بإحدى علامات إكال أو مشاريعها المُدارة والملاحظات العامة. يرجى ذكر اسم العلامة أو المشروع المعني حتى نتمكن من توجيه رسالتك.', 'RICH_TEXT', 10, 'ACTIVE', now(), now(), 0),

 (md5('dev-block-faq-hero')::uuid, md5('dev-page-faq')::uuid, 'hero', E'Frequently asked questions\nLearn about Ikal, its portfolio and the ways we work.', E'الأسئلة الشائعة\nتعرّف على إكال ومحفظتها وطرق عملها.', 'HERO', 0, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-faq-body')::uuid, md5('dev-page-faq')::uuid, 'faq-featured',
  'What is Ikal?|Ikal is an Abha-based food company that creates and operates its own restaurant and café concepts while also operating selected partner venues.|What brands does Ikal own?|Ikal''s owned-brand portfolio includes Luqma, Sh''Hala, Shabab and CheesyPal.',
  'ما هي إكال؟|إكال شركة أغذية مقرها أبها، تطوّر وتشغّل مفاهيمها الخاصة للمطاعم والمقاهي، كما تشغّل مجموعة مختارة من منشآت الشركاء.|ما العلامات التي تملكها إكال؟|تضم محفظة العلامات المملوكة لإكال: لقمة، وشهالة، وشباب، وتشيزي بال.',
  'RICH_TEXT', 10, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-faq-portfolio')::uuid, md5('dev-page-faq')::uuid, 'faq-category-portfolio',
  'What is the difference between an owned brand and a managed project?|An owned brand is a customer-facing concept created and owned by Ikal. A managed project is a third-party venue, contract operation or event unit operated by Ikal and is not presented as an Ikal-owned brand.|Which projects does Ikal manage?|Ikal''s managed-project portfolio includes Alto, Al Aryaf Al Raqia and the seasonal European Village food unit.|Is CheesyPal an active Ikal brand?|Yes. CheesyPal is one of Ikal''s active owned brands.',
  'ما الفرق بين العلامة المملوكة والمشروع المُدار؟|العلامة المملوكة هي مفهوم موجه للعملاء تطوّره إكال وتملكه. أما المشروع المُدار فهو منشأة لطرف آخر أو تشغيل تعاقدي أو وحدة فعالية تشغّلها إكال ولا تُقدَّم كعلامة مملوكة لها.|ما المشاريع التي تديرها إكال؟|تشمل محفظة المشاريع المُدارة لدى إكال: ألتو، والأرياف الراقية، ووحدة الطعام الموسمية في القرية الأوروبية.|هل تشيزي بال من علامات إكال النشطة؟|نعم. تشيزي بال إحدى علامات إكال المملوكة والنشطة.',
  'FEATURE_LIST', 20, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-faq-services')::uuid, md5('dev-page-faq')::uuid, 'faq-category-services',
  'What services does Ikal provide?|Ikal''s evidenced capabilities include brand development, restaurant and café operations, partner-venue operations, menu development and presentation, digital customer channels, and seasonal event operations.|Does Ikal operate hotel or breakfast venues?|Yes. Ikal reports active managed operations for the Alto hospitality project and Al Aryaf Al Raqia breakfast restaurant.|Are ordering apps and delivery available for every brand?|No. Digital ordering, pickup and local delivery are brand- and location-specific. Use only the channels published for the relevant brand.',
  'ما الخدمات التي تقدمها إكال؟|تشمل قدرات إكال المثبتة تطوير العلامات وتشغيل المطاعم والمقاهي وتشغيل منشآت الشركاء وتطوير القوائم وعرضها وقنوات العملاء الرقمية وعمليات الفعاليات الموسمية.|هل تشغّل إكال منشآت فندقية أو مطاعم إفطار؟|نعم. تفيد إكال بأنها تدير عمليات نشطة لمشروع الضيافة ألتو ومطعم الإفطار الأرياف الراقية.|هل تطبيقات الطلب والتوصيل متاحة لكل العلامات؟|لا. فالطلب الرقمي والاستلام والتوصيل المحلي تختلف بحسب العلامة والموقع. استخدم فقط القنوات المنشورة للعلامة المعنية.',
  'FEATURE_LIST', 21, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-faq-contact')::uuid, md5('dev-page-faq')::uuid, 'faq-category-enquiries',
  'Where is Ikal based?|Ikal is based in Abha, Saudi Arabia. Exact public addresses are shown only after they are approved for the relevant company, brand or venue.|How can I contact Ikal?|Use the Contact page form and include the relevant brand, managed project or enquiry type. Ikal''s canonical corporate email and office address are not published until they are confirmed.',
  'أين يقع مقر إكال؟|يقع مقر إكال في أبها بالمملكة العربية السعودية. ولا تُعرض العناوين العامة التفصيلية إلا بعد اعتمادها للشركة أو العلامة أو المنشأة المعنية.|كيف يمكنني التواصل مع إكال؟|استخدم نموذج صفحة التواصل، واذكر العلامة أو المشروع المُدار أو نوع الاستفسار المعني. لن يُنشر البريد الإلكتروني المؤسسي والعنوان المكتبي الرسمي لإكال حتى يتم تأكيدهما.',
  'FEATURE_LIST', 22, 'ACTIVE', now(), now(), 0),
 (md5('dev-block-faq-cta')::uuid, md5('dev-page-faq')::uuid, 'contact-cta', 'Still have a question?', 'هل لا يزال لديك سؤال؟', 'CALL_TO_ACTION', 30, 'ACTIVE', now(), now(), 0);

COMMIT;

SELECT page.slug, count(block.id) AS active_blocks
FROM pages page
JOIN content_blocks block ON block.page_id = page.id
WHERE page.slug IN ('about', 'services', 'contact', 'faq')
  AND page.status = 'PUBLISHED'
  AND page.deleted_at IS NULL
  AND block.status = 'ACTIVE'
  AND block.deleted_at IS NULL
GROUP BY page.slug
ORDER BY page.slug;
