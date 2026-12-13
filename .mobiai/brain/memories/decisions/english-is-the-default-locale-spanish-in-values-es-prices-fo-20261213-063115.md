## English is the default locale, Spanish in values-es; prices formatted per app language

- id: english-is-the-default-locale-spanish-in-values-es-prices-fo-20261213-063115
- type: architecture_decision
- status: active
- platform: android
- area: localization
- date: 2026-12-13
- verified: 2026-12-13

### Decision
- `values/` is English and `values-es/` is Spanish. A `localeConfig` lets users pick the app language on Android 13+.
- Product titles and descriptions stay as the API sends them (English). Category names are translated.
- Prices: in Spanish "$ 173.177,02" (es-AR conventions), in English "ARS 173,177.02", where "$" would read as dollars. Always 2 decimals, `HALF_UP`, applied only for display.
- Formatting belongs to presentation (a formatter the ViewModel uses), never to a composable or to the domain.

### Reason
English is the standard fallback and what any reader of the repo sees. Every Spanish-language device gets Spanish.

### Decided by
The user, on 2026-12-13, accepting Claude's recommendations.
