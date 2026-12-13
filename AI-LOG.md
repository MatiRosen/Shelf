# AI-LOG

Cómo usé inteligencia artificial para construir Shelf.

## Herramientas

- **Claude Code (Claude Opus 5.5)**, en la terminal: planificación, código, tests, revisión de PRs y documentación.
- **Skills de MobiAI**: brainstorming y planificación de features, TDD, verificación antes de dar algo por terminado y apertura de PRs.
- **Skills propias** (`.claude/skills/`): `/new-feature`, `/review-pr`, `/release`, `/ai-log` y `/journey`.
- **Hooks propios** (`.claude/hooks/`): bloquean commits y pushes fuera de git flow, corren los tests antes de abrir un PR y avisan cuando un import rompe las capas.
- **MobiAI Brain** (`.mobiai/brain/`): las decisiones con fecha y lo que aprendimos de las librerías, para que cada sesión nueva las respete.
- **Subagentes de Claude Code**: trabajo independiente en paralelo.

## Interacciones clave

| Tarea | Herramienta | Qué pedí | Qué hice con el resultado | Por qué |
|---|---|---|---|---|
| Automatizar las reglas del proyecto | Claude Code | Que las reglas de CLAUDE.md se chequeen solas: hooks para git flow y Conventional Commits, y skills para features, reviews y releases | Lo acepté, y después lo corregí: un review encontró formas de esquivar los hooks | Que las reglas no dependan de que Claude o yo nos acordemos de ellas en cada commit |
| Herramientas de calidad: Konsist, Robolectric, Hilt, detekt y Kover | Claude Code y la skill de planificación de MobiAI | Un plan paso a paso, y después ejecutarlo | Acepté el plan. Pregunté si convenía ejecutarlo con subagentes; me recomendó hacerlo en la misma sesión y lo acepté | Las tareas tocaban los mismos archivos de build y dependían una de otra: paralelizarlas daba conflictos sin ganar tiempo |
| Revisar los PRs | `/review-pr` en una sesión aparte | Revisar cada PR en una sesión que no escribió el código | Acepté los hallazgos y los arreglé antes de seguir | La sesión que escribe el código tiende a confirmar lo que hizo. La sesión aparte encontró agujeros en los hooks (PR #1) y cuatro huecos en las reglas de arquitectura y cobertura (PR #2) |
| Endurecer los hooks | Subagente de Claude Code | Arreglar los hallazgos del review del PR #1, con tests primero, mientras yo revisaba el PR #2 | Lo acepté después de que la sesión principal revisara el diff y probara 20 comandos de uso diario | Era trabajo independiente, en otra copia del repo. Además encontró agujeros que el review no había visto |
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

## Decisiones mías

- **Tests antes de cada PR, no después de cada tarea.** Compilar tarda, así que el chequeo completo corre antes de abrir cada PR.
- **Precios en pesos con el tipo de cambio del día.** FakeStore da los precios en dólares, y mostrarlos con signo de peso sería incorrecto. Uso la cotización más baja para comprar dólares en comparadolar.ar, descartando cotizaciones viejas o muy alejadas de la mediana.
- **Un solo módulo de Gradle, con las capas controladas por Konsist.** Con pocas features, los módulos suman archivos de build y syncs más lentos sin beneficio. Konsist da la misma garantía: si se rompe una regla de capas, falla el build.
- **Sin Firebase en la v1.0.** No hay backend que mande notificaciones, Remote Config solo lo vería quien tenga la consola, y Crashlytics pide un `google-services.json` en cada build. Crashlytics entra cuando la app tenga usuarios reales.
- **Firma del APK desde variables de entorno.** El keystore nunca entra al repo: GitHub lo recibe como secret. Sin las variables, el build local sigue andando y sale sin firmar.
- **Cache de Gradle `basic`.** El cache por defecto de setup-gradle es propietario y usarlo implica aceptar los términos de uso de Gradle. Elegí `basic`, que es MIT, aunque arranca de cero cuando cambia un archivo de build.

## Qué haría distinto

No mergear sin ver el resultado del review. El PR #1 lo mergeé creyendo que `/review-pr` ya se había corrido, y no fue así.

Lo que no delegaría en un proyecto así: el merge, y comprobar lo que la AI dice que hizo. Los tres primeros errores de arriba fueron afirmaciones de Claude que di por buenas sin chequearlas.
