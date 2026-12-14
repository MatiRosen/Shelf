## Prices: USD from FakeStore converted to ARS with the best buy rate from comparadolar.ar, filtered like its site

- id: prices-usd-from-fakestore-converted-to-ars-with-the-best-buy-20261213-063114
- type: architecture_decision
- status: active
- platform: android
- area: pricing
- date: 2026-12-13
- verified: 2026-12-13
- supersedes: prices-usd-from-fakestore-converted-to-ars-with-the-best-buy-20261211-031943

### Decision
FakeStore prices are in US dollars. The app shows them in Argentine pesos, converted with the best rate available to buy dollars today:
- **Source:** `GET https://api.comparadolar.ar/usd` returns one entry per provider, with `slug`, `name`, `prettyName`, `ask`, `url`, `slowChange`, `stale` and `lastSeenAt`.
- **Which providers count:** ignore those with `slowChange = true`, stale ones (`stale = true`; when the field is missing, `lastSeenAt` 12 hours old or more), those without a `url`, without a positive `ask`, or blacklisted. The blacklist is comparadolar's own: `bbva` and `pluscrypto`, matched exactly against the lowercased slug or name (`brubank-ultra` is not excluded).
- **Outliers:** take the median `ask` and drop providers more than 15% away from it. This band is ours; comparadolar's site has none.
- **Rate:** the lowest remaining `ask` is the rate.
- **Offline:** the last rate is stored in Room with the time it was fetched, so prices still show offline. The UI says which rate it uses (provider, value) and how long ago it was fetched.
- **No rate ever fetched:** see the reference rate decision.
- **Money:** see the money decision. Amounts use exact decimal arithmetic and are rounded to 2 decimals only for display.

### Reason
Showing a USD amount with a peso sign would be wrong. A live rate makes the conversion honest. The provider filter and the median band avoid stale or broken quotes.

On 2026-12-13 the filter was checked against comparadolar's source (see the knowledge note). The earlier version listed `brubank`, which the site does not exclude, and kept stale quotes: that day Banco Supervielle was stale at 1575.50 and would have been the rate instead of Balanz at 1641.

### Decided by
The user, on 2026-12-13, accepting Claude's correction after the source check. The user confirmed 1641 as that day's real rate.
