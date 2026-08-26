package com.ikal.ops.content.domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Published bilingual legal texts required by SKB v3 §10.1 / §23.5 and v3.1 MOB-23.
 *
 * <p>Bodies describe only backend-owned local-dev rules. They are not a production legal
 * compliance claim (KB Part XIV).
 */
public final class KnowledgeBaseLegalPolicies {
    public static final String DOCUMENT_VERSION = "3.1";

    public record PolicyText(String titleEn, String titleAr, String bodyEn, String bodyAr) {
        public PolicyText {
            Objects.requireNonNull(titleEn, "titleEn is required");
            Objects.requireNonNull(titleAr, "titleAr is required");
            Objects.requireNonNull(bodyEn, "bodyEn is required");
            Objects.requireNonNull(bodyAr, "bodyAr is required");
        }
    }

    private static final Map<LegalDocumentType, PolicyText> POLICIES = build();

    private KnowledgeBaseLegalPolicies() {
    }

    public static Map<LegalDocumentType, PolicyText> all() {
        return POLICIES;
    }

    public static PolicyText require(LegalDocumentType type) {
        PolicyText text = POLICIES.get(type);
        if (text == null) {
            throw new IllegalArgumentException("unsupported legal document type");
        }
        return text;
    }

    private static Map<LegalDocumentType, PolicyText> build() {
        Map<LegalDocumentType, PolicyText> policies = new EnumMap<>(LegalDocumentType.class);
        policies.put(LegalDocumentType.PRIVACY_POLICY, new PolicyText(
                "Privacy policy",
                "سياسة الخصوصية",
                """
                <h2>1. General information</h2>
                <p>This privacy policy explains how Ikal collects, uses and protects personal \
                information when you use an Ikal customer application or related customer surfaces \
                ("we" or "us"). Ikal is a multi-brand food company based in Abha, Saudi Arabia. \
                We handle personal data according to Saudi Personal Data Protection Law (PDPL) \
                practices required by the Ikal knowledge base.</p>
                <p>This published version is the local-development notice for integrated testing. \
                It is not a production legal compliance claim.</p>
                <h2>2. Information we collect</h2>
                <ul>
                <li>Account information: name, mobile number and email.</li>
                <li>Order information: selected items, addresses, outlet, channel and food preferences.</li>
                <li>Payment information: processed only through approved providers. The backend never \
                stores raw card numbers or CVV.</li>
                <li>Usage data: in-app interactions needed to operate the service, with no tokens, \
                passwords or OTP values in logs.</li>
                </ul>
                <h2>3. How we use information</h2>
                <p>The backend is the only source of business truth. We use personal data to create \
                your account, issue quotes and orders, take payment, deliver or prepare food, \
                answer complaints, honour privacy requests and send transactional notices. Clients \
                may show previews but cannot persist authoritative money, permission or privacy state.</p>
                <h2>4. Sharing</h2>
                <p>Data is shared only with local provider adapters that keep the same signatures, \
                audit, idempotency and scan controls (payment, messages, files). We do not sell \
                personal data. Public lists are masked; unmasked detail requires a separate permission \
                and audit.</p>
                <h2>5. Your rights</h2>
                <p>You may read your profile, update permitted fields, and submit export, deletion \
                or anonymization requests. Records with unresolved legal retention are not silently \
                hard-deleted. Access tokens stay in platform secure storage, never in browser storage.</p>
                <h2>6. Security and retention</h2>
                <p>Passwords, OTP and reset credentials are hashed. File uploads follow private \
                storage, one-time tickets and malware-scan lifecycle before any business record may \
                reference them. Retention follows the request workflow in the customer domain.</p>
                """,
                """
                <h2>1. معلومات عامة</h2>
                <p>توضح سياسة الخصوصية هذه كيفية جمع إكال لمعلوماتك الشخصية واستخدامها وحمايتها \
                عند استخدام تطبيق لقمة والأسطح المرتبطة بها للعملاء ("نحن" أو "لنا"). إكال شركة \
                أغذية متعددة العلامات في أبها بالمملكة العربية السعودية. نعالج البيانات الشخصية \
                وفق ممارسات نظام حماية البيانات الشخصية السعودي المطلوبة في قاعدة معرفة إكال.</p>
                <p>هذه النسخة المنشورة إشعار للتطوير المحلي والاختبار المتكامل، وليست ادعاء امتثال \
                قانوني للإنتاج.</p>
                <h2>2. المعلومات التي نجمعها</h2>
                <ul>
                <li>معلومات الحساب: الاسم ورقم الجوال والبريد الإلكتروني.</li>
                <li>معلومات الطلبات: الأصناف المختارة والعناوين والفرع والقناة وتفضيلات الطعام.</li>
                <li>معلومات الدفع: تُعالج عبر مزودين معتمدين فقط. لا يخزن الخادم أرقام البطاقات \
                أو رمز CVV.</li>
                <li>بيانات الاستخدام: تفاعلات داخل التطبيق لتشغيل الخدمة، دون رموز أو كلمات مرور \
                أو رموز تحقق في السجلات.</li>
                </ul>
                <h2>3. كيف نستخدم المعلومات</h2>
                <p>الخادم هو المصدر الوحيد لحقيقة الأعمال. نستخدم البيانات لإنشاء حسابك وإصدار \
                عروض الأسعار والطلبات واستلام الدفع وتجهيز الطعام أو توصيله والرد على الشكاوى \
                وتنفيذ طلبات الخصوصية وإرسال الإشعارات التشغيلية. يجوز للعميل عرض معاينات دون \
                حفظ حالة مالية أو صلاحية أو خصوصية نهائية.</p>
                <h2>4. المشاركة</h2>
                <p>لا تُشارك البيانات إلا مع محولات المزودين المحلية التي تحافظ على التوقيعات \
                والتدقيق وعدم التكرار وفحص الملفات. لا نبيع البيانات الشخصية. تُحجب القوائم \
                العامة، ويتطلب التفصيل غير المحجوب صلاحية منفصلة وتدقيقاً.</p>
                <h2>5. حقوقك</h2>
                <p>يمكنك قراءة ملفك وتحديث الحقول المسموح بها وتقديم طلبات التصدير أو الحذف أو \
                إخفاء الهوية. لا تُحذف السجلات ذات الاحتفاظ القانوني غير المحلول صمتاً. تبقى \
                رموز الوصول في التخزين الآمن للمنصة فقط.</p>
                <h2>6. الأمن والاحتفاظ</h2>
                <p>تُهش كلمات المرور ورموز التحقق وإعادة التعيين. تتبع الملفات تخزيناً خاصاً \
                وتذاكر لمرة واحدة ودورة فحص برمجيات خبيثة قبل أن يشير إليها أي سجل أعمال. يتبع \
                الاحتفاظ مسار طلبات الخصوصية في نطاق العميل.</p>
                """));
        policies.put(LegalDocumentType.TERMS_AND_CONDITIONS, new PolicyText(
                "Terms and conditions",
                "الشروط والأحكام",
                """
                <h2>1. Scope</h2>
                <p>These terms govern use of Ikal ordering applications for Ikal brands. \
                Brands are database records, not hard-coded exceptions. Prices, tax, availability, \
                quotes, orders and payment state are committed only by the backend.</p>
                <h2>2. Accounts and sessions</h2>
                <p>A customer session is projected by the backend after login, OTP, social exchange \
                or local mobile session. Access tokens stay in secure storage. Logout, disablement \
                and access changes revoke sessions and clear private client caches.</p>
                <h2>3. Ordering</h2>
                <p>The cart stores inputs only. A quote reloads current item, price, promotion, \
                coupon, tax, serviceability and eligibility data and expires. Placing an order \
                references that quote and an Idempotency-Key. Duplicate taps return the original \
                result when the key and body match.</p>
                <h2>4. Payment</h2>
                <p>Payment initiation never accepts a client amount. A provider redirect is \
                navigation only. Signed provider events produce the final payment transition. \
                The client polls server status and must not treat a redirect as paid.</p>
                <h2>5. Local development notice</h2>
                <p>This published version is the local-development ordering notice required by \
                the knowledge base. It does not invent refund windows, awards or production \
                legal promises.</p>
                """,
                """
                <h2>1. النطاق</h2>
                <p>تحكم هذه الشروط استخدام تطبيق طلبات لقمة لعلامات إكال. العلامات سجلات في \
                قاعدة البيانات وليست استثناءات مبرمجة. لا تُعتمد الأسعار والضريبة والتوفر \
                وعروض الأسعار والطلبات وحالة الدفع إلا من الخادم.</p>
                <h2>2. الحسابات والجلسات</h2>
                <p>يُسقط الخادم جلسة العميل بعد تسجيل الدخول أو رمز التحقق أو التبادل الاجتماعي \
                أو الجلسة المحلية. تبقى رموز الوصول في التخزين الآمن. يلغي تسجيل الخروج وتعطيل \
                الحساب وتغيير الوصول الجلسات ويمسح ذاكرة العميل الخاصة.</p>
                <h2>3. الطلب</h2>
                <p>يحفظ السلة المدخلات فقط. يعيد عرض السعر تحميل الصنف والسعر والعرض والكوبون \
                والضريبة وإمكانية الخدمة والأهلية وينتهي بعد مدة. إنشاء الطلب يشير إلى ذلك العرض \
                ومفتاح عدم التكرار. تعيد النقرات المكررة النتيجة الأصلية عند تطابق المفتاح والجسم.</p>
                <h2>4. الدفع</h2>
                <p>لا يقبل بدء الدفع مبلغاً من العميل. إعادة التوجيه للمزود تنقل فقط. أحداث المزود \
                الموقعة تُنتج الانتقال النهائي للدفع. يستعلم العميل عن حالة الخادم ولا يعامل \
                إعادة التوجيه كدفع مكتمل.</p>
                <h2>5. إشعار التطوير المحلي</h2>
                <p>هذه النسخة المنشورة إشعار طلب للتطوير المحلي وفق قاعدة المعرفة. لا تخترع \
                نوافذ استرداد أو جوائز أو وعوداً قانونية للإنتاج.</p>
                """));
        policies.put(LegalDocumentType.COOKIE_POLICY, new PolicyText(
                "Cookie policy",
                "سياسة ملفات الارتباط",
                """
                <h2>1. What this notice covers</h2>
                <p>This cookie policy describes how Ikal uses strictly necessary storage and \
                optional analytics or marketing cookies on public and customer surfaces. Optional \
                categories stay off by default. Optional analytics must not load before consent.</p>
                <h2>2. Necessary storage</h2>
                <p>Necessary storage keeps language, session continuity and security controls \
                working. Access tokens are not stored in browser localStorage, sessionStorage \
                or IndexedDB. Mobile credentials use platform secure storage.</p>
                <h2>3. Optional cookies</h2>
                <p>Analytics or marketing cookies, when enabled by a published backend consent \
                schema, require an explicit grant that references the exact policy version. You \
                may accept, reject or change language without losing the necessary service.</p>
                <h2>4. Local development notice</h2>
                <p>This published version is the local-development cookie notice. Tracking is \
                not enabled unless the backend consent capability is on for the current profile.</p>
                """,
                """
                <h2>1. ما يغطيه هذا الإشعار</h2>
                <p>تصف سياسة ملفات الارتباط هذه كيف تستخدم إكال التخزين الضروري وملفات التحليل \
                أو التسويق الاختيارية على الأسطح العامة وأسطح العملاء. تبقى الفئات الاختيارية \
                متوقفة افتراضياً. لا يجوز تحميل التحليلات الاختيارية قبل الموافقة.</p>
                <h2>2. التخزين الضروري</h2>
                <p>يبقي التخزين الضروري اللغة واستمرارية الجلسة وضوابط الأمن. لا تُحفظ رموز \
                الوصول في تخزين المتصفح المحلي. تستخدم بيانات الجوال التخزين الآمن للمنصة.</p>
                <h2>3. ملفات اختيارية</h2>
                <p>تتطلب ملفات التحليل أو التسويق، إن فُعّلت عبر مخطط موافقة منشور من الخادم، \
                منحاً صريحاً يشير إلى إصدار السياسة. يمكنك القبول أو الرفض أو تغيير اللغة دون \
                فقدان الخدمة الضرورية.</p>
                <h2>4. إشعار التطوير المحلي</h2>
                <p>هذه النسخة المنشورة إشعار ملفات ارتباط للتطوير المحلي. لا يُفعّل التتبع ما لم \
                تُفعّل قدرة الموافقة في الخادم للملف الحالي.</p>
                """));
        policies.put(LegalDocumentType.LOYALTY_PROGRAM, new PolicyText(
                "Loyalty program guide",
                "دليل برنامج الولاء",
                """
                <h2>1. Your loyalty account</h2>
                <p>An active customer account has one loyalty account. Your available points, \
                tier, lifetime earned and redeemed totals, and any upcoming expiry are read from \
                the backend. The application never estimates or creates a points balance.</p>
                <h2>2. Earning points</h2>
                <p>Points are earned only when the backend records an eligible activity under the \
                currently published loyalty rules. A cart total, payment redirect or client screen \
                is not proof that points were earned. If no earning rate or eligible activity is \
                published, the application must not promise an award.</p>
                <h2>3. Tiers</h2>
                <p>Your current tier and progress toward a next tier are server-owned. A tier changes \
                only after the backend applies the configured threshold. Tier names or thresholds \
                shown in the application are informational projections of that server state.</p>
                <h2>4. Using points</h2>
                <p>Points may be used only when checkout returns an eligible redemption option. The \
                backend previews the redemption, validates the available balance and order context, \
                and calculates the final monetary value. Never rely on a manually calculated value.</p>
                <h2>5. Expiry and adjustments</h2>
                <p>When points have an expiry, the loyalty page displays the amount and expiry date \
                supplied by the backend. Expired points are unavailable. Refunds, cancellations or \
                corrected orders may reverse or adjust points through audited, idempotent events.</p>
                <h2>6. Offers are separate</h2>
                <p>Published offers may have their own dates, prices, limits and eligibility. Seeing \
                an offer does not spend points and having points does not automatically make every \
                offer eligible. The quote and checkout response are final.</p>
                <h2>7. Questions or missing activity</h2>
                <p>Refresh the loyalty page after an eligible activity has completed. If the \
                backend balance still appears incorrect, contact customer support with the related \
                order identifier. Do not send passwords, OTP codes or payment-card details.</p>
                <h2>8. Local development notice</h2>
                <p>This guide documents the active local-development contract. It does not invent a \
                production earning rate, redemption value, tier threshold or expiry period.</p>
                """,
                """
                <h2>1. حساب الولاء الخاص بك</h2>
                <p>يمتلك حساب عميل لقمة النشط حساب ولاء واحداً. تُقرأ نقاطك المتاحة ومستواك \
                وإجمالي النقاط المكتسبة والمستخدمة وأي انتهاء قريب من الخادم. لا يقدّر التطبيق \
                رصيد النقاط ولا ينشئه.</p>
                <h2>2. اكتساب النقاط</h2>
                <p>تُكتسب النقاط فقط عندما يسجل الخادم نشاطاً مؤهلاً وفق قواعد الولاء المنشورة \
                حالياً. لا يُعد إجمالي السلة أو إعادة توجيه الدفع أو شاشة العميل دليلاً على اكتساب \
                النقاط. إذا لم ينشر الخادم معدل اكتساب أو نشاطاً مؤهلاً، فلا يجوز للتطبيق أن يعد \
                المستخدم بمكافأة.</p>
                <h2>3. مستويات الولاء</h2>
                <p>يمتلك الخادم مستوى الولاء الحالي والتقدم نحو المستوى التالي. لا يتغير المستوى \
                إلا بعد تطبيق الخادم للحد المضبوط. أسماء المستويات أو حدودها المعروضة في التطبيق \
                إسقاطات معلوماتية لحالة الخادم.</p>
                <h2>4. استخدام النقاط</h2>
                <p>يمكن استخدام النقاط فقط عندما يعيد إتمام الطلب خيار استبدال مؤهلاً. يعاين \
                الخادم الاستبدال ويتحقق من الرصيد المتاح وسياق الطلب ويحسب القيمة المالية النهائية. \
                لا تعتمد على قيمة محسوبة يدوياً.</p>
                <h2>5. الانتهاء والتعديلات</h2>
                <p>عندما يكون للنقاط تاريخ انتهاء، تعرض صفحة الولاء المبلغ والتاريخ الواردين من \
                الخادم. لا تتاح النقاط المنتهية. قد تعكس عمليات الاسترداد أو الإلغاء أو تصحيح \
                الطلب النقاط أو تعدلها من خلال أحداث مدققة وغير قابلة للتكرار.</p>
                <h2>6. العروض منفصلة عن النقاط</h2>
                <p>قد تكون للعروض المنشورة تواريخ وأسعار وحدود وشروط أهلية خاصة بها. ظهور العرض \
                لا يستهلك النقاط، وامتلاك النقاط لا يجعل كل عرض مؤهلاً تلقائياً. عرض السعر واستجابة \
                إتمام الطلب هما المرجع النهائي.</p>
                <h2>7. الاستفسارات أو النشاط المفقود</h2>
                <p>حدّث صفحة الولاء بعد اكتمال النشاط المؤهل. إذا بقي رصيد الخادم غير صحيح، فتواصل \
                مع دعم العملاء وأرفق معرف الطلب المرتبط. لا ترسل كلمات المرور أو رموز التحقق أو \
                بيانات بطاقة الدفع.</p>
                <h2>8. إشعار التطوير المحلي</h2>
                <p>يوثق هذا الدليل عقد التطوير المحلي النشط. ولا يخترع معدل اكتساب أو قيمة استبدال \
                أو حد مستوى أو مدة انتهاء للإنتاج.</p>
                """));
        policies.put(LegalDocumentType.REFUND_POLICY, new PolicyText(
                "Cancellation and refund policy",
                "سياسة الإلغاء والاسترداد",
                """
                <h2>1. When cancellation or refund is available</h2>
                <p>Cancellation and refund depend on order state, payment state, fulfillment \
                progress, configured policy and permission. The backend evaluates eligibility. \
                The application only shows actions the server returns.</p>
                <h2>2. How to request</h2>
                <p>Use the order detail actions to request an eligible cancellation or refund. \
                Requests are idempotent and audited. A provider redirect or a client total is \
                never enough to mark money as refunded.</p>
                <h2>3. After approval</h2>
                <p>An approved refund updates payment, and then wallet, loyalty and accounting \
                through idempotent events. Duplicate or delayed provider events must not double \
                capture or invent a paid or refunded state.</p>
                <h2>4. Local development notice</h2>
                <p>This published version states the local-development refund workflow. It does \
                not invent a fixed number of minutes, a production SLA or a guaranteed cash \
                return method.</p>
                """,
                """
                <h2>1. متى يتاح الإلغاء أو الاسترداد</h2>
                <p>يعتمد الإلغاء والاسترداد على حالة الطلب والدفع وتقدم التجهيز والسياسة المضبوطة \
                والصلاحية. يقيّم الخادم الأهلية. يعرض التطبيق فقط الإجراءات التي يعيدها الخادم.</p>
                <h2>2. كيفية الطلب</h2>
                <p>استخدم إجراءات تفاصيل الطلب لطلب إلغاء أو استرداد مؤهل. الطلبات غير قابلة \
                للتكرار وتُدقَّق. لا يكفي إعادة توجيه المزود أو إجمالي العميل لاعتبار المال \
                مسترداً.</p>
                <h2>3. بعد الموافقة</h2>
                <p>يحدّث الاسترداد المعتمد الدفع ثم المحفظة والولاء والمحاسبة عبر أحداث غير \
                قابلة للتكرار. يجب ألا تكرر أحداث المزود المتأخرة أو المكررة التحصيل أو تخترع \
                حالة مدفوعة أو مستردة.</p>
                <h2>4. إشعار التطوير المحلي</h2>
                <p>تصف هذه النسخة المنشورة مسار الاسترداد في التطوير المحلي. لا تخترع عدداً ثابتاً \
                من الدقائق أو اتفاقية مستوى خدمة إنتاجية أو وسيلة إرجاع نقدي مضمونة.</p>
                """));
        policies.put(LegalDocumentType.DELIVERY_POLICY, new PolicyText(
                "Delivery policy",
                "سياسة التوصيل",
                """
                <h2>1. Serviceability</h2>
                <p>Delivery requires an active brand, an open eligible outlet in Asia/Riyadh \
                business time, an active delivery zone or service area, a valid address \
                coordinate and an available delivery mode. Pickup requires an open eligible \
                outlet only. The server computes open state, fees and minimums.</p>
                <h2>2. Quotes and fees</h2>
                <p>Delivery fee and serviceability are returned on the quote. A client must not \
                invent map coordinates, courier location or a fee. Changing outlet, address or \
                mode invalidates an outstanding quote as the backend requires.</p>
                <h2>3. Tracking</h2>
                <p>Tracking stages come from the order and delivery projections. Kitchen-only \
                orders do not invent a courier. Terminal states stop polling. Push payloads \
                carry opaque identifiers and reopen authorized detail from the server.</p>
                <h2>4. Local development notice</h2>
                <p>This published version is the local-development delivery notice. Promised \
                arrival windows are only those the backend returns for the current outlet and \
                clock.</p>
                """,
                """
                <h2>1. إمكانية الخدمة</h2>
                <p>يتطلب التوصيل علامة نشطة وفرعاً مؤهلاً مفتوحاً بتوقيت أعمال آسيا/الرياض \
                ومنطقة توصيل نشطة وإحداثي عنوان صالح ووضع توصيل متاح. يتطلب الاستلام فرعاً \
                مؤهلاً مفتوحاً فقط. يحسب الخادم حالة الفتح والرسوم والحد الأدنى.</p>
                <h2>2. عروض الأسعار والرسوم</h2>
                <p>تُعاد رسوم التوصيل وإمكانية الخدمة في عرض السعر. لا يجوز للعميل اختراع \
                إحداثيات أو موقع مندوب أو رسم. تغيير الفرع أو العنوان أو الوضع يبطل العرض القائم \
                وفق الخادم.</p>
                <h2>3. التتبع</h2>
                <p>تأتي مراحل التتبع من إسقاط الطلب والتوصيل. لا تخترع طلبات المطبخ فقط مندوباً. \
                تتوقف الحالات النهائية عن الاستعلام. تحمل إشعارات الدفع معرفات غير شفافة وتعيد \
                فتح التفصيل المصرح من الخادم.</p>
                <h2>4. إشعار التطوير المحلي</h2>
                <p>هذه النسخة المنشورة إشعار توصيل للتطوير المحلي. نوافذ الوصول الموعودة هي فقط \
                ما يعيده الخادم للفرع والساعة الحاليين.</p>
                """));
        policies.put(LegalDocumentType.CUSTOMER_PRIVACY_NOTICE, new PolicyText(
                "Customer privacy notice",
                "إشعار خصوصية العميل",
                """
                <h2>1. Who this notice is for</h2>
                <p>This notice covers customers and public contact senders. It is the customer \
                privacy notice required by SKB §10.1 and used for versioned customer consent.</p>
                <h2>2. Data used</h2>
                <p>We use the contact and account details you submit to process the enquiry or \
                order, authenticate your SELF-scoped session and honour later privacy requests. \
                Submitted contact details are not used as a marketing list unless a separate \
                versioned consent is granted.</p>
                <h2>3. Local development notice</h2>
                <p>This published version is the local-development customer notice. Contact \
                messages stay in the local management queue for development.</p>
                """,
                """
                <h2>1. لمن هذا الإشعار</h2>
                <p>يغطي هذا الإشعار العملاء ومرسلي نماذج التواصل العامة. وهو إشعار خصوصية العميل \
                المطلوب في القسم 10.1 ويُستخدم لموافقة العميل المرتبطة بالإصدار.</p>
                <h2>2. البيانات المستخدمة</h2>
                <p>نستخدم بيانات التواصل والحساب التي ترسلها لمعالجة الاستفسار أو الطلب وتوثيق \
                جلستك في نطاق الذات وتنفيذ طلبات الخصوصية اللاحقة. لا تُستخدم تفاصيل التواصل \
                كقائمة تسويق ما لم تُمنح موافقة منفصلة مرتبطة بالإصدار.</p>
                <h2>3. إشعار التطوير المحلي</h2>
                <p>هذه النسخة المنشورة إشعار عميل للتطوير المحلي. تبقى رسائل التواصل في طابور \
                الإدارة المحلي للتطوير.</p>
                """));
        policies.put(LegalDocumentType.APPLICANT_PRIVACY_NOTICE, new PolicyText(
                "Applicant privacy notice",
                "إشعار خصوصية المتقدم",
                """
                <h2>1. Who this notice is for</h2>
                <p>This notice covers job applicants. It is the applicant privacy notice and \
                recruitment data-handling policy required by SKB §10.1.</p>
                <h2>2. Data used</h2>
                <p>Applications collect only contracted fields. A CV must complete private upload \
                and reach CLEAN/ACTIVE scan state before it may be referenced. Public lists are \
                masked. Sensitive detail and CV download require a separate permission and audit. \
                Internal notes and interviews are not applicant-visible unless the backend emits \
                an explicit customer-visible event.</p>
                <h2>3. Local development notice</h2>
                <p>This published version is the local-development applicant notice. Applicant \
                data remains synthetic and ephemeral in the integrated local stack.</p>
                """,
                """
                <h2>1. لمن هذا الإشعار</h2>
                <p>يغطي هذا الإشعار المتقدمين للوظائف. وهو إشعار خصوصية المتقدم وسياسة التعامل \
                مع بيانات التوظيف المطلوبة في القسم 10.1.</p>
                <h2>2. البيانات المستخدمة</h2>
                <p>تجمع الطلبات الحقول المتعاقد عليها فقط. يجب أن يكمل ملف السيرة الرفع الخاص \
                ويصل إلى حالة فحص نظيفة/نشطة قبل الإشارة إليه. تُحجب القوائم العامة. يتطلب \
                التفصيل الحساس وتنزيل السيرة صلاحية منفصلة وتدقيقاً. الملاحظات والمقابلات داخلية \
                ما لم يصدر الخادم حدثاً مرئياً للمتقدم.</p>
                <h2>3. إشعار التطوير المحلي</h2>
                <p>هذه النسخة المنشورة إشعار متقدم للتطوير المحلي. تبقى بيانات المتقدم اصطناعية \
                ومؤقتة في المكدس المحلي المتكامل.</p>
                """));
        policies.put(LegalDocumentType.EMPLOYEE_PRIVACY_NOTICE, new PolicyText(
                "Employee privacy notice",
                "إشعار خصوصية الموظف",
                """
                <h2>1. Who this notice is for</h2>
                <p>This notice covers employees using self-service and the staff who may read \
                employee records. It is the employee privacy notice and data-access restriction \
                required by SKB §10.1 and §30.6.</p>
                <h2>2. Data used</h2>
                <p>Employee identity, assignments, documents, attendance, requests and payroll \
                summaries are separated by permission. Sensitive fields are excluded from lists. \
                Downloads and unmasked detail are audited. Corrections to attendance require a \
                reason. Posted payroll is immutable.</p>
                <h2>3. Local development notice</h2>
                <p>This published version is the local-development employee notice. No real \
                employee personal data is used in the local stack.</p>
                """,
                """
                <h2>1. لمن هذا الإشعار</h2>
                <p>يغطي هذا الإشعار الموظفين في الخدمة الذاتية والموظفين الذين قد يقرأون سجلات \
                الموظفين. وهو إشعار خصوصية الموظف وقيود الوصول المطلوبة في القسمين 10.1 و30.6.</p>
                <h2>2. البيانات المستخدمة</h2>
                <p>تُفصل هوية الموظف والتعيينات والمستندات والحضور والطلبات وملخصات الرواتب حسب \
                الصلاحية. تُستبعد الحقول الحساسة من القوائم. يُدقَّق التنزيل والتفصيل غير المحجوب. \
                تتطلب تصحيحات الحضور سبباً. مسير الرواتب المرحّل غير قابل للتعديل.</p>
                <h2>3. إشعار التطوير المحلي</h2>
                <p>هذه النسخة المنشورة إشعار موظف للتطوير المحلي. لا تُستخدم بيانات موظفين حقيقية \
                في المكدس المحلي.</p>
                """));
        if (policies.size() != LegalDocumentType.values().length) {
            throw new IllegalStateException("every LegalDocumentType must have a knowledge-base policy");
        }
        return Map.copyOf(policies);
    }
}
