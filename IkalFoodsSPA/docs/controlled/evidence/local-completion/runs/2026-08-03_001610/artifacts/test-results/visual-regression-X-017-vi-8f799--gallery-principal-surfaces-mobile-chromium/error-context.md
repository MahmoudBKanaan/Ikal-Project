# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: visual-regression.spec.ts >> X-017 visual regression — M3 hybrid design-system states >> design-system gallery principal surfaces
- Location: e2e\visual-regression.spec.ts:60:3

# Error details

```
Error: expect(page).toHaveScreenshot(expected) failed

Timeout: 5000ms
  Failed to take two consecutive stable screenshots.

  Snapshot: state-design-system-full.png

Call log:
  - Expect "toHaveScreenshot(state-design-system-full.png)" with timeout 5000ms
    - generating new stable screenshot expectation
  - taking page screenshot
    - disabled all CSS animations
  - waiting for fonts to load...
  - fonts loaded
  - waiting 100ms before taking screenshot
  - taking page screenshot
    - disabled all CSS animations
  - waiting for fonts to load...
  - fonts loaded
  - Expected an image 390px by 29016px, received 390px by 32804px.
  - waiting 250ms before taking screenshot
  - Timeout 5000ms exceeded.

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
          - status: 40rem
        - generic [ref=e344]:
          - code [ref=e346]: "--ikal-color-charcoal"
          - status [ref=e347]: "#1e1e1a"
        - generic [ref=e348]:
          - code [ref=e350]: "--ikal-color-gold"
          - status [ref=e351]: "#b6945c"
        - generic [ref=e352]:
          - code [ref=e354]: "--ikal-color-ivory"
          - status [ref=e355]: "#f7f2e8"
        - generic [ref=e356]:
          - code [ref=e358]: "--ikal-color-olive"
          - status [ref=e359]: "#1f3b2c"
        - generic [ref=e360]:
          - code [ref=e362]: "--ikal-color-sand"
          - status [ref=e363]: "#d7c3a2"
        - generic [ref=e364]:
          - code [ref=e365]: "--ikal-density-control"
          - status [ref=e366]: 3rem
        - generic [ref=e367]:
          - code [ref=e368]: "--ikal-density-field"
          - status [ref=e369]: 3.5rem
        - generic [ref=e370]:
          - code [ref=e371]: "--ikal-density-navigation"
          - status [ref=e372]: 5rem
        - generic [ref=e373]:
          - code [ref=e374]: "--ikal-density-touch-target"
          - status [ref=e375]: 2.75rem
        - generic [ref=e376]:
          - code [ref=e377]: "--ikal-elevation-dialog"
          - status [ref=e378]: 0 0.5rem 1.5rem rgb(30 32 28 / 24%)
        - generic [ref=e379]:
          - code [ref=e380]: "--ikal-elevation-dragged"
          - status [ref=e381]: 0 0.375rem 1rem rgb(30 32 28 / 22%)
        - generic [ref=e382]:
          - code [ref=e383]: "--ikal-elevation-focused"
          - status [ref=e384]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e385]:
          - code [ref=e386]: "--ikal-elevation-hovered"
          - status [ref=e387]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e388]:
          - code [ref=e389]: "--ikal-elevation-menu"
          - status [ref=e390]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e391]:
          - code [ref=e392]: "--ikal-elevation-resting"
          - status [ref=e393]: 0 0.0625rem 0.1875rem rgb(30 32 28 / 18%)
        - generic [ref=e394]:
          - code [ref=e395]: "--ikal-elevation-sheet"
          - status [ref=e396]: 0 0.25rem 0.75rem rgb(30 32 28 / 20%)
        - generic [ref=e397]:
          - code [ref=e398]: "--ikal-elevation-sticky"
          - status [ref=e399]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e400]:
          - code [ref=e401]: "--ikal-error-indicator-width"
          - status: 0.1875rem
        - generic [ref=e402]:
          - code [ref=e403]: "--ikal-focus-ring-offset"
          - status [ref=e404]: 0.1875rem
        - generic [ref=e405]:
          - code [ref=e406]: "--ikal-focus-ring-width"
          - status [ref=e407]: 0.1875rem
        - generic [ref=e408]:
          - code [ref=e409]: "--ikal-icon-size-large"
          - status [ref=e410]: 2rem
        - generic [ref=e411]:
          - code [ref=e412]: "--ikal-icon-size-medium"
          - status [ref=e413]: 1.5rem
        - generic [ref=e414]:
          - code [ref=e415]: "--ikal-icon-size-small"
          - status [ref=e416]: 1.125rem
        - generic [ref=e417]:
          - code [ref=e418]: "--ikal-layout-content-gap"
          - status [ref=e419]: 1.5rem
        - generic [ref=e420]:
          - code [ref=e421]: "--ikal-layout-content-max"
          - status [ref=e422]: 75rem
        - generic [ref=e423]:
          - code [ref=e424]: "--ikal-layout-inline-gap"
          - status [ref=e425]: 0.75rem
        - generic [ref=e426]:
          - code [ref=e427]: "--ikal-layout-page-gutter"
          - status [ref=e428]: clamp(1rem, 5vw, 2rem)
        - generic [ref=e429]:
          - code [ref=e430]: "--ikal-layout-section-gap"
          - status [ref=e431]: clamp(2rem, 6vw, 4rem)
        - generic [ref=e432]:
          - code [ref=e433]: "--ikal-progress-value"
          - status
        - generic [ref=e434]:
          - code [ref=e435]: "--ikal-radius-large"
          - status [ref=e436]: 1rem
        - generic [ref=e437]:
          - code [ref=e439]: "--ikal-ref-charcoal"
          - status [ref=e440]: "#1e1e1a"
        - generic [ref=e441]:
          - code [ref=e443]: "--ikal-ref-gold"
          - status [ref=e444]: "#b6945c"
        - generic [ref=e445]:
          - code [ref=e447]: "--ikal-ref-ivory"
          - status [ref=e448]: "#f7f2e8"
        - generic [ref=e449]:
          - code [ref=e451]: "--ikal-ref-olive"
          - status [ref=e452]: "#1f3b2c"
        - generic [ref=e453]:
          - code [ref=e455]: "--ikal-ref-sand"
          - status [ref=e456]: "#d7c3a2"
        - generic [ref=e457]:
          - code [ref=e458]: "--ikal-shape-card"
          - status [ref=e459]: 1rem
        - generic [ref=e460]:
          - code [ref=e461]: "--ikal-shape-control"
          - status [ref=e462]: 9999px
        - generic [ref=e463]:
          - code [ref=e464]: "--ikal-shape-dialog"
          - status [ref=e465]: 1.75rem
        - generic [ref=e466]:
          - code [ref=e467]: "--ikal-shape-menu"
          - status [ref=e468]: 0.5rem
        - generic [ref=e469]:
          - code [ref=e470]: "--ikal-shape-sheet"
          - status [ref=e471]: 1.75rem
        - generic [ref=e472]:
          - code [ref=e473]: "--ikal-snackbar-max-width"
          - status [ref=e474]: 35rem
        - generic [ref=e475]:
          - code [ref=e476]: "--ikal-space-0"
          - status [ref=e477]: "0"
        - generic [ref=e478]:
          - code [ref=e479]: "--ikal-space-1"
          - status [ref=e480]: 0.25rem
        - generic [ref=e481]:
          - code [ref=e482]: "--ikal-space-10"
          - status [ref=e483]: 2.5rem
        - generic [ref=e484]:
          - code [ref=e485]: "--ikal-space-12"
          - status [ref=e486]: 3rem
        - generic [ref=e487]:
          - code [ref=e488]: "--ikal-space-16"
          - status [ref=e489]: 4rem
        - generic [ref=e490]:
          - code [ref=e491]: "--ikal-space-2"
          - status [ref=e492]: 0.5rem
        - generic [ref=e493]:
          - code [ref=e494]: "--ikal-space-3"
          - status [ref=e495]: 0.75rem
        - generic [ref=e496]:
          - code [ref=e497]: "--ikal-space-4"
          - status [ref=e498]: 1rem
        - generic [ref=e499]:
          - code [ref=e500]: "--ikal-space-5"
          - status [ref=e501]: 1.25rem
        - generic [ref=e502]:
          - code [ref=e503]: "--ikal-space-6"
          - status [ref=e504]: 1.5rem
        - generic [ref=e505]:
          - code [ref=e506]: "--ikal-space-8"
          - status [ref=e507]: 2rem
        - generic [ref=e508]:
          - code [ref=e510]: "--md-ref-typeface-brand"
          - status [ref=e511]: "'Noto Kufi Arabic', 'Noto Sans Arabic', Tahoma, Arial, sans-serif"
        - generic [ref=e512]:
          - code [ref=e514]: "--md-ref-typeface-plain"
          - status [ref=e515]: "'Noto Sans Arabic', Tahoma, Arial, sans-serif"
        - generic [ref=e516]:
          - code [ref=e518]: "--md-sys-color-error"
          - status [ref=e519]: "#ba1a1a"
        - generic [ref=e520]:
          - code [ref=e522]: "--md-sys-color-error-container"
          - status [ref=e523]: "#ffdad6"
        - generic [ref=e524]:
          - code [ref=e526]: "--md-sys-color-information"
          - status [ref=e527]: "#155b73"
        - generic [ref=e528]:
          - code [ref=e530]: "--md-sys-color-information-container"
          - status [ref=e531]: "#c7e8f4"
        - generic [ref=e532]:
          - code [ref=e534]: "--md-sys-color-inverse-on-surface"
          - status [ref=e535]: "#f6f1e8"
        - generic [ref=e536]:
          - code [ref=e538]: "--md-sys-color-inverse-primary"
          - status [ref=e539]: "#b8d5c0"
        - generic [ref=e540]:
          - code [ref=e542]: "--md-sys-color-inverse-surface"
          - status [ref=e543]: "#30312d"
        - generic [ref=e544]:
          - code [ref=e546]: "--md-sys-color-on-error"
          - status [ref=e547]: "#ffffff"
        - generic [ref=e548]:
          - code [ref=e550]: "--md-sys-color-on-error-container"
          - status [ref=e551]: "#410002"
        - generic [ref=e552]:
          - code [ref=e554]: "--md-sys-color-on-information"
          - status [ref=e555]: "#ffffff"
        - generic [ref=e556]:
          - code [ref=e558]: "--md-sys-color-on-information-container"
          - status [ref=e559]: "#061f28"
        - generic [ref=e560]:
          - code [ref=e562]: "--md-sys-color-on-primary"
          - status [ref=e563]: "#ffffff"
        - generic [ref=e564]:
          - code [ref=e566]: "--md-sys-color-on-primary-container"
          - status [ref=e567]: "#102117"
        - generic [ref=e568]:
          - code [ref=e570]: "--md-sys-color-on-secondary"
          - status [ref=e571]: "#ffffff"
        - generic [ref=e572]:
          - code [ref=e574]: "--md-sys-color-on-secondary-container"
          - status [ref=e575]: "#251a04"
        - generic [ref=e576]:
          - code [ref=e578]: "--md-sys-color-on-success"
          - status [ref=e579]: "#ffffff"
        - generic [ref=e580]:
          - code [ref=e582]: "--md-sys-color-on-success-container"
          - status [ref=e583]: "#092113"
        - generic [ref=e584]:
          - code [ref=e586]: "--md-sys-color-on-surface"
          - status [ref=e587]: "#1e201c"
        - generic [ref=e588]:
          - code [ref=e590]: "--md-sys-color-on-surface-variant"
          - status [ref=e591]: "#454943"
        - generic [ref=e592]:
          - code [ref=e594]: "--md-sys-color-on-tertiary"
          - status [ref=e595]: "#ffffff"
        - generic [ref=e596]:
          - code [ref=e598]: "--md-sys-color-on-tertiary-container"
          - status [ref=e599]: "#2c1609"
        - generic [ref=e600]:
          - code [ref=e602]: "--md-sys-color-on-warning"
          - status [ref=e603]: "#ffffff"
        - generic [ref=e604]:
          - code [ref=e606]: "--md-sys-color-on-warning-container"
          - status [ref=e607]: "#211a00"
        - generic [ref=e608]:
          - code [ref=e610]: "--md-sys-color-primary"
          - status [ref=e611]: "#315b43"
        - generic [ref=e612]:
          - code [ref=e614]: "--md-sys-color-primary-container"
          - status [ref=e615]: "#d4ead9"
        - generic [ref=e616]:
          - code [ref=e618]: "--md-sys-color-secondary"
          - status [ref=e619]: "#715c2f"
        - generic [ref=e620]:
          - code [ref=e622]: "--md-sys-color-secondary-container"
          - status [ref=e623]: "#f8e1ae"
        - generic [ref=e624]:
          - code [ref=e626]: "--md-sys-color-success"
          - status [ref=e627]: "#28613f"
        - generic [ref=e628]:
          - code [ref=e630]: "--md-sys-color-success-container"
          - status [ref=e631]: "#ccebd4"
        - generic [ref=e632]:
          - code [ref=e634]: "--md-sys-color-surface"
          - status [ref=e635]: "#fffaf1"
        - generic [ref=e636]:
          - code [ref=e638]: "--md-sys-color-surface-bright"
          - status [ref=e639]: "#fffaf1"
        - generic [ref=e640]:
          - code [ref=e642]: "--md-sys-color-surface-container"
          - status [ref=e643]: "#f4eee5"
        - generic [ref=e644]:
          - code [ref=e646]: "--md-sys-color-surface-container-high"
          - status [ref=e647]: "#eee9df"
        - generic [ref=e648]:
          - code [ref=e650]: "--md-sys-color-surface-container-highest"
          - status [ref=e651]: "#e8e3da"
        - generic [ref=e652]:
          - code [ref=e654]: "--md-sys-color-surface-container-low"
          - status [ref=e655]: "#faf4eb"
        - generic [ref=e656]:
          - code [ref=e658]: "--md-sys-color-surface-container-lowest"
          - status [ref=e659]: "#ffffff"
        - generic [ref=e660]:
          - code [ref=e662]: "--md-sys-color-surface-dim"
          - status [ref=e663]: "#ded9d0"
        - generic [ref=e664]:
          - code [ref=e666]: "--md-sys-color-tertiary"
          - status [ref=e667]: "#765741"
        - generic [ref=e668]:
          - code [ref=e670]: "--md-sys-color-tertiary-container"
          - status [ref=e671]: "#f5dccb"
        - generic [ref=e672]:
          - code [ref=e674]: "--md-sys-color-warning"
          - status [ref=e675]: "#6b5000"
        - generic [ref=e676]:
          - code [ref=e678]: "--md-sys-color-warning-container"
          - status [ref=e679]: "#f7e19a"
        - generic [ref=e680]:
          - code [ref=e681]: "--md-sys-elevation-level-0"
          - status [ref=e682]: none
        - generic [ref=e683]:
          - code [ref=e684]: "--md-sys-elevation-level-1"
          - status [ref=e685]: 0 0.0625rem 0.1875rem rgb(30 32 28 / 18%)
        - generic [ref=e686]:
          - code [ref=e687]: "--md-sys-elevation-level-2"
          - status [ref=e688]: 0 0.125rem 0.5rem rgb(30 32 28 / 18%)
        - generic [ref=e689]:
          - code [ref=e690]: "--md-sys-elevation-level-3"
          - status [ref=e691]: 0 0.25rem 0.75rem rgb(30 32 28 / 20%)
        - generic [ref=e692]:
          - code [ref=e693]: "--md-sys-elevation-level-4"
          - status [ref=e694]: 0 0.375rem 1rem rgb(30 32 28 / 22%)
        - generic [ref=e695]:
          - code [ref=e696]: "--md-sys-elevation-level-5"
          - status [ref=e697]: 0 0.5rem 1.5rem rgb(30 32 28 / 24%)
        - generic [ref=e698]:
          - code [ref=e699]: "--md-sys-motion-duration-long"
          - status: 400ms
        - generic [ref=e700]:
          - code [ref=e701]: "--md-sys-motion-duration-medium"
          - status: 250ms
        - generic [ref=e702]:
          - code [ref=e703]: "--md-sys-motion-duration-short"
          - status: 100ms
        - generic [ref=e704]:
          - code [ref=e705]: "--md-sys-motion-easing-emphasized"
          - status: cubic-bezier(0.2, 0, 0, 1)
        - generic [ref=e706]:
          - code [ref=e707]: "--md-sys-motion-easing-standard"
          - status: cubic-bezier(0.2, 0, 0, 1)
        - generic [ref=e708]:
          - code [ref=e709]: "--md-sys-shape-corner-extra-large"
          - status: 1.75rem
        - generic [ref=e710]:
          - code [ref=e711]: "--md-sys-shape-corner-extra-small"
          - status: 0.25rem
        - generic [ref=e712]:
          - code [ref=e713]: "--md-sys-shape-corner-full"
          - status [ref=e714]: 9999px
        - generic [ref=e715]:
          - code [ref=e716]: "--md-sys-shape-corner-large"
          - status [ref=e717]: 1rem
        - generic [ref=e718]:
          - code [ref=e719]: "--md-sys-shape-corner-medium"
          - status: 0.75rem
        - generic [ref=e720]:
          - code [ref=e721]: "--md-sys-shape-corner-none"
          - status [ref=e722]: "0"
        - generic [ref=e723]:
          - code [ref=e724]: "--md-sys-shape-corner-small"
          - status [ref=e725]: 0.5rem
        - generic [ref=e726]:
          - code [ref=e727]: "--md-sys-state-disabled-opacity"
          - status: "0.38"
        - generic [ref=e728]:
          - code [ref=e729]: "--md-sys-state-dragged-opacity"
          - status: "0.16"
        - generic [ref=e730]:
          - code [ref=e731]: "--md-sys-state-focus-opacity"
          - status: "0.12"
        - generic [ref=e732]:
          - code [ref=e733]: "--md-sys-state-hover-opacity"
          - status: "0.08"
        - generic [ref=e734]:
          - code [ref=e735]: "--md-sys-state-pressed-opacity"
          - status: "0.12"
        - generic [ref=e736]:
          - code [ref=e737]: "--md-sys-state-selected-opacity"
          - status: "0.12"
        - generic [ref=e738]:
          - code [ref=e739]: "--md-sys-type-weight-bold"
          - status [ref=e740]: "700"
        - generic [ref=e741]:
          - code [ref=e742]: "--md-sys-type-weight-medium"
          - status [ref=e743]: "500"
        - generic [ref=e744]:
          - code [ref=e745]: "--md-sys-type-weight-regular"
          - status: "400"
        - generic [ref=e746]:
          - code [ref=e747]: "--md-sys-typescale-body-large-line-height"
          - status: "1.6"
        - generic [ref=e748]:
          - code [ref=e749]: "--md-sys-typescale-body-large-size"
          - status: 1rem
        - generic [ref=e750]:
          - code [ref=e751]: "--md-sys-typescale-body-medium-line-height"
          - status: "1.6"
        - generic [ref=e752]:
          - code [ref=e753]: "--md-sys-typescale-body-medium-size"
          - status: 0.875rem
        - generic [ref=e754]:
          - code [ref=e755]: "--md-sys-typescale-body-small-line-height"
          - status: "1.6"
        - generic [ref=e756]:
          - code [ref=e757]: "--md-sys-typescale-body-small-size"
          - status: 0.75rem
        - generic [ref=e758]:
          - code [ref=e759]: "--md-sys-typescale-display-large-line-height"
          - status: "1.18"
        - generic [ref=e760]:
          - code [ref=e761]: "--md-sys-typescale-display-large-size"
          - status: clamp(2.5rem, 8vw, 3.5625rem)
        - generic [ref=e762]:
          - code [ref=e763]: "--md-sys-typescale-display-medium-line-height"
          - status: "1.2"
        - generic [ref=e764]:
          - code [ref=e765]: "--md-sys-typescale-display-medium-size"
          - status: clamp(2.25rem, 7vw, 2.8125rem)
        - generic [ref=e766]:
          - code [ref=e767]: "--md-sys-typescale-display-small-line-height"
          - status: "1.25"
        - generic [ref=e768]:
          - code [ref=e769]: "--md-sys-typescale-display-small-size"
          - status: 2.25rem
        - generic [ref=e770]:
          - code [ref=e771]: "--md-sys-typescale-headline-large-line-height"
          - status: "1.3"
        - generic [ref=e772]:
          - code [ref=e773]: "--md-sys-typescale-headline-large-size"
          - status: 2rem
        - generic [ref=e774]:
          - code [ref=e775]: "--md-sys-typescale-headline-medium-line-height"
          - status: "1.35"
        - generic [ref=e776]:
          - code [ref=e777]: "--md-sys-typescale-headline-medium-size"
          - status: 1.75rem
        - generic [ref=e778]:
          - code [ref=e779]: "--md-sys-typescale-headline-small-line-height"
          - status: "1.4"
        - generic [ref=e780]:
          - code [ref=e781]: "--md-sys-typescale-headline-small-size"
          - status: 1.5rem
        - generic [ref=e782]:
          - code [ref=e783]: "--md-sys-typescale-label-large-line-height"
          - status: "1.5"
        - generic [ref=e784]:
          - code [ref=e785]: "--md-sys-typescale-label-large-size"
          - status: 0.875rem
        - generic [ref=e786]:
          - code [ref=e787]: "--md-sys-typescale-label-medium-line-height"
          - status: "1.5"
        - generic [ref=e788]:
          - code [ref=e789]: "--md-sys-typescale-label-medium-size"
          - status: 0.75rem
        - generic [ref=e790]:
          - code [ref=e791]: "--md-sys-typescale-label-small-line-height"
          - status: "1.5"
        - generic [ref=e792]:
          - code [ref=e793]: "--md-sys-typescale-label-small-size"
          - status: 0.6875rem
        - generic [ref=e794]:
          - code [ref=e795]: "--md-sys-typescale-title-large-line-height"
          - status: "1.4"
        - generic [ref=e796]:
          - code [ref=e797]: "--md-sys-typescale-title-large-size"
          - status: 1.375rem
        - generic [ref=e798]:
          - code [ref=e799]: "--md-sys-typescale-title-medium-line-height"
          - status: "1.5"
        - generic [ref=e800]:
          - code [ref=e801]: "--md-sys-typescale-title-medium-size"
          - status: 1rem
        - generic [ref=e802]:
          - code [ref=e803]: "--md-sys-typescale-title-small-line-height"
          - status: "1.5"
        - generic [ref=e804]:
          - code [ref=e805]: "--md-sys-typescale-title-small-size"
          - status: 0.875rem
  - button "Open Tanstack query devtools" [ref=e856] [cursor=pointer]
  - complementary "Local API diagnostics" [ref=e905]:
    - button "API diagnostics (0)" [ref=e906] [cursor=pointer]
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
> 66  |     await expect(page).toHaveScreenshot('state-design-system-full.png', screenshotOptions);
      |                        ^ Error: expect(page).toHaveScreenshot(expected) failed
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
  101 |     await expect(page).toHaveScreenshot('state-design-system-rtl.png', {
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