# Icon System Policy

Status: adopted for I-019–I-021.

The Public SPA uses one icon family: **Material Symbols Rounded**, locally bundled from
`@material-symbols/font-400` version 0.45.10. The package and font are licensed under Apache-2.0;
its license is installed with the dependency at `node_modules/@material-symbols/font-400/LICENSE`.
The application does not fetch icon fonts from an external CDN.

Routes and features must render symbols through the typed `Icon` component and `iconRegistry`.
Direct Material ligature strings in feature markup are prohibited. This gives the project one
reviewed vocabulary and makes icon usage searchable.

## Approved business vocabulary

| Semantic name  | Material symbol | Intended use                    |
| -------------- | --------------- | ------------------------------- |
| `business`     | `business`      | Ikal corporate/business content |
| `storefront`   | `storefront`    | Brand or public storefront      |
| `work`         | `work`          | Careers and jobs                |
| `contact`      | `contact_page`  | Contact actions or information  |
| `language`     | `language`      | Locale selection                |
| `policy`       | `policy`        | Privacy, terms, and consent     |
| `article`      | `article`       | Published pages and FAQ content |
| `search`       | `search`        | Search input or action          |
| `location`     | `location_on`   | Authoritative public location   |
| `uploadFile`   | `upload_file`   | CV file selection and upload    |
| `externalLink` | `open_in_new`   | External destination            |

The same family supplies tightly scoped utilities (`close`, `menu`, `more`) and semantic state
symbols (`success`, `information`, `warning`, `error`). An icon that repeats adjacent visible text
is decorative and must use `decorative`; an icon conveying unique meaning requires a localized
`label`.

## Prohibited categories

Do not add gaming, jewelry, cartoon/toy, ornamental, cart, checkout, delivery, ordering, rating, or
food-decoration symbols to the corporate SPA. Examples include `sports_esports`, `diamond`, `toys`,
`shopping_cart`, `add_shopping_cart`, and `local_shipping`. A new symbol requires design-system and
content review and must represent an implemented public business capability.
