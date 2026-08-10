# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: visual-regression.spec.ts >> X-017 visual regression — M3 hybrid design-system states >> design-system RTL direction stress
- Location: e2e\visual-regression.spec.ts:91:3

# Error details

```
Error: A snapshot doesn't exist at D:\Downloads\Ikal Project\IkalFoodsSPA\e2e\visual-regression.spec.ts-snapshots\state-design-system-rtl-mobile-chromium-win32.png, writing actual.
```

# Page snapshot

```yaml
- generic [ref=e2]:
  - link "تخطي إلى المحتوى الرئيسي" [ref=e3] [cursor=pointer]:
    - /url: "#main-content"
  - main [ref=e4]:
    - generic [ref=e5]:
      - paragraph [ref=e6]: Local development reference · مرجع التطوير المحلي
      - heading "Ikal Heritage Premium × Material 3" [level=1] [ref=e7]
      - paragraph [ref=e8]: Live tokens and approved component variants. This route is excluded from production.
    - region [ref=e9]:
      - heading "Typography · الخطوط" [level=2] [ref=e10]
      - generic [ref=e11]:
        - paragraph [ref=e12]: display large · إكال للأغذية · Ikal Foods
        - paragraph [ref=e13]: display medium · إكال للأغذية · Ikal Foods
        - paragraph [ref=e14]: display small · إكال للأغذية · Ikal Foods
        - paragraph [ref=e15]: headline large · إكال للأغذية · Ikal Foods
        - paragraph [ref=e16]: headline medium · إكال للأغذية · Ikal Foods
        - paragraph [ref=e17]: headline small · إكال للأغذية · Ikal Foods
        - paragraph [ref=e18]: title large · إكال للأغذية · Ikal Foods
        - paragraph [ref=e19]: title medium · إكال للأغذية · Ikal Foods
        - paragraph [ref=e20]: title small · إكال للأغذية · Ikal Foods
        - paragraph [ref=e21]: body large · إكال للأغذية · Ikal Foods
        - paragraph [ref=e22]: body medium · إكال للأغذية · Ikal Foods
        - paragraph [ref=e23]: body small · إكال للأغذية · Ikal Foods
        - paragraph [ref=e24]: label large · إكال للأغذية · Ikal Foods
        - paragraph [ref=e25]: label medium · إكال للأغذية · Ikal Foods
        - paragraph [ref=e26]: label small · إكال للأغذية · Ikal Foods
    - region [ref=e27]:
      - heading "Tonal surfaces and elevation" [level=2] [ref=e28]
      - generic [ref=e29]:
        - article [ref=e30]:
          - heading "card" [level=3] [ref=e31]
          - paragraph [ref=e32]: Semantic surface and elevation mapping
        - article [ref=e33]:
          - heading "navigation" [level=3] [ref=e34]
          - paragraph [ref=e35]: Semantic surface and elevation mapping
        - article [ref=e36]:
          - heading "sticky" [level=3] [ref=e37]
          - paragraph [ref=e38]: Semantic surface and elevation mapping
        - article [ref=e39]:
          - heading "menu" [level=3] [ref=e40]
          - paragraph [ref=e41]: Semantic surface and elevation mapping
        - article [ref=e42]:
          - heading "sheet" [level=3] [ref=e43]
          - paragraph [ref=e44]: Semantic surface and elevation mapping
        - article [ref=e45]:
          - heading "dialog" [level=3] [ref=e46]
          - paragraph [ref=e47]: Semantic surface and elevation mapping
    - region [ref=e48]:
      - heading "Action hierarchy" [level=2] [ref=e49]
      - generic [ref=e50]:
        - button "filled" [ref=e51] [cursor=pointer]
        - button "elevated" [ref=e52] [cursor=pointer]
        - button "tonal" [ref=e53] [cursor=pointer]
        - button "text" [ref=e54] [cursor=pointer]
    - region [ref=e55]:
      - heading "Filled fields" [level=2] [ref=e56]
      - generic [ref=e57]:
        - generic [ref=e58]:
          - generic [ref=e59]: Name · الاسم
          - textbox "Name · الاسم Associated helper text" [ref=e60]:
            - /placeholder: Helper state
          - generic [ref=e61]: Associated helper text
        - generic [ref=e62]:
          - generic [ref=e63]: Email · البريد الإلكتروني
          - textbox "Email · البريد الإلكتروني Explicit error indicator and text" [invalid] [ref=e64]
          - generic [ref=e65]: Explicit error indicator and text
        - generic [ref=e66]:
          - generic [ref=e67]: Disabled · معطل
          - textbox "Disabled · معطل Disabled state" [disabled] [ref=e68]: Unavailable
          - generic [ref=e69]: Disabled state
    - region [ref=e70]:
      - heading "Semantic states" [level=2] [ref=e71]
      - generic [ref=e72]:
        - generic [ref=e73]:
          - generic [ref=e74]: check_circle
          - text: success
        - generic [ref=e75]:
          - generic [ref=e76]: info
          - text: information
        - generic [ref=e77]:
          - generic [ref=e78]: warning
          - text: warning
        - generic [ref=e79]:
          - generic [ref=e80]: error
          - text: error
    - region [ref=e81]:
      - heading "Bottom sheets and snackbar" [level=2] [ref=e82]
      - generic [ref=e83]:
        - button "filters" [ref=e84] [cursor=pointer]
        - button "more-navigation" [ref=e85] [cursor=pointer]
        - button "consent" [ref=e86] [cursor=pointer]
        - button "mobile-actions" [ref=e87] [cursor=pointer]
        - button "transient-confirmation" [ref=e88] [cursor=pointer]
        - button "transient-information" [ref=e89] [cursor=pointer]
    - region [ref=e90]:
      - heading "Material Symbols Rounded — approved registry" [level=2] [ref=e91]
      - paragraph [ref=e92]: "Business set: business, storefront, work, contact, language, policy, article, search, location, uploadFile, externalLink. Utility and semantic symbols use the same licensed family."
      - generic [ref=e93]:
        - figure "article" [ref=e94]:
          - img "article" [ref=e95]
        - figure "back" [ref=e97]:
          - img "back" [ref=e98]: arrow_back
        - figure "business" [ref=e100]:
          - img "business" [ref=e101]
        - figure "clear" [ref=e103]:
          - img "clear" [ref=e104]: close
        - figure "close" [ref=e106]:
          - img "close" [ref=e107]
        - figure "contact" [ref=e109]:
          - img "contact" [ref=e110]: contact_page
        - figure "chevron" [ref=e112]:
          - img "chevron" [ref=e113]: chevron_right
        - figure "error" [ref=e115]:
          - img "error" [ref=e116]
        - figure "externalLink" [ref=e118]:
          - img "externalLink" [ref=e119]: open_in_new
        - figure "forward" [ref=e121]:
          - img "forward" [ref=e122]: arrow_forward
        - figure "information" [ref=e124]:
          - img "information" [ref=e125]: info
        - figure "language" [ref=e127]:
          - img "language" [ref=e128]
        - figure "location" [ref=e130]:
          - img "location" [ref=e131]: location_on
        - figure "menu" [ref=e133]:
          - img "menu" [ref=e134]
        - figure "more" [ref=e136]:
          - img "more" [ref=e137]: more_horiz
        - figure "policy" [ref=e139]:
          - img "policy" [ref=e140]
        - figure "progressActivity" [ref=e142]:
          - img "progressActivity" [ref=e143]: progress_activity
        - figure "search" [ref=e145]:
          - img "search" [ref=e146]
        - figure "share" [ref=e148]:
          - img "share" [ref=e149]
        - figure "storefront" [ref=e151]:
          - img "storefront" [ref=e152]
        - figure "success" [ref=e154]:
          - img "success" [ref=e155]: check_circle
        - figure "textSize" [ref=e157]:
          - img "textSize" [ref=e158]: text_fields
        - figure "uploadFile" [ref=e160]:
          - img "uploadFile" [ref=e161]: upload_file
        - figure "warning" [ref=e163]:
          - img "warning" [ref=e164]
        - figure "work" [ref=e166]:
          - img "work" [ref=e167]
      - generic [ref=e169]:
        - generic [ref=e170]:
          - generic [ref=e171]: arrow_back
          - text: Back
        - generic [ref=e172]:
          - text: Continue
          - generic [ref=e173]: chevron_right
        - generic [ref=e174]:
          - generic [ref=e175]: business
          - text: Nondirectional business icon
    - region [ref=e176]:
      - heading "Directional structures and isolated values" [level=2] [ref=e177]
      - progressbar "65 percent" [ref=e178]
      - list [ref=e180]:
        - listitem [ref=e181]: Published · تم النشر
        - listitem [ref=e182]: Current step · الخطوة الحالية
      - generic [ref=e183]:
        - term [ref=e184]: Brand
        - definition [ref=e185]: إكال Ikal
        - term [ref=e186]: Email
        - definition [ref=e187]: careers@example.test
        - term [ref=e188]: Phone
        - definition [ref=e189]: +966 50 123 4567
        - term [ref=e190]: URL
        - definition [ref=e191]: https://example.test/en/careers
        - term [ref=e192]: Filename
        - definition [ref=e193]: سيرة-CV-2026.pdf
        - term [ref=e194]: Mixed
        - definition [ref=e195]: فرع Abha HQ — مبنى B2
    - region [ref=e196]:
      - heading "Localization stress and Riyadh time" [level=2] [ref=e197]
      - paragraph [ref=e198]:
        - time [ref=e199]: ٠١ أغسطس ٢٠٢٦، ١٧:٢١:٤٤ غرينتش+٣
      - generic [ref=e200]:
        - paragraph [ref=e201]: هذا نص عربي طويل مخصص لاختبار التفاف الأسطر في الشاشات الصغيرة والتأكد من بقاء العناوين والأزرار والمعلومات المقروءة داخل المساحة المتاحة دون قص أو تمرير أفقي غير مقصود.
        - paragraph [ref=e202]: This deliberately long English interface message verifies that headings, actions, validation guidance, and network-state explanations wrap comfortably within compact mobile layouts without clipping or unintended horizontal scrolling.
        - paragraph [ref=e203]: نُرَحِّبُ بِكُمْ فِي إِكَال لِلْأَغْذِيَةِ، حَيْثُ تُعْرَضُ النُّصُوصُ بِوُضُوحٍ دُونَ قَصٍّ.
        - paragraph [ref=e204]: فرع Abha HQ — reference IKAL-2026-B2 — البريد careers@example.test
        - paragraph [ref=e205]: السيرة-Ikal-CV-2026-final-version.pdf
    - region [ref=e206]:
      - heading "Navigation bar" [level=2] [ref=e207]
      - navigation "Navigation example" [ref=e208]:
        - link "Home" [ref=e209] [cursor=pointer]:
          - /url: "#navigation-heading"
        - link "Brands" [ref=e210] [cursor=pointer]:
          - /url: "#icon-heading"
        - link "More" [ref=e211] [cursor=pointer]:
          - /url: "#sheet-heading"
    - region [ref=e212]:
      - heading "Feature component gallery · M-016–M-019" [level=2] [ref=e213]
      - paragraph [ref=e214]: Local-only samples. See docs/design-system/COMPONENTS.md for keyboard, RTL, and state rules.
      - generic [ref=e215]:
        - search [ref=e216]:
          - generic [ref=e217]: Search jobs
          - generic [ref=e218]:
            - generic: search
            - searchbox "Search jobs" [ref=e219]
        - generic [ref=e221]:
          - generic [ref=e222]: check_circle
          - generic [ref=e223]: Open
        - article [ref=e224]:
          - generic [ref=e225]:
            - generic [ref=e226]:
              - heading "Kitchen team member" [level=3] [ref=e227]
              - generic [ref=e228]:
                - generic [ref=e229]: check_circle
                - generic [ref=e230]: Open
            - generic [ref=e231]:
              - generic [ref=e232]:
                - generic [ref=e233]: work
                - generic [ref=e234]: Full time
              - generic [ref=e235]:
                - generic [ref=e236]: article
                - time [ref=e237]: ٠١ أغسطس ٢٠٢٦، ١١:٠٠:٠٠ غرينتش+٣
            - paragraph [ref=e238]: Sample published role for gallery only.
            - link "View role" [ref=e240] [cursor=pointer]:
              - /url: /careers/00000000-0000-4000-8000-000000000099
        - generic [ref=e241]:
          - progressbar "Step 2 of 3" [ref=e242]
          - list [ref=e244]:
            - listitem [ref=e245]:
              - generic [ref=e246]: "1"
              - generic [ref=e247]: Personal
            - listitem [ref=e248]:
              - generic [ref=e249]: "2"
              - generic [ref=e250]: Application
            - listitem [ref=e251]:
              - generic [ref=e252]: "3"
              - generic [ref=e253]: Review
        - generic [ref=e254]:
          - generic [ref=e255]: Curriculum vitae
          - button "Curriculum vitae" [ref=e256]
          - generic [ref=e257]:
            - generic [ref=e258]: upload_file
            - paragraph [ref=e260]: Select file
          - button "Select file" [ref=e262] [cursor=pointer]
        - alert [active] [ref=e265]:
          - heading "Fix the following" [level=2] [ref=e266]
          - list [ref=e267]:
            - listitem [ref=e268]:
              - link "Name is required" [ref=e269] [cursor=pointer]:
                - /url: "#sample-field"
        - generic [ref=e270]:
          - paragraph [ref=e271]: Verification
          - paragraph [ref=e272]: Helps protect public forms from automated abuse.
          - status [ref=e273]:
            - generic [ref=e274]:
              - generic [ref=e275]: info
              - heading "Verification unavailable" [level=2] [ref=e276]
            - paragraph [ref=e277]: CAPTCHA is unavailable in this gallery sample.
        - button "Submit sample" [ref=e278] [cursor=pointer]
        - group "Reset text size" [ref=e281]:
          - button "Smaller" [disabled] [ref=e282]
          - button "Reset text size" [ref=e285] [cursor=pointer]
          - button "Larger" [ref=e288] [cursor=pointer]
        - article [ref=e291]:
          - generic [ref=e292]:
            - heading "Privacy Policy (sample)" [level=2] [ref=e293]
            - generic [ref=e294]:
              - generic [ref=e295]:
                - paragraph [ref=e296]: Version
                - paragraph [ref=e297]: v1.0
              - generic [ref=e298]:
                - paragraph [ref=e299]: Published
                - paragraph [ref=e300]:
                  - time [ref=e301]: ٠١ أغسطس ٢٠٢٦، ٠٣:٠٠:٠٠ غرينتش+٣
            - group "Reset text size" [ref=e303]:
              - button "Smaller" [disabled] [ref=e304]
              - button "Reset text size" [ref=e307] [cursor=pointer]
              - button "Larger" [ref=e310] [cursor=pointer]
          - navigation "On this page" [ref=e313]:
            - paragraph [ref=e314]: On this page
            - list [ref=e315]:
              - listitem [ref=e316]:
                - link "Data collected" [ref=e317] [cursor=pointer]:
                  - /url: "#collect"
          - generic [ref=e319]:
            - paragraph [ref=e320]: Sample published legal body for the local gallery.
            - heading "Data collected" [level=2] [ref=e321]
            - paragraph [ref=e322]: Only approved text is rendered.
        - search [ref=e323]:
          - generic [ref=e324]: Search FAQ
          - generic [ref=e325]:
            - generic: search
            - searchbox "Search FAQ" [ref=e326]
        - generic [ref=e328]:
          - heading [level=3] [ref=e330]:
            - button "How do I contact Ikal?" [ref=e331] [cursor=pointer]:
              - generic [ref=e333]: chevron_right
          - heading [level=3] [ref=e335]:
            - button "Where are careers listed?" [ref=e336] [cursor=pointer]:
              - generic [ref=e338]: chevron_right
    - region [ref=e339]:
      - heading "Live token inventory (153)" [level=2] [ref=e340]
      - generic [ref=e341]:
        - generic [ref=e342]:
          - code [ref=e343]: "--ikal-bottom-sheet-max-width"
          - status [ref=e344]: 40rem
        - generic [ref=e345]:
          - code [ref=e347]: "--ikal-color-charcoal"
          - status [ref=e348]: "#1e1e1a"
        - generic [ref=e349]:
          - code [ref=e351]: "--ikal-color-gold"
          - status [ref=e352]: "#b6945c"
        - generic [ref=e353]:
          - code [ref=e355]: "--ikal-color-ivory"
          - status [ref=e356]: "#f7f2e8"
        - generic [ref=e357]:
          - code [ref=e359]: "--ikal-color-olive"
          - status [ref=e360]: "#1f3b2c"
        - generic [ref=e361]:
          - code [ref=e363]: "--ikal-color-sand"
          - status [ref=e364]: "#d7c3a2"
        - generic [ref=e365]:
          - code [ref=e366]: "--ikal-density-control"
          - status [ref=e367]: 3rem
        - generic [ref=e368]:
          - code [ref=e369]: "--ikal-density-field"
          - status [ref=e370]: 3.5rem
        - generic [ref=e371]:
          - code [ref=e372]: "--ikal-density-navigation"
          - status [ref=e373]: 5rem
        - generic [ref=e374]:
          - code [ref=e375]: "--ikal-density-touch-target"
          - status [ref=e376]: 2.75rem
        - generic [ref=e377]:
          - code [ref=e378]: "--ikal-elevation-dialog"
          - status [ref=e379]: 0 0.5rem 1.5rem rgb(30 32 28 / 24%)
        - generic [ref=e380]:
          - code [ref=e381]: "--ikal-elevation-dragged"
          - status [ref=e382]: 0 0.375rem 1rem rgb(30 32 28 / 22%)
        - generic [ref=e383]:
          - code [ref=e384]: "--ikal-elevation-focused"
          - status [ref=e385]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e386]:
          - code [ref=e387]: "--ikal-elevation-hovered"
          - status [ref=e388]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e389]:
          - code [ref=e390]: "--ikal-elevation-menu"
          - status [ref=e391]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e392]:
          - code [ref=e393]: "--ikal-elevation-resting"
          - status [ref=e394]: 0 0.0625rem 0.1875rem rgb(30 32 28 / 18%)
        - generic [ref=e395]:
          - code [ref=e396]: "--ikal-elevation-sheet"
          - status [ref=e397]: 0 0.25rem 0.75rem rgb(30 32 28 / 20%)
        - generic [ref=e398]:
          - code [ref=e399]: "--ikal-elevation-sticky"
          - status [ref=e400]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e401]:
          - code [ref=e402]: "--ikal-error-indicator-width"
          - status [ref=e403]: 0.1875rem
        - generic [ref=e404]:
          - code [ref=e405]: "--ikal-focus-ring-offset"
          - status [ref=e406]: 0.1875rem
        - generic [ref=e407]:
          - code [ref=e408]: "--ikal-focus-ring-width"
          - status [ref=e409]: 0.1875rem
        - generic [ref=e410]:
          - code [ref=e411]: "--ikal-icon-size-large"
          - status [ref=e412]: 2rem
        - generic [ref=e413]:
          - code [ref=e414]: "--ikal-icon-size-medium"
          - status [ref=e415]: 1.5rem
        - generic [ref=e416]:
          - code [ref=e417]: "--ikal-icon-size-small"
          - status [ref=e418]: 1.125rem
        - generic [ref=e419]:
          - code [ref=e420]: "--ikal-layout-content-gap"
          - status [ref=e421]: 1.5rem
        - generic [ref=e422]:
          - code [ref=e423]: "--ikal-layout-content-max"
          - status [ref=e424]: 75rem
        - generic [ref=e425]:
          - code [ref=e426]: "--ikal-layout-inline-gap"
          - status [ref=e427]: 0.75rem
        - generic [ref=e428]:
          - code [ref=e429]: "--ikal-layout-page-gutter"
          - status [ref=e430]: clamp(1rem, 5vw, 2rem)
        - generic [ref=e431]:
          - code [ref=e432]: "--ikal-layout-section-gap"
          - status [ref=e433]: clamp(2rem, 6vw, 4rem)
        - generic [ref=e434]:
          - code [ref=e435]: "--ikal-progress-value"
          - status
        - generic [ref=e436]:
          - code [ref=e437]: "--ikal-radius-large"
          - status [ref=e438]: 1rem
        - generic [ref=e439]:
          - code [ref=e441]: "--ikal-ref-charcoal"
          - status [ref=e442]: "#1e1e1a"
        - generic [ref=e443]:
          - code [ref=e445]: "--ikal-ref-gold"
          - status [ref=e446]: "#b6945c"
        - generic [ref=e447]:
          - code [ref=e449]: "--ikal-ref-ivory"
          - status [ref=e450]: "#f7f2e8"
        - generic [ref=e451]:
          - code [ref=e453]: "--ikal-ref-olive"
          - status [ref=e454]: "#1f3b2c"
        - generic [ref=e455]:
          - code [ref=e457]: "--ikal-ref-sand"
          - status [ref=e458]: "#d7c3a2"
        - generic [ref=e459]:
          - code [ref=e460]: "--ikal-shape-card"
          - status [ref=e461]: 1rem
        - generic [ref=e462]:
          - code [ref=e463]: "--ikal-shape-control"
          - status [ref=e464]: 9999px
        - generic [ref=e465]:
          - code [ref=e466]: "--ikal-shape-dialog"
          - status [ref=e467]: 1.75rem
        - generic [ref=e468]:
          - code [ref=e469]: "--ikal-shape-menu"
          - status [ref=e470]: 0.5rem
        - generic [ref=e471]:
          - code [ref=e472]: "--ikal-shape-sheet"
          - status [ref=e473]: 1.75rem
        - generic [ref=e474]:
          - code [ref=e475]: "--ikal-snackbar-max-width"
          - status [ref=e476]: 35rem
        - generic [ref=e477]:
          - code [ref=e478]: "--ikal-space-0"
          - status [ref=e479]: "0"
        - generic [ref=e480]:
          - code [ref=e481]: "--ikal-space-1"
          - status [ref=e482]: 0.25rem
        - generic [ref=e483]:
          - code [ref=e484]: "--ikal-space-10"
          - status [ref=e485]: 2.5rem
        - generic [ref=e486]:
          - code [ref=e487]: "--ikal-space-12"
          - status [ref=e488]: 3rem
        - generic [ref=e489]:
          - code [ref=e490]: "--ikal-space-16"
          - status [ref=e491]: 4rem
        - generic [ref=e492]:
          - code [ref=e493]: "--ikal-space-2"
          - status [ref=e494]: 0.5rem
        - generic [ref=e495]:
          - code [ref=e496]: "--ikal-space-3"
          - status [ref=e497]: 0.75rem
        - generic [ref=e498]:
          - code [ref=e499]: "--ikal-space-4"
          - status [ref=e500]: 1rem
        - generic [ref=e501]:
          - code [ref=e502]: "--ikal-space-5"
          - status [ref=e503]: 1.25rem
        - generic [ref=e504]:
          - code [ref=e505]: "--ikal-space-6"
          - status [ref=e506]: 1.5rem
        - generic [ref=e507]:
          - code [ref=e508]: "--ikal-space-8"
          - status [ref=e509]: 2rem
        - generic [ref=e510]:
          - code [ref=e512]: "--md-ref-typeface-brand"
          - status [ref=e513]: "'Noto Kufi Arabic', 'Noto Sans Arabic', Tahoma, Arial, sans-serif"
        - generic [ref=e514]:
          - code [ref=e516]: "--md-ref-typeface-plain"
          - status [ref=e517]: "'Noto Sans Arabic', Tahoma, Arial, sans-serif"
        - generic [ref=e518]:
          - code [ref=e520]: "--md-sys-color-error"
          - status [ref=e521]: "#ba1a1a"
        - generic [ref=e522]:
          - code [ref=e524]: "--md-sys-color-error-container"
          - status [ref=e525]: "#ffdad6"
        - generic [ref=e526]:
          - code [ref=e528]: "--md-sys-color-information"
          - status [ref=e529]: "#155b73"
        - generic [ref=e530]:
          - code [ref=e532]: "--md-sys-color-information-container"
          - status [ref=e533]: "#c7e8f4"
        - generic [ref=e534]:
          - code [ref=e536]: "--md-sys-color-inverse-on-surface"
          - status [ref=e537]: "#f6f1e8"
        - generic [ref=e538]:
          - code [ref=e540]: "--md-sys-color-inverse-primary"
          - status [ref=e541]: "#b8d5c0"
        - generic [ref=e542]:
          - code [ref=e544]: "--md-sys-color-inverse-surface"
          - status [ref=e545]: "#30312d"
        - generic [ref=e546]:
          - code [ref=e548]: "--md-sys-color-on-error"
          - status [ref=e549]: "#ffffff"
        - generic [ref=e550]:
          - code [ref=e552]: "--md-sys-color-on-error-container"
          - status [ref=e553]: "#410002"
        - generic [ref=e554]:
          - code [ref=e556]: "--md-sys-color-on-information"
          - status [ref=e557]: "#ffffff"
        - generic [ref=e558]:
          - code [ref=e560]: "--md-sys-color-on-information-container"
          - status [ref=e561]: "#061f28"
        - generic [ref=e562]:
          - code [ref=e564]: "--md-sys-color-on-primary"
          - status [ref=e565]: "#ffffff"
        - generic [ref=e566]:
          - code [ref=e568]: "--md-sys-color-on-primary-container"
          - status [ref=e569]: "#102117"
        - generic [ref=e570]:
          - code [ref=e572]: "--md-sys-color-on-secondary"
          - status [ref=e573]: "#ffffff"
        - generic [ref=e574]:
          - code [ref=e576]: "--md-sys-color-on-secondary-container"
          - status [ref=e577]: "#251a04"
        - generic [ref=e578]:
          - code [ref=e580]: "--md-sys-color-on-success"
          - status [ref=e581]: "#ffffff"
        - generic [ref=e582]:
          - code [ref=e584]: "--md-sys-color-on-success-container"
          - status [ref=e585]: "#092113"
        - generic [ref=e586]:
          - code [ref=e588]: "--md-sys-color-on-surface"
          - status [ref=e589]: "#1e201c"
        - generic [ref=e590]:
          - code [ref=e592]: "--md-sys-color-on-surface-variant"
          - status [ref=e593]: "#454943"
        - generic [ref=e594]:
          - code [ref=e596]: "--md-sys-color-on-tertiary"
          - status [ref=e597]: "#ffffff"
        - generic [ref=e598]:
          - code [ref=e600]: "--md-sys-color-on-tertiary-container"
          - status [ref=e601]: "#2c1609"
        - generic [ref=e602]:
          - code [ref=e604]: "--md-sys-color-on-warning"
          - status [ref=e605]: "#ffffff"
        - generic [ref=e606]:
          - code [ref=e608]: "--md-sys-color-on-warning-container"
          - status [ref=e609]: "#211a00"
        - generic [ref=e610]:
          - code [ref=e612]: "--md-sys-color-primary"
          - status [ref=e613]: "#315b43"
        - generic [ref=e614]:
          - code [ref=e616]: "--md-sys-color-primary-container"
          - status [ref=e617]: "#d4ead9"
        - generic [ref=e618]:
          - code [ref=e620]: "--md-sys-color-secondary"
          - status [ref=e621]: "#715c2f"
        - generic [ref=e622]:
          - code [ref=e624]: "--md-sys-color-secondary-container"
          - status [ref=e625]: "#f8e1ae"
        - generic [ref=e626]:
          - code [ref=e628]: "--md-sys-color-success"
          - status [ref=e629]: "#28613f"
        - generic [ref=e630]:
          - code [ref=e632]: "--md-sys-color-success-container"
          - status [ref=e633]: "#ccebd4"
        - generic [ref=e634]:
          - code [ref=e636]: "--md-sys-color-surface"
          - status [ref=e637]: "#fffaf1"
        - generic [ref=e638]:
          - code [ref=e640]: "--md-sys-color-surface-bright"
          - status [ref=e641]: "#fffaf1"
        - generic [ref=e642]:
          - code [ref=e644]: "--md-sys-color-surface-container"
          - status [ref=e645]: "#f4eee5"
        - generic [ref=e646]:
          - code [ref=e648]: "--md-sys-color-surface-container-high"
          - status [ref=e649]: "#eee9df"
        - generic [ref=e650]:
          - code [ref=e652]: "--md-sys-color-surface-container-highest"
          - status [ref=e653]: "#e8e3da"
        - generic [ref=e654]:
          - code [ref=e656]: "--md-sys-color-surface-container-low"
          - status [ref=e657]: "#faf4eb"
        - generic [ref=e658]:
          - code [ref=e660]: "--md-sys-color-surface-container-lowest"
          - status [ref=e661]: "#ffffff"
        - generic [ref=e662]:
          - code [ref=e664]: "--md-sys-color-surface-dim"
          - status [ref=e665]: "#ded9d0"
        - generic [ref=e666]:
          - code [ref=e668]: "--md-sys-color-tertiary"
          - status [ref=e669]: "#765741"
        - generic [ref=e670]:
          - code [ref=e672]: "--md-sys-color-tertiary-container"
          - status [ref=e673]: "#f5dccb"
        - generic [ref=e674]:
          - code [ref=e676]: "--md-sys-color-warning"
          - status [ref=e677]: "#6b5000"
        - generic [ref=e678]:
          - code [ref=e680]: "--md-sys-color-warning-container"
          - status [ref=e681]: "#f7e19a"
        - generic [ref=e682]:
          - code [ref=e683]: "--md-sys-elevation-level-0"
          - status [ref=e684]: none
        - generic [ref=e685]:
          - code [ref=e686]: "--md-sys-elevation-level-1"
          - status [ref=e687]: 0 0.0625rem 0.1875rem rgb(30 32 28 / 18%)
        - generic [ref=e688]:
          - code [ref=e689]: "--md-sys-elevation-level-2"
          - status [ref=e690]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e691]:
          - code [ref=e692]: "--md-sys-elevation-level-3"
          - status [ref=e693]: 0 0.25rem 0.75rem rgb(30 32 28 / 20%)
        - generic [ref=e694]:
          - code [ref=e695]: "--md-sys-elevation-level-4"
          - status [ref=e696]: 0 0.375rem 1rem rgb(30 32 28 / 22%)
        - generic [ref=e697]:
          - code [ref=e698]: "--md-sys-elevation-level-5"
          - status [ref=e699]: 0 0.5rem 1.5rem rgb(30 32 28 / 24%)
        - generic [ref=e700]:
          - code [ref=e701]: "--md-sys-motion-duration-long"
          - status [ref=e702]: 400ms
        - generic [ref=e703]:
          - code [ref=e704]: "--md-sys-motion-duration-medium"
          - status: 250ms
        - generic [ref=e705]:
          - code [ref=e706]: "--md-sys-motion-duration-short"
          - status [ref=e707]: 100ms
        - generic [ref=e708]:
          - code [ref=e709]: "--md-sys-motion-easing-emphasized"
          - status: cubic-bezier(0.2, 0, 0, 1)
        - generic [ref=e710]:
          - code [ref=e711]: "--md-sys-motion-easing-standard"
          - status: cubic-bezier(0.2, 0, 0, 1)
        - generic [ref=e712]:
          - code [ref=e713]: "--md-sys-shape-corner-extra-large"
          - status: 1.75rem
        - generic [ref=e714]:
          - code [ref=e715]: "--md-sys-shape-corner-extra-small"
          - status: 0.25rem
        - generic [ref=e716]:
          - code [ref=e717]: "--md-sys-shape-corner-full"
          - status [ref=e718]: 9999px
        - generic [ref=e719]:
          - code [ref=e720]: "--md-sys-shape-corner-large"
          - status [ref=e721]: 1rem
        - generic [ref=e722]:
          - code [ref=e723]: "--md-sys-shape-corner-medium"
          - status [ref=e724]: 0.75rem
        - generic [ref=e725]:
          - code [ref=e726]: "--md-sys-shape-corner-none"
          - status [ref=e727]: "0"
        - generic [ref=e728]:
          - code [ref=e729]: "--md-sys-shape-corner-small"
          - status [ref=e730]: 0.5rem
        - generic [ref=e731]:
          - code [ref=e732]: "--md-sys-state-disabled-opacity"
          - status: "0.38"
        - generic [ref=e733]:
          - code [ref=e734]: "--md-sys-state-dragged-opacity"
          - status [ref=e735]: "0.16"
        - generic [ref=e736]:
          - code [ref=e737]: "--md-sys-state-focus-opacity"
          - status [ref=e738]: "0.12"
        - generic [ref=e739]:
          - code [ref=e740]: "--md-sys-state-hover-opacity"
          - status [ref=e741]: "0.08"
        - generic [ref=e742]:
          - code [ref=e743]: "--md-sys-state-pressed-opacity"
          - status [ref=e744]: "0.12"
        - generic [ref=e745]:
          - code [ref=e746]: "--md-sys-state-selected-opacity"
          - status: "0.12"
        - generic [ref=e747]:
          - code [ref=e748]: "--md-sys-type-weight-bold"
          - status [ref=e749]: "700"
        - generic [ref=e750]:
          - code [ref=e751]: "--md-sys-type-weight-medium"
          - status [ref=e752]: "500"
        - generic [ref=e753]:
          - code [ref=e754]: "--md-sys-type-weight-regular"
          - status [ref=e755]: "400"
        - generic [ref=e756]:
          - code [ref=e757]: "--md-sys-typescale-body-large-line-height"
          - status: "1.6"
        - generic [ref=e758]:
          - code [ref=e759]: "--md-sys-typescale-body-large-size"
          - status: 1rem
        - generic [ref=e760]:
          - code [ref=e761]: "--md-sys-typescale-body-medium-line-height"
          - status: "1.6"
        - generic [ref=e762]:
          - code [ref=e763]: "--md-sys-typescale-body-medium-size"
          - status: 0.875rem
        - generic [ref=e764]:
          - code [ref=e765]: "--md-sys-typescale-body-small-line-height"
          - status: "1.6"
        - generic [ref=e766]:
          - code [ref=e767]: "--md-sys-typescale-body-small-size"
          - status: 0.75rem
        - generic [ref=e768]:
          - code [ref=e769]: "--md-sys-typescale-display-large-line-height"
          - status: "1.18"
        - generic [ref=e770]:
          - code [ref=e771]: "--md-sys-typescale-display-large-size"
          - status: clamp(2.5rem, 8vw, 3.5625rem)
        - generic [ref=e772]:
          - code [ref=e773]: "--md-sys-typescale-display-medium-line-height"
          - status: "1.2"
        - generic [ref=e774]:
          - code [ref=e775]: "--md-sys-typescale-display-medium-size"
          - status: clamp(2.25rem, 7vw, 2.8125rem)
        - generic [ref=e776]:
          - code [ref=e777]: "--md-sys-typescale-display-small-line-height"
          - status: "1.25"
        - generic [ref=e778]:
          - code [ref=e779]: "--md-sys-typescale-display-small-size"
          - status: 2.25rem
        - generic [ref=e780]:
          - code [ref=e781]: "--md-sys-typescale-headline-large-line-height"
          - status: "1.3"
        - generic [ref=e782]:
          - code [ref=e783]: "--md-sys-typescale-headline-large-size"
          - status: 2rem
        - generic [ref=e784]:
          - code [ref=e785]: "--md-sys-typescale-headline-medium-line-height"
          - status: "1.35"
        - generic [ref=e786]:
          - code [ref=e787]: "--md-sys-typescale-headline-medium-size"
          - status: 1.75rem
        - generic [ref=e788]:
          - code [ref=e789]: "--md-sys-typescale-headline-small-line-height"
          - status: "1.4"
        - generic [ref=e790]:
          - code [ref=e791]: "--md-sys-typescale-headline-small-size"
          - status: 1.5rem
        - generic [ref=e792]:
          - code [ref=e793]: "--md-sys-typescale-label-large-line-height"
          - status: "1.5"
        - generic [ref=e794]:
          - code [ref=e795]: "--md-sys-typescale-label-large-size"
          - status: 0.875rem
        - generic [ref=e796]:
          - code [ref=e797]: "--md-sys-typescale-label-medium-line-height"
          - status: "1.5"
        - generic [ref=e798]:
          - code [ref=e799]: "--md-sys-typescale-label-medium-size"
          - status: 0.75rem
        - generic [ref=e800]:
          - code [ref=e801]: "--md-sys-typescale-label-small-line-height"
          - status: "1.5"
        - generic [ref=e802]:
          - code [ref=e803]: "--md-sys-typescale-label-small-size"
          - status: 0.6875rem
        - generic [ref=e804]:
          - code [ref=e805]: "--md-sys-typescale-title-large-line-height"
          - status: "1.4"
        - generic [ref=e806]:
          - code [ref=e807]: "--md-sys-typescale-title-large-size"
          - status: 1.375rem
        - generic [ref=e808]:
          - code [ref=e809]: "--md-sys-typescale-title-medium-line-height"
          - status: "1.5"
        - generic [ref=e810]:
          - code [ref=e811]: "--md-sys-typescale-title-medium-size"
          - status: 1rem
        - generic [ref=e812]:
          - code [ref=e813]: "--md-sys-typescale-title-small-line-height"
          - status: "1.5"
        - generic [ref=e814]:
          - code [ref=e815]: "--md-sys-typescale-title-small-size"
          - status: 0.875rem
  - button "Open Tanstack query devtools" [ref=e866] [cursor=pointer]
  - complementary "Local API diagnostics" [ref=e915]:
    - button "API diagnostics (0)" [ref=e916] [cursor=pointer]
```

# Test source

```ts
  1   | import { expect, test, type Page } from '@playwright/test';
  2   | 
  3   | import { backendReady } from './helpers/backend';
  4   | 
  5   | /**
  6   |  * X-017: Visual regression for every retained route and principal M3 hybrid state.
  7   |  * Primary baseline viewport: 390×844 (W-001).
  8   |  * Design-system states always run; public routes soft-skip when backend is down.
  9   |  *
  10  |  * Update baselines after intentional design changes:
  11  |  *   npx playwright test e2e/visual-regression.spec.ts --update-snapshots
  12  |  */
  13  | 
  14  | const VIEWPORT = { width: 390, height: 844 } as const;
  15  | 
  16  | const SAMPLE_JOB_ID = '55931763-22d3-28ff-7388-f7893b99a244';
  17  | const SAMPLE_BRAND = 'SHABAB';
  18  | 
  19  | const RETAINED_ROUTES = [
  20  |   { id: 'PUB-01', path: '/', name: 'home' },
  21  |   { id: 'PUB-02', path: '/about', name: 'about' },
  22  |   { id: 'PUB-03', path: '/brands', name: 'brands' },
  23  |   { id: 'PUB-04', path: `/brands/${SAMPLE_BRAND}`, name: 'brand-detail' },
  24  |   { id: 'PUB-05', path: '/services', name: 'services' },
  25  |   { id: 'PUB-06', path: '/contact', name: 'contact' },
  26  |   { id: 'PUB-07', path: '/careers', name: 'careers' },
  27  |   { id: 'PUB-08', path: `/careers/${SAMPLE_JOB_ID}`, name: 'job-detail' },
  28  |   { id: 'PUB-09', path: `/careers/${SAMPLE_JOB_ID}/apply`, name: 'job-application' },
  29  |   { id: 'PUB-13', path: '/privacy', name: 'privacy' },
  30  |   { id: 'PUB-14', path: '/terms', name: 'terms' },
  31  |   { id: 'PUB-16', path: '/faq', name: 'faq' },
  32  | ] as const;
  33  | 
  34  | const screenshotOptions = {
  35  |   animations: 'disabled' as const,
  36  |   maxDiffPixelRatio: 0.03,
  37  |   fullPage: true,
  38  | };
  39  | 
  40  | async function settle(page: Page): Promise<void> {
  41  |   await page.waitForLoadState('networkidle').catch(() => undefined);
  42  |   // Allow fonts/layout to stabilize for M3 hybrid surfaces.
  43  |   await page.waitForTimeout(200);
  44  | }
  45  | 
  46  | async function captureRoute(
  47  |   page: Page,
  48  |   name: string,
  49  |   path: string,
  50  | ): Promise<void> {
  51  |   await page.goto(path);
  52  |   await settle(page);
  53  |   await expect(page).toHaveScreenshot(`route-${name}.png`, screenshotOptions);
  54  | }
  55  | 
  56  | test.describe('X-017 visual regression — M3 hybrid design-system states', () => {
  57  |   test.use({ viewport: VIEWPORT });
  58  |   test.setTimeout(120_000);
  59  | 
  60  |   test('design-system gallery principal surfaces', async ({ page }) => {
  61  |     await page.goto('/__design-system');
  62  |     await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
  63  |       timeout: 15_000,
  64  |     });
  65  |     await settle(page);
  66  |     await expect(page).toHaveScreenshot('state-design-system-full.png', screenshotOptions);
  67  | 
  68  |     // Principal M3 hybrid sections — crop via element screenshots when present.
  69  |     const sections = [
  70  |       { heading: /Live token inventory/i, file: 'state-tokens.png' },
  71  |       { heading: /Typography|Type scale/i, file: 'state-typography.png' },
  72  |       { heading: /Buttons|Actions/i, file: 'state-actions.png' },
  73  |       { heading: /Fields|Forms/i, file: 'state-fields.png' },
  74  |       { heading: /State panels|States/i, file: 'state-panels.png' },
  75  |     ] as const;
  76  | 
  77  |     for (const section of sections) {
  78  |       const heading = page.getByRole('heading', { name: section.heading }).first();
  79  |       if (!(await heading.isVisible().catch(() => false))) continue;
  80  |       const container = heading.locator('xpath=ancestor::section[1]');
  81  |       if (await container.count()) {
  82  |         await container.scrollIntoViewIfNeeded();
  83  |         await expect(container).toHaveScreenshot(section.file, {
  84  |           animations: 'disabled',
  85  |           maxDiffPixelRatio: 0.04,
  86  |         });
  87  |       }
  88  |     }
  89  |   });
  90  | 
  91  |   test('design-system RTL direction stress', async ({ page }) => {
  92  |     await page.goto('/__design-system');
  93  |     await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
  94  |       timeout: 15_000,
  95  |     });
  96  |     await page.evaluate(() => {
  97  |       document.documentElement.lang = 'ar';
  98  |       document.documentElement.dir = 'rtl';
  99  |     });
  100 |     await settle(page);
> 101 |     await expect(page).toHaveScreenshot('state-design-system-rtl.png', {
      |     ^ Error: A snapshot doesn't exist at D:\Downloads\Ikal Project\IkalFoodsSPA\e2e\visual-regression.spec.ts-snapshots\state-design-system-rtl-mobile-chromium-win32.png, writing actual.
  102 |       ...screenshotOptions,
  103 |       fullPage: false,
  104 |     });
  105 |   });
  106 | });
  107 | 
  108 | test.describe('X-017 visual regression — retained public routes', () => {
  109 |   test.use({ viewport: VIEWPORT });
  110 |   test.setTimeout(240_000);
  111 | 
  112 |   for (const route of RETAINED_ROUTES) {
  113 |     test(`${route.id} ${route.path}`, async ({ page, request }) => {
  114 |       test.skip(!(await backendReady(request)), 'Local backend not ready for route visual baselines');
  115 |       await captureRoute(page, route.name, route.path);
  116 |     });
  117 |   }
  118 | });
  119 | 
  120 | test.describe('X-017 visual regression — principal shell states (offline-capable)', () => {
  121 |   test.use({ viewport: VIEWPORT });
  122 | 
  123 |   test('public shell chrome on brands list', async ({ page }) => {
  124 |     await page.goto('/brands');
  125 |     await settle(page);
  126 |     await expect(page.locator('[data-shell="public"]')).toBeVisible();
  127 |     const header = page.locator('.public-header');
  128 |     const nav = page.locator('.public-bottom-nav');
  129 |     if (await header.isVisible().catch(() => false)) {
  130 |       await expect(header).toHaveScreenshot('shell-public-header.png', {
  131 |         animations: 'disabled',
  132 |         maxDiffPixelRatio: 0.04,
  133 |       });
  134 |     }
  135 |     if (await nav.isVisible().catch(() => false)) {
  136 |       await expect(nav).toHaveScreenshot('shell-public-bottom-nav.png', {
  137 |         animations: 'disabled',
  138 |         maxDiffPixelRatio: 0.04,
  139 |       });
  140 |     }
  141 |   });
  142 | 
  143 |   test('application shell chrome on apply route', async ({ page }) => {
  144 |     await page.goto(`/careers/${SAMPLE_JOB_ID}/apply`);
  145 |     await settle(page);
  146 |     await expect(page.locator('[data-shell="application"]')).toBeVisible({ timeout: 20_000 });
  147 |     const header = page.locator('.focused-header');
  148 |     await expect(header).toBeVisible();
  149 |     await expect(header).toHaveScreenshot('shell-application-header.png', {
  150 |       animations: 'disabled',
  151 |       maxDiffPixelRatio: 0.04,
  152 |     });
  153 |   });
  154 | });
  155 | 
```