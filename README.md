# Shelf

App Android de catálogo de productos y carrito, construida sobre la API pública
[FakeStore](https://fakestoreapi.com). Los precios llegan en dólares y la app los muestra en pesos argentinos, con
la mejor cotización del día para comprar dólares según [comparadolar.ar](https://comparadolar.ar).

> Estado: v1.0.0, con el catálogo y el carrito. El APK firmado de cada versión está en
> [Releases](https://github.com/MatiRosen/Shelf/releases), y los cambios en [`CHANGELOG.md`](CHANGELOG.md).

## Qué hace

- Catálogo con foto, título y precio en pesos (dos decimales), búsqueda por título, filtro por categoría y orden por
  nombre o precio.
- Detalle del producto: foto, precio, categoría, valoración y descripción. En tablets y en horizontal se ve al lado
  de la lista.
- Carrito: se agrega desde la tarjeta o desde el detalle del producto, hasta 99 unidades por producto. Muestra el
  subtotal de cada línea, el total en pesos y la cotización con que se calculó. Se puede sacar de a una unidad, borrar
  un producto (con deshacer) o vaciarlo (con confirmación). Si FakeStore deja de vender un producto, el carrito lo
  marca como no disponible y lo deja fuera del total. Comprar llega en la próxima versión.
- Funciona sin conexión: Room guarda el catálogo, el carrito y la última cotización. Estados de carga, error con reintentar y
  vacío, y pull to refresh.
- Modo oscuro, español e inglés, accesibilidad (TalkBack, tamaños de letra grandes) y diseño adaptable a teléfonos y
  tablets.

## Cómo correrla

Requisitos: Android Studio con el SDK de Android 37.1, y JDK 21 (Robolectric corre el SDK 37 solo sobre Java 21; el
bytecode sigue siendo Java 17).

```bash
git clone https://github.com/MatiRosen/Shelf.git
cd Shelf
./gradlew installDebug          # con un emulador o un dispositivo conectado
```

| Comando | Qué hace |
|---|---|
| `./gradlew assembleDebug` | Compila la app |
| `./gradlew testDebugUnitTest` | Tests unitarios, de Room, de Compose, de accesibilidad y de arquitectura, en la JVM |
| `./gradlew lint detekt` | Lint de Android y análisis estático de Kotlin y Compose |
| `./gradlew koverVerifyDebug` | Exige al menos 80 % de cobertura de líneas |
| `./gradlew compareRoborazziDebug` | Compara las capturas con las de referencia, para revisarlas localmente |

Las capturas de referencia se graban en Linux, en el CI: Robolectric dibuja el texto distinto en cada sistema
operativo. Para grabarlas de nuevo, poné la etiqueta `record-screenshots` en el PR.

## Arquitectura

Clean Architecture con MVVM, organizada por feature en un solo módulo:

```
com.rosenlabs.shelf            app: Application, MainActivity, navegación, la base de datos Room
├── core/                      infraestructura compartida: red, base de datos, formato de precios, tema
└── feature/
    ├── cart/                  data · domain · presentation · di (el carrito, guardado en Room)
    ├── catalog/               data · domain · presentation · di
    └── exchangerate/          data · domain · di (la cotización del dólar)
```

- Dentro de cada capa hay subpaquetes: `data/remote` y `data/local`; `domain/model`, `domain/repository` y
  `domain/usecase`; y en `presentation`, un paquete por pantalla.
- Las dependencias apuntan hacia adentro: `presentation → domain ← data`. El dominio es Kotlin puro.
- Room es la única fuente de verdad: las pantallas observan Room y la red solo lo actualiza.
- Cada pantalla tiene un ViewModel que expone un único `UiState` como `StateFlow`, y un composable sin estado.
- Tests de arquitectura con Konsist hacen cumplir las capas, los subpaquetes y los nombres.

Los patrones de diseño que se usan, y por qué, están en [`docs/design-patterns.md`](docs/design-patterns.md).

## Librerías

| Para qué | Librería |
|---|---|
| UI | Jetpack Compose, Material 3, material3-adaptive (lista y detalle), Navigation Compose |
| Inyección de dependencias | Hilt |
| Red | Retrofit, OkHttp, kotlinx.serialization |
| Persistencia | Room |
| Imágenes | Coil |
| Asincronía | Coroutines y Flow |
| Tests | JUnit 4, Turbine, Robolectric, Compose UI Test, Roborazzi y ATF, MockWebServer, Konsist |
| Calidad | detekt con reglas de Compose, Android lint, Kover |

## Decisiones

- **Precios en pesos.** FakeStore da precios en dólares. Se convierten con la cotización más baja para comprar
  dólares en comparadolar.ar, filtrada como en su sitio (sin cotizaciones viejas, de cambio lento o de su lista
  negra) y sin valores a más de 15 % de la mediana.
- **Cotización de referencia.** Si nunca se pudo obtener una cotización, los precios usan ARS 1650 por dólar, y la
  app lo avisa. Ese valor está detrás de una interfaz, para poder configurarlo en remoto más adelante.
- **Dinero exacto.** Los montos son `BigDecimal` en el dominio y en Room; se redondean a dos decimales solo al
  mostrarlos.
- **Lista y detalle.** En pantallas anchas el detalle se muestra al lado de la lista (el layout canónico de
  Material); en teléfonos, el detalle ocupa la pantalla.
- **Una sola base de datos** en el módulo de la app; cada feature la ve a través de su propia interfaz.

Las decisiones con su fecha y su razón están en el Brain del proyecto (`.mobiai/brain/`). Cómo se usó la IA para
construir el proyecto está en [`AI-LOG.md`](AI-LOG.md).
