# Auditoria de refactorizacion - 2026-11-27

## Alcance y evidencia

- Separacion del planificador de extracciones, filtros, exploracion y cache de rutas.
- Reglas comunes de descuentos sin alterar sus capas ni las claves NBT congeladas.
- Los 16 tipos de implementacion de slots por cara identificados (incluido el
  Autotrocador previamente corregido) no exponen arrays internos mutables.
  La regresion de capacidades intenta modificar los arrays de todas las maquinas
  registradas que implementan WorldlyContainer, en las seis direcciones.
- La busqueda de rutas comprueba que cerrar una consulta de una revision antigua
  no elimina la ruta de una revision posterior.
- Parser de portapapeles dividido en raiz, perfil, reglas y campos; las entradas
  invalidas no eliminan los campos validos ni modifican las reglas de precedencia.

## Excepciones amplias

Inventario de capturas que comienzan por Exception, RuntimeException o Throwable
en fuentes Java de produccion: 62 antes, 54 despues. Se conserva la recuperacion
por regla ante un fallo de registro o adaptador externo. Las ocho capturas amplias
eliminadas pertenecian al parser de configuraciones.

Criterios para el resto:

| Frontera | Decision |
| --- | --- |
| Catalogos dinamicos, registros y recarga de datapacks | Conservar aislamiento de entradas externas y diagnosticos existentes. |
| Capacidades, transacciones y rutas de logistica | No retirar fallbacks de integracion ni alterar rollback; revisar diagnosticos por separado. |
| Render de entidades capturadas y simulaciones | Conservar degradacion de render sin provocar spam por fotograma. |
| Datos de entidad y despacho de interacciones | Conservar rechazo de datos/entidades incompatibles; distinguir fallos propios de externos antes de estrechar. |

El inventario no equivale a una demostracion de que las 54 capturas restantes
sean necesarias. Pendiente: diagnosticos acotados de los fallos silenciosos
de adaptadores, pruebas de inyeccion de errores y auditoria de otros estados
mutables (no solo los indices de slots). No se persigue una cifra cero de
capturas a costa de romper compatibilidad.

## Segunda revision: propiedad de snapshots y diagnosticos

Los mensajes NetworkCraftingSyncPayload, PipeConfigurationPayload y
PipeMenuSyncPayload poseen sus copias de ItemStack/CompoundTag y no
exponen los originales mediante accesores. El codec conserva exactamente
el formato anterior; los codecs propios leen los campos internos para no
duplicar copias. El terminal protege su cuadricula fantasma y resultado
previsto, sin modificar las transacciones de los slots reales.

Los iconos del listado de recursos, el botin de MobFarmMenu y los cuatro
stacks de QuarryCatalogSyncPayload.Entry tambien se devuelven como
copias. El render del terminal consulta la cuadricula fantasma una vez
por renderizado. Las vistas de catalogo pueden crear copias adicionales
al acceder a sus stacks; no se afirma que esto mejore el rendimiento.

LogisticsFailureDiagnostics registra la causa de los fallos de adaptadores
externos y recetas en doce fases. Se limita a un aviso por clase de implementacion y
fase, con 128 claves como maximo por JVM. El limite es global al proceso
(no por mundo), y no almacena handlers, mundos o excepciones. Solo
interviene al fallar; no altera los resultados de las operaciones ni
repite intentos. Los fallos posteriores a la primera notificacion de una
clave no se vuelven a registrar hasta reiniciar la JVM.

La regresion machine_snapshot_ownership modifica los argumentos originales
y los resultados de accesores; comprueba que los snapshots y codecs
conservan los datos. Las pruebas del terminal manipulan la cuadricula
devuelta antes de fabricar. La prueba de fallo externo incluye tres
simulaciones fallidas, un fallo en la transaccion real antes de commit
y una transferencia posterior valida.

## Tercera revision: configuracion, catalogos y auditoria de excepciones

- InteractionHarvestResult: propiedad de productos y resto de una interaccion
  preparada, incluyendo el periodo en que la salida permanece bloqueada.
- InfuserAutomationPayload y ArcaneInfuserMenu: copia del resultado; la
  interfaz usa una sola copia por consulta de render.
- PiglinBarterCatalog y NetworkCraftingCatalog: copias de resultados y filtros,
  lista de ingredientes no modificable. SlotDisplay conserva su contrato
  propio de Minecraft.
- LogisticsPipeBlockEntity.face y NetworkEndpoint.configuration: el acceso
  publico devuelve configuraciones editables independientes. Los lectores
  internos de topologia y transferencia conservan acceso de paquete para no
  serializar NBT por tick. Las mutaciones reales pasan por los setters que
  invalidan revision y rutas. La prueba de modo automatico usa otra tuberia
  realmente automatica, no una mutacion directa del estado interno.
- CreatureDisplayPedestalBlockEntity: copia del modelo para consumidores;
  matchesModel conserva la comparacion sin asignaciones en cache hits.
  removeModel transfiere la propiedad y conserva su semantica de retirada.

Se revisaron las 54 capturas amplias del inventario previo. Cuatro capturas
Exception de render se estrecharon a RuntimeException y registran el primer
fallo por renderer/JVM, preservando el finally de restauracion de poses.
Se registran asimismo fallos de catalogo de recetas, transaccion de fabricacion
y registro del portapapeles en el diagnostico acotado de logistica.

Se mantienen las fronteras de compatibilidad con registros y entidades
externos (RuntimeException/LinkageError), las transacciones con rollback y
las rutas de degradacion documentadas. SafeDynamicCatalog.describe evita que
un fallo de descripcion oculte el error original de un catalogo. MobFarmLootPreview
usa Analysis.complete=false para representar un analisis incompleto, incluido
su limite de complejidad. Los fallbacks de CombatEnchantments, forma de soporte
de cultivos, creacion de entidad de esencia y lotes de botin se revisan
en la cuarta revision; no se eliminan por una metrica de estilo.

La inspeccion de accesores directos y records con ItemStack, CompoundTag,
arrays o colecciones distingue snapshots de contratos vivos del juego
(Container, Slot, RecipeInput, Entity y render). No se deben clonar de forma
indiscriminada los objetos prestados que vanilla/NeoForge necesitan para
transacciones. La auditoria no acredita ausencia universal de alias en
implementaciones externas.

## Cuarta revision: cierre de los diagnosticos identificados

BoundedFailureLog es una utilidad de plataforma, no un plugin ni un servicio
global de gameplay. Cada propietario conserva su propia instancia acotada.
CombatEnchantments (dano), FarmerCropStackAdapter (forma de soporte),
EntityEssenceData (restauracion), MobFarmLootTables (lotes), MobFarmLootPreview
(analisis inesperado) y SimulationEntityPreview (render) limitan los avisos
a 64 identificadores por propietario/JVM. LogisticsFailureDiagnostics
reutiliza el mismo mecanismo y conserva sus 128 claves clase/fase.

UnsupportedPreview distingue los 15 rechazos analiticos deliberados
(incluidos los limites de complejidad) de los fallos externos inesperados.
Se mantiene Analysis.complete=false y el finally que restaura el arma
del jugador simulado. No se modifica el significado de probabilidades
desconocidas. El unico catch amplio ignorado que empieza por RuntimeException
en el inventario actual es SafeDynamicCatalog.describe: evita perder el
diagnostico principal si el descriptor tambien falla.

Se protegen las identidades CompoundTag de ActiveDiscounts, los iconos
de LogisticsResourceSnapshot/AggregatedResource y el mapa de Analysis.
Los valores genericos R de proveedores externos, RecipeInput, modelos
vivos de Minecraft y las capacidades conservan sus contratos de ownership;
no se promete copia profunda de tipos externos arbitrarios. Estas
correcciones pueden incrementar asignaciones en catalogos/preparacion de
precios; no se atribuye una optimizacion medida.

Validacion: bounded_compatibility_diagnostics prueba primer aviso, duplicado,
segunda clave y capacidad agotada. La prueba de snapshots manipula NBT e
iconos. Primera campania 209/210: storm_lethal_hits_raw_loot no encontro
carne de cerdo cruda en tick 0. Se preservo el log original en
build/performance/results/audit-20261127/gametest-first.log.
Se amplio solo el diagnostico de esa asercion (edad, fuego, tabla, posicion
y drops), sin relajar su oraculo. Segunda campania completa 210/210, RC0.
El fallo no se reprodujo; su causa aun no esta establecida. No se declara
resuelto ese comportamiento intermitente.

## Rendimiento

Ver tools/performance/RESULTS.md y el CSV de extraction-schedule. No se
extrapola el microbenchmark al servidor o cliente. Para cerrar el hito global
se requieren baseline/candidato equivalentes y plantillas de carga verificadas
de scenario-matrix.json. La referencia historica de antes de toda la
refactorizacion sigue sin estar acreditada.

Se reconstruyo una plantilla nueva para idle-machines. La carga original
tras retirar piglin_quarry colocaba solo 896 maquinas: se completaron
128 autotraders en el cuadrante vacio, sin reutilizar ni tocar un mundo
del usuario. Se actualizaron las gamerules a los nombres de 26.3 verificados
en el JAR parcheado; el servidor confirmo ocho fills de 128 bloques.
Una pasada real con 15 s de calentamiento y 30 s de medida produjo
0,897083 ms MSPT medio y 1,328502 ms p95. Se guardaron CSV, JFR, manifiesto,
huellas de fuente y classpath y el JAR contemporaneo (no es el classpath
de desarrollo). Ver tools/performance/RESULTS.md. Una pasada no satisface
el minimo de tres ejecuciones estructurales ni las otras cargas de la matriz.

Se comprobo que las cuatro rutas documentadas de plantillas logisticas y
el directorio de resultados de septiembre de 2026 ya no existen. El
mundo de origen Test si existe, pero no constituye una baseline equivalente
sin preparar y verificar una copia de ensayo. No se modifico ese mundo.

Dos campanas completas de check y runGameTestServer terminaron con RC0,
209/209 pruebas requeridas en ambas. La segunda incluye el aislamiento
de la configuracion de tuberias y del modelo del pedestal. Los 18 payloads,
74 claves NBT y 82 recetas congeladas (+1 aditiva auditada) siguen validados.
No se ejecutaron pruebas visuales de cliente.

Las cuatro nuevas plantillas logisticas se prepararon y admitieron
con RC0. Las variantes activas transfirieron 30000 y 80000 XP
respectivamente, las inactivas cero; todas conservaron 2147483647 XP.
El ejecutor rechaza ahora plantillas logisticas sin evidencia o con
datos inconsistentes. Ocho pruebas unitarias de Python superadas.
Ver tools/performance/RESULTS.md para los fingerprints.

El inventario de records publicos con campos mutables incluye un caso
de descripcion temporal de spawner (arma copiada en el constructor,
entidad desprendida intencionalmente entregada a render/tooltips).
No se afirma inmutabilidad profunda de objetos de Minecraft/REI.

No se ha realizado commit ni se ha restaurado el arbol de trabajo previo.

### Verificacion adicional del escenario activo de 4096 tuberias

Benchmark real RC0, media 0,588433 ms/tick, p95 0,810245 ms, p99 0,866721 ms; 607 ticks en 30,01 s. NBT final confirma 9.530.000 XP transferidos durante toda la ejecucion sin perdida ni duplicacion. Quedan pendientes las repeticiones, la matriz global de rendimiento y la comprobacion visual de cliente. La referencia nueva no es una comparacion historica. El fallo intermitente de Storm registrado en la primera campana sigue sin causa confirmada, pese a la segunda campana 210/210.

### Referencia estructural repetida de 4096 tuberias activas

Tres replicas completas RC0 con mediana de 0,629711 MSPT y 0,868771 p95.
El nuevo verify_logistics_benchmark.py inspecciona el NBT persistido,
valida todas las posiciones y los extremos, y rechaza plantillas alteradas
o ejecuciones incompletas. 10/10 nuevas pruebas sinteticas, ademas de
8/8 de admision. Cada replica conserva toda la XP: 9510000, 9530000 y
9510000 transferidos respectivamente durante cada servidor completo.
Las cuatro plantillas mantienen su huella y pasan la inspeccion NBT.
La referencia estructural de este escenario queda acreditada; no se
declara una mejora frente al codigo anterior ni se cierra el rendimiento
global. Sin cambios Java ni nueva campania GameTest: se confirma la
identidad de la version ya probada. Ver tools/performance/RESULTS.md.

### Matriz logistica estructural completa

Las cuatro cargas tienen tres replicas cada una (12/12) y evidencia
NBT independiente. Medianas MSPT: 1024 idle 0,351270; active 0,528235;
4096 idle 0,390883; active 0,629711. Sin perdida o duplicacion de XP.
Se reforzo compare_results para rechazar metadatos incompatibles, CSV
incompletos y metricas invalidas; 9 pruebas nuevas. Se reutiliza el
lector de entidades de bloque del Overworld para preparar la matriz
homogenea de 256 generadores activos/bloqueados: 10 pruebas de su
contrato y 3 pruebas del lector compartido, 40 pruebas Python totales.
La matriz de generadores aun no se ha ejecutado en Minecraft.
HEAD b859c54 es candidato a referencia anterior en una copia aislada,
no una baseline acreditada. No hay cambios Java, ni commits, ni
modificaciones de mundos existentes. Se conserva la incidencia Storm.

### Generadores activos y bloqueados

Dos matrices de 256 generadores, 6/6 replicas verificadas en Minecraft.
Mediana MSPT 1,075937 activo y 1,257547 bloqueado; sin perdida de
potencial energetico ni consumo en bloqueo. Identidad del runtime
conservada. Se cierra la referencia de generadores, no las familias
de maquinas restantes. Ver tools/performance/RESULTS.md.

### Canteras: admision y pilotos

Dos plantillas de 256 canteras acreditadas, activas y bloqueadas; el
primer intento bloqueado fallo por comando RCON largo, corregido con
lotes de 9 ranuras antes de clonar. Se conserva evidencia del rechazo
sin manifiesto. Los dos pilotos terminaron RC0: activas 1,146343 MSPT,
12032 ciclos y 29765 items adicionales; bloqueadas 0,548842 MSPT,
sin desgaste, avance ni alteracion de pendientes o salidas. 50/50 pruebas
Python; no se modifico Java. Faltan tres replicas por estado para la
referencia estructural. Ver tools/performance/RESULTS.md.

### Canteras: referencia estructural completada

6/6 replicas de las dos plantillas, con verificacion NBT individual.
Mediana MSPT activa 1,077436, bloqueada 0,467786. 36096 ciclos
y 89485 objetos adicionales en conjunto en las tres activas; las
bloqueadas preservan su estado. Los pilotos no forman parte de
las medianas. Sin cambios de produccion ni comparacion historica.
Ver tools/performance/RESULTS.md.

### Comercio masivo: primera prueba funcional

GameTest villager_bulk_trade_2304: un jugador de prueba con 36 stacks de
esmeraldas, aldeano maestro, oferta fija 1 esmeralda por 1 pan (XP de
carrera 2, multiplicador cero), seleccion por API publica y un solo
QUICK_MOVE. Resultado: 2304 panes, cero esmeraldas residuales, cursor y
pago vacios, XP de carrera exacta (4858), XP almacenada 10378 (rango
esperado 6912..13824), un unico snapshot personalizado de ofertas.
La medicion puntual del click fue 141460300 ns; no es una referencia
estadistica ni prueba de multijugador real. Se reutilizo la creacion del
jugador conectado simulado del test de promocion. Solo cambia GameTest.
check + runGameTestServer RC0, 211/211; 597 fuentes de produccion,
contratos de release y recursos validados. Storm no fallo en esta
campania, pero su intermitencia anterior sigue sin causa acreditada.
Evidencia: build/performance/results/audit-20261127/bulk-trade-probe01.json
 y gametest-bulk-trade-211.log. Pendiente benchmark repetido de comercio,
Autotrader, granjas, automatizacion y clientes reales.

### Comercio repetido y Autotrader

Tres campa?as 212/212, RC0; 6912 compras manuales y 768 automaticas
verificadas en conjunto. Nueva prueba autotrader_bulk_trade_256 con
dos costes, bloqueo, recarga NBT intermedia y agotamiento de materiales.
La mediana manual es 110,834 ms por click; la automatica 35,3926 ms por
256 llamadas productivas. No se mezclan con el piloto anterior. Los
tres clicks manuales superan 50 ms; se registra como candidato a
perfilado y no se cambia la mecanica. No hay RNG fijado ni clientes
reales, por lo que la matriz formal de rendimiento sigue pendiente.
Storm no fallo en estas tres campa?as, sin causa intermitente resuelta.
Sin cambios de produccion. Ver tools/performance/RESULTS.md.

### Cierre del candidato local de descuentos

Diez arranques comparables, 213/213 cada uno, cinco pares alternados.
Medianas original/candidato: manual 104,0663/101,5107 ms (2,456 %
mejor), automatico 36,8756/32,5061 ms (11,849 % mejor).
No se reproduce la regresion automatica anterior. El candidato no
alcanza el umbral manual del 3 %, por lo que se restaura el codigo
original exacto de las dos clases. Se mantienen el perfilador y las
pruebas adicionales. Sin cambios de mecanica ni de contratos.
No se acredita optimizacion productiva; pendiente perfilado mas
controlado del comercio. Ver tools/performance/RESULTS.md.

### Comercio calentado y bloqueo Storm

Arnes optativo de 12 calentamientos + 15 medidas por tipo, fixtures
recreados y oraculos originales en cada ronda. Piloto 213/213: original
111,4318 ms primer click, mediana calentada 14,0769 ms manual y 9,8681 ms
automatico. No se acredita el objetivo de frio ni el escenario formal
con clientes. La comparacion alternada se interrumpio tras un par
valido por recurrencia de storm_charged_explosion_drop. Candidato no
adoptado; produccion restaurada y check + GameTests 213/213 RC0.
Se mantiene el oraculo original de Storm y se a?ade observacion del
fragmento por UUID, posicion y estado, marca de procesamiento y
regla blockDrops para distinguir ausencia de generacion de perdida
posterior. Causa raiz aun no establecida. Ver tools/performance/RESULTS.md.

Primera ejecucion con diagnostico Storm: 213/213 RC0, sin reproduccion.
Identidad de fuente, runtime y JAR confirmada igual a la referencia anterior.

### Aislamiento de Storm (2026-11-28)

Repeticion dirigida 40 veces con la estructura vanilla vacia: 21/40,
19 fallos. Los centros vecinos distan seis bloques; 12 creepers
murieron KILLED sin marca de detonacion, siete DISCARDED con marca;
cuatro fragmentos observados desaparecieron antes del tick 60.
18 resultados de cero y uno de dos. La interferencia entre explosiones
queda reproducida; no se atribuye automaticamente toda intermitencia
historica a esa causa. GameTestCase permite especificar estructura,
con constructor anterior intacto. La prueba de explosion usa un
recinto vacio 33 x 3 x 33, creeper centrado (16,1,16). Mismo oraculo:
exactamente un fragmento a tick 60 en radio 5, sin cambiar reglas,
proteger items ni modificar produccion. Repeticion corregida 40/40;
botin letal 40/40 sin cambios, causa historica aun no reproducida.
Tres campa?as completas 213/213, primera con check; 719 ejecuciones
aprobadas tras aislar. Identidad SHA de fuente, runtime y JAR intacta.
Evidencia: build/performance/results/audit-20261127/storm-isolation01/
(validation.json y registros). Primer intento de init script rechazado
por BOM UTF-8, corregido antes de la reproduccion; no cuenta como prueba.

### Aceptacion local del comercio y nuevo aislamiento Storm (2026-11-28)

Campana calentada 02 invalida por recurrencia de botin letal en la
version original, incluido el check posterior. Los tres fallos
historicos cruzaban limite de chunk respecto al origen. Hipotesis
consistente, no causa probada. Se comparte recinto 33 x 8 x 33,
centro en chunk cargado y entity ticking; 40/40 botin. La variante
de altura 3 se rechazo por intercepcion del haz. Sin alterar oraculos.
Campana 03 aislada: 10 JVM, dos pruebas comerciales por JVM,
12 calentamientos + 15 medidas por tipo; 213/213 antes y despues.
Medianas manual 13,7082 -> 12,1202 ms (-11,584 %); auto
9,2422 -> 7,9376 ms (-14,116 %). Candidato ADOPTADO; check RC0.
Primer click 98,6527 ms sigue sobre 50 ms. No extrapolar a MSPT
global, clientes reales ni benchmarks estructurales de otra identidad.
Siguiente escenario: granjas de criaturas, verificando estado persistido.
Ver tools/performance/RESULTS.md y trade-warmed-paired03.

### Matriz de granjas de criaturas: primer subconjunto zombi

Cinco plantillas de 256 maquinas admitidas mediante NBT, dos estados
medidos con tres replicas cada uno. Activas: mediana media 1,472727 ms,
p95 4,243590 ms, 27648 ciclos, 28460 objetos, 138240 XP acumulados
en tres arranques completos. Bloqueadas: 0,463851 ms media,
p95 0,582636 ms, cero ciclos y cola/inventario/XP/desgaste intactos.
Doce pruebas nuevas de herramientas (62/62 total). Fuente, runtime y
JAR coinciden con la identidad comercial aceptada. Sin cambios de
produccion. Pendientes pausa, parcial y solo XP (plantillas listas)
y restantes familias; no se certifica toda la matriz de criaturas.
Ver tools/performance/RESULTS.md.

### Matriz zombi completa

15/15 replicas (cinco estados, tres replicas cada uno), identidad
productiva intacta y relectura independiente de los quince mundos.
Pausa 0,374719 ms media y p95 0,460200; parcial 1,324157 ms y
3,219122; solo XP 1,087159 ms y 2,785785. Cada replica activa
completa 9216 ciclos, 46080 XP; solo XP no genera objetos.
Se incorpora un contrato mixto con 21 perfiles representativos,
reparto determinista 12/13 por familia, limites XP por criatura y
estado exacto de captura. Las 14 pruebas nuevas de herramientas
(76/76 total) incluyen identidad, cero XP de creaking, tamano slime,
perdida de estado y deltas XP invalidos. No se usa una cola zombi
sintetica para declarar bloqueo mixto. Ver tools/performance/RESULTS.md.

Piloto mixto admitido: 21 familias, 256 granjas, 9216 ciclos,
40902 XP, cero objetos. Media 1,990525 ms y p95 6,396192 ms.
Una sola replica; pendiente campana estructural. Identidad intacta.

### Referencia mixta XP y viabilidad Rust

Cuatro replicas funcionales 256 granjas y 21 familias, 9216 ciclos
por replica, sin objetos en modo XP. Tres tiempos aislados; primera
replica excluida del tiempo por exportacion JFR concurrente, decision
registrada antes de concluir tercera replica. Mediana media 1,644050 ms,
p95 4,681008 ms, p99 6,073013 ms, asignacion 30338798,933 B/s.
Perfil del piloto: effectiveDamageLevel presente en 331/395 muestras
de asignacion de granja, crea dos entidades; no es una fraccion
exclusiva de memoria. NeoForge getAllEnchantments dinamico impide
usar un simple atajo por NBT. No se modifica produccion ni se
introduce cache. Ver tools/performance/RESULTS.md.
Estudio Rust separado en docs/architecture/RUST_PLATFORM_FEASIBILITY_20261128.md:
inventario 597 Java, 61756 lineas, 1608 recursos; Pumpkin API 0.2.1,
paridad NeoForge no demostrada; recomendacion de prototipo acotado.
No se inicia port Rust ni se cambia arquitectura de produccion.

### Maquinas inactivas y viabilidad Horizon (2026-11-28)

Idle 1024: 3/3 replicas sobre el binario actual, ocho familias de
128, NBT exacto en 3072 posiciones finales, media mediana 0,732434 ms,
p95 0,928763 ms, asignacion 3355443,2 B/s. Nuevo verificador y seis
pruebas; herramientas 82/82. Identidad productiva intacta.
Se anade estudio separado HORIZON_PLATFORM_FEASIBILITY_20261128.md
en docs/architecture: cliente y servidor Rust, SDK fijado, precedente
Voltz con API anterior, auditoria de recursos y coste condicional.
No se instala Horizon ni se inicia el port. Sin cambios en produccion.

### Encantamientos dinamicos y transferencia XP externa

Regresion de encantamientos: listener real GetEnchantmentLevelEvent,
restringido a la instancia de espada, retirado en finally. Castigo III
dinamico y almacenado conserva las condiciones por objetivo; una consulta
completa por calculo. Baseline 214/214. No se admite atajo NBT ni doble
consulta del evento; optimizacion productiva pendiente.

Transferencia externa XP: dos proveedores reales de capacidad, 100 XP
en origen y MAX_INT-7 en destino. Extraccion tentativa de 100 e insercion
parcial de 7, seguida de rollback, conserva NBT exacto de ambos.
Rechazo de agua, commit de 7, origen 93, destino MAX_INT, suma conservada
en long, rechazo de exceso y recarga NBT con capacidad maxima.
check + runGameTestServer RC0, 215/215. Herramientas 82/82.
Identidad de fuente, runtime y JAR igual a trade-warmed-paired03.
Evidencia: audit-20261127/external-xp-capacity01.validation.json y logs.
No acredita automatizacion sostenida ni compatibilidad con mods externos.

### Matriz combinada 405 completada (servidor)

Tres replicas verificadas, 405 maquinas, 5 capas de 81, con una
capa mixta de 21 familias y generadores activos/saturados. Medianas:
2,223727 MSPT media, p95 4,156095, p99 4,921467, 28101836,8 B/s
y TPS 20,020020. 1215 posiciones finales verificadas, recursos
conservados segun los contratos por capa. 924372 FE, 37769 objetos,
83485 XP, 29160 ciclos nuevos. Herramientas 89/89, GameTests
215/215 de la validacion anterior sin cambios productivos. Se
mantiene identidad fuente/runtime/JAR. No acredita toda la matriz
de maquinas, automatizacion, backends graficos ni multiplayer.
Ver tools/performance/RESULTS.md.

### Automatizacion sostenida de objetos, XP y FE

64 circuitos de ocho entidades de bloque (512), tres replicas
verificadas, 1536 posiciones finales. Medianas 1,434104 MSPT media,
p95 1,724846, p99 1,748487, 9507089,067 B/s, TPS 20,2.
23005 botellas nuevas, 253055 XP consumida, 732544 FE generada,
119808 FE adicional en capacitores; conservacion por circuito.
Verificador de NBT corregido para admitir compuestos vacios de
mejoras, sin cambiar el mundo ni la mecanica. Herramientas 99/99.
Identidad productiva intacta. No acredita mods de terceros,
gas, clientes ni carga indefinida. Ver tools/performance/RESULTS.md.

### Optimizacion compartida de redstone

Aceptada: guarda IGNORE antes de consultar vecinos. Tres replicas
sobre la misma plantilla 1024, comparacion estructural no alternada,
RC0. Media mediana 0,732434 -> 0,539252 ms (-26,38 %), p95
0,928763 -> 0,715021 (-23,01 %), asignacion 3,355 -> 1,118 MB/s.
NBT exacto, 216/216 antes y despues. Nueva identidad registrada.
No se atribuye la mejora de asignacion exclusivamente a la guarda.
Pendiente revalidar otras cargas sobre el nuevo binario.

### Evaluacion de dano bajo demanda en granjas

Aceptada sobre la identidad posterior a redstone. Consulta nativa
efectiva una vez, sin cache, sin crear entidades auxiliares cuando
la consulta devuelve cero entradas. Paridad de 20 combinaciones
contra el helper nativo y eventos de adicion/retirada dinamica.
217/217 GameTests antes y despues, herramientas 99/99. Tres replicas
por variante, 256 granjas de 21 familias, XP exclusiva. Media mediana
2,186620 -> 1,298008 ms (-40,64 %), p95 7,261958 -> 4,205708
(-42,09 %), asignacion 29,640 -> 7,969 MB/s (-73,11 %).
Candidato 27648 ciclos, 122697 XP, cero objetos. Primera replica,
muestras inclusivas de EntityType.create bajo effectiveDamageLevel:
316 -> 0. Comparacion no alternada, no atribucion exclusiva ni
equivalencia RNG. Consulta antes de constructores, efectos nativos
sin wrapper: interoperabilidad con listeners/mixins de terceros
pendiente. Identidad nueva registrada; revisar al actualizar loader.
Ver tools/performance/RESULTS.md.

### Admision estricta de evidencia JFR (2026-11-28)

Se reproduce la aceptacion silenciosa de muestras ausentes, metricas
primarias cero y campos CPU/asignacion ausentes. El medidor ahora
rechaza estas entradas, duraciones invalidas y valores no finitos;
el comparador rechaza cero en cualquier replica primaria, incluso
si la mediana de la serie es positiva. No cambia la mecanica ni los
umbrales de aceptacion. Nueve pruebas nuevas: herramientas 108/108,
portabilidad RC0 (8350 archivos). Relectura de las tres grabaciones
reales lazy-damage-candidate01: media, p95, p99, CPU y asignacion
coinciden exactamente con sus CSV (15/15). No se ejecuta Minecraft
ni se reclama mejora de MSPT por este cambio de herramientas.
Pendiente revalidacion de las cargas combinadas sobre el ultimo JAR.

### Reduccion de temporales de botin: rechazo

Cuatro cambios agrupados, 3+3 replicas de 256 granjas y 21 familias.
219/219 GameTests en original/candidato/restaurado. Media -11,70 %,
p95 -18,80 %, asignacion +7,69 %; criterio especifico de memoria
incumplido aunque el comparador general devuelve RC0. Rechazado y
restaurado con identidad productiva completa igual a lazy-damage.
Conservadas dos regresiones (aislamiento NBT y 256 lotes nativos).
Sin nueva mejora productiva; siguiente foco recetas de infusores
y capacidades. Ver tools/performance/RESULTS.md.

### Gate opcional de asignacion sin regresion (2026-11-28)

El rechazo loot-scratch exigia una comprobacion externa al comparador.
Se incorpora --no-allocation-regression, con rechazo si falta la metrica
o aumenta la mediana, incluido baseline cero. Se preservan los umbrales
MSPT y el comportamiento por defecto. Cuatro regresiones CLI nuevas:
14/14 pruebas del comparador; se reproduce con CSV reales el rechazo
loot-scratch (RC2) y la aceptacion lazy-damage (RC0).
No cambia produccion ni implica una nueva mejora de rendimiento.

### Automatizacion actual y siguiente candidato de logistica

3/3 replicas verificadas con identidad lazy-damage intacta,
1536 posiciones, media 1,458033 MSPT, p95 2,029653, asignacion
9087658,667 B/s. Comparacion historica RC2: no se acredita mejora.
Perfil posterior: logistica 97/128 muestras de ejecucion del mod,
guardado de tuberias 35/58 muestras de asignacion inclusivas.
Se prepara pipe-save-staging01 sin tocar Java productivo. Evita
serializacion de perfiles descartada cuando no hay mejora valida;
se exigen paridad de NBT, GameTests y comparacion estructural con
gate de asignacion. Herramientas 112/112, portabilidad RC0.
Ver tools/performance/RESULTS.md. No se certifica carga mixta 405.

### Cierre del candidato de serializacion y siguiente hipotesis

pipe-save-staging01 rechazado (RC2): media -4,10 %, p95 +4,94 %,
asignacion -1,54 %. 220/220 GameTests en las tres variantes,
192/192 NBT de tuberias equivalentes, restauracion exacta de
fuente/runtime/JAR. Conservar regresion, no repetir sin nueva
evidencia. Preparada variante local route-neighbor-staging01
sin aplicar, para evitar stream en rutas sin vecinos pendientes.
El plan exige cinco replicas por variante y conservacion de
cargas, orden, presupuestos y reconexion de chunks. Ver RESULTS.md.

### Revalidacion de matriz 405 y enumeracion de recursos

3/3 replicas, 1215 posiciones verificadas, identidad lazy-damage
exacta; comparador estructural RC0. Media -9,39 %, p95 -11,76 %,
asignacion -47,76 % frente a referencia historica. Sin atribucion
causal individual. Preparado candidato independiente single-slot
para evitar mapa en un solo tanque/slot, sin cambiar produccion.
Ver RESULTS.md y contrato de staging.

Regresion logistics_contents_cardinality conservada: check RC0 y
221/221 GameTests sobre produccion original. Candidatos sin aplicar.

### Cierre single-slot y candidato de reparto equitativo

single-slot-contents-staging01: 221/221 GameTests candidato y
restauracion; tres replicas, 192 NBT exactos, verificacion RC0.
Asignacion -13,85 %, media +21,38 %, p95 +27,83 %: RC2.
Restauracion exacta de fuente, runtime y JAR. No adoptar ni
repetir sin nueva evidencia; no segunda carga tras rechazo.
Preparado equal-single-target-staging01 (sin aplicar) para evitar
mapa de identidades en reparto equitativo a un destinatario,
basado en tres muestras JFR de la referencia. Ver RESULTS.md.

### Cierre del candidato de reparto equitativo

equal-single-target-staging01, tres replicas originales frescas y
tres candidatas, no alternadas. Verificacion RC0, 192 NBT exactos,
221/221 GameTests en candidato y restauracion.
Media +6,33 %, p95 +5,84 %, asignacion -4,41 %: RC2.
Restauracion exacta de fuente, runtime y JAR; no se ejecuta segunda
carga. Siguiente candidato pendiente: route-neighbor-staging01.

Regresion adicional logistics_equal_single_target_alias_and_capacity
conservada: alias fuente, capacidad parcial, bloqueo y reanudacion,
transferencia final exacta. check RC0 y 222/222 GameTests sobre la
version restaurada; JAR identico. No se reclama cobertura de
alias multiples por pasada ni agotamiento forzado de presupuesto.
