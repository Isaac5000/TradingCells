# Medicion de rendimiento

## Plan de salidas de interacciones

`runGameTestServer` con `JAVA_TOOL_OPTIONS=-Dtrading_cells.benchmarkOutputPlan=true`
activa la comparacion del algoritmo anterior y actual en
`interaction_output_plan_equivalence`. Emite `OUTPUT_PLAN` para inventario vacio,
lleno incompatible, espacio parcial insuficiente y pilas compatibles con espacio
(variantes 0-3). Usa 12 calentamientos, 31 rondas alternas y 4.096 llamadas por
ronda. Sin umbrales temporales en CI; no mide ciclos completos ni FPS/MSPT.
Retirar la variable tras medir. Evidencias en `docs/AUDIT_20261018.md`.

## Limpieza de interacciones

Medicion opcional dentro de `interaction_attempt_cleanup`: ejecutar
`runGameTestServer` con `JAVA_TOOL_OPTIONS=-Dtrading_cells.benchmarkInteractionCleanup=true`.
Compara dos resets anteriores con preparacion y limpieza separadas; 12 rondas
de calentamiento y 31 rondas alternas de 4.096 intentos. Imprime medianas como
`INTERACTION_CLEANUP`. No mide entidades, produccion completa ni FPS/MSPT.
La prueba funcional siempre se ejecuta; el cronometraje solo con esta propiedad.
Retirar la variable tras medir. Evidencia: `docs/AUDIT_20261018.md`.

## Fixtures visuales

`--ui-fixture interaction-farm` prepara dos granjas independientes, comprueba
pausa/reanudacion manual mediante el menu real, ausencia del control de redstone
y captura la cuadricula 9x3, trabajador con
uno/dos objetos y receta de 50.000 XP en REI. Usar los cuatro perfiles
OpenGL/Vulkan con/sin REI; no es una medicion comparativa de rendimiento.

`--ui-fixture machine-fixes` revisa 18 menus reales: cultivos/canteras,
las dos granjas, trueque de netherita, mesa, estabilizador, infusor, criaderos,
incubadoras, hierro, convertidor y trocadores de aldeanos. Comprueba las siete
cuadriculas 9x3, insercion de velocidad, siluetas vacias y clic del modo XP.
Abre 12 categorias tematicas cuando REI esta instalado y despues ejecuta
`interaction-farm`, incluidos mecanismo y bandejas. Capturas `fixes-<id>-empty.png`,
`fixes-<id>-control.png` y `fixes-rei-<categoria>.png` en cada copia desechable.

`--ui-fixture item-textures` muestra cuatro capturadores, fragmento con su capa
electrica y las 25 mejoras usando los modelos reales. Guarda dos capturas para
comprobar animacion. `--ui-fixture pipe-hands` muestra tuberias en ambas manos,
en tercera persona cercana; `--main-arm left|right` intercambia el brazo principal.
Ambas usan copia de plantilla y `--open-block` para preparar el inventario, sin
abrir un contenedor real ni modificar el mundo original.

Estas herramientas son exclusivamente de desarrollo y no entran en el JAR publicado.
Cada resultado conserva mundo, configuracion, commit, JVM, backend y duracion para
poder repetir la comparacion.

Para comprobaciones visuales, `run_client_benchmark.py` admite `--ui-fixture pipe`,
`--ui-fixture rules` o `--ui-fixture crafting` junto con `--open-block`, una plantilla y un mundo
quick-play. Instala el escenario solo en la copia desechable, prueba guardado y
reapertura del editor o recogida/deposito/fabricacion desde la pantalla y captura
el resultado. `--language es_es` permite comprobar traducciones. Estas ejecuciones
quedan marcadas en los metadatos y no son referencias de rendimiento comparables.
`rules` tambien prueba NBT parcial, inversion, copia fantasma de coordenadas sin
consumir el marcador, persistencia y autocompletado real de subcanales desde el servidor.
`interactions` reproduce arrastre vanilla de una pila de 64 mejoras, clics sin
cambio, retirada seguida de otro clic y Shift; comprueba que letras/atajos se
escriben en los campos principales y de reglas sin cerrar ni manipular inventarios.
`caps` situa una conexion de extraccion junto al Almacen de XP transparente para
comprobar su tapa desde una camara interior. Ambas fixtures usan copias desechables.
`materials` captura dos fotogramas del inventario; `connections` instala en la
copia desechable cinco mallas con codos, T, cruces y brazos verticales y captura
la escena desde `--camera`, sin abrir una pantalla. Tambien conserva una segunda
captura para comprobar la animacion. Nunca modifica el mundo original.
`materials` incluye las tres familias completas de mejoras y ambos terminales.
`terminals` coloca los dos terminales orientados hacia el sur para comprobar sus
paneles superiores, laterales y carcasa opaca desde una camara oblicua, sin abrir un menu.
`simulation` comprueba el menu de la granja general y muestra sus diez mejoras
y varios modulos con criaturas. Tambien contrasta las 13 entradas de creativo
con REI y rechaza las granjas antiguas; requiere REI. `essences` comprueba la mesa
de sintesis, retirada con Shift y requisitos insuficientes de alto nivel. Ambas
reinician el bloque de ensayo en la copia para no heredar salidas ni pausas.
`simulation-models` coloca seis granjas con creeper, vaca, warden, ghast, bacalao
y dragon, ademas de sus modulos en la barra; comprueba que hay renderizadores y
que un tipo inexistente conserva la base vacia. Espera la sincronizacion del
inventario antes de validar los datos y no abre un menu.
La escena de modelos tambien coloca la mesa de esencias y permite inspeccionar
sus marcos y tableros negros/azules junto a los pedestales negros/azules. `--main-arm left` o
`--main-arm right` comprueba la mano elegida; `simulation-models-offhand` sostiene
el modulo en la mano secundaria sin sustituir el render nativo de los items.
`simulation-models-thirdperson` usa la camara frontal de tercera persona y FOV 45
para comprobar de cerca el apoyo del modulo. La primera persona no dibuja una
mano adicional. Las escenas de modelos conservan dos capturas de animacion.
Para menus, colocar la camara a menos de ocho bloques del bloque abierto;
una camara mas lejana cierra el menu por la validacion nativa de distancia.

`tooltips` abre el inventario creativo y comprueba todos los items registrados
del mod con informacion normal/avanzada, nombres traducidos y tooltips de REI
si esta instalado. Verifica eliminacion del titulo del tab, pie unico del mod,
conservacion de nombres/descripciones personalizados e imagenes, y aislamiento
de items vanilla. Comprueba ademas el nombre de Toque de Granjero, explicacion
plegada/desplegada y colores del aviso compartido con generadores: Shift cian,
resto gris claro. Captura un tooltip real sobre la granja en la barra rapida.
Requiere `--open-block` para preparar la fixture, aunque no abre ese bloque.
Los cambios de inventario y modo creativo se limitan a la copia de ensayo.
`infusion-models` coloca el infusor en sus cuatro orientaciones y lo sostiene
en la mano para revisar la piedra del End de su base. La fixture `infusion`
esta en desarrollo: comprueba el tooltip nativo del resultado de Toque de Seda
II, lo retira con Shift y pasa a la receta fantasma; actualmente falta resolver
la comprobacion posterior de XP. No usarla como evidencia aprobada.
`crafting` comprueba tambien Shift doble clic con un item en el cursor, dos
pilas iguales y una variante con nombre que debe permanecer en el inventario.

Requieren Python 3.11 o posterior y un JDK 25 accesible mediante `JAVA_HOME` o
`PATH`. En los ejemplos, `python` representa ese interprete; en sistemas donde
corresponda puede llamarse `python3`. Las rutas usan la sintaxis portable que
aceptan los tres sistemas.

## Pruebas puras

Insertador de inventario:

```text
python tools/performance/run_java_benchmark.py output-inserter
```

Tooltips de encantamientos por encima del limite vanilla:

```text
python tools/performance/run_java_benchmark.py high-level-tooltip
```

Hipotesis de cache del Autotrader:

```text
python tools/performance/run_java_benchmark.py autotrader-readiness
```

La ultima prueba conserva un umbral estructural del 10 %. Actualmente lo incumple
y documenta una optimizacion descartada; no hay una cache equivalente en produccion.

## Servidor

La prueba `logistics_listing_metadata_equivalence` verifica listados de 27, 216
y 4096 ranuras con variantes de componentes, cantidades distintas y huecos.
Para medir ademas la ruta anterior frente a la actual, ejecutar
`runGameTestServer` con la propiedad JVM `-Dtrading_cells.benchmarkListings=true`
(puede pasarse mediante `JAVA_TOOL_OPTIONS`, conservando su valor anterior).
Imprime `LISTING_PROBE`: doce calentamientos y 31 rondas alternadas por caso.
No activar para verificaciones ordinarias: los tiempos no son aserciones de CI
ni estimaciones de FPS. Referencia y resultados: `docs/AUDIT_20261018.md`.

```text
python tools/performance/run_server_benchmark.py --scenario idle-machines --runs 3 --warmup-seconds 15 --measure-seconds 30
```

Las cargas simples viven en archivos `.txt`. Los escenarios activos, bloqueados,
automatizados, de granjas y de 2.304 intercambios requieren una plantilla ya preparada:

```text
python tools/performance/prepare_template_manifest.py <plantilla> --category server --scenario active-machines --notes "256 maquinas activas con entradas y salidas preparadas"
python tools/performance/run_server_benchmark.py --scenario active-machines --template-directory <plantilla> --setup-command "forceload add -256 -256 -160 -160" --runs 3 --warmup-seconds 15 --measure-seconds 30
```

`--setup-command` se ejecuta por RCON despues de alcanzar `Done` y antes del
calentamiento. Puede repetirse para cargar chunks, fijar reglas u otra
preparacion reproducible; una respuesta de error de Minecraft cancela la
medicion en vez de producir resultados incompletos.

Cada ejecucion produce JFR, perfil de ticks, registro, `runs.csv`,
`summary.csv`, `metadata.txt` y `metadata.json`.
El manifiesto fija la version, el escenario y la carga esperada. La huella SHA-256
del directorio completo impide comparar por accidente dos mundos diferentes.

Resumen textual adicional de cualquier grabacion:

```text
python tools/performance/summarize_jfr.py <grabacion.jfr>
```

Comparacion:

```text
python tools/performance/compare_results.py <baseline> <candidate> --risk structural
```

Los cambios locales usan `--risk local` y un umbral predeterminado del 3 %.
Los estructurales exigen un 10 %. Una regresion primaria superior al 1 % rechaza
el cambio. Para campanas con presupuesto estricto de memoria, fijar antes
del ensayo `--no-allocation-regression`: exige el campo
`allocation_bytes_per_second` en ambas series y rechaza cualquier aumento
de su mediana, incluso con mejora primaria suficiente. No modifica los
umbrales MSPT ni la politica por defecto; mide tasa de asignacion, no RAM
residente ni bytes retenidos.

El comparador exige al menos cinco replicas para riesgo local y tres para
estructural. Rechaza listas incompletas o duplicadas, ausencia de metricas
primarias, valores no finitos/negativos, ceros en metricas primarias y
diferencias en los conjuntos de metricas. El medidor exige la herramienta
JDK jfr, muestras de tick positivas y validas, media y p99 positivos y
campos numericos finitos de CPU y asignacion. Cero CPU/asignacion real
sigue permitido; la ausencia de esos campos no equivale a cero. Comprueba versiones, escenario, plantilla, numero de replicas,
duraciones, comandos de preparacion, JAVA_HOME registrado, sistema
operativo y procesador registrado. JAVA_HOME vacio no identifica el JDK
real: estos campos no sustituyen la comprobacion del runtime y de las
opciones JVM efectivamente utilizadas. No se comparan resultados de
distintas cargas ni se fuerza la admision de metadatos historicos incompletos.

## Cliente

Ejemplo reproducible con mundo y camara fijos:

```text
python tools/performance/prepare_template_manifest.py <plantilla> --category client --scenario visible-machines --notes "64 maquinas visibles desde la camara indicada"
python tools/performance/run_client_benchmark.py --backend vulkan --scenario visible-machines --runs 3 --warmup-seconds 15 --measure-seconds 30 --width 1920 --height 1080 --template-directory <plantilla> --quick-play-world world --camera 3.5 82 -6 0 30 --without-rei
```

Opciones relevantes:

- `--backend opengl|vulkan`: exige que el registro confirme el backend efectivo.
- `--without-rei`: retira REI de esa ejecucion.
- `--without-trading-cells`: crea un control vanilla con el mismo grabador.
- `--camera X Y Z YAW PITCH`: fija posicion y orientacion cada fotograma.
- `--open-block X Y Z`: pulsa una vez el bloque cargado y exige que quede abierto
  el menu del Controlador durante toda la medicion.
- `--template-directory`: clona el mismo mundo antes de cada repeticion.
- `--graphics-adapter TEXTO`: registra manualmente la GPU; puede repetirse y evita
  depender de una utilidad concreta del sistema operativo.

Todos los escenarios de cliente exigen una plantilla con manifiesto. La posicion
de camara, resolucion, backend y presencia de REI tambien quedan registradas en
los metadatos. Baseline y candidato deben compartir la misma huella de plantilla.

Una matriz de estres puede prepararse desde maquinas configuradas de un mundo
real sin modificar el original. `--source` puede repetirse para alternar varios
tipos de maquina dentro de la matriz:

```text
python tools/performance/prepare_machine_matrix.py run/vulkan/saves/Test build/performance/templates/villager-machines --source -213 -59 -198 --source -213 -59 -197 --source -213 -59 -199 --source -213 -59 -200 --source -223 -59 -202 --source -213 -59 -202
```

Para crear matrices de las nuevas variantes a partir de una granja configurable
real, se puede repetir una fuente y asociar una sustitucion a cada copia. Se
conservan el aldeano y la espada de la fuente, mientras el bloque obtiene su
familia y objetivo predeterminados de forma normal:

```text
python tools/performance/prepare_machine_matrix.py run/vulkan/saves/Test build/performance/templates/livestock-fish-405 --source -223 -59 -202 --target-block trading_cells:livestock_farm --source -223 -59 -202 --target-block trading_cells:fish_farm
```

El preparador arranca el servidor dedicado, clona los `BlockEntity` mediante
comandos de Minecraft y guarda un manifiesto de cliente. Inventarios, entidades,
herramientas y configuraciones proceden por tanto de maquinas reales.

Para matrices alejadas de los chunks de aparicion, el preparador fuerza primero
el area que contiene fuentes, staging y destino. El ejecutor de servidor tambien
debe recibir un `--setup-command "forceload add ..."`; respuestas como
`That position is not loaded` o `No blocks were cloned` invalidan la ejecucion.

Las dimensiones solicitadas se aplican tambien a la ventana efectiva y cada
pasada se rechaza si Minecraft informa otro tamaño. Esto evita mezclar una primera
ventana Vulkan maximizada con las repeticiones a resolucion fija.

El JFR empieza despues del calentamiento y termina antes de escribir resultados.
Los CSV incluyen tiempo de fotograma medio/p50/p95/p99, FPS, CPU, asignaciones,
memoria residente y trafico. La captura se realiza en un fotograma posterior para
que Vulkan complete la lectura del framebuffer.

Comparacion de rendimiento y capturas:

```text
python tools/performance/compare_client_results.py <baseline> <candidate>
```

Para el control con el mod presente/ausente:

```text
python tools/performance/compare_client_results.py <sin-mod> <con-mod> --stability-only --allow-mod-presence-difference
```

Por defecto las capturas del mismo backend deben ser identicas. Se pueden declarar
tolerancias explicitas con `--maximum-changed-pixels` y
`--maximum-channel-delta`; no hay una tolerancia oculta.

Las plantillas de logistica usan copias del mundo, sin modificar el original:

```text
python tools/performance/prepare_system_matrix.py run/vulkan/saves/Test build/performance/templates/logistics-1024-active --system logistics-1024-active
python tools/performance/prepare_system_matrix.py run/vulkan/saves/Test build/performance/templates/logistics-4096-idle --system logistics-4096-idle
python tools/performance/run_server_benchmark.py --scenario logistics-1024-active --template-directory build/performance/templates/logistics-1024-active --runs 3 --warmup-seconds 15 --measure-seconds 30
```

Hay cuatro escenarios: 1.024/4.096 tuberias y estado active/idle. La matriz
contiene tuberias universales, Almacen lleno, Infusor y terminal. Solo la
plantilla de medida fija sus chunks cargados; el mod no crea tickets.
Para cliente genera otra copia con `--category client`, conservando la huella
de esa copia durante todas las pasadas de ambos backends. `--open-block` abre
un menu de bloque real, sin depender de una clase concreta.
En servidor integrado el grabador posiciona al jugador y abre su MenuProvider
en el hilo del servidor. Es una preparacion de medida, no una prueba del clic
derecho ni de permisos; estos requieren sus propias pruebas funcionales.
El generador imprime su posicion. No ejecutes cargas de servidor y cliente
simultaneamente al medir.

## Matriz

`scenario-matrix.json` registra 1.024 maquinas inactivas, 256 activas, 256
bloqueadas, 256 granjas de las 21 familias en sus estados relevantes,
tolvas/tuberias, 2.304 intercambios, redes de 1.024 y 4.096 tuberias en reposo o
activas, 64 maquinas visibles, control vanilla y las cuatro combinaciones
OpenGL/Vulkan con/sin REI.

`visible-machines.txt` y `vanilla-control.txt` documentan escenas fijas. Las
plantillas con entidades, inventarios, descuentos o tuberias deben conservarse
fuera de Git y reutilizarse en baseline/candidato. Si una plantilla cambia, se
genera de nuevo su manifiesto y se inicia una pareja de mediciones nueva.

## Planificador de extracciones: refactor 2026-11-27

    python tools/performance/run_java_benchmark.py extraction-schedule --runs 5 --output-directory build/performance/extraction-schedule/20261127-refactor

El benchmark compila el ExtractionSchedule real de produccion y reproduce
la cola anterior con PriorityQueue. Cada carga de 1.024 y 4.096 entradas
ejecuta 256 ticks, hasta 64 extracciones por tick, cancelaciones y
reprogramaciones. Comprueba equivalencia mediante checksums, calienta
12 veces y alterna el orden de 31 rondas medidas por JVM.
Es una medicion aislada de CPU, no de MSPT ni de asignaciones de todo el mod.

## Admision de plantillas logisticas verificadas (2026-11-27)

El preparador acepta un mundo existente para copiar o el argumento "-" para
crear un mundo nuevo aislado. Se instala la mejora fisica diamond_pipe_upgrade
en Upgradenorth0 y se configura FillExperienceStorage en el infusor receptor.
Antes de generar el manifiesto, se comprueba la mejora, actividad real de la
transferencia (o ausencia de transferencia en idle), conservacion de XP con
los ticks congelados y recuento exacto de bloques colocados. El archivo
workload-verification.json contiene la evidencia. Los fallos no generan un
manifiesto admitido. Se reanuda el tick tras verificar.

Ejemplo de mundo nuevo:

    python tools/performance/prepare_system_matrix.py - build/performance/templates/logistics-1024-active-20261127-verified01 --system logistics-1024-active --origin 64 80 64

Pruebas sinteticas del contrato (no sustituyen la prueba con Minecraft):

    python -m unittest discover -s tools/performance -p test_prepare_system_matrix.py

Los escenarios antiguos sin evidencia de actividad no se consideran
equivalentes a los nuevos. La validacion de la plantilla es previa a su
medicion; una comparacion de rendimiento aun exige mismas huellas y
cargas, ejecuciones repetidas y ausencia de cambios simultaneos.

## Verificacion independiente posterior al benchmark logistico

El manifiesto verifica la admision de la plantilla. Tras una campania
completa, comprobar tambien la persistencia efectiva de cada replica:

    python tools/performance/verify_logistics_benchmark.py <resultados> --origin 64 80 64

El verificador usa el lector Anvil/NBT existente y comprueba exclusivamente
el Overworld, las posiciones de todas las tuberias de la matriz, tipos de
los dos extremos, modos explicitos, mejora fisica y saldos de experiencia.
Rechaza plantillas alteradas desde el inicio de la campania, replicas
incompletas, origen agotado, falta de actividad en active, actividad en idle,
perdidas y duplicaciones. La evidencia se escribe una sola vez en
saved-matrix-verification.json. No modifica ningun mundo.

La diferencia de XP corresponde a la ejecucion completa (arranque,
calentamiento, medicion y parada), no a la ventana JFR. El recuento NBT
de block entities verifica las posiciones esperadas, no una prueba
de topologias independientes o multiples proveedores.

Pruebas sinteticas del verificador:

    python -m unittest discover -s tools/performance -p test_verify_logistics_benchmark.py

Para una referencia estructural, usar tres replicas de 15 s de calentamiento
y 30 s de medida de la misma plantilla. No mezclar el piloto de una replica
con la campania de tres, ni afirmar mejoras respecto de una baseline
historica no conservada.

## Matriz de 256 generadores de combustible

Carga homogenea y controlada de una familia de maquinas, no sustituto de
una matriz mixta de granjas, trabajadores y salidas de items. Utiliza los
escenarios active-machines/blocked-machines con una plantilla especifica.
Cada generador comienza con 63 bloques de carbon, un bloque ya convertido
en 16000 ticks de combustion y un buffer inicial vacio (active) o lleno
(32000 FE, blocked). Se congela el tick al clonar 256 posiciones y se
reanuda antes del guardado. No hay receptores externos.

    python tools/performance/generator_matrix.py prepare build/performance/templates/generators-256-active --state active
    python tools/performance/generator_matrix.py prepare build/performance/templates/generators-256-blocked --state blocked
    python tools/performance/run_server_benchmark.py --scenario active-machines --template-directory build/performance/templates/generators-256-active --runs 3 --warmup-seconds 15 --measure-seconds 30 --output-directory build/performance/results/active-machines/generators-256
    python tools/performance/generator_matrix.py verify build/performance/results/active-machines/generators-256

Para blocked-machines usar la plantilla bloqueada y otro directorio de
resultados. El preparador no emite manifiesto si la inspeccion NBT de las
256 posiciones falla. El verificador compara cada generador, no solo las
sumas: conservacion de FE potencial (energia almacenada + combustible y
combustion restantes), avance positivo de todos los activos sin agotar
su margen, e invariancia completa del combustible y FE en los bloqueados.
La evidencia se escribe en generator-workload-verification.json y
saved-generator-verification.json. Las diferencias de FE corresponden a
la ejecucion completa, no a una tasa medida durante el JFR.

    python -m unittest discover -s tools/performance -p test_*.py

## Matriz de 256 canteras

Carga de produccion de items, con aldeano adulto sintetico valido,
pico de netherita sin encantamientos y mejora de velocidad de netherita.
Ciclo de 20 ticks. La variante bloqueada llena las 27 salidas con 64
bloques de adoquin cada una antes de clonar; se usan tres comandos
acotados para evitar el limite de paquetes RCON. Las posiciones se
clonan con ticks congelados. Se conserva el intento fallido sin manifiesto.

    python tools/performance/quarry_matrix.py prepare build/performance/templates/quarries-256-active --state active
    python tools/performance/quarry_matrix.py prepare build/performance/templates/quarries-256-blocked --state blocked
    python tools/performance/run_server_benchmark.py --scenario active-machines --template-directory build/performance/templates/quarries-256-active --runs 3 --warmup-seconds 15 --measure-seconds 30 --output-directory build/performance/results/active-machines/quarries-256
    python tools/performance/quarry_matrix.py verify build/performance/results/active-machines/quarries-256

En blocked-machines se cambia el escenario, plantilla y destino. El
verificador comprueba todas las posiciones, trabajadores, herramientas,
mejoras, desgaste, progreso y salidas. Exige produccion positiva en cada
activa, salida que no disminuye ni cambia de identidad y al menos un
item por ciclo completado. En bloqueadas exige estado persistido de
salidas, progreso, desgaste y resultado pendiente invariable. Los
resultados son aleatorios: el seed del mundo y la plantilla se conservan,
pero no se promete identidad de la secuencia de RNG entre servidores.
No es un oraculo exacto del total de botin posible ni de tasas JFR.

## Comercio con calentamiento JIT

La variable de entorno TRADING_CELLS_TRADE_WARMED=1 habilita 12 rondas
de calentamiento y 15 medidas por cada sonda GameTest de comercio
manual y automatico. Cada ronda recrea el estado inicial y conserva
todos los oraculos originales; las pruebas ordinarias siguen siendo
de una sola ronda. No combinar con TRADING_CELLS_TRADE_PROFILE.
El tiempo excluye la preparacion y la validacion; las 256 llamadas
automaticas excluyen la recarga intermedia como en la sonda original.
Las primeras rondas son diagnostico de coste en frio, no equivalen
a la mediana estabilizada. Comparar cinco JVM por variante y usar
la mediana de las medianas por JVM, no tratar todas las rondas como
replicas independientes. No representa clientes reales ni MSPT global.

    $env:TRADING_CELLS_TRADE_WARMED='1'
    .\gradlew.bat runGameTestServer --offline --console=plain
    Remove-Item Env:TRADING_CELLS_TRADE_WARMED

### Aislar las mediciones de comercio

Para comparar variantes locales sin interferencias de otras pruebas,
se puede usar un init script de Gradle que configure el run
gameTestServer con programArguments.addAll '--tests',
'trading_cells:*bulk_trade*'. Verificar exactamente dos pruebas
requeridas y 27 rondas por tipo. Ejecutar check + runGameTestServer
sin filtro antes y despues; una regresion funcional invalida la
adopcion. No mezclar muestras de suites completas con muestras
filtradas. Conservar logs, versiones y huellas por campana.

## Matriz de granjas de criaturas: zombi

mobfarm_matrix.py prepara 256 bloques mob_farm en una cuadricula 16x16,
con aldeano adulto, espada de netherita sin encantamientos, mejora
de velocidad netherita y modulo zombi adulto. Un kill cada 26 ticks,
sin mejora de cantidad. Los estados son active, paused, partial_output,
full_output y xp_only. El estado full_output arranca desde una cola
persistida ya pagada (un objeto pendiente, 5 XP y 1 desgaste por granja);
no demuestra por si solo la transicion natural al bloqueo. El estado
xp_only usa whitelist vacia. partial_output conserva 13 pilas de
adoquin. Cada plantilla se admite leyendo el mundo guardado.

    python tools/performance/mobfarm_matrix.py prepare build/performance/templates/mobfarm-zombie-active --state active
    python tools/performance/run_server_benchmark.py --scenario mob-farms --template-directory build/performance/templates/mobfarm-zombie-active --runs 3 --warmup-seconds 15 --measure-seconds 30 --output-directory build/performance/results/mob-farms/zombie-active
    python tools/performance/mobfarm_matrix.py verify build/performance/results/mob-farms/zombie-active

Cambiar estado, plantilla y destino para las otras cargas. Se verifica
cada posicion, trabajador, espada, modulo, mejora, progreso, XP, cola y
salida. Los ciclos se deducen del desgaste unitario sin encantamientos.
Se exige entre 5 y 10 XP por ciclo, avance en cada granja activa,
conservacion de pilas previas y cero produccion en pausadas o bloqueadas.
El seed del mundo es fijo; no se fija la secuencia RNG de loot.
El escenario de manifiesto mob-farms enumera la matriz completa, pero
la evidencia del verificador delimita este subconjunto zombi.

### Layout mixto de 21 familias

El argumento --layout mixed reparte 256 maquinas entre un objetivo
vanilla por cada familia declarada en scenario-matrix.json (12 o 13
por familia). mobfarm_targets.py mantiene los limites XP de Minecraft
26.3 para entidades adultas sin equipamiento de spawn; slime con
Size:0 (tamano real 1), creaking con cero XP permitido. La evidencia
incluye el contrato exacto de cada perfil y el numero de maquinas por
familia. Cada posicion y estado del modulo se verifica; las transiciones
validan XP/desgaste por objetivo y publican agregados por familia.

    python tools/performance/mobfarm_matrix.py prepare build/performance/templates/mobfarm-mixed-xp --state xp_only --layout mixed

El layout mixto permite active, paused, partial_output y xp_only.
full_output se rechaza hasta disponer de colas especificas por
objetivo; no todas las criaturas generan botin bloqueable. La primera
prueba se centra en xp_only para evitar saturacion por equipo no
apilable. Un representante por familia no cubre todas las variantes,
ni certifica el catalogo de loot. Verificar siempre el resultado real
antes de considerar admitida una plantilla.

### Verificar las 1024 maquinas inactivas

El escenario versionado idle-machines.txt coloca ocho familias,
128 de cada una. Tras run_server_benchmark.py, ejecutar:

    python tools/performance/verify_idle_machine_benchmark.py <directorio-resultados>

Se exige la correspondencia de tipo y posicion de las 1024 entidades
de bloque y el NBT vacio/default exacto en plantilla y cada mundo
guardado. Se comprueba la huella de la plantilla y la serie completa
de replicas. No es un escaneo global de otras posiciones ni un oracle
de trabajo activo. Actualizar el contrato explicitamente si cambian
los campos persistidos por diseno. Seis pruebas negativas/positivas.

### Matriz combinada de 405 maquinas

El escenario machine-grid-405 admite ahora una plantilla reproducible
sin copiar partidas de usuario. mixed_machine_grid.py crea cinco capas
de 9x9, desde (64,80,64) hasta (72,84,72), con 81 generadores activos,
81 canteras, 81 granjas de zombis, 81 granjas de XP exclusiva (21 familias,
tres o cuatro representantes por familia) y 81 generadores saturados.

    python tools/performance/mixed_machine_grid.py prepare build/performance/templates/mixed-grid
    python tools/performance/run_server_benchmark.py --scenario machine-grid-405 --template-directory build/performance/templates/mixed-grid --runs 3 --warmup-seconds 15 --measure-seconds 30 --output-directory build/performance/results/machine-grid-405/reference
    python tools/performance/mixed_machine_grid.py verify build/performance/results/machine-grid-405/reference

Se clonan regiones disjuntas con los ticks congelados y se admite
la plantilla leyendo el mundo guardado. El verificador vuelve a leer
cada entidad de bloque en cada replica, aplica los contratos de energia,
combustible, desgaste, produccion y XP por capa, comprueba la huella de
plantilla y publica deltas del arranque completo. No es un escaneo global
de otros bloques, ni una prueba de todos los tipos de maquina.
Los generadores no alimentan otras maquinas en esta configuracion.
La carga es servidor dedicado; no implica renderizado, uso de menus o
multijugador. Las plantillas cliente requieren manifiesto propio.
Los verificadores homogeneos conservan el tamano 16x16 por defecto;
el nuevo parametro edge es explicito en esta composicion 9x9.

### Automatizacion real: 64 circuitos

automation_matrix.py prepara un mundo nuevo de 64 circuitos aislados
(8x8, paso 4), 512 entidades de bloque. Cada uno tiene tolva de entrada
con 320 botellas vacias, infusor bloqueado en la receta de botella de
XP, tolva de salida, cofre, tuberia universal sin mejoras, almacen con
100000 XP, generador con combustible y estacion Storm con capacitor.

    python tools/performance/automation_matrix.py prepare build/performance/templates/automation-64
    python tools/performance/run_server_benchmark.py --scenario automation --template-directory build/performance/templates/automation-64 --runs 3 --warmup-seconds 15 --measure-seconds 30 --output-directory build/performance/results/automation/reference
    python tools/performance/automation_matrix.py verify build/performance/results/automation/reference

Se verifican las posiciones, IDs, receta, modo y caras de tuberia, y
las tres ecuaciones de conservacion por circuito: botellas iniciales =
entrada + salida, XP inicial = XP restante + 11*botellas producidas,
FE producida = energia en generador/estacion/capacitor. Se exige avance
en cada circuito y que no se agoten los insumos ni se sature la
estacion; el capacitor puede llenarse durante el ensayo.
Las entradas vacias de upgrades en el NBT real son compuestos vacios,
no mejoras instaladas. Diez pruebas cubren layout, conservacion y
rechazo de corrupciones. No se prueban mods externos, gas o clientes.

## Admision estricta de animaciones industriales

Para cambios que no pueden intercambiar rendimiento por estetica:
`compare_client_results.py BASELINE CANDIDATE --stability-only --strict-resources`.
La opcion estricta es independiente del comparador historico. Requiere al
menos tres replicas completas, la misma plantilla, escenario, resolucion,
backend efectivo, equipo, JVM, controlador, proveedor de medicion GPU y
huella de carga. Recalcula las medianas desde runs.csv y rechaza cualquier
aumento en media/p95/p99 de fotograma, CPU de JVM, RAM residente, tasa de
asignaciones, tiempo ocupado de GPU por fotograma y VRAM dedicada.
Un dato obligatorio ausente, no finito o cero no acreditado no pasa.
Las capturas siguen siendo obligatorias salvo `--skip-images` explicito
para cambios esteticos, que exige revision visual separada.

El runner Windows admite `--process-telemetry`. Captura contadores WDDM
por PID de Minecraft, tiempo acumulado de motores GPU en unidades de 100 ns,
memoria dedicada y compartida, RSS y CPU del proceso. Conserva JSONL y
marcadores de inicio/fin del intervalo; interpola fronteras, rechaza
reinicios/identidades distintas/lagunas y admite rollover uint64 plausible.
El tiempo GPU es suma de actividad de motores por fotograma, no latencia
de timestamps GPU ni tiempo de pared de un render pass. El comparador
recalcula los datos de proceso y rechaza carga externa superior al 20%
de un motor (umbral conservador para invalidar comparaciones, no tolerancia
a una regresion). El proveedor depende de Windows/WDDM; no afirma
portabilidad de la medicion GPU a Linux. JFR aporta tasa de asignacion.
La suma de memoria dedicada/compartida no equivale al heap Java.
No sustituir GPU por FPS ni VRAM por RAM.

### Escenarios de ensambladora

24 escenarios: 1/64/256/1024 maquinas, active/idle, visible/away/distant.
Cada plantilla se prepara desde un mundo plano nuevo y verifica entidades
guardadas. El harness de desarrollo repone FE de forma transaccional cada
cinco ticks y prepara entradas de las siete recetas en active; no se
incluye en el JAR. El escenario comprueba actividad observada y cuenta
estados extraidos por NeoForge (no draw calls), incluyendo distancia de 32
bloques. Los recuentos cargados no equivalen a recuentos visibles.

Ejemplo para un escenario:
```powershell
python tools/performance/prepare_assembler_matrix.py build/performance/templates/asm-64-active-visible --count 64 --state active --view visible
python tools/performance/run_client_benchmark.py --backend opengl --scenario assembler-64-active-visible --template-directory build/performance/templates/asm-64-active-visible --quick-play-world world --process-telemetry --without-rei --runs 3 --output-directory build/performance/results/asm-baseline
python tools/performance/run_client_benchmark.py --backend opengl --scenario assembler-64-active-visible --template-directory build/performance/templates/asm-64-active-visible --quick-play-world world --process-telemetry --without-rei --runs 3 --candidate-overlay build/performance/results/assembler-modular-staging01 --output-directory build/performance/results/asm-candidate
python tools/performance/compare_client_results.py build/performance/results/asm-baseline build/performance/results/asm-candidate --strict-resources --stability-only --skip-images
```
Repetir con Vulkan efectivo y los demas escenarios; alternar brazos
para reducir deriva termica. `--skip-images` requiere revision estetica
independiente. No se modifica el JAR ni el src principal al seleccionar
el overlay. El comparador exige huellas de clases distintas y recursos
y harness iguales. La plantilla inicial de una ensambladora idle visible
esta verificada; el resto de la matriz y el lanzamiento grafico del
candidato requieren ejecucion real. Si el entorno tiene carga GPU ajena,
no iniciar una campana de admision. El servidor dedicado/MSPT tambien
requiere comparacion propia.
