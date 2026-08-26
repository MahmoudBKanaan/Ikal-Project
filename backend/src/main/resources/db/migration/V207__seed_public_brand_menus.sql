-- Replace synthetic public previews with the approved bilingual menus for the four active brands.
CREATE TEMP TABLE seed_public_menu_categories (
    brand_code TEXT NOT NULL,
    category_key TEXT NOT NULL,
    name_en TEXT NOT NULL,
    name_ar TEXT NOT NULL,
    sort_order INTEGER NOT NULL
) ON COMMIT DROP;

INSERT INTO seed_public_menu_categories
SELECT * FROM jsonb_to_recordset($catalog$
[
 {"brand_code":"SHHALA","category_key":"tea-drinks","name_en":"Tea & Drinks","name_ar":"الشاي والمشروبات","sort_order":10},
 {"brand_code":"SHHALA","category_key":"snacks","name_en":"Snacks","name_ar":"الوجبات الخفيفة","sort_order":20},
 {"brand_code":"SHHALA","category_key":"tea-service","name_en":"Tea Service","name_ar":"خدمة الشاي","sort_order":30},
 {"brand_code":"SHABAB","category_key":"main-dishes","name_en":"Main Dishes","name_ar":"الأطباق الرئيسية","sort_order":10},
 {"brand_code":"SHABAB","category_key":"traditional-desserts","name_en":"Traditional Dishes & Desserts","name_ar":"الأطباق الشعبية والحلويات","sort_order":20},
 {"brand_code":"SHABAB","category_key":"refreshments-fruit","name_en":"Refreshments & Fruit","name_ar":"المرطبات والفواكه","sort_order":30},
 {"brand_code":"SHABAB","category_key":"complimentary-sides","name_en":"Complimentary Sides","name_ar":"الإضافات الجانبية","sort_order":40},
 {"brand_code":"CHEESYPAL","category_key":"burgers","name_en":"Burgers","name_ar":"البرجر","sort_order":10},
 {"brand_code":"CHEESYPAL","category_key":"shawarma","name_en":"Shawarma","name_ar":"الشاورما","sort_order":20},
 {"brand_code":"CHEESYPAL","category_key":"pizza","name_en":"Pizza","name_ar":"البيتزا","sort_order":30},
 {"brand_code":"CHEESYPAL","category_key":"sandwiches","name_en":"Sandwiches","name_ar":"الساندوتشات","sort_order":40},
 {"brand_code":"CHEESYPAL","category_key":"italian-pasta","name_en":"Italian Pasta","name_ar":"الباستا الإيطالية","sort_order":50},
 {"brand_code":"CHEESYPAL","category_key":"sides","name_en":"Sides","name_ar":"الأطباق الجانبية","sort_order":60},
 {"brand_code":"CHEESYPAL","category_key":"desserts","name_en":"Desserts","name_ar":"الحلويات","sort_order":70},
 {"brand_code":"CHEESYPAL","category_key":"drinks","name_en":"Drinks","name_ar":"المشروبات","sort_order":80},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","name_en":"Meals & Sandwiches","name_ar":"الوجبات والساندوتشات","sort_order":10},
 {"brand_code":"LUQMA","category_key":"desserts","name_en":"Desserts","name_ar":"الحلويات","sort_order":20},
 {"brand_code":"LUQMA","category_key":"coffee","name_en":"Hot & Cold Coffee","name_ar":"القهوة الساخنة والباردة","sort_order":30},
 {"brand_code":"LUQMA","category_key":"tea-saudi-coffee","name_en":"Tea & Saudi Coffee","name_ar":"الشاي والقهوة السعودية","sort_order":40},
 {"brand_code":"LUQMA","category_key":"juices-cold","name_en":"Juices & Cold Drinks","name_ar":"العصائر والمشروبات الباردة","sort_order":50},
 {"brand_code":"LUQMA","category_key":"appetizers","name_en":"Main Meals - Appetizers","name_ar":"الوجبات الرئيسية - المقبلات","sort_order":60},
 {"brand_code":"LUQMA","category_key":"stews","name_en":"Main Meals - Stews","name_ar":"الوجبات الرئيسية - الإيدامات","sort_order":70},
 {"brand_code":"LUQMA","category_key":"soup-rice","name_en":"Main Meals - Soup & Rice","name_ar":"الوجبات الرئيسية - الشوربة والأرز","sort_order":80},
 {"brand_code":"LUQMA","category_key":"grilled","name_en":"Main Meals - Grilled","name_ar":"الوجبات الرئيسية - المشويات","sort_order":90},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","name_en":"Main Meals - Pasta & Pizza","name_ar":"الوجبات الرئيسية - الباستا والبيتزا","sort_order":100}
]
$catalog$::jsonb) AS value(
    brand_code TEXT, category_key TEXT, name_en TEXT, name_ar TEXT, sort_order INTEGER
);

CREATE TEMP TABLE seed_public_menu_items (
    brand_code TEXT NOT NULL,
    category_key TEXT NOT NULL,
    item_order INTEGER NOT NULL,
    name_en TEXT NOT NULL,
    name_ar TEXT NOT NULL,
    description_en TEXT NOT NULL,
    description_ar TEXT NOT NULL,
    station TEXT NOT NULL
) ON COMMIT DROP;

INSERT INTO seed_public_menu_items
SELECT * FROM jsonb_to_recordset($catalog$
[
 {"brand_code":"SHHALA","category_key":"tea-drinks","item_order":1,"name_en":"Red Tea","name_ar":"شاي أحمر","description_en":"Classic hot black tea with a clean, familiar flavor.","description_ar":"شاي أسود ساخن كلاسيكي بنكهة صافية ومألوفة.","station":"BEVERAGE"},
 {"brand_code":"SHHALA","category_key":"tea-drinks","item_order":2,"name_en":"Minted Green Tea","name_ar":"شاي أخضر بالنعناع","description_en":"Green tea infused with refreshing mint.","description_ar":"شاي أخضر منقوع بالنعناع المنعش.","station":"BEVERAGE"},
 {"brand_code":"SHHALA","category_key":"tea-drinks","item_order":3,"name_en":"Karak Tea","name_ar":"شاي كرك","description_en":"Rich, warming karak-style tea with a creamy and spiced character.","description_ar":"شاي كرك غني ودافئ بطابع كريمي ومتبل.","station":"BEVERAGE"},
 {"brand_code":"SHHALA","category_key":"tea-drinks","item_order":4,"name_en":"Special Iced Tea","name_ar":"آيس تي خاص","description_en":"Shhala's house iced tea served cold and refreshing.","description_ar":"شاي شهالة المثلج الخاص يقدم بارداً ومنعشاً.","station":"BEVERAGE"},
 {"brand_code":"SHHALA","category_key":"tea-drinks","item_order":5,"name_en":"Water (330 ml)","name_ar":"ماء 330 مل","description_en":"Chilled bottled water for a simple refreshing drink.","description_ar":"مياه معبأة مبردة للانتعاش.","station":"BEVERAGE"},
 {"brand_code":"SHHALA","category_key":"snacks","item_order":1,"name_en":"Cheese Ragsha","name_ar":"رقشة جبن","description_en":"A savory cheese-based snack prepared in Shhala's house style.","description_ar":"وجبة خفيفة بالجبن محضرة على طريقة شهالة الخاصة.","station":"PREP"},
 {"brand_code":"SHHALA","category_key":"snacks","item_order":2,"name_en":"Cheese Sambosa (3)","name_ar":"سمبوسة جبن (3)","description_en":"Three crisp sambosas filled with savory cheese.","description_ar":"ثلاث حبات سمبوسة مقرمشة محشوة بالجبن.","station":"FRYER"},
 {"brand_code":"SHHALA","category_key":"snacks","item_order":3,"name_en":"Chicken Sambosa (3)","name_ar":"سمبوسة دجاج (3)","description_en":"Three crisp sambosas filled with seasoned chicken.","description_ar":"ثلاث حبات سمبوسة مقرمشة محشوة بالدجاج المتبل.","station":"FRYER"},
 {"brand_code":"SHHALA","category_key":"tea-service","item_order":1,"name_en":"Tea Refill - Per Liter","name_ar":"إعادة تعبئة الشاي لكل لتر","description_en":"A fresh one-liter refill of house tea for sharing or topping up.","description_ar":"إعادة تعبئة لتر من شاي البيت الطازج للمشاركة.","station":"BEVERAGE"},

 {"brand_code":"SHABAB","category_key":"main-dishes","item_order":1,"name_en":"Hashi Kabsa","name_ar":"كبسة حاشي","description_en":"Traditional spiced rice served with tender young-camel meat.","description_ar":"أرز كبسة متبل يقدم مع لحم الحاشي الطري.","station":"PREP"},
 {"brand_code":"SHABAB","category_key":"main-dishes","item_order":2,"name_en":"Chicken Madghout","name_ar":"مضغوط دجاج","description_en":"Chicken and seasoned rice cooked together in a rich pressure-cooked style.","description_ar":"دجاج وأرز متبل مطهوّان معاً بطريقة المضغوط الغنية.","station":"PREP"},
 {"brand_code":"SHABAB","category_key":"main-dishes","item_order":3,"name_en":"Roasted Pigeon Pair","name_ar":"زوج حمام محمر","description_en":"Two whole pigeons roasted until deeply browned and savory.","description_ar":"حمامتان كاملتان محمرتان حتى النضج بلون شهي.","station":"GRILL"},
 {"brand_code":"SHABAB","category_key":"traditional-desserts","item_order":1,"name_en":"Marsi Baladi","name_ar":"مرسي بلدي","description_en":"A rustic local-style dish with a soft, hearty texture and traditional presentation.","description_ar":"طبق بلدي تقليدي بقوام طري ومشبع وتقديم أصيل.","station":"PREP"},
 {"brand_code":"SHABAB","category_key":"traditional-desserts","item_order":2,"name_en":"Oven-Baked Crème Caramel","name_ar":"كريم كراميل بالفرن","description_en":"Smooth caramel custard baked until set with a glossy caramelized top.","description_ar":"كاسترد كراميل ناعم مخبوز بطبقة كراميل لامعة.","station":"DESSERT"},
 {"brand_code":"SHABAB","category_key":"traditional-desserts","item_order":3,"name_en":"Moussaka","name_ar":"مسقعة","description_en":"A rich baked moussaka-style dish finished with a savory browned topping.","description_ar":"مسقعة غنية مخبوزة بطبقة علوية محمرة وشهية.","station":"PREP"},
 {"brand_code":"SHABAB","category_key":"refreshments-fruit","item_order":1,"name_en":"Soft Drink & Water","name_ar":"مشروب غازي وماء","description_en":"A simple refreshment combination of a chilled soft drink and water.","description_ar":"مشروب غازي مبرد مع ماء للانتعاش.","station":"BEVERAGE"},
 {"brand_code":"SHABAB","category_key":"refreshments-fruit","item_order":2,"name_en":"Special Laban","name_ar":"لبن خاص","description_en":"A cool house-style laban drink with a smooth and refreshing taste.","description_ar":"لبن بارد خاص بقوام ناعم وطعم منعش.","station":"BEVERAGE"},
 {"brand_code":"SHABAB","category_key":"refreshments-fruit","item_order":3,"name_en":"Cut Fruit Plate","name_ar":"صحن فاكهة مقطع","description_en":"A colorful assortment of freshly cut fruit served ready to enjoy.","description_ar":"تشكيلة ملونة من الفواكه الطازجة المقطعة.","station":"PREP"},
 {"brand_code":"SHABAB","category_key":"complimentary-sides","item_order":1,"name_en":"Onion, Lemon & Chili","name_ar":"بصل - ليمون - شطة","description_en":"Fresh onion, lemon and chili served as traditional accompaniments.","description_ar":"بصل وليمون وشطة طازجة تقدم كمرافق تقليدي.","station":"PREP"},
 {"brand_code":"SHABAB","category_key":"complimentary-sides","item_order":2,"name_en":"Bread & Tomato Salad","name_ar":"خبز - سلطة طماطم","description_en":"Fresh bread served alongside a simple tomato salad.","description_ar":"خبز طازج يقدم مع سلطة طماطم بسيطة.","station":"PREP"},
 {"brand_code":"SHABAB","category_key":"complimentary-sides","item_order":3,"name_en":"Hummus with Tahini","name_ar":"حمص طحينية","description_en":"Creamy chickpea hummus blended with tahini for a smooth savory side.","description_ar":"حمص كريمي ممزوج بالطحينية كطبق جانبي شهي.","station":"PREP"},

 {"brand_code":"CHEESYPAL","category_key":"burgers","item_order":1,"name_en":"Chicken Burger","name_ar":"برجر دجاج","description_en":"A savory chicken burger served in a soft bun with classic burger accompaniments.","description_ar":"برجر دجاج شهي في خبز طري مع الإضافات الكلاسيكية.","station":"GRILL"},
 {"brand_code":"CHEESYPAL","category_key":"burgers","item_order":2,"name_en":"Beef Burger","name_ar":"برجر لحم","description_en":"A hearty beef burger built around a seasoned beef patty.","description_ar":"برجر لحم مشبع بقطعة لحم بقري متبلة.","station":"GRILL"},
 {"brand_code":"CHEESYPAL","category_key":"shawarma","item_order":1,"name_en":"Chicken Shawarma Meal","name_ar":"شاورما دجاج (عربي)","description_en":"Seasoned chicken shawarma served as a complete Arabic-style meal.","description_ar":"شاورما دجاج متبلة تقدم كوجبة عربية متكاملة.","station":"GRILL"},
 {"brand_code":"CHEESYPAL","category_key":"pizza","item_order":1,"name_en":"Margherita Pizza","name_ar":"بيتزا مارغاريتا","description_en":"A classic pizza combining tomato sauce, cheese and simple Italian flavors.","description_ar":"بيتزا كلاسيكية بصلصة الطماطم والجبن والنكهات الإيطالية.","station":"PREP"},
 {"brand_code":"CHEESYPAL","category_key":"pizza","item_order":2,"name_en":"Pepperoni Pizza","name_ar":"بيتزا بيبروني","description_en":"A cheese pizza topped with savory pepperoni slices.","description_ar":"بيتزا بالجبن تعلوها شرائح البيبروني الشهية.","station":"PREP"},
 {"brand_code":"CHEESYPAL","category_key":"pizza","item_order":3,"name_en":"Vegetable Pizza","name_ar":"بيتزا خضروات","description_en":"A colorful pizza topped with a selection of vegetables and melted cheese.","description_ar":"بيتزا ملونة بتشكيلة خضروات وجبن ذائب.","station":"PREP"},
 {"brand_code":"CHEESYPAL","category_key":"pizza","item_order":4,"name_en":"Chicken Supreme Pizza","name_ar":"بيتزا سوبريم دجاج","description_en":"A loaded chicken pizza combining cheese with a fuller selection of savory toppings.","description_ar":"بيتزا دجاج غنية بالجبن وتشكيلة وافرة من الإضافات.","station":"PREP"},
 {"brand_code":"CHEESYPAL","category_key":"sandwiches","item_order":1,"name_en":"Beef Kebab Sandwich","name_ar":"كباب لحم","description_en":"Seasoned beef kebab served inside bread as a filling savory sandwich.","description_ar":"كباب لحم بقري متبل يقدم في خبز كسندوتش مشبع.","station":"GRILL"},
 {"brand_code":"CHEESYPAL","category_key":"sandwiches","item_order":2,"name_en":"Chicken Kebab Sandwich","name_ar":"كباب دجاج","description_en":"Grilled seasoned chicken kebab served in a convenient sandwich.","description_ar":"كباب دجاج متبل ومشوي يقدم في سندوتش عملي.","station":"GRILL"},
 {"brand_code":"CHEESYPAL","category_key":"sandwiches","item_order":3,"name_en":"Falafel Sandwich","name_ar":"ساندوتش فلافل","description_en":"Crisp falafel served in bread with classic savory accompaniments.","description_ar":"فلافل مقرمشة في خبز مع الإضافات الكلاسيكية.","station":"FRYER"},
 {"brand_code":"CHEESYPAL","category_key":"italian-pasta","item_order":1,"name_en":"Beef Lasagna","name_ar":"لازانيا لحم","description_en":"Layered pasta baked with seasoned beef, sauce and a rich cheesy topping.","description_ar":"طبقات باستا مخبوزة باللحم المتبل والصلصة والجبن.","station":"PREP"},
 {"brand_code":"CHEESYPAL","category_key":"italian-pasta","item_order":2,"name_en":"Penne Pasta - Vegetables or Chicken","name_ar":"باستا بني (خضروات أو دجاج)","description_en":"Penne pasta prepared with a choice of vegetables or chicken in a savory sauce.","description_ar":"باستا بيني بصلصة شهية مع اختيار الخضروات أو الدجاج.","station":"PREP"},
 {"brand_code":"CHEESYPAL","category_key":"sides","item_order":1,"name_en":"Falafel Pieces","name_ar":"فلافل","description_en":"Crisp seasoned falafel pieces served as a savory side.","description_ar":"حبات فلافل متبلة ومقرمشة تقدم كطبق جانبي.","station":"FRYER"},
 {"brand_code":"CHEESYPAL","category_key":"sides","item_order":2,"name_en":"Potato Fries","name_ar":"بطاطس مقلي","description_en":"Golden fried potatoes served hot and crisp.","description_ar":"بطاطس ذهبية مقلية تقدم ساخنة ومقرمشة.","station":"FRYER"},
 {"brand_code":"CHEESYPAL","category_key":"sides","item_order":3,"name_en":"Cheese Sambosa (3)","name_ar":"سمبوسة جبن (3)","description_en":"Three crisp pastries filled with savory cheese.","description_ar":"ثلاث حبات سمبوسة مقرمشة محشوة بالجبن.","station":"FRYER"},
 {"brand_code":"CHEESYPAL","category_key":"sides","item_order":4,"name_en":"Chicken Sambosa (3)","name_ar":"سمبوسة دجاج (3)","description_en":"Three crisp pastries filled with seasoned chicken.","description_ar":"ثلاث حبات سمبوسة مقرمشة محشوة بالدجاج المتبل.","station":"FRYER"},
 {"brand_code":"CHEESYPAL","category_key":"desserts","item_order":1,"name_en":"Cheesecake","name_ar":"حلا تشيز كيك","description_en":"Creamy cheesecake with a rich, smooth filling and sweet finish.","description_ar":"تشيز كيك كريمي بحشوة غنية وناعمة ومذاق حلو.","station":"DESSERT"},
 {"brand_code":"CHEESYPAL","category_key":"desserts","item_order":2,"name_en":"Tiramisu","name_ar":"حلا تيراميسو","description_en":"A creamy coffee-inspired Italian dessert with soft layered textures.","description_ar":"حلوى إيطالية كريمية بنكهة القهوة وطبقات ناعمة.","station":"DESSERT"},
 {"brand_code":"CHEESYPAL","category_key":"desserts","item_order":3,"name_en":"Sweet Spring Rolls (3)","name_ar":"حلا سبرنج رول (3)","description_en":"Three crisp sweet spring rolls served as a light dessert.","description_ar":"ثلاث لفائف سبرنج رول حلوة ومقرمشة كتحلية خفيفة.","station":"DESSERT"},
 {"brand_code":"CHEESYPAL","category_key":"drinks","item_order":1,"name_en":"Pepsi","name_ar":"بيبسي","description_en":"Chilled carbonated cola served as a classic soft drink.","description_ar":"مشروب كولا غازي مبرد كلاسيكي.","station":"BEVERAGE"},
 {"brand_code":"CHEESYPAL","category_key":"drinks","item_order":2,"name_en":"7UP","name_ar":"سفن أب","description_en":"A chilled lemon-lime carbonated soft drink.","description_ar":"مشروب غازي مبرد بنكهة الليمون واللايم.","station":"BEVERAGE"},
 {"brand_code":"CHEESYPAL","category_key":"drinks","item_order":3,"name_en":"Citrus Soft Drink","name_ar":"حمضيات","description_en":"A cold carbonated drink with a bright citrus flavor.","description_ar":"مشروب غازي بارد بنكهة حمضيات منعشة.","station":"BEVERAGE"},
 {"brand_code":"CHEESYPAL","category_key":"drinks","item_order":4,"name_en":"Dew Soft Drink","name_ar":"ديو","description_en":"A chilled citrus-style carbonated soft drink.","description_ar":"مشروب غازي مبرد بطابع الحمضيات.","station":"BEVERAGE"},
 {"brand_code":"CHEESYPAL","category_key":"drinks","item_order":5,"name_en":"Orange Juice","name_ar":"عصير برتقال","description_en":"Refreshing orange juice with a bright citrus taste.","description_ar":"عصير برتقال منعش بنكهة حمضية مشرقة.","station":"BEVERAGE"},
 {"brand_code":"CHEESYPAL","category_key":"drinks","item_order":6,"name_en":"Rabea Orange Juice","name_ar":"عصير ربيع برتقال","description_en":"Chilled Rabea-branded orange juice.","description_ar":"عصير برتقال ربيع مبرد.","station":"BEVERAGE"},
 {"brand_code":"CHEESYPAL","category_key":"drinks","item_order":7,"name_en":"Water","name_ar":"ماء","description_en":"Chilled bottled water.","description_ar":"مياه معبأة مبردة.","station":"BEVERAGE"},

 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":1,"name_en":"Club Sandwich","name_ar":"كلوب ساندوتش","description_en":"A layered toasted sandwich filled with a satisfying combination of savory ingredients.","description_ar":"ساندوتش محمص بطبقات من مكونات شهية ومشبعة.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":2,"name_en":"Quesadilla","name_ar":"كاساديا","description_en":"A toasted tortilla filled with melted cheese and savory filling.","description_ar":"تورتيلا محمصة محشوة بالجبن الذائب وحشوة شهية.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":3,"name_en":"Meat Burger","name_ar":"برجر لحم","description_en":"A hearty burger featuring a seasoned meat patty in a soft bun.","description_ar":"برجر مشبع بقطعة لحم متبلة في خبز طري.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":4,"name_en":"Chicken Burger","name_ar":"برجر دجاج","description_en":"A savory chicken burger served in a soft bun with classic accompaniments.","description_ar":"برجر دجاج شهي في خبز طري مع إضافات كلاسيكية.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":5,"name_en":"Meat Kebab","name_ar":"كباب لحم","description_en":"Seasoned grilled meat kebab with a smoky, savory character.","description_ar":"كباب لحم متبل ومشوي بطابع مدخن وشهي.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":6,"name_en":"Chicken Kebab","name_ar":"كباب دجاج","description_en":"Seasoned chicken kebab grilled until tender and flavorful.","description_ar":"كباب دجاج متبل ومشوي حتى يصبح طرياً وغنياً بالنكهة.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":7,"name_en":"Chicken Awsal","name_ar":"أوصال دجاج","description_en":"Marinated chicken pieces grilled on skewers for a smoky finish.","description_ar":"قطع دجاج متبلة ومشوية على الأسياخ بنكهة مدخنة.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":8,"name_en":"Fajita","name_ar":"فاهيتا","description_en":"A savory fajita-style dish featuring seasoned ingredients cooked together at high heat.","description_ar":"طبق فاهيتا شهي بمكونات متبلة مطهوة على حرارة عالية.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":9,"name_en":"Seafood Sandwich","name_ar":"ساندوتش بحري","description_en":"A savory sandwich centered around a seasoned seafood filling.","description_ar":"ساندوتش شهي بحشوة مأكولات بحرية متبلة.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"meals-sandwiches","item_order":10,"name_en":"French Fries","name_ar":"فرنش فرايز","description_en":"Golden fried potatoes served hot and crisp.","description_ar":"بطاطس ذهبية مقلية تقدم ساخنة ومقرمشة.","station":"FRYER"},
 {"brand_code":"LUQMA","category_key":"desserts","item_order":1,"name_en":"Tiramisu","name_ar":"تيراميسو","description_en":"A creamy layered Italian dessert with coffee-inspired flavor.","description_ar":"حلوى إيطالية كريمية بطبقات ونكهة القهوة.","station":"DESSERT"},
 {"brand_code":"LUQMA","category_key":"desserts","item_order":2,"name_en":"Cheesecake","name_ar":"تشيزكيك","description_en":"Smooth and creamy cheesecake with a rich sweet finish.","description_ar":"تشيز كيك ناعم وكريمي بنهاية حلوة وغنية.","station":"DESSERT"},
 {"brand_code":"LUQMA","category_key":"desserts","item_order":3,"name_en":"Oreo Cake","name_ar":"أوريو كيك","description_en":"A sweet cake featuring the distinctive chocolate-and-cream flavor of Oreo cookies.","description_ar":"كيك حلو بنكهة شوكولاتة وكريمة بسكويت أوريو.","station":"DESSERT"},
 {"brand_code":"LUQMA","category_key":"desserts","item_order":4,"name_en":"Umm Ali","name_ar":"أم علي","description_en":"A warm Middle Eastern bread-and-milk dessert with a rich comforting texture.","description_ar":"حلوى شرقية دافئة بالخبز والحليب وقوام غني.","station":"DESSERT"},
 {"brand_code":"LUQMA","category_key":"desserts","item_order":5,"name_en":"Spring Roll","name_ar":"سبرنج رول","description_en":"A crisp sweet roll served as a light dessert.","description_ar":"لفافة حلوة ومقرمشة تقدم كتحلية خفيفة.","station":"DESSERT"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":1,"name_en":"Hot Coffee","name_ar":"قهوة اليوم","description_en":"Freshly brewed hot coffee served as the house coffee of the day.","description_ar":"قهوة ساخنة طازجة التحضير تقدم كقهوة اليوم.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":2,"name_en":"Hot V60","name_ar":"V60 حار","description_en":"Hand-brewed hot filter coffee prepared using the V60 pour-over method.","description_ar":"قهوة مقطرة ساخنة محضرة يدوياً بطريقة V60.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":3,"name_en":"Cold V60","name_ar":"V60 بارد","description_en":"V60-brewed coffee served cold for a lighter refreshing cup.","description_ar":"قهوة V60 مقطرة تقدم باردة لكوب خفيف ومنعش.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":4,"name_en":"Espresso","name_ar":"اسبرسو","description_en":"A concentrated shot of coffee with a bold aroma and intense flavor.","description_ar":"جرعة قهوة مركزة برائحة قوية ونكهة مكثفة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":5,"name_en":"Fredo Espresso","name_ar":"فريدو إسبرسو","description_en":"Chilled espresso prepared in a refreshing freddo-style presentation.","description_ar":"إسبرسو مبرد محضر بطريقة فريدو المنعشة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":6,"name_en":"Americano","name_ar":"امريكانو","description_en":"Espresso diluted with hot water for a smooth, longer black coffee.","description_ar":"إسبرسو مخفف بالماء الساخن لقهوة سوداء ناعمة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":7,"name_en":"Iced Americano","name_ar":"امريكانو آيس","description_en":"Espresso and cold water served over ice for a crisp coffee drink.","description_ar":"إسبرسو وماء بارد فوق الثلج لمشروب قهوة منعش.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":8,"name_en":"Macchiato","name_ar":"ميكاتو","description_en":"Espresso lightly softened with a small amount of milk or milk foam.","description_ar":"إسبرسو مخفف بقليل من الحليب أو رغوته.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":9,"name_en":"Flat White","name_ar":"فلات وايت","description_en":"Espresso combined with smooth steamed milk for a balanced creamy coffee.","description_ar":"إسبرسو مع حليب مبخر ناعم لقهوة كريمية متوازنة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":10,"name_en":"Cortado","name_ar":"كورتادو","description_en":"Espresso balanced with a small amount of warm milk.","description_ar":"إسبرسو متوازن مع كمية قليلة من الحليب الدافئ.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":11,"name_en":"Cappuccino","name_ar":"كابتشينو","description_en":"Espresso topped with steamed milk and a generous layer of milk foam.","description_ar":"إسبرسو مع حليب مبخر وطبقة غنية من الرغوة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":12,"name_en":"Latte","name_ar":"لاتيه","description_en":"Espresso blended with plenty of steamed milk for a mild creamy cup.","description_ar":"إسبرسو ممزوج بوفرة من الحليب المبخر لكوب كريمي خفيف.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":13,"name_en":"Spanish Latte","name_ar":"اسبانيش لاتيه","description_en":"A creamy and sweeter latte-style coffee with a rich milk-forward flavor.","description_ar":"لاتيه كريمي وحلو بنكهة حليب غنية.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":14,"name_en":"Hot Chocolate","name_ar":"شوكولاته ساخنة","description_en":"A warm, rich chocolate drink with a smooth creamy texture.","description_ar":"مشروب شوكولاتة دافئ وغني بقوام كريمي ناعم.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":15,"name_en":"Matcha","name_ar":"الماتشا","description_en":"A smooth green-tea drink prepared with finely ground matcha.","description_ar":"مشروب شاي أخضر ناعم محضر بمسحوق الماتشا.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"coffee","item_order":16,"name_en":"Turkish Coffee","name_ar":"قهوة تركي","description_en":"Strong finely ground coffee prepared in the traditional Turkish style.","description_ar":"قهوة قوية مطحونة ناعماً ومحضرة بالطريقة التركية.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"tea-saudi-coffee","item_order":1,"name_en":"Red Tea","name_ar":"شاي أحمر","description_en":"Classic hot black tea brewed for a clean and familiar flavor.","description_ar":"شاي أسود ساخن كلاسيكي بنكهة صافية ومألوفة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"tea-saudi-coffee","item_order":2,"name_en":"Red Tea Pot","name_ar":"براد شاي أحمر","description_en":"A shareable pot of freshly brewed red tea for table service.","description_ar":"براد شاي أحمر طازج مناسب للمشاركة على الطاولة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"tea-saudi-coffee","item_order":3,"name_en":"Green Tea","name_ar":"شاي أخضر","description_en":"Light green tea with a clean, delicate flavor.","description_ar":"شاي أخضر خفيف بنكهة صافية ورقيقة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"tea-saudi-coffee","item_order":4,"name_en":"Green Tea Pot","name_ar":"براد شاي أخضر","description_en":"A shareable pot of freshly brewed green tea.","description_ar":"براد شاي أخضر طازج مناسب للمشاركة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"tea-saudi-coffee","item_order":5,"name_en":"Saudi Coffee","name_ar":"قهوة سعودية","description_en":"Traditional Saudi-style coffee with a light roast and aromatic spice character.","description_ar":"قهوة سعودية تقليدية بتحميص خفيف وتوابل عطرية.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"tea-saudi-coffee","item_order":6,"name_en":"Saudi Coffee Pot","name_ar":"دلة قهوة سعودية","description_en":"A traditional dallah-style serving of Saudi coffee designed for sharing.","description_ar":"دلة قهوة سعودية تقليدية معدة للمشاركة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"juices-cold","item_order":1,"name_en":"Orange Juice","name_ar":"برتقال","description_en":"Refreshing orange juice with a naturally bright citrus profile.","description_ar":"عصير برتقال منعش بنكهة حمضية طبيعية.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"juices-cold","item_order":2,"name_en":"Mango Juice","name_ar":"مانجو","description_en":"A smooth tropical mango drink with a rich fruity flavor.","description_ar":"مشروب مانجو استوائي ناعم بنكهة فاكهية غنية.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"juices-cold","item_order":3,"name_en":"Strawberry Juice","name_ar":"فراولة","description_en":"A sweet and refreshing strawberry-based fruit drink.","description_ar":"مشروب فواكه حلو ومنعش بنكهة الفراولة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"juices-cold","item_order":4,"name_en":"Lemon Mint","name_ar":"ليمون نعناع","description_en":"A cooling combination of lemon and fresh mint.","description_ar":"مزيج منعش من الليمون والنعناع الطازج.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"juices-cold","item_order":5,"name_en":"Mojito","name_ar":"موهيتو","description_en":"A cold lime-and-mint style drink with a bright refreshing character.","description_ar":"مشروب بارد باللايم والنعناع بطابع منعش.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"juices-cold","item_order":6,"name_en":"Passion Fruit Mojito","name_ar":"باشن فروت ماهيتو","description_en":"A tropical passion-fruit variation of the refreshing mint-and-citrus mojito.","description_ar":"موهيتو استوائي بالباشن فروت والنعناع والحمضيات.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"juices-cold","item_order":7,"name_en":"Cocktail","name_ar":"كوكتيل","description_en":"A mixed fruit drink combining several complementary fruit flavors.","description_ar":"مشروب فواكه مشكل يجمع نكهات متكاملة.","station":"BEVERAGE"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":1,"name_en":"Caesar Salad","name_ar":"سلطة سيزر","description_en":"Crisp salad prepared in the familiar creamy Caesar style.","description_ar":"سلطة مقرمشة محضرة بأسلوب السيزر الكريمي المعروف.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":2,"name_en":"Hummus","name_ar":"حمص","description_en":"Smooth chickpea dip blended into a creamy savory appetizer.","description_ar":"حمص ناعم مخلوط كمقبلات كريمية وشهية.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":3,"name_en":"Fatoosh","name_ar":"فتوش","description_en":"A fresh Levantine salad combining vegetables with crisp bread pieces.","description_ar":"سلطة شامية طازجة بالخضروات وقطع الخبز المقرمش.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":4,"name_en":"Mutabbal","name_ar":"متبل","description_en":"A creamy smoky eggplant-based Middle Eastern dip.","description_ar":"متبل باذنجان شرقي كريمي بنكهة مدخنة.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":5,"name_en":"Green Salad","name_ar":"سلطة خضراء","description_en":"A light salad of fresh mixed green vegetables.","description_ar":"سلطة خفيفة من خضروات خضراء طازجة مشكلة.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":6,"name_en":"Appetizers Mix","name_ar":"مقبلات متنوعة","description_en":"A mixed selection of house appetizers arranged for sharing.","description_ar":"تشكيلة من مقبلات البيت مرتبة للمشاركة.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":7,"name_en":"Sambosa Cheese","name_ar":"سمبوسة جبن","description_en":"Crisp sambosa pastry filled with savory cheese.","description_ar":"سمبوسة مقرمشة محشوة بالجبن الشهي.","station":"FRYER"},
 {"brand_code":"LUQMA","category_key":"appetizers","item_order":8,"name_en":"Sambosa Chicken","name_ar":"سمبوسة دجاج","description_en":"Crisp sambosa pastry filled with seasoned chicken.","description_ar":"سمبوسة مقرمشة محشوة بالدجاج المتبل.","station":"FRYER"},
 {"brand_code":"LUQMA","category_key":"stews","item_order":1,"name_en":"Moussaka","name_ar":"مصقعة","description_en":"A rich baked vegetable-based moussaka dish with layered savory flavors.","description_ar":"مسقعة خضروات غنية ومخبوزة بنكهات شهية متعددة.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"stews","item_order":2,"name_en":"Okra Stew","name_ar":"إيدام بامية","description_en":"Tender okra simmered in a savory traditional stew.","description_ar":"بامية طرية مطهوة ببطء في إيدام تقليدي شهي.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"soup-rice","item_order":1,"name_en":"Chicken Cream Soup","name_ar":"شوربة الكريمة بالدجاج","description_en":"A smooth creamy soup prepared with tender chicken.","description_ar":"شوربة كريمية ناعمة محضرة بالدجاج الطري.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"soup-rice","item_order":2,"name_en":"Risotto","name_ar":"ريزيتو","description_en":"Slowly cooked rice with a soft and creamy consistency.","description_ar":"أرز مطهو ببطء بقوام ناعم وكريمي.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"soup-rice","item_order":3,"name_en":"White Rice","name_ar":"رز أبيض","description_en":"Simple steamed white rice served as a versatile side.","description_ar":"أرز أبيض مبخر بسيط يقدم كطبق جانبي متعدد الاستخدام.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":1,"name_en":"Mixed Grill","name_ar":"مشاوي مشكل","description_en":"An assortment of grilled meats served together for a varied barbecue plate.","description_ar":"تشكيلة لحوم مشوية تقدم معاً في طبق متنوع.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":2,"name_en":"Lamb Chops","name_ar":"ريش","description_en":"Tender lamb chops grilled for a smoky and richly savory flavor.","description_ar":"ريش غنم طرية مشوية بنكهة مدخنة وغنية.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":3,"name_en":"Beef Kebab","name_ar":"كباب لحم","description_en":"Seasoned beef kebab grilled until smoky and tender.","description_ar":"كباب لحم بقري متبل ومشوي حتى يصبح طرياً ومدخناً.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":4,"name_en":"Chicken Kebab","name_ar":"كباب دجاج","description_en":"Marinated chicken kebab grilled until juicy and lightly charred.","description_ar":"كباب دجاج متبل ومشوي حتى يصبح طرياً ومحمراً.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":5,"name_en":"Chicken Awsal","name_ar":"أوصال دجاج","description_en":"Marinated chicken pieces grilled on skewers for a tender smoky finish.","description_ar":"قطع دجاج متبلة ومشوية على الأسياخ بطراوة ونكهة مدخنة.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":6,"name_en":"Chicken Biryani","name_ar":"برياني دجاج","description_en":"Aromatic spiced rice served with seasoned chicken in classic biryani style.","description_ar":"أرز عطري متبل يقدم مع الدجاج بأسلوب البرياني الكلاسيكي.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":7,"name_en":"Fish Fillet","name_ar":"سمك فيليه","description_en":"Tender fish fillet prepared as a hearty seafood main course.","description_ar":"فيليه سمك طري محضر كطبق بحري رئيسي مشبع.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"grilled","item_order":8,"name_en":"Salmon","name_ar":"سلمون","description_en":"Rich salmon prepared as a substantial seafood entrée.","description_ar":"سلمون غني محضر كطبق بحري رئيسي متكامل.","station":"GRILL"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":1,"name_en":"Beef Lasagna","name_ar":"لازانيا لحم","description_en":"Layers of pasta, seasoned beef and sauce baked into a rich Italian-style dish.","description_ar":"طبقات باستا ولحم متبل وصلصة مخبوزة بأسلوب إيطالي غني.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":2,"name_en":"Chicken Fettuccine","name_ar":"فوتوتشيني دجاج","description_en":"Fettuccine pasta served with tender chicken in a rich savory sauce.","description_ar":"باستا فيتوتشيني مع دجاج طري وصلصة غنية وشهية.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":3,"name_en":"Spaghetti Bolognese","name_ar":"سباغيتي بولونيز","description_en":"Spaghetti served with a hearty meat-based Bolognese sauce.","description_ar":"سباغيتي تقدم مع صلصة بولونيز غنية باللحم.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":4,"name_en":"Sea Pasta","name_ar":"باستا بحري","description_en":"Pasta combined with seafood in a savory sauce.","description_ar":"باستا مع مأكولات بحرية في صلصة شهية.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":5,"name_en":"Margherita Pizza","name_ar":"بيتزا مارغاريتا","description_en":"A classic pizza with tomato sauce and melted cheese.","description_ar":"بيتزا كلاسيكية بصلصة الطماطم والجبن الذائب.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":6,"name_en":"Pepperoni Pizza","name_ar":"بيتزا بيبروني","description_en":"Pizza topped with melted cheese and savory pepperoni.","description_ar":"بيتزا بالجبن الذائب والبيبروني الشهي.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":7,"name_en":"Vegetable Pizza","name_ar":"بيتزا خضروات","description_en":"Pizza topped with a colorful assortment of vegetables and cheese.","description_ar":"بيتزا بتشكيلة ملونة من الخضروات والجبن.","station":"PREP"},
 {"brand_code":"LUQMA","category_key":"pasta-pizza","item_order":8,"name_en":"Chicken Supreme Pizza","name_ar":"بيتزا سوبريم دجاج","description_en":"A loaded chicken pizza featuring cheese and a varied selection of savory toppings.","description_ar":"بيتزا دجاج غنية بالجبن وتشكيلة متنوعة من الإضافات.","station":"PREP"}
]
$catalog$::jsonb) AS value(
    brand_code TEXT, category_key TEXT, item_order INTEGER, name_en TEXT, name_ar TEXT,
    description_en TEXT, description_ar TEXT, station TEXT
);

-- Retain historical rows for order and audit references while removing them from public projections.
UPDATE menu_items AS item
SET status = 'INACTIVE', updated_at = now(), version = item.version + 1
FROM brands AS brand
WHERE item.brand_id = brand.id
  AND brand.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
  AND item.status <> 'INACTIVE';

UPDATE menu_categories AS category
SET status = 'INACTIVE', updated_at = now(), version = category.version + 1
FROM menus AS menu
JOIN brands AS brand ON brand.id = menu.brand_id
WHERE category.menu_id = menu.id
  AND brand.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
  AND category.status <> 'INACTIVE';

UPDATE menus AS menu
SET status = 'INACTIVE', updated_at = now(), version = menu.version + 1
FROM brands AS brand
WHERE menu.brand_id = brand.id
  AND brand.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
  AND menu.status <> 'INACTIVE';

INSERT INTO menus (id, brand_id, name_en, name_ar, status)
SELECT
    md5('public-menu-20260822-' || brand.brand_code)::uuid,
    brand.id,
    CASE brand.brand_code
        WHEN 'SHHALA' THEN 'Shhala Menu'
        WHEN 'SHABAB' THEN 'Shabab Menu'
        WHEN 'CHEESYPAL' THEN 'CheesyPal Menu'
        ELSE 'Luqma Menu'
    END,
    CASE brand.brand_code
        WHEN 'SHHALA' THEN 'قائمة شهالة'
        WHEN 'SHABAB' THEN 'قائمة شباب'
        WHEN 'CHEESYPAL' THEN 'قائمة تشيزي بال'
        ELSE 'قائمة لقمة'
    END,
    'ACTIVE'
FROM brands AS brand
WHERE brand.brand_code IN ('SHHALA', 'SHABAB', 'CHEESYPAL', 'LUQMA')
ON CONFLICT (id) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    status = 'ACTIVE',
    updated_at = now(),
    version = menus.version + 1;

INSERT INTO menu_categories (id, menu_id, name_en, name_ar, sort_order, status)
SELECT
    md5('public-category-20260822-' || seed.brand_code || '-' || seed.category_key)::uuid,
    md5('public-menu-20260822-' || seed.brand_code)::uuid,
    seed.name_en,
    seed.name_ar,
    seed.sort_order,
    'ACTIVE'
FROM seed_public_menu_categories AS seed
JOIN brands AS brand ON brand.brand_code = seed.brand_code
ON CONFLICT (id) DO UPDATE SET
    name_en = EXCLUDED.name_en,
    name_ar = EXCLUDED.name_ar,
    sort_order = EXCLUDED.sort_order,
    status = 'ACTIVE',
    updated_at = now(),
    version = menu_categories.version + 1;

INSERT INTO menu_items (
    id, ikal_company_id, brand_id, menu_id, menu_category_id,
    display_name_en, display_name_ar, description_en, description_ar,
    estimated_prep_minutes, preparation_station, status
)
SELECT
    md5('public-item-20260822-' || seed.brand_code || '-' || seed.category_key || '-' || seed.item_order)::uuid,
    brand.ikal_company_id,
    brand.id,
    md5('public-menu-20260822-' || seed.brand_code)::uuid,
    md5('public-category-20260822-' || seed.brand_code || '-' || seed.category_key)::uuid,
    seed.name_en,
    seed.name_ar,
    seed.description_en,
    seed.description_ar,
    CASE seed.station WHEN 'BEVERAGE' THEN 3 WHEN 'DESSERT' THEN 5 ELSE 12 END,
    seed.station,
    'ACTIVE'
FROM seed_public_menu_items AS seed
JOIN brands AS brand ON brand.brand_code = seed.brand_code
ON CONFLICT (id) DO UPDATE SET
    menu_category_id = EXCLUDED.menu_category_id,
    display_name_en = EXCLUDED.display_name_en,
    display_name_ar = EXCLUDED.display_name_ar,
    description_en = EXCLUDED.description_en,
    description_ar = EXCLUDED.description_ar,
    estimated_prep_minutes = EXCLUDED.estimated_prep_minutes,
    preparation_station = EXCLUDED.preparation_station,
    status = 'ACTIVE',
    updated_at = now(),
    version = menu_items.version + 1;

DO $$
DECLARE
    seeded_item_count INTEGER;
BEGIN
    SELECT count(*) INTO seeded_item_count FROM seed_public_menu_items;
    IF seeded_item_count <> 120 THEN
        RAISE EXCEPTION 'Expected 120 public menu items, found %', seeded_item_count;
    END IF;
END $$;
