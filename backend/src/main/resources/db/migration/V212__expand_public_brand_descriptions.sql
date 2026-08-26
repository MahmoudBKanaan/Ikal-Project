-- Customer-facing bilingual brand overviews derived from the business knowledge base.
-- These values remain backend-owned and can be changed through brand management.
UPDATE brands
SET description_en = CASE brand_code
        WHEN 'SHHALA' THEN 'SH''Hala brings Saudi hospitality to a convenient drive-through experience. The brand serves quality tea, coffee, and fresh snacks for everyday moments. Fast, attentive service makes it a natural stop for commuters, travellers, and families. Its warm identity combines familiar tea culture with a modern café experience.'
        WHEN 'SHABAB' THEN 'Shabab celebrates authentic Saudi cuisine through a focused selection of traditional dishes. Each meal is prepared with quality ingredients and time-honoured cooking methods. The experience reflects Saudi hospitality and the pleasure of gathering around a shared table. Its comfortable heritage-inspired character welcomes families and guests who value generous, satisfying food.'
        WHEN 'CHEESYPAL' THEN 'CheesyPal is a casual dining brand built around comforting, cheese-forward favourites. Its menu brings together burgers, pizza, fried chicken, sides, and refreshing drinks in one approachable experience. Familiar flavours and generous combinations make it well suited to relaxed meals with family and friends. The brand delivers a lively, convenient choice for guests looking for satisfying fast food.'
        WHEN 'LUQMA' THEN 'Luqma offers a premium and convenient dining experience inspired by Italian, Turkish, and American cuisine. Its varied menu brings together distinctive dishes, baked favourites, drinks, and desserts for different tastes and occasions. Digital ordering, pickup, and local delivery make enjoying the menu simple and flexible. The brand combines quality, variety, and thoughtful presentation in every customer experience.'
    END,
    description_ar = CASE brand_code
        WHEN 'SHHALA' THEN 'تجسّد شهلا كرم الضيافة السعودية في تجربة مريحة لخدمة السيارات. تقدم العلامة تشكيلة من الشاي والقهوة والوجبات الخفيفة الطازجة التي تناسب اللحظات اليومية. وتجعلها خدمتها السريعة والمهتمة بالتفاصيل محطة ملائمة للمتنقلين والمسافرين والعائلات. وتجمع هويتها الدافئة بين ثقافة الشاي المألوفة وتجربة المقهى العصرية.'
        WHEN 'SHABAB' THEN 'تحتفي شبب بأصالة المطبخ السعودي من خلال تشكيلة مركزة من الأطباق التقليدية. تُحضّر كل وجبة بمكونات عالية الجودة وأساليب طهي متوارثة. وتعكس التجربة كرم الضيافة السعودية ومتعة الاجتماع حول مائدة واحدة. كما ترحب أجواؤها المريحة والمستوحاة من التراث بالعائلات والضيوف الباحثين عن وجبات سخية ومشبعة.'
        WHEN 'CHEESYPAL' THEN 'تشيزي بال علامة للمأكولات السريعة تقوم على النكهات المحببة والغنية بالجبن. تجمع قائمتها بين البرغر والبيتزا والدجاج المقلي والأطباق الجانبية والمشروبات المنعشة في تجربة سهلة ومتكاملة. وتجعل النكهات المألوفة والوجبات السخية منها خياراً مناسباً للأوقات الممتعة مع العائلة والأصدقاء. وتقدم العلامة تجربة حيوية ومريحة للضيوف الباحثين عن وجبات سريعة ومشبعة.'
        WHEN 'LUQMA' THEN 'تقدم لقمة تجربة طعام راقية ومريحة مستوحاة من المطابخ الإيطالية والتركية والأمريكية. وتجمع قائمتها المتنوعة بين الأطباق المميزة والمخبوزات والمشروبات والحلويات لتناسب مختلف الأذواق والمناسبات. كما تجعل خيارات الطلب الرقمي والاستلام والتوصيل المحلي الاستمتاع بالقائمة أكثر سهولة ومرونة. وتوازن العلامة بين الجودة والتنوع والتقديم المدروس في كل تجربة للعميل.'
    END,
    updated_at = now()
WHERE brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
  AND deleted_at IS NULL;
