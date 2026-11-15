# Checklist de publicacion 1.0.0

## Alcance actual

Minecraft 26.3.0, NeoForge 26.3.0.103 y Java 25; confirmar versiones en
`gradle.properties`. Esta lista se completa para cada candidata y su commit/JAR
exactos. Las evidencias antiguas del final no validan automaticamente la candidata
actual. `check` y GameTests no sustituyen la matriz manual ni una instalacion real.

## Automatizacion

- [ ] Ejecutar `clean releaseCheck` para la candidata; conservar recuento actual y registros.
- [ ] Repetir la compilacion limpia y comparar hashes si se certifica reproducibilidad.
- [ ] Ejecutar `./gradlew runServer` con la candidata y confirmar `Done` sin errores del mod.
- [ ] Comprobar que `build/libs/trading_cells-1.0.0.jar` es el unico artefacto publicable.
- [ ] Confirmar CI del commit definitivo: compilacion y GameTests en Ubuntu, portabilidad en Windows.
- [ ] Registrar prueba manual en macOS si se declara soporte verificado; la CI actual no tiene ese job.
- [ ] Instalar ese JAR en una instancia limpia, no el classpath de desarrollo.

## Cliente y graficos

- [ ] Abrir OpenGL con REI y sin REI; confirmar `Using graphics backend OpenGL`.
- [ ] Abrir Vulkan con REI y sin REI; confirmar `Using graphics backend Vulkan` y no un fallback.
- [ ] Comparar renderizadores, transparencias, glint, scissor, desplegables y tooltips.
- [ ] Revisar ingles y espanol con escalas GUI 2, 3 y 4 en `1424x855` y `1920x1080`.
- [ ] Abrir cada pantalla y categoria REI; probar nombres largos procedentes de mods.

## Funcionalidad

- [ ] Probar cada maquina activa, inactiva, sin entrada, bloqueada y con salidas llenas.
- [ ] Probar tolvas y tuberias por todas las caras, incluyendo objetos y XP liquido.
- [ ] Probar Trader y Autotrader en multijugador: descuentos, restock, reset, seleccion, XP e intercambio masivo de 2304 operaciones.
- [ ] Probar Granja de entidades: modelos vanilla/de mods, tiers, filtros, pausa, espada, botin, XP, mejoras de velocidad y cantidad y salidas bloqueadas.
- [ ] Probar Granja de interacciones: canales ITEM/TOOL independientes, cantidades, desgaste, Toque de Granjero, pausa, mejoras y pendientes tras reinicio.
- [ ] Provocar una excepcion de interaccion: diagnostico bloqueado, causa en registro sin spam, ningun consumo y funcionamiento del otro canal.
- [ ] Probar pedestal de criaturas, su representacion, colocacion y recuperacion de datos.
- [ ] Probar Decapitacion I-VI y niveles de comandos: mundo, granjas, herreria y cabezas externas.
- [ ] Probar Almacen y Sintetizador de materia (`arcane_infuser`): limites de nivel, `Integer.MAX_VALUE`, fluido y salida ocupada sin perdida de XP.
- [ ] Probar bloqueo de receta y modos XP del sintetizador, posiciones de ingredientes y recarga de datapacks con receta bloqueada ausente.
- [ ] Probar jeringa, recarga, extraccion I-IV, viales, estabilizacion, recipientes devueltos, nucleos y modelos sin perdida de datos.
- [ ] Probar Mesa de esencias y Generador de criaturas: XP I-IV, huevo como ingrediente, blacklist, huevos registrados/fallback y automatizacion.
- [ ] Probar estacion de tormentas, condensador de 256 cargas, recarga/descarga de porra y soldador, Irrompible, Reparacion y transformaciones no letales/letales.
- [ ] Probar Toque de Seda II en Sintetizador y yunque, los diez bloques y las tres clases de herramienta documentadas.
- [ ] Confirmar que cada bloque especial solo obtiene velocidad eficiente con su herramienta correcta y Toque de Seda II.
- [ ] Romper y recolocar generador, generador de desafio, arca, tarta parcial y bloques sospechosos comprobando sus datos.
- [ ] Extraer huevo de un generador colocado con Shift + clic derecho: mano ocupada, huevo centrado sobre el bloque, sin conversion al usar el bloque en el aire; conservar equipo, efectos, pasajeros y montura.
- [ ] Cancelar o provocar fallo de aparicion del huevo: restaurar NBT completo y preview del generador, sin perdida ni duplicacion; reintento posterior correcto.
- [ ] Completar una prueba normal y una ominosa con uno y varios jugadores; verificar recompensas, suspension por distancia, criaturas fugadas, salida/reentrada y bloqueo de reinicio por redstone.
- [ ] Reabrir una misma arca normal y ominosa varias veces con el mismo jugador, comprobar que no guarda UUID y revisar el nombre localizado del objeto ominoso.
- [ ] Verificar que arena y grava sospechosas conservan contenido pero reinician el progreso de cepillado.
- [ ] Probar recarga de datapacks y fallback de profesiones, POI, cultivos, tiers, criaturas y botin dinamicos.
- [ ] Probar descriptor de granja valido, invalido, sobrescrito por prioridad, con tags y recuperacion vanilla global.
- [ ] Probar Fortuna 0, 3, 7 y 255 en fruto y semilla de trigo, remolacha, plantorcha y planta odre.
- [ ] Probar REI, More Villagers y al menos un mod que amplie cada catalogo relevante.
- [ ] Probar con Jade y sin Jade: datos de maquinas, entidad del generador y arranque de cliente/servidor sin dependencia obligatoria.

## Persistencia

- [ ] Abrir una copia de un mundo existente.
- [ ] Romper y recolocar todas las maquinas conservando inventario, entidad, ofertas, XP, filtros, progreso y bloque pendiente.
- [ ] Descargar y recargar chunks durante procesos activos y bloqueados.
- [ ] Comparar NBT antes y despues y conservar la copia de seguridad original sin abrir.

## Publicacion

- [ ] Revisar `README.md`, `CHANGELOG.md`, configuracion y plantilla de CurseForge contra la candidata actual.
- [ ] Completar imagenes, enlace de soporte y permiso de modpacks en la plantilla.
- [ ] Verificar recetas, traducciones, modelos y pestañas creativas en la instancia limpia.
- [ ] Archivar registros de la matriz manual y las mediciones aceptadas junto a la version.

## Evidencias de la candidata

Registrar aqui las comprobaciones del commit/JAR a publicar. Cada fila debe
identificar tambien cambios locales cuando no corresponda a un commit limpio.
Las ejecuciones de desarrollo no certifican por si solas el JAR final.

| Fecha | Commit/JAR y cambios locales | Prueba | Resultado | Registro |
| --- | --- | --- | --- | --- |
| 2026-11-15 | HEAD `8660f35` + cambios locales de auditoria (sin commit) | `clean releaseCheck` x3: dos ejecuciones con 184/184 GameTests y otra con 185/185; 68/68 pruebas Python, SHA-256 del JAR igual en las tres | Automatizacion local correcta; **no certifica publicacion** | SHA-256 `42186B20B50C238390E6886E84E58CA672C4E924570512342AA6CF57F3A11020`; logs de terminal local |
| Pendiente | Candidata por fijar | Matriz completa y JAR instalado | No certificada | Pendiente |

## Evidencias historicas

Cada fila debe incluir fecha, backend, mods, mundo o plantilla, resultado y un
enlace o ruta al registro. No se marca una combinacion como aprobada solo por
haber solicitado el backend: el log debe confirmar el backend efectivo.
Las cifras y hashes siguientes pertenecen a versiones anteriores, no a 26.3.

| Fecha | Prueba/backend | Mods | Mundo/plantilla | Resultado | Registro |
| --- | --- | --- | --- | --- | --- |
| 2026-08-31 | `clean releaseCheck` x2 | Trading Cells GameTests | Mundo temporal | Aprobado; 26/26; JAR reproducible `14752C37...B3A103` | `docs/releases/1.0.0-validation.md` |
| 2026-08-31 | Arranque Vulkan y carga de recursos | REI, Jade, Trading Cells | `Test` | Backend Vulkan real; suelo de Slimes opaco; sin errores de recursos de Trading Cells | `run/vulkan/logs/latest.log` |
| 2026-08-31 | Menu de Granja de Piglins, Vulkan | REI, Jade, Trading Cells | `Test` | Aprobado; menu estable y sin NPE | `run/vulkan/logs/latest.log` |
| 2026-08-30 | `clean releaseCheck` x2 | Trading Cells GameTests | Mundo temporal | Aprobado; 23/23 y JAR reproducible | `docs/releases/1.0.0-validation.md` |
| 2026-08-30 | Arranque cliente OpenGL | REI, Jade, Trading Cells | Cliente de desarrollo | Menu principal; registros cliente cargados | `docs/releases/1.0.0-validation.md` |
| 2026-08-29 | `clean releaseCheck` x2 | Trading Cells GameTests | Mundo temporal | Aprobado; 19/19 y JAR reproducible | `docs/releases/1.0.0-validation.md` |
| 2026-08-25 | `clean releaseCheck` x2 | Trading Cells GameTests | Mundo temporal | Aprobado; 17/17 y JAR reproducible | `docs/releases/1.0.0-validation.md` |
| 2026-08-25 | Servidor dedicado | Trading Cells | `run-server/world` | Alcanza `Done (0.270s)` | `docs/releases/1.0.0-validation.md` |
| 2026-08-25 | Smoke RCON, 1.024 inactivas | Trading Cells | `idle-machines` | Aprobado; cierre controlado | `build/performance/release-1.0.0-idle-smoke` |