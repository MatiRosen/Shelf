# AI-LOG

Cómo usé inteligencia artificial para construir Shelf.

## Herramientas

- **Claude Code (Claude Opus 5.5)**, en la terminal: planificación, código, tests, revisión de PRs, documentación y el
  ícono de la app. Claude lo dibujó como vector y lo acepté tal cual. Un script genera desde ese vector los íconos de
  Android 7.
- **Skills de MobiAI**: brainstorming y planificación de features, TDD, verificación antes de dar algo por terminado y apertura de PRs.
- **Skills propias** (`.claude/skills/`): `/new-feature`, `/review-pr`, `/release`, `/ai-log` y `/journey`.
- **Hooks propios** (`.claude/hooks/`): bloquean commits y pushes fuera de git flow, corren los tests antes de abrir un PR y avisan cuando un import rompe las capas.
- **MobiAI Brain** (`.mobiai/brain/`): las decisiones con fecha y lo que aprendimos de las librerías, para que cada sesión nueva las respete.
- **Subagentes de Claude Code**: trabajo independiente en paralelo.
- **Skill de grilling** (`mattpocock-skills:grilling`): antes de planificar, Claude me interroga por rondas y da su recomendación en cada pregunta. Las decisiones las tomo yo.
- **Skill `android-profiler` y adb**: medir frames y trazas de Perfetto en un celular real.

## Interacciones clave

| Tarea | Herramienta | Qué pedí | Qué hice con el resultado | Por qué |
|---|---|---|---|---|
| Automatizar las reglas del proyecto | Claude Code | Que las reglas de CLAUDE.md se chequeen solas: hooks para git flow y Conventional Commits, y skills para features, reviews y releases | Lo acepté, y después lo corregí: un review encontró formas de esquivar los hooks | Que las reglas no dependan de que Claude o yo nos acordemos de ellas en cada commit |
| Diseñar el catálogo | Skill de grilling | Que Claude me interrogue en rondas sobre el alcance y el diseño, con su recomendación en cada pregunta | Acepté la mayoría y cambié tres: el detalle entra en la v1.0, los montos sin serializer propio y una cotización de referencia de $1650 | Las decisiones las quería tomar yo, y que quede registrado cuáles fueron mías |
| Revisar los PRs | `/review-pr` en una sesión aparte | Revisar cada PR en una sesión que no escribió el código | Acepté los hallazgos y los arreglé antes de seguir | La sesión que escribe el código tiende a confirmar lo que hizo. La sesión aparte encontró agujeros en los hooks (PR #1) y cuatro huecos en las reglas de arquitectura y cobertura (PR #2) |
| La grilla se veía trabada al cambiar de categoría | Claude Code con adb y Perfetto | Le pregunté si era porque estaba instalado el build de debug | Acepté el diagnóstico y activamos R8, que el release no tenía: el frame más lento al cambiar de categoría pasó de 81–105 ms en debug a 27–28 ms en release con R8 | Lo que vi era real, pero venía del build y no del código. Sin medir los tres builds habría optimizado la grilla sin motivo |
| Protección de ramas en GitHub | Claude Code | Claude propuso exigir un PR para mergear a `main` y `develop` | Primero la descarté. Después, con el CI andando, activé un ruleset: PR obligatorio, solo merge commit, CI en verde, sin force push ni borrado | Al principio me alcanzaba con el hook, porque solo yo pusheo. Lo cambié porque el hook solo frena lo que corre Claude en mi máquina, y el ruleset además impide mergear con el CI en rojo |

## Cuando la AI se equivocó

**El guard de git flow tenía agujeros.** Claude escribió el hook que bloquea los pushes a `main` y `develop`, con 53 tests. Mergeé ese PR creyendo que ya había pasado por `/review-pr`, pero no se había corrido. En un review posterior, pasaban sin bloqueo:
- `git push -u origin HEAD` estando en `develop`;
- `git commit -am` con un asunto fuera de Conventional Commits;
- un `--tags` en cualquier parte de la línea;
- comandos dentro de `$(...)`.

Como el repo todavía no tenía protección de ramas, el hook era la única barrera. Lo arreglamos en el PR #3, con un test que fallaba antes de cada arreglo, y pasamos de 53 a 76 tests. Aprendí que muchos tests no alcanzan: cubrían los casos que se le ocurrieron a Claude, no los que buscan romper el hook.

**El test de arquitectura no hacía lo que Claude dijo.** Claude me explicó que, a diferencia del hook, el test de Konsist detectaba los nombres completos usados sin import, como `android.os.SystemClock` escrito entero en `domain`. El test que escribió miraba solo los imports. Lo encontró `/review-pr`, y lo confirmé con un archivo de prueba en `domain` que pasaba el test. Ahora el test lee también los nombres completos. Un segundo review encontró el mismo hueco dentro de los templates de string, y también se cerró. Aprendí que cuando la AI dice qué hace un test, lo verifico con un caso que debería fallar. Un test que nunca vi fallar no prueba nada.

**Kover excluía código nuestro.** El plan de Claude decía "si falta cobertura, agregá tests; no excluyas". Aun así, la configuración que escribió excluía los módulos de Hilt (`@dagger.Module`) con el comentario "código generado", y esos módulos los escribimos nosotros. Lo encontró el segundo review del PR #2 y sacamos la exclusión. Aprendí a leer la configuración además del plan: el plan decía lo correcto y el código hacía otra cosa. Cada exclusión de cobertura se revisa una por una.

**Probé los scripts del CI en un entorno distinto al real.** Claude probó los scripts de `release.yml` en mi máquina con una opción de bash (`pipefail`) que en GitHub no estaba activada. Las pruebas pasaban, pero en GitHub un error en medio de un comando iba a mostrar un mensaje engañoso. Lo encontró un subagente revisor y ahora los workflows activan esa opción. Aprendí que una prueba local vale lo que se parezca al entorno real.

**Claude respondió mirando una copia vieja del repo.** Le pregunté qué reglas activar en el ruleset y me dijo que no exigiera el check de CI porque no había CI. Había mirado mi `develop` local, que no tenía los últimos merges: en GitHub el CI ya estaba mergeado (PR #5). Lo notó al revisar el ruleset, corrigió la recomendación y agregó el check por la API. Aprendí que antes de preguntar por el estado del repo hay que traer los cambios de GitHub.

**La cotización del dólar iba a salir mal.** La primera versión de la política de comparadolar.ar excluía a Brubank, que el sitio no excluye, y no descartaba las cotizaciones viejas. Lo encontramos comparando contra el código fuente del sitio y la respuesta real de la API: ese día Banco Supervielle tenía una cotización vieja de $1575,50 y habría sido la elegida, en vez de Balanz a $1641. Ahora un test fija ese caso con la respuesta real. Aprendí a verificar las reglas de un servicio externo contra su fuente, no contra lo que la AI recuerda de él.

**El horizontal no mostraba ni un producto, y estaba en las capturas.** En un celular en horizontal, la lista al lado del detalle medía unos 320 dp: la grilla quedaba en una columna y cada tarjeta era más alta que la pantalla. La captura de referencia ya lo mostraba, y Claude había dicho que revisó las 27 imágenes a ojo. Lo noté yo usando la app. Aprendí que revisar una captura no es solo ver que nada se rompió: hay que preguntarse si la pantalla se puede usar.

**El plan traía tests que no aguantaron la primera corrida.** El plan tenía el código completo de cada test, y varios suponían cosas falsas sobre Compose, como que un nodo debajo del borde de la pantalla "se ve". Los encontró el TDD: cada test se corrió y falló antes de escribir el código. Aprendí que un plan con código completo sigue siendo una hipótesis hasta que corre.

**Las mediciones con 10.000 productos se hicieron en debug.** Sirvieron para comparar antes y después, pero los números absolutos eran los de un build de debug, que en mi celular es el doble de lento que el release. Me di cuenta porque la grilla se veía trabada, y recién ahí medimos los tres builds.

**El arreglo de los errores de Room quedó a medias.** El primer review encontró que una escritura de Room que fallaba durante el refresh cerraba la app. Claude lo arregló para los productos y el PR decía que ya no pasaba, pero guardar la cotización del dólar seguía sin atrapar el error: con el disco lleno cancelaba el refresh y cerraba la app. Lo encontró un segundo `/review-pr` en otra sesión, y se arregló con un test que fallaba antes. Aprendí que un arreglo se busca en todos los lugares que hacen lo mismo, no solo donde apareció.

**El plan ponía el botón del carrito al lado del precio.** En la tarjeta del catálogo, el botón de 48 dp dejaba tan poco lugar que un precio largo se cortaba en el medio del número ("ARS 180,427.9" / "5"). Además, el aviso de productos no disponibles compartía el badge con la cantidad y se salía de la pantalla. Lo vio Claude en las capturas. El primer test que escribió para el precio pasaba igual, porque Robolectric mide el texto más angosto que un celular. Con la fuente real falló, y recién ahí lo arreglamos: el aviso pasó a tener su propio badge, y Claude puso el botón sobre la foto, cosa que después descarté (ver "Decisiones mías"). Aprendí que un test que mide texto tiene que usar la fuente real.

**El carrito pasó 359 tests, las capturas y la prueba en dos emuladores, y tenía dos bugs.** Los encontró `/review-pr`, corrido con dos subagentes que leyeron el código sin ver las conclusiones de Claude:
- entre 600 y 687 dp de ancho (un celular chico en horizontal, una tablet con pantalla dividida), el botón `+` de cada línea quedaba con ancho cero, porque el panel del resumen medía siempre 360 dp;
- dos toques rápidos en "atrás" sacaban también el catálogo y dejaban la pantalla vacía.

Los tests probaban los tamaños que se nos ocurrieron (un celular, el horizontal de 915 dp, la tablet de 1280 dp), no el borde del breakpoint. Cada arreglo empezó con un test que fallaba con el código viejo. El mismo review encontró tests que seguían en verde si se borraba el código que probaban, como la transacción del DAO; ahora fallan. Aprendí a probar cada layout adaptable justo en el borde de su breakpoint.

**Dos arreglos que los tests daban por buenos.** Le pedí a Claude que sacara la animación al volver del carrito. Sacó la de la navegación, y su test pasaba porque tocaba la flecha de arriba. Yo volvía con el gesto, que usa otras animaciones, y la pantalla se seguía achicando. Con el badge del carrito pasó lo mismo: el test medía el badge sin el recorte del botón, y en pantalla el "99+" se veía "99". Los dos tests pasaban porque no medían lo que yo veía. Y el arreglo del badge tampoco alcanzaba: un segundo `/review-pr` encontró que con la letra al 130% el "99+" se salía de la pantalla, porque el test nuevo medía solo con la letra normal. Aprendí que el test tiene que usar el mismo camino que la persona, medir lo que se ve y probar también con letra grande.

**El primer arreglo de TalkBack pasaba los tests y no andaba.** Al tocar "Agregar", el botón se reemplaza por `− 1 +`
y TalkBack perdía su lugar. El primer arreglo de Claude le daba el foco al `+`, y el test comprobaba justamente eso. En
el emulador con TalkBack anduvo una vez, y al repetirlo el lector se quedaba en el título o se iba a la flecha de atrás.
Claude encontró la causa en el código de Compose: le avisa a TalkBack solo de los nodos que ya estaban en su última
foto de la pantalla, que toma cada 100 ms. Ahora el foco se pide 250 ms después, y el test revisa el evento que recibe
TalkBack: sin la espera, falla. Aprendí que en accesibilidad hay que probar lo que le llega al lector de pantalla, no el
estado de la UI.

## Decisiones mías

- **Tests antes de cada PR, no después de cada tarea.** Compilar tarda, así que el chequeo completo corre antes de abrir cada PR.
- **Precios en pesos con el tipo de cambio del día.** FakeStore da los precios en dólares, y mostrarlos con signo de peso sería incorrecto. Uso la cotización más baja para comprar dólares en comparadolar.ar, descartando cotizaciones viejas o muy alejadas de la mediana.
- **Un solo módulo de Gradle, con las capas controladas por Konsist.** Con pocas features, los módulos suman archivos de build y syncs más lentos sin beneficio. Konsist da la misma garantía: si se rompe una regla de capas, falla el build.
- **Sin Firebase en la v1.0.** No hay backend que mande notificaciones, Remote Config solo lo vería quien tenga la consola, y Crashlytics pide un `google-services.json` en cada build. Crashlytics entra cuando la app tenga usuarios reales.
- **Firma del APK desde variables de entorno.** El keystore nunca entra al repo: GitHub lo recibe como secret. Sin las variables, el build local sigue andando y sale sin firmar.
- **El detalle del producto entra en la v1.0.** Claude recomendaba dejarlo afuera. Lo sumé porque le da lugar a la descripción completa y a la valoración.
- **Una cotización de referencia de $1650 cuando nunca se pudo obtener una real.** Claude proponía mostrar "precio no disponible". Preferí que el catálogo siempre muestre un precio en pesos, y avisar que es de referencia.
- **Montos exactos sin parseo propio.** Claude propuso primero un serializer de `BigDecimal`. Elegí convertir una sola vez en el mapper, que da aritmética exacta sin código de parseo nuestro.
- **Que nada trabe el hilo principal, aunque haya 10.000 productos.** La primera versión filtraba y ordenaba en memoria unos 20 productos. Ahora la búsqueda, el filtro y el orden corren en SQL, la lista se carga por páginas y la búsqueda espera 300 ms de pausa al tipear.
- **Lista y detalle lado a lado, solo donde entran.** Elegí el layout list-detail de Material porque un detalle a pantalla completa desperdicia una tablet. En un celular en horizontal no entraba ni una tarjeta, así que una ventana de menos de 480 dp de alto muestra un panel por vez, y el detalle pone la foto al lado del texto.
- **Cache de Gradle `basic`.** El cache por defecto de setup-gradle es propietario y usarlo implica aceptar los términos de uso de Gradle. Elegí `basic`, que es MIT, aunque arranca de cero cuando cambia un archivo de build.
- **El control del carrito va debajo del precio, no sobre la foto.** Claude lo había puesto en la esquina de la foto. Lo descarté al probar la app: con una foto de fondo oscuro se perdería. La tarjeta tiene ahora una fila debajo del precio con "Agregar", que pasa a ser `− 2 +` cuando el producto ya está en el carrito.
- **El total del carrito siempre en el mismo lugar.** El resumen ponía el total al lado del rótulo o debajo, según el ancho. Pedí rediseñarlo para que se lea igual en cualquier pantalla.
- **Dos hallazgos menores del review del carrito entran en la v1.0.** TalkBack perdía su lugar al agregar un producto,
  y el carrito volvía a consultar los productos con cada cambio de cantidad. Los metí en la v1.0 porque son lo primero
  que vería alguien que revise el código a nivel técnico. Los otros dos quedaron como issues para la 1.1 (#9 y #10).

## Qué haría distinto

No mergear sin ver el resultado del review. El PR #1 lo mergeé creyendo que `/review-pr` ya se había corrido, y no fue así.

Revisaría con más desconfianza las partes del plan que dependen del comportamiento de una librería, como los tests de Compose y la accesibilidad: fueron las que más se desviaron al ejecutarlo. Y mediría el rendimiento en un build release desde el primer día.

Lo que no delegaría en un proyecto así: el merge, y comprobar lo que la AI dice que hizo. Los tres primeros errores de arriba fueron afirmaciones de Claude que di por buenas sin chequearlas.
