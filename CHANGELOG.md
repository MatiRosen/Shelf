# Changelog

Los cambios de cada versión de Shelf que se notan al usar la app. El formato sigue
[Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y las versiones siguen
[versionado semántico](https://semver.org/lang/es/).

## [1.0.0] - 2026-12-14

Primera versión: catálogo y carrito.

### Agregado

- Catálogo de productos de FakeStore con foto, título y precio en pesos argentinos. Los precios se convierten con la
  mejor cotización del día para comprar dólares según comparadolar.ar.
- Búsqueda por título mientras se escribe, filtro por categoría y orden por nombre o por precio. El catálogo se carga
  de a páginas.
- Detalle del producto con foto, precio, categoría, valoración y descripción. En tablets y en horizontal se ve al lado
  de la lista.
- Carrito: se agrega desde la tarjeta del producto o desde su detalle, hasta 99 unidades por producto. El botón de la
  barra superior muestra cuántas unidades hay.
- Pantalla del carrito con el subtotal de cada línea, el total en pesos y la cotización con que se calculó. Se puede
  sacar de a una unidad, borrar un producto (con deshacer) o vaciar el carrito (con confirmación).
- Si FakeStore deja de vender un producto, el carrito lo marca como no disponible y lo deja fuera del total.
- Funciona sin conexión: guarda el catálogo, el carrito y la última cotización. Estados de carga, error con
  reintentar y vacío, y deslizar hacia abajo para actualizar.
- Modo oscuro según el del sistema, y la app en español e inglés.
- Accesibilidad: TalkBack nombra el producto en cada botón y sigue en el control que reemplaza al que se tocó; las
  pantallas se adaptan a tamaños de letra grandes.
- Diseño adaptable a teléfonos y tablets, en vertical y en horizontal.
- Ícono propio, también en la versión monocromática de los íconos temáticos de Android.

El botón Comprar todavía no compra: avisa que la compra llega en la próxima versión.

[1.0.0]: https://github.com/MatiRosen/Shelf/releases/tag/v1.0.0
