## comparadolar.ar site: blacklist bbva and pluscrypto, drops stale quotes, no outlier band

- id: comparadolar-ar-site-blacklist-bbva-and-pluscrypto-drops-sta-20261213-063115
- type: knowledge
- status: active
- platform: android
- area: comparadolar_api
- date: 2026-12-13
- verified: 2026-12-13

Verified on 2026-12-13 in the site's public source (github.com/enzonotario/comparadolar.ar) and the JS it serves.

- **Blacklist:** exactly `["bbva", "pluscrypto"]` (`public/market-constants.json`), matched exactly against the lowercased `slug` or `name`. `brubank-ultra` is not excluded; `/usd/brubank` only redirects to `/usd/brubank-ultra`.
- **Stale:** a provider is stale if `stale === true`. If `stale` is missing, it is stale when `lastSeenAt` is 12 hours old or more. Stale rows are dropped everywhere.
- **slowChange:** the summary cards drop `slowChange` providers. The main list shows them in a separate group.
- **usdType** (Oficial, MEP, CCL, Cripto; null counts as Oficial) is a user filter, all on by default. There is no filter on a missing `url`.
- **Best buy price:** keeps `ask > 0` and takes the minimum `ask`; ties are ordered by smallest spread, then by name. No outlier handling.
- The API (`GET https://api.comparadolar.ar/usd`) returned 35 providers that day, with the fields `slug, name, prettyName, bid, ask, url, logoUrl, slowChange, stale, lastSeenAt, usdType, isBank, is24x7, hours, conditions, pct_variation`.
