# Resultados de rendimiento

Resultados locales conservados en `build/performance`. Los artefactos pesados
estan ignorados por Git; este archivo registra las medianas y las decisiones.

## Logistica universal: referencia inicial

2026-09-05, servidor dedicado, tres pasadas por escenario, 15 s de calentamiento
y 30 s medidos. Matrices universales conectadas con fuente de XP e Infusor; copia
del mundo Test. Los chunks se fijan exclusivamente en la plantilla de medida.
Estas cifras son un baseline de desarrollo, no una comparacion antes/despues.

| Escenario | Media MSPT | p95 MSPT | TPS |
| --- | ---: | ---: | ---: |
| 1.024 tuberias activas | 0,767889 | 1,114157 | 20,013342 |
| 4.096 tuberias activas | 0,820278 | 1,026404 | 20,013342 |
| 1.024 tuberias en reposo | 0,347820 | 0,494970 | 20,013342 |
| 4.096 tuberias en reposo | 0,460236 | 0,859923 | 20,026658 |

Evidencia: `build/performance/results/logistics-1024-active/20260905-165552/`.
Huella de plantilla: `4e6b0fb7bd638d9562d22f9d2b34149c8a3ec37bbaffe99258908554c22e2a49`.
Las otras tres series estan en `build/performance/results/`:

| Serie | Directorio | Huella de plantilla |
| --- | --- | --- |
| 4.096 activas | `logistics-4096-active/20260905-170044` | `62d758b45418fe6a9f1c0f224b7dec5a098d891e11a969e9f560658302f5ea1c` |
| 1.024 en reposo | `logistics-1024-idle/20260905-170613` | `1391a51014079240c5c8c3bd3b6436d11875cf673949f817c923d028d32a7b5e` |
| 4.096 en reposo | `logistics-4096-idle/20260905-225156` | `a0c2f6cd49bd70e95d125985a4b0444aa8e5631aaddd89ccce1332935ff1a2ac` |

La ultima serie incorpora la invalidacion de capacidades vecinas; las anteriores
son previas a ese cambio. No compararlas como versiones equivalentes ni usarlas
para aprobar una optimizacion. CPU y asignaciones por pasada estan en los CSV.

Fuente y destino unicos: no extrapolar estos resultados a miles de extractores
ni considerar cerrada la matriz cliente o la comparacion de regresiones.

Terminal abierto, 1.024 tuberias activas, 1280x720, tres pasadas de 15+30 s,
Jade presente y REI ausente. El listado de items esta vacio: la fuente transporta
XP por fluido. No representa un terminal con miles de variantes ni toda la red
visible sin el menu.

| Backend | Fotograma medio ms | p95 ms | FPS | Asignaciones B/s |
| --- | ---: | ---: | ---: | ---: |
| OpenGL | 0,684613 | 0,976600 | 1152,405971 | 239278753 |
| Vulkan | 0,392510 | 0,524400 | 1842,607961 | 410160292 |

Evidencia: `build/performance/client/logistics-1024-active/opengl/20260905-230054`
y `vulkan/20260906-035852`; huella comun
`ed1184469c83e67c2cf11775992d073cec94e5e12d1b11ec57782d9c525ba909`.
Comparacion RGB del panel `(266,122)-(1014,598)`: cero pixeles distintos en las
tres parejas. Los backends no son candidatos de una optimizacion entre si.
Vulkan incluye la incorporacion posterior de capacidades de items a once tipos
de maquinas, ajenas a los endpoints de esta escena; no es una comparacion binaria
de versiones del mod.
Estas mediciones tambien son anteriores a la correccion funcional del turno
circular del 2026-09-06. No se ha aprobado una optimizacion de ese cambio.

Las carpetas OpenGL `20260905-225801` (validacion antigua del controlador) y
Vulkan `20260905-230548` (timeout al abrir menu en la segunda pasada) no se
aceptan como series completas. El grabador de desarrollo posiciona al jugador
en el servidor y abre el MenuProvider real; esto no prueba la interaccion con
la llave ni sustituye las pruebas funcionales.

Las secciones siguientes del Controlador/red XP son historicas: aquellos
sistemas se retiraron y sus resultados no validan las tuberias universales.

## Controlador de 1.024 maquinas

Medicion estructural del 4 de septiembre de 2026 con una matriz `32x32` de
Almacenes de Experiencia reales, radio 32, menu abierto, REI ausente y huella
`3b3411bc503753051d5eb24992edb3fadf40fa091ff0ff9d43432f2edb0a2c95`.
Cada candidata OpenGL usa tres pasadas de 15 s de calentamiento y 30 s de captura
a `1280x720`.

| Metrica OpenGL | Antes | Cache de vista | Cambio |
| --- | ---: | ---: | ---: |
| Fotograma medio | 4,501855 ms | 3,851987 ms | -14,44 % |
| Fotograma p50 | 3,3497 ms | 2,9364 ms | -12,34 % |
| Fotograma p95 | 10,8963 ms | 8,6020 ms | -21,06 % |
| Fotograma p99 | 12,2804 ms | 10,0743 ms | -17,96 % |
| FPS | 192,464 | 222,297 | +15,50 % |
| CPU JVM | 2,530 % | 2,141 % | -15,37 % |
| Asignaciones | 249,5 MB/s | 105,5 MB/s | -57,69 % |

La pantalla conserva una lista filtrada/ordenada y los nombres traducidos hasta
que cambian la revision recibida, busqueda, filtro, posicion o inicializacion. La
sincronizacion del servidor sigue revisando posiciones cada 20 ticks y no congela
datos. Los 696x440 pixeles del menu fueron identicos; las 5.528 diferencias de la
captura completa quedaron fuera del panel, en el mundo animado.

La misma candidata se ejecuto tres veces con Vulkan y dimensiones efectivas
verificadas de `1280x720`:

| Metrica Vulkan | Mediana |
| --- | ---: |
| Fotograma medio | 1,847397 ms |
| Fotograma p95 | 3,3376 ms |
| Fotograma p99 | 4,7233 ms |
| FPS | 363,999 |
| CPU JVM | 1,949 % |
| Asignaciones | 170,5 MB/s |

El panel completo fue identico pixel a pixel entre las capturas OpenGL y Vulkan.
Las primeras ejecuciones Vulkan que el sistema maximizo a `1920x1009` se
invalidaron; el grabador ahora fija y verifica la resolucion antes de aceptar una
pasada.

## Red de XP de 1.024 tuberias

Tres pasadas de servidor dedicado sobre una red `32x32`, un Distribuidor, un
Almacen fuente y un Infusor destino. Huella:
`5f398309460ffb56e9893368a4989f7d3751d1d46ccc8c7e76c368463d9407f8`.

| Metrica | Mediana |
| --- | ---: |
| MSPT medio | 0,452054 |
| MSPT p95 | 0,618039 |
| TPS del perfil | 20,133333 |
| CPU JVM | 0,229134 % |
| Asignaciones | 0,559 MB/s |
| Paquetes | 0 |

JFR solo encontro una muestra dentro del Distribuidor; el coste dominante fue la
serializacion normal de mundo y chunks. No se cambio la seleccion de extremos ni
se introdujo otra cache porque no existe evidencia para alcanzar el umbral del
3 %.

## 405 Granjas de Animales y Peces

Referencia inicial del 2 de septiembre de 2026 sobre una copia del mundo `Test`.
La plantilla alterna Granjas de Animales y Peces creadas desde una granja
configurable real, conservando su aldeano y espada, con huella de cliente
`7e6422dc032c44086c255564680318a1e49dc37abf8706565f22b207349f2452`.

| Entorno | Pasadas | Media | p95 | FPS/TPS |
| --- | ---: | ---: | ---: | ---: |
| Servidor dedicado | 3 | 1,421531 MSPT | 2,143565 MSPT | 20,019987 TPS |
| OpenGL + REI | 1 | 7,972478 ms | 11,2752 ms | 114,565 FPS |
| Vulkan + REI | 1 | 7,184991 ms | 9,4147 ms | 125,668 FPS |

Ambos backends produjeron una captura no vacia con las 405 maquinas y sus bases
alternadas. Las pasadas de cliente son un baseline funcional inicial; la matriz
de publicacion con tres pasadas, sin REI, escalas e idiomas permanece aplazada
hasta congelar funcionalidades.

## 405 Granjas de Zombis activas

Medicion del 28 de agosto de 2026 con una copia fija del mundo `Test`, 405
Granjas de Zombis activas en un volumen `9x9x5`, camara fija, REI, resolucion
`1920x1080`, 15 s de calentamiento y 30 s de captura. Cada cifra es la mediana
de tres arranques limpios. Los valores exactos se conservan en
`results/2026-08-28-zombie-farm-405.csv`.

### Cliente Vulkan

| Metrica | Antes | Despues | Cambio |
| --- | ---: | ---: | ---: |
| FPS | 17,965 | 45,338 | +152,37 % |
| Fotograma medio | 54,024 ms | 21,141 ms | -60,87 % |
| Fotograma p95 | 60,479 ms | 23,488 ms | -61,16 % |
| Fotograma p99 | 64,782 ms | 28,792 ms | -55,56 % |
| Asignaciones | 1.764,8 MB/s | 244,8 MB/s | -86,13 % |
| Memoria residente | 2.041,3 MB | 1.859,7 MB | -8,90 % |
| Paquetes/30 s | 12.652 | 3.643 | -71,21 % |
| Bytes/30 s | 14.477.657 | 1.044.092 | -92,79 % |

El mismo candidato en OpenGL dio 49,551 FPS, 19,646 ms medios, 21,745 ms p95
y 255,5 MB/s de asignaciones. Las capturas de ambos backends conservan la misma
geometria, entidades, iluminacion y composicion.

Se conservaron dos cambios independientes:

- Las entidades de previsualizacion viven ahora en caches debiles ligadas a la
  Block Entity. El estado visual sigue extrayendose y la luz sigue leyendose en
  cada fotograma cuando corresponde.
- El progreso de las granjas usa su `ContainerData`; ya no envia el NBT completo
  de inventarios, filtros y botin cada segundo. Los cambios visibles, slots y
  ciclos completos siguen sincronizandose en el mismo instante.

JFR situa ahora el coste principal en la emision real de vertices de los modelos
(`BufferBuilder` y subida de buffers). No se aplico LOD, distancia adicional,
reduccion de modelos ni una ruta especifica de backend porque alterarian el
contenido visible o aumentarian el riesgo sin equivalencia demostrada.

### Servidor dedicado

La misma plantilla, con sus chunks forzados antes del calentamiento, obtuvo
2,474609 MSPT medios, 3,640878 MSPT p95 y 20,013 TPS. El procesamiento propio de
`ZombieFarmBlockEntity` represento alrededor del 1,33 % de las muestras JFR; no
se introdujo un refactor mecanico de servidor porque no alcanzaria el umbral y
arriesgaria tiempos o tiradas aleatorias.

## Matrices mixtas de 405 maquinas

### Animales y Peces

Revalidacion del 2 de septiembre de 2026 sobre una matriz `9x9x5` de 405
granjas activas alternando Animales y Peces, clonadas de maquinas reales. Las
tres pasadas por backend comparten la huella de plantilla
`7e6422dc032c44086c255564680318a1e49dc37abf8706565f22b207349f2452`,
camara `-218 -57 -208 -90 10`, REI, resolucion `1424x855`, 15 s de
calentamiento y 30 s de captura.

| Ruta | Ejecuciones | FPS | Media | p95 | Asignaciones |
| --- | ---: | ---: | ---: | ---: | ---: |
| Cliente OpenGL | 3 | 109,537 | 8,325 ms | 11,032 ms | 103,5 MB/s |
| Cliente Vulkan | 3 | 130,046 | 6,773 ms | 8,647 ms | 123,4 MB/s |
| Servidor dedicado | 3 | 20 TPS | 1,422 MSPT | 2,144 MSPT | 1,68 MB/s |

Las capturas muestran la misma geometria, bases, orientacion y contenido. No se
exige igualdad binaria entre backends porque agua y entidades se capturan en
instantes distintos. Esta serie cierra una referencia funcional; no se atribuye
una mejora ni se conserva una optimizacion nueva a partir de ella.

Medicion del 28 de agosto de 2026 con copias verificadas del mundo `Test`, una
matriz `9x9x5`, camara fija, REI, `1920x1080`, 15 s de calentamiento y 30 s de
captura. Cada cifra es la mediana de tres arranques. Los datos completos estan en
`results/2026-08-28-machine-matrices-405.csv`.

Las plantillas alternan las cuatro familias de granjas de entidades, ocho tipos
de maquina de Aldeanos o seis tipos de maquina de Piglins. Se verificaron sus
Block Entities antes de medir; las mediciones de servidor fuerzan todos los
chunks de la matriz.

### Cliente

| Familia | Backend | FPS | Media | p95 | Asignaciones |
| --- | --- | ---: | ---: | ---: | ---: |
| Granjas de entidades | Vulkan | 59,282 | 16,099 ms | 18,260 ms | 268,2 MB/s |
| Granjas de entidades | OpenGL | 65,150 | 14,909 ms | 18,751 ms | 341,3 MB/s |
| Maquinas de Aldeanos | Vulkan | 64,198 | 14,865 ms | 17,324 ms | 400,7 MB/s |
| Maquinas de Aldeanos | OpenGL | 72,022 | 13,483 ms | 16,680 ms | 393,0 MB/s |
| Maquinas de Piglins | Vulkan | 47,306 | 20,326 ms | 22,673 ms | 634,8 MB/s |
| Maquinas de Piglins | OpenGL | 43,514 | 22,316 ms | 27,245 ms | 361,7 MB/s |

Las capturas OpenGL y Vulkan conservan la misma composicion y todos los modelos.
Las Granjas de Zombis, Esqueletos, Creepers y Saqueadores usan la misma estrategia
de cache debil de entidad y estado visual; no queda una optimizacion exclusiva de
la Granja de Zombis.

Una pasada diagnostica de una ejecucion por tipo dio 321,9 FPS para el Trocador
normal, 245,0 para el Trocador de Netherita, 292,7 para el Cultivo y 324,8 para
la Cantera. No se usa como resultado estadistico. JFR situa el coste de la matriz
mixta de Piglins en vertices, modelos de bloque y ordenacion de capas distintas,
no en una unica Block Entity ni en la logica del servidor.

### Servidor dedicado

| Familia | MSPT medio | MSPT p95 | TPS | Asignaciones |
| --- | ---: | ---: | ---: | ---: |
| Granjas de entidades | 1,933302 | 2,805669 | 20,019987 | 6,85 MB/s |
| Maquinas de Aldeanos | 1,387473 | 1,916112 | 20,026658 | 3,22 MB/s |
| Maquinas de Piglins | 1,421500 | 2,305432 | 20,019987 | 3,36 MB/s |

Esto confirma que la diferencia de Piglins es grafica: su coste de servidor queda
junto al de Aldeanos y muy lejos del limite de 50 ms por tick.

### Oclusion descartada

Se probo omitir previsualizaciones internas solo cuando centro y ocho esquinas
quedaban detras de bloques opacos. En la matriz encerrada en piedra redujo las
asignaciones un 26,12 %, pero solo mejoro los FPS un 1,35 %. En Piglins visibles
empeoro los FPS un 9,90 % y el p95 un 14,59 %.

Una segunda variante reutilizo la visibilidad dentro de cada tick. Redujo las
asignaciones un 42,64 %, pero aun empeoro los FPS un 5,21 % y el p95 un 7,39 %.
Ambas variantes fueron retiradas por superar el limite de regresion. No queda
codigo de trazado de visibilidad ni ramas especificas de OpenGL/Vulkan.

## Estabilizacion 1.0.0

Esta pasada no modifica ninguna ruta de produccion medida. Se conservaron las
optimizaciones aceptadas que aparecen debajo y no se reintrodujo ninguna
hipotesis descartada. Las herramientas ahora exigen un manifiesto y la misma
huella de plantilla para baseline y candidato; no se publica una mejora nueva
sin mundos activos, bloqueados, multijugador y cliente comparables.

La referencia previa al nucleo de granjas y al catalogo de datapacks esta en
`baselines/stabilization-1.0.0.json`, con commit, estado del arbol y SHA-256 del
JAR. El refactor se acepta por equivalencia determinista y GameTests; no se le
atribuye una mejora de rendimiento hasta ejecutar la plantilla `mob-farms`.

El candidato posterior esta registrado en
`baselines/stabilization-1.0.0-candidate.json`. Dos ejecuciones consecutivas de
`clean releaseCheck` del 25 de agosto generaron un JAR identico de 1.813.690
bytes con SHA-256
`B4830A7A27F7A53997641012BAD3BD2E319F703A6432E290705D9C70DAF4386D`.

La revalidacion pura de esta candidata produjo:

| Ruta | Ejecuciones/casos | Anterior | Actual | Cambio |
| --- | ---: | ---: | ---: | ---: |
| Insertador de salidas | 3 x 250.000 | 38,247 ms | 22,623 ms | +40,85 % |
| Tooltips perezosos | 5 x 2.000.000 | 32,939 ms | 11,296 ms | +65,71 % |
| Cache candidata Autotrader | 5 x 5.000.000 | 7,458 ms | 7,519 ms | -0,82 % |

La cache del Autotrader sigue retirada. Un smoke test no comparativo de 1.024
maquinas inactivas dio 1,691120 MSPT medio y 1,914873 p95; solo certifica el
ejecutor, la carga y el cierre RCON actuales.

## Cambios aceptados

### Insertador de salidas

Prueba aleatoria de 250.000 inventarios por ejecucion, con equivalencia de
capacidad, contenido y orden de slots.

| Ruta | Mediana |
| --- | ---: |
| Simulacion anterior | 76,037 ms |
| Insertador compartido | 48,255 ms |
| Mejora | 36,54 % |

### Maquinas inactivas

Medicion historica del 2 de agosto de 2026 con 1.024 maquinas, tres ejecuciones
calentadas y el mismo mundo.

| Metrica | Antes | Despues | Cambio |
| --- | ---: | ---: | ---: |
| MSPT medio | 1,572739 | 1,240755 | -21,11 % |
| MSPT p95 | 2,576717 | 1,561241 | -39,41 % |

Se conserva `MachineActivityController` con retornos tempranos. Los contadores
siguen avanzando exactamente por tick cuando una maquina esta activa.

### Tooltips de encantamientos

Medicion del 9 de agosto de 2026, cinco ejecuciones y 250.000 casos aleatorios de
equivalencia por ejecucion. Escenario comun: objeto sin encantamientos por encima
de su limite.

| Ruta | Mediana |
| --- | ---: |
| Mapa creado siempre | 48,247 ms |
| Mapa perezoso | 13,704 ms |
| Mejora | 71,60 % |

Solo se evita crear un `HashMap` vacio. Texto, color y orden del tooltip no cambian.

## Hipotesis retiradas

- Ticker dinamico mediante un estado `ACTIVE`: menos del 10 % tras los retornos
  tempranos y mayor riesgo de diferencias de tick.
- Cache de preparacion del Autotrader: la repeticion final de cinco ejecuciones dio
  12,479 ms frente a 11,605 ms, solo un 7,00 %. Todo el cambio de produccion fue
  retirado.
- Cache de posiciones/contextos en cinco renderizadores: la candidata empeoro la
  mediana de 1,865/3,295 ms (media/p95) a 5,620/17,592 ms. Se restauro exactamente
  el codigo anterior.
- Snapshots compactos de Block Entity, agrupacion de paquetes e intercambio masivo:
  no se conservaron cambios sin una plantilla multijugador comparable.
- Caches adicionales de REI o textos: JFR no mostro una ruta propia con peso
  suficiente en la escena disponible.

## OpenGL y Vulkan

Escena fija de 64 maquinas, 15 s de calentamiento y 5 s de medicion. Son pruebas
funcionales de una ejecucion, no una comparacion estadistica entre backends.

| Backend | Media | p95 | Estado |
| --- | ---: | ---: | --- |
| OpenGL | 1,874 ms | 3,187 ms | 64 maquinas completas |
| Vulkan | 1,161 ms | 1,873 ms | 64 maquinas completas |

Las capturas tienen la misma geometria y composicion. Solo 44 de 921.600 pixeles
difieren mas de dos niveles de canal; la diferencia maxima es 12. REI 26.2.821
carga y cierra correctamente en ambos backends. Sus avisos `@OnlyIn` pertenecen
al propio REI.

## Control vanilla

Cinco ejecuciones OpenGL de 10 s, con mundo y camara fijos:

| Variante | Media | p95 |
| --- | ---: | ---: |
| Sin Trading Cells | 1,285 ms | 2,836 ms |
| Con Trading Cells | 1,353 ms | 2,745 ms |

El resultado es inconcluso: la ruta media varia entre 0,799 y 4,959 ms aun sin el
mod, mientras media y p95 cambian en sentidos opuestos. El comparador rechaza la
estabilidad por +5,29 % en la media; no se atribuye causalidad ni se publica una
mejora. Las cinco parejas de capturas son visualmente iguales dentro de un nivel
de canal.

## Servidor dedicado

La plantilla vanilla y su medicion alcanzaron `Done`, guardaron el mundo y se
cerraron mediante RCON. No aparecen `LocalPlayer`, `ClassNotFoundException` ni
el mod cliente `trading_cells_performance` en el servidor. El mensaje de
generador plano `No key layers in MapLike[{}]` procede de la configuracion
vanilla de la plantilla y no de Trading Cells.

## Planificador de extracciones: refactor 2026-11-27

Cinco JVM independientes; las 31 rondas medidas por JVM incluyen ambos
tamanos de cola. Checksums equivalentes en las cinco ejecuciones.

| Variante | Mediana |
| --- | ---: |
| PriorityQueue anterior | 9,972 ms |
| ExtractionSchedule de produccion | 9,687 ms |
| Diferencia de medianas | -2,86 % |

Las diferencias individuales oscilaron entre -1,70 % y +7,85 % de mejora.
Se conserva el refactor por separacion de responsabilidades, no por una
aceleracion demostrada. No permite inferir MSPT, FPS ni coste de memoria
del servidor. CSV: build/performance/extraction-schedule/20261127-refactor/runs.csv.
La comparacion global requiere una baseline anterior equivalente y las
plantillas de la matriz, no disponibles/verificadas para esta intervencion.

## Referencia nueva de 1024 maquinas inactivas - 2026-11-27

Se detectaron solo 896 posiciones en la carga anterior. Se completaron
128 Autotraders, con ocho regiones disjuntas de 128 bloques. Las tres
gamerules actuales fueron aceptadas por Minecraft 26.3; el servidor
confirmo los ocho fills de 128 bloques y escucho RCON en localhost.
Mundo nuevo de ensayo (no se usa el mundo Test del usuario).

| Metrica | Valor |
| --- | ---: |
| Calentamiento | 15 s |
| Medicion | 30,02 s |
| Ticks medidos | 606 |
| MSPT medio | 0,897083 |
| MSPT p95 | 1,328502 |
| MSPT p99 | 1,499278 |
| Asignaciones JVM (bytes/s) | 3355443,2 |

Una pasada, sin pareja historica ni inferencia estadistica. La referencia
corresponde al codigo inmediatamente anterior al aislamiento de face()
y del pedestal de esta misma jornada. No certifica las maquinas activas,
logistica ni render. Los valores de JFR no son una medida exclusiva del mod.

Evidencia: build/performance/results/idle-machines/20261127-reference01/
(runs.csv, metadata.json, template, JFR y reference-identity.json).
Fingerprint de plantilla: 1d915bfd066d997e1584de3e400b3259b89b16457e1942a3cc6ec4a8ceb6b634.
Classpath de desarrollo: 896fa44ee55c1a17af0a7090366c22d06251267b41e76e28530188c57a3ffbd0.
JAR contemporaneo: eb1ba62c1baedba27c0453df9a488e67a7d718709b0c494b906037e41ce55c8d.

## Reconstruccion de las cuatro plantillas logisticas - 2026-11-27

Mundos nuevos e independientes, origen (64, 80, 64), versiones 26.3.0 /
26.3.0.103. Se acredita colocacion de 1024/4096 tuberias, mejora fisica
diamond_pipe_upgrade, receptor en FillExperienceStorage y conservacion
exacta de 2147483647 puntos de XP. Las cantidades son muestras de admision
con tick congelado, no tasas ni medidas de rendimiento.

| Escenario | XP origen | XP receptor |
| --- | ---: | ---: |
| logistics-1024-idle | 2147483647 | 0 |
| logistics-1024-active | 2147453647 | 30000 |
| logistics-4096-idle | 2147483647 | 0 |
| logistics-4096-active | 2147403647 | 80000 |

Directorios: build/performance/templates/<escenario>-20261127-verified01/
(manifiesto, workload-verification.json y log de preparacion).
Fingerprints verificados nuevamente con validate_manifest:

- 1024 idle: dfaddba577a29b9a3c96adfeafafadaabc437de5fda9df9ec2cc2abcce324cf4
- 1024 active: 7d30465d2864e68b8e3a34fc2316967672aba4ac7e68b4ba84a580656bdaf1fe
- 4096 idle: b196726c89f235793e1c87f89d3fb0e4741a2a2233865f0090bd81b0cfb5a995
- 4096 active: cf4df10cb4a928855c60000280c58afdd513f561b1650765e633a54436a38804

Runtime de desarrollo: 0ebf1379922d1e5a6ad66151ae9cf29cc04648dcc8107e0f0870064a50334321.
Identidad y JAR contemporaneo en build/performance/results/audit-20261127/.
Las plantillas historicas ya no son comparables; se trata de nuevas
cargas acreditadas, listas para mediciones repetidas.

### Referencia real: 4096 tuberias activas (2026-11-27)

Una ejecucion de la plantilla verificada `logistics-4096-active-20261127-verified01`, con 15 s de calentamiento y 30,01 s medidos: 607 ticks, 0,588433 ms/tick de media, p95 0,810245 ms y p99 0,866721 ms (JFR). RC0. La lectura independiente del NBT de los mundos guardados confirma que el origen pierde 9.530.000 XP y el receptor gana exactamente esa cantidad (1.190.000 a 10.720.000 XP), conservando 2.147.483.647 XP totales. El delta abarca toda la ejecucion del servidor, no solo la ventana medida; no representa una tasa de transferencia medida. Artefactos: `build/performance/results/logistics-4096-active/20261127-reference01/`, incluido `saved-activity-verification.json`. Una sola ejecucion constituye referencia inicial, no comparacion estadistica ni certificacion global.

### Referencia estructural repetida: 4096 tuberias activas

Tres replicas nuevas de 15 s de calentamiento y 30 s de medicion, RC0.
No se incluye la pasada piloto anterior en las medianas.

| Replica | MSPT medio | p95 | p99 | XP transferidos durante la ejecucion completa |
| --- | ---: | ---: | ---: | ---: |
| 1 | 0,506064 | 0,755812 | 0,943407 | 9510000 |
| 2 | 0,630998 | 0,919510 | 1,077194 | 9530000 |
| 3 | 0,629711 | 0,868771 | 1,117193 | 9510000 |
| Mediana | 0,629711 | 0,868771 | 1,077194 | 9510000 |

Mediana de 20,006669 TPS y 699050,667 bytes/s de asignaciones JVM.
Las tres replicas verifican cada una de las 4096 block entities en sus
posiciones, mejora fisica, modo de ambas caras, receptor habilitado y
conservacion de 2147483647 XP. Las cuatro plantillas originales tambien
superan la inspeccion NBT y conservan sus fingerprints.

Evidencia: build/performance/results/logistics-4096-active/20261127-structural01/
(runs.csv, summary.csv, metadata.json, tres JFR, saved-matrix-verification.json
y runtime-identity-observation.json). La huella de fuente, runtime y JAR
observada al inicio de la tercera replica coincide con la version 210/210
GameTests. No se modifica Java durante la campania.

Esta es una referencia de la version actual, no una pareja historica
baseline/candidato. La variacion entre replicas se conserva, no se descarta.
Faltan las replicas estructurales de los otros tres escenarios logisticos,
las cargas de maquinas, comercio y granjas, y el cliente.

## Matriz logistica estructural completa - 2026-11-27

Tres replicas por escenario, 12 en total; 15 s de calentamiento y 30 s de medida.
Las nueve replicas nuevas y sus verificaciones persistidas terminaron RC0.

| Escenario | Replicas | Mediana MSPT | Mediana p95 | XP por ejecucion completa |
| --- | ---: | ---: | ---: | --- |
| logistics-1024-idle | 3 | 0.351270 | 0.565457 | 0, 0, 0 |
| logistics-1024-active | 3 | 0.528235 | 0.671256 | 9530000, 9530000, 9530000 |
| logistics-4096-idle | 3 | 0.390883 | 0.544969 | 0, 0, 0 |
| logistics-4096-active | 3 | 0.629711 | 0.868771 | 9510000, 9530000, 9510000 |

Los 12 mundos conservan 2147483647 XP y todas las posiciones esperadas.
No hay transferencia en idle; las cargas activas tienen un origen y un receptor.
No se extrapola a muchas extracciones independientes ni se calcula mejora historica.
Resumen: build/performance/results/audit-20261127/logistics-matrix-structural01.json.
Cada escenario conserva sus runs.csv, summary.csv, JFR y saved-matrix-verification.json.
Huellas de fuente, runtime de desarrollo y JAR observadas al final coinciden con la version 210/210 GameTests.
Se localizo HEAD b859c54 como candidato a baseline aislada con las mismas versiones y task de rendimiento;
aun no se ha compilado ni acreditado su equivalencia.

## Matriz de 256 generadores, referencia estructural - 2026-11-27

Dos plantillas creadas en Minecraft y verificadas en NBT: 256 activos
(416 FE por maquina, 15896 ticks de combustion restantes, 63 bloques
de carbon) y 256 bloqueados (32000 FE, 16000 ticks, 63 bloques).
Tres replicas por estado, 15 s de calentamiento y 30 s de medicion.
Las seis terminaron RC0 y pasaron el verificador individual.

| Estado | Mediana MSPT | Mediana p95 | FE producidos durante cada ejecucion completa |
| --- | ---: | ---: | --- |
| Activo | 1,075937 | 1,444783 | 976896, 974848, 973824 |
| Bloqueado | 1,257547 | 1,590949 | 0, 0, 0 |

Los activos preservan su potencial energetico y los bloqueados conservan
exactamente energia, combustible y combustion restante. La diferencia
entre estados no prueba una regresion ni atribuye coste a un metodo
concreto. Referencias de una familia, no una matriz mixta.

Plantillas: build/performance/templates/generators-256-{active,blocked}-20261127-verified01.
Resultados: build/performance/results/{active,blocked}-machines/generators-256-20261127-structural01.
Resumen y huellas: build/performance/results/audit-20261127/generators-256-matrix-structural01.json.
Identidad del codigo y binarios coincide con la version 210/210 GameTests.

## Admision de 256 canteras activas y bloqueadas - 2026-11-27

Se construyeron dos mundos de ensayo nuevos, con aldeano adulto, pico y
mejora de velocidad de netherita, ciclo de 20 ticks. Las 256 activas
completaron 5 ciclos cada una (1280 en total) y almacenaron 3140 items;
entre 1 y 5 ranuras ocupadas por maquina. Las 256 bloqueadas guardaron
442368 bloques en 27 ranuras llenas por maquina, sin desgaste ni avance.
Ambas conservan un resultado pendiente valido por cantera.

Primer intento bloqueado rechazado: RCON cerro la conexion durante el
comando largo de preparacion de salidas. Se conserva el mundo incompleto
sin manifiesto en quarries-256-blocked-20261127-verified01. El servidor
se cerro limpiamente. Se dividio la carga en tres comandos de nueve
ranuras antes de clonar, con ticks congelados y una prueba de longitud.
Segundo intento RC0, todas las posiciones verificadas en NBT.

- Activa: build/performance/templates/quarries-256-active-20261127-verified01.
  SHA: 84600b21c84c6172db15c06de50a112fd1fda1dee3552eb55c259cd19b91b4b9.
- Bloqueada: build/performance/templates/quarries-256-blocked-20261127-verified02.
  SHA: 09800ef0242f3b8800dee7015f33c3c11fc41e4cd8b542cb9f183a8897ed4699.

Diez nuevas pruebas Python, 50/50 totales. El verificador rechaza cambios
indebidos de inventario, desgaste, progreso o pendiente; no afirma
igualdad de secuencias de RNG ni oraculo exacto de botin aleatorio.

### Pilotos de canteras, 256 por estado

Ambas ejecuciones RC0, 15 s de calentamiento y 30 s de medicion.
| Estado | MSPT medio | p95 | Ciclos adicionales | Objetos adicionales |
| --- | ---: | ---: | ---: | ---: |
| Activas | 1,146343 | 2,159501 | 12032 | 29765 |
| Bloqueadas | 0,548842 | 0,718517 | 0 | 0 |

Cada activa completo 47 ciclos, sin perder los stacks previos. Las
bloqueadas conservaron las 27 salidas llenas, el desgaste, el progreso y
el resultado pendiente. Los deltas abarcan toda la ejecucion, no solo
la ventana JFR. Solo un piloto por estado, no referencia estructural.
Resultados: build/performance/results/{active,blocked}-machines/quarries-256-20261127-pilot01.
Resumen: build/performance/results/audit-20261127/quarries-256-matrix-pilot01.json.
Identidad de codigo, runtime y JAR conservada.

## Referencia estructural de 256 canteras activas y bloqueadas

Tres replicas nuevas por estado, 15 s de calentamiento y 30 s de medida,
6/6 RC0. No se incluyen los pilotos en las medianas.

| Estado | Mediana MSPT | Mediana p95 | Ciclos adicionales por replica | Objetos adicionales por replica |
| --- | ---: | ---: | --- | --- |
| Activo | 1,077436 | 2,350670 | 12032, 12032, 12032 | 30081, 29602, 29802 |
| Bloqueado | 0,467786 | 0,648566 | 0, 0, 0 | 0, 0, 0 |

Mediana de asignaciones JVM: 15099494,4 bytes/s activo,
1118481,067 bytes/s bloqueado. Las activas completan 47 ciclos cada una
en cada ejecucion completa; no disminuye ni se sustituye ningun stack
previo. Las bloqueadas conservan todas las 27 salidas llenas, progreso,
desgaste, material, vista previa y resultado pendiente. El botin
aleatorio no es un oraculo exacto de cantidades ni una tasa JFR.
Se acredita esta familia de maquinas, no una matriz mixta.
Resultados: build/performance/results/{active,blocked}-machines/quarries-256-20261127-structural01.
Resumen: build/performance/results/audit-20261127/quarries-256-matrix-structural01.json.
Huellas de codigo de produccion, runtime y JAR sin cambios.

## Sonda funcional de comercio masivo

GameTest villager_bulk_trade_2304 paso: 2304 operaciones de compra en
un QUICK_MOVE, 2304 panes, 0 esmeraldas restantes, 10378 XP de recompensa,
4858 XP de carrera final y un snapshot personalizado consolidado.
Latencia puntual de la llamada 141,4603 ms. Es una sonda funcional en
servidor GameTest con jugador simulado; no cumple tres replicas ni
RNG fijo, no mide RTT, render ni dos clientes. No se da por completado
el escenario bulk-trades de la matriz. Referencia:
build/performance/results/audit-20261127/bulk-trade-probe01.json.

## Comercio manual y automatico: tres sondas repetidas

Tres arranques distintos de GameTestServer, los tres RC0 y 212/212.
El piloto anterior queda excluido. Oferta fija de maestro, sin cambios
de carrera ni multiplicador de precio, mismo inventario y oraculos.
La nueva prueba Autotrader usa dos pagos (256 esmeraldas y 256 trigos),
20 llamadas con salida llena, 128 compras, guardado/carga NBT en nueva
entidad de bloque, 128 compras y 20 llamadas sin pago. Verifica cada
saldo de entrada/salida, XP de carrera exacta, XP almacenada conservada
al recargar y recompensa dentro de 3..6 por compra. Solo se mide el
tiempo de las 256 llamadas productivas, sin incluir preparacion ni
recarga. Es una prueba del estado de inventario reconstruido, no una
prueba de descarga real de chunk ni de entidades de item externas.

| Replica | 2304 compras manuales (ms) | XP manual | 256 automaticas (ms) | XP automatica |
| --- | ---: | ---: | ---: | ---: |
| 1 | 110.834000 | 10329 | 37.034600 | 1174 |
| 2 | 128.262700 | 10338 | 35.392600 | 1135 |
| 3 | 104.985400 | 10342 | 34.145900 | 1148 |
| Mediana | 110.834000 | - | 35.392600 | - |

Cada click manual confirma un unico snapshot de ofertas, no un unico
paquete de red total. Las tres latencias manuales superan el presupuesto
de 50 ms de un tick: candidato a perfilado, no atribucion causal ni
comparacion historica. Las latencias automaticas no representan MSPT
de un servidor con 256 maquinas: son llamadas consecutivas sobre una
maquina. RNG de recompensa no fijado, sin calentamiento JIT dedicado
ni cliente real. No cierra el escenario formal bulk-trades ni el
requisito de dos clientes. Se conserva la identidad de produccion.
Evidencia: build/performance/results/audit-20261127/trade-repeated-reference01.json
y trade-repeated-01/02/03.log.

## Comparacion alternada de la optimizacion de descuentos - 2026-11-27

La primera comparacion de cinco replicas por version (212 GameTests
frente a 213) dio 120,741 -> 97,657 ms manual y 30,674 -> 31,749 ms
automatico. No era suficientemente comparable: habia un test nuevo
y los grupos se ejecutaron en bloques separados.

Se repitieron diez arranques con los mismos 213 GameTests, en cinco
pares alternados baseline/candidate y candidate/baseline. Se conservaron
las dos versiones exactas de TradeDiscountPolicy y TemporaryTradeDiscountStore
y se verificaron sus huellas. Sin JFR activo durante las medidas.
Todos los arranques pasaron, incluyendo descuentos persistidos, 2304
compras manuales y 256 automaticas con bloqueo y recarga NBT.

| Par | Original manual (ms) | Candidato manual (ms) | Original auto (ms) | Candidato auto (ms) |
| --- | ---: | ---: | ---: | ---: |
| 1 | 124.661500 | 82.363700 | 38.349600 | 28.458000 |
| 2 | 110.472300 | 103.627900 | 31.755100 | 32.506100 |
| 3 | 103.675200 | 101.510700 | 36.875600 | 28.801100 |
| 4 | 104.066300 | 92.304100 | 46.595400 | 36.469100 |
| 5 | 101.728300 | 109.441300 | 31.527300 | 40.841900 |
| Mediana | 104.066300 | 101.510700 | 36.875600 | 32.506100 |

Decision: NO ADOPTAR el candidato. La mediana manual mejora 2,456 %,
inferior al minimo local del 3 %, mientras la automatica mejora 11,849 %.
No se reproduce la regresion automatica en esta segunda comparacion;
no se demuestra que exista una regresion causal. Los dos archivos
productivos se restauraron byte a byte a su estado previo, sin tocar
cambios ajenos. Se conservan el GameTest de descuentos y el perfilador
opcional. No se afirma una mejora de rendimiento en produccion.
Las medidas son sondas GameTest, sin calentamiento JIT dedicado, RNG
fijado ni clientes reales. No cierran el escenario formal bulk-trades.
El perfil enfocado anterior tiene 44 muestras de ejecucion del click,
33 de notifyTrade, 14 de preparePrices y 10 de markOffer (anidadas).
Siguiente investigacion: reducir el coste de identidad/serializacion
sin cambiar descuentos, reputacion, pagos ni sincronizacion; considerar
un arnes con calentamiento y control de estado antes de nuevos cambios.

Evidencia: build/performance/results/audit-20261127/trade-paired01/
(comparison.json, variants.json, runs.jsonl, logs, variantes y ejecutor).

## Piloto de comercio con calentamiento JIT - 2026-11-27

Codigo de produccion original restaurado, misma identidad de fuente,
clases, recursos y JAR. GameTests 213/213, RC0. Cada tipo realiza
12 rondas de calentamiento y 15 medidas, con maquinas, comerciantes
e inventarios nuevos y oraculos completos en cada ronda.

| Tipo | Primer ronda (ms) | Mediana calentamiento (ms) | Mediana medida (ms) | Min-max medida (ms) |
| --- | ---: | ---: | ---: | --- |
| Manual (2304) | 111,4318 | 40,4538 | 14,0769 | 12,4276-29,5496 |
| Automatico (256) | 19,2361 | 10,6895 | 9,8681 | 6,8324-13,0970 |

La sonda fria anterior no caracteriza el rendimiento estabilizado.
Todas las 15 medidas manuales de este piloto quedan bajo 50 ms; el
primer click sigue superando ese presupuesto. Una JVM, no prueba
estadistica de rendimiento de produccion ni certificacion de la matriz.
Logs: trade-warmed-pilot01.gradle.log/server.log en audit-20261127.

### Comparacion calentada interrumpida

Primer par completo, 213/213 en ambos: original 12,565 ms manual y
8,453 ms automatico; candidato 12,595 ms manual y 10,808 ms automatico.
En el segundo arranque candidato, storm_charged_explosion_drop fallo
(0 fragmentos frente a 1 al tick 60), aunque las 27 rondas por tipo de
comercio terminaron. RC1 invalida el arranque completo. Se rechazo la
comparacion incompleta, se restauraron las dos clases originales por
SHA-256 y la validacion check + runGameTestServer final dio 213/213 RC0.
No se extrapola un par a cinco ni se atribuye Storm al cambio de comercio.
Evidencia: audit-20261127/trade-warmed-paired01/interrupted.json y logs.

## Comercio: aceptacion del candidato con calentamiento (2026-11-28)

La segunda campana completa quedo invalidada en el tercer par por
storm_lethal_hits_raw_loot, tambien en la validacion original posterior.
Se conserva toda la evidencia; no se mezcla con esta comparacion.
Los tres fallos historicos de botin cruzaban un limite de chunk respecto
al origen del escenario. Es una correlacion, no demostracion causal.
La prueba comparte ahora el recinto de combate 33 x 8 x 33, con centro
cargado y en entity ticking; 40/40 repeticiones. El primer recinto
33 x 3 x 33 obstruia el haz del soldador y fue rechazado. Oraculos de
dano, transformacion y botin crudo intactos.

Se separa la medida de la regresion funcional: filtro oficial
trading_cells:*bulk_trade*, exactamente dos GameTests comerciales,
cinco JVM por variante en orden alternado, 12 calentamientos y 15
medidas por tipo y JVM. Check y suite completa 213/213 antes y despues.
Mismos dos archivos candidatos, mismos umbrales (manual >=3 % de mejora,
automatico <=1 % de regresion), sin JFR durante las medidas.

| Par | Manual original ms | Manual candidato ms | Auto original ms | Auto candidato ms |
| --- | ---: | ---: | ---: | ---: |
| 1 | 12.630600 | 11.343900 | 8.148500 | 7.937600 |
| 2 | 14.075500 | 12.120200 | 9.502500 | 8.062800 |
| 3 | 13.708200 | 10.951000 | 7.691500 | 9.244700 |
| 4 | 13.171900 | 13.676200 | 9.242200 | 7.520800 |
| 5 | 14.531600 | 17.984400 | 10.244900 | 7.817300 |
| Mediana de medianas | 13.708200 | 12.120200 | 9.242200 | 7.937600 |

ADOPTAR. Mejora local medida: manual 11,584 %, automatico 14,116 %.
Mediana del primer click: 131,2548 -> 98,6527 ms; primer lote auto
31,1074 -> 31,3071 ms. Diagnosticos en frio, no criterios primarios.
Se conserva el candidato limitado a TradeDiscountPolicy y
TemporaryTradeDiscountStore. No hay cambios de mecanica, claves NBT
ni protocolo. Se modifica la identidad del JAR: los benchmarks
estructurales anteriores siguen siendo evidencia de su propia version,
no certificacion del nuevo binario. No se fija RNG de recompensa ni
se usan clientes reales; no cierra la matriz formal bulk-trades/MSPT.
Evidencia: audit-20261127/trade-warmed-paired03/ (comparacion, logs,
variantes exactas, huellas de pruebas y accepted-identity.json).

## Granjas de criaturas: referencia zombi 256 (2026-11-28)

Cinco plantillas admitidas por NBT: active, paused, partial_output,
full_output y xp_only, 256 instancias cada una. Estado inicial activo:
1024 desgaste, 5120 XP, 1080 objetos; parcial: 214072 objetos
(212992 de relleno), 1024 desgaste y 5120 XP; solo XP: 5120 XP,
1024 desgaste, cero objetos; pausa: cero avance; llena: 442368
objetos de relleno, 256 pendientes, 256 desgaste y 1280 XP.

Medidas estructurales de active/full_output: tres arranques por estado,
15 s calentamiento y 30 s JFR, sin clientes reales. Produccion:
9216 ciclos por arranque (36 por granja), 46080 XP por arranque,
objetos 9489/9482/9489, total 28460. No disminuye ninguna pila previa.
Las tres bloqueadas conservan exactamente inventario, progreso, cola,
desgaste y XP; cero ciclos nuevos.

| Estado | Mediana media MSPT | Mediana p95 MSPT | Mediana p99 MSPT | Asignacion B/s | TPS perfilado |
| --- | ---: | ---: | ---: | ---: | ---: |
| active | 1.472727 | 4.243590 | 4.943456 | 28101836.800 | 20.166667 |
| full_output | 0.463851 | 0.582636 | 1.077003 | 1118481.067 | 20.013342 |

El tiempo de tick y asignacion son del servidor completo, no costes
exclusivos de granjas. Los contadores de produccion corresponden al
arranque completo, no solo a la ventana JFR. El botin es aleatorio.
Se mantiene la identidad productiva aceptada en trade-warmed-paired03;
no se modifica gameplay ni se afirma una mejora frente a otro binario.
Quedan las tres plantillas restantes por medir y las otras familias
por ampliar. Evidencia: audit-20261127/mobfarm-zombie-256-matrix-structural01.json
y results/mob-farms/zombie-256-{active,full_output}-20261128-structural01.

## Granjas de zombis: matriz de cinco estados completada (2026-11-28)

Se completaron las nueve replicas restantes (pausa, salida parcial,
solo XP); se volvieron a leer los 15 mundos finales y se comprobaron
sus oraculos, huellas de plantilla e identidad del binario. Tres
replicas por estado, 15 s calentamiento y 30 s JFR; los contadores
de produccion incluyen el arranque completo.

| Estado | Mediana media MSPT | Mediana p95 MSPT | Mediana p99 MSPT | Asignacion B/s | TPS perfilado | Ciclos totales | Objetos nuevos | XP nueva |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| active | 1.472727 | 4.243590 | 4.943456 | 28101836.800 | 20.166667 | 27648 | 28460 | 138240 |
| paused | 0.374719 | 0.460200 | 0.480959 | 1118481.067 | 20.006669 | 0 | 0 | 0 |
| partial_output | 1.324157 | 3.219122 | 3.876328 | 28381457.067 | 20.126624 | 27648 | 28454 | 138240 |
| full_output | 0.463851 | 0.582636 | 1.077003 | 1118481.067 | 20.013342 | 0 | 0 | 0 |
| xp_only | 1.087159 | 2.785785 | 3.559883 | 27962026.667 | 20.186542 | 27648 | 0 | 138240 |

En pausa no avanza el progreso ni cambia inventario, XP o desgaste.
Salida parcial preserva 212992 objetos de relleno por mundo y las
pilas anteriores. Solo XP mantiene el filtro whitelist vacio y cero
salida. La asignacion de memoria similar a produccion activa motiva
perfilado posterior, no demuestra una causa por si misma. El filtro
se aplica despues del roll, por lo que omitir el roll sin demostrar
equivalencia podria perder observaciones o efectos. No se ha cambiado
produccion. Evidencia consolidada: audit-20261127/mobfarm-zombie-256-matrix-structural02.json.

### Piloto real mixto: 21 familias, solo XP

Plantilla admitida con 256 granjas, 13 por cada una de cuatro familias
y 12 por cada una de las otras 17. Cuatro ciclos previos por maquina,
1024 desgaste, 4570 XP, cero objetos y colas. Una replica, 15 s
calentamiento y 30 s JFR. Media 1,990525 MSPT, p95 6,396192,
p99 7,035384, asignacion 31037849,6 B/s, TPS 20,053298.
Los 256 modulos permanecen intactos, 9216 ciclos nuevos (36 por
granja), 40902 XP y cero objetos. Todas las 21 familias avanzan;
creaking conserva cero XP y 432 ciclos. XP por familia y estado
exacto verificados en los mundos guardados. Identidad productiva
igual a la matriz zombi completa. Piloto unico, no se certifica
rendimiento estructural ni todas las variantes de criatura.
Evidencia: audit-20261127/mobfarm-mixed-256-xp-pilot01.json.
Pendiente tres replicas independientes, otros estados y oraculos
de colas por objetivo para full_output.

### Matriz mixta XP: replicas y perfilado de asignaciones (2026-11-28)

Cuatro mundos finales verificados: tres ejecuciones originales y una
sustitucion. Se conserva la primera replica, pero se excluye su tiempo
porque coincidio con la exportacion JFR de un piloto anterior. La
exclusion se registro antes de terminar la tercera replica y no se
baso en el valor medido. Tres tiempos aislados (2, 3, sustitucion).
Mismas 256 granjas, 21 familias, 15 s calentamiento y 30 s JFR.
Cada replica: 9216 ciclos nuevos, 36 por granja, cero objetos, todos
los perfiles XP y estados de modulo validos.

| Metrica | Mediana aislada |
| --- | ---: |
| mean_mspt | 1.644050 |
| p95_mspt | 4.681008 |
| p99_mspt | 6.073013 |
| allocation_bytes_per_second | 30338798.933000 |
| profile_ticks_per_second | 20.126624 |

XP nueva de las tres replicas aisladas: 40907, 40951, 40976.
Cuatro replicas validas funcionalmente. No se mezclan los resultados
del piloto con las mediciones estructurales. Identidad fuente/runtime/JAR
igual a la matriz zombi.

El perfil del piloto anterior se exporto despues de detener todas las
mediciones: 125 muestras de ejecucion, 434 de asignacion; hilo Server
thread 113 y 405 respectivamente. 71 muestras de ejecucion y 395
de asignacion contienen MobFarmBlockEntity.processTick. Conteos
inclusivos (solapados), no porcentajes exclusivos de CPU ni bytes exactos:

| Metodo | Ejecucion | Asignacion | Peso muestreado bytes |
| --- | ---: | ---: | ---: |
| MobFarmBlockEntity.refreshInputs | 64 | 390 | 890608752 |
| MobFarmWeaponSnapshot.inspect | 41 | 332 | 761360144 |
| CombatEnchantments.effectiveDamageLevel | 39 | 331 | 759263584 |
| EntityEssenceData.createEntity | 13 | 50 | 112489728 |

El principal candidato es effectiveDamageLevel: crea un target nuevo y
un aldeano atacante, incluso sin encantamientos. La descompilacion javap
del JAR parcheado 26.3.0.103 confirma que modifyDamage itera via
CommonHooks.resolveLookup y ItemStack.getAllEnchantments, no solo los
componentes almacenados. No se admite un atajo basado en isEnchanted
ni un cache global; tampoco duplicar el hook dinamico. Estudiar
creacion perezosa preservando la iteracion real, orden, fallbacks y
eventos de terceros. Cubrir arma sin encantar, encantamientos
condicionales, dinamicos, fallo de entidad y recarga de datapacks.
La reutilizacion de la entidad simulada de botin no es equivalente:
XP, RNG y estado pueden mutar. No se cambio produccion.
Evidencia: mobfarm-mixed-256-xp-structural01.json,
mobfarm-mixed-isolation-note01.json y mobfarm-mixed-xp-pilot-hotspots01.json
en audit-20261127. Quedan los demas estados mixtos, variantes y
automatizacion/cliente/recarga; no se certifica toda la matriz.

## 1024 maquinas inactivas - referencia estructural actual (2026-11-28)

Mundo nuevo, workload versionado: ocho familias, 128 de cada una,
sin trabajador, insumos ni herramientas. Tres arranques separados,
15 s calentamiento y 30 s de perfilado. La verificacion nueva lee
las 1024 entidades de bloque por posicion y exige su NBT exacto
vacio/default. Plantilla y tres mundos finales coinciden en
state_sha256 d05c09fdb042e3c0bd35b7089255b7b5aef6a4b31e6bbb72b787bc5bbc96f39f.
3072 comprobaciones finales, cero estado generado o alterado.

| Replica | Media MSPT | p95 MSPT | p99 MSPT | Asignacion B/s |
| --- | ---: | ---: | ---: | ---: |
| 1 | 0.792034 | 0.969584 | 1.769399 | 3355443.2 |
| 2 | 0.732434 | 0.880326 | 0.915568 | 3355443.2 |
| 3 | 0.725878 | 0.928763 | 1.651586 | 3355443.2 |
| Mediana | 0.732434 | 0.928763 | 1.651586 | 3355443.200 |

TPS perfilado mediano 20,119920. Identidad productiva identica a
trade-warmed-paired03. No se atribuye mejora respecto al piloto
de 20261127, que usa otra identidad y una sola replica. Los tiempos
son del servidor completo, sin clientes. No representa maquinas
activas ni todos los tipos del mod.
Evidencia: results/idle-machines/20261128-structural01 y
audit-20261127/idle-machines-1024-structural01.json.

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

## Matriz combinada 405: referencia estructural (2026-11-28)

Plantilla nueva 9x9x5 con cinco capas de 81 maquinas, desde
(64,80,64): generadores activos, canteras, granjas zombi, granjas
mixtas solo XP (21 familias) y generadores bloqueados. No se usan
partidas del usuario. La plantilla se admitio leyendo los 405 NBT.
Tres arranques independientes, 15 s calentamiento y 30 s JFR.

| Replica | Media MSPT | p95 MSPT | p99 MSPT | Asignacion B/s |
| --- | ---: | ---: | ---: | ---: |
| 1 | 2.223727 | 4.402906 | 4.921467 | 28101836.8 |
| 2 | 2.310593 | 3.772332 | 6.07109 | 28101836.8 |
| 3 | 2.172649 | 4.156095 | 4.605966 | 28241646.933 |
| Mediana | 2.223727 | 4.156095 | 4.921467 | 28101836.800 |

TPS mediano 20,020020. Cada replica: 308124 FE generados, 3888
ciclos de cantera (48 por maquina), 2916 ciclos por capa de granjas
(36 por maquina), 14580 XP zombi; XP mixta 13233/13256/13256.
Objetos de cantera 9593/9513/9505; botin zombi 3053/3052/3053.
Acumulado 924372 FE, 28611 objetos de cantera, 9158 de zombi,
83485 XP, 29160 ciclos. Los generadores llenos conservan energia,
combustible y burn ticks; no producen energia adicional.
Se releyeron los tres mundos finales (1215 posiciones) y se
comprobaron las reglas de cada capa. La huella de plantilla es
8849e81fd698c75b1a12c7ed8b5fa9cb5858b4260ef7c53f62b887f1165ad005.
Fuente, clases/recursos y JAR mantienen la identidad aceptada.
Siete pruebas nuevas de herramientas (89/89 total); no se altero
codigo productivo. Las tasas y MSPT son del servidor completo;
los deltas de recursos corresponden al arranque completo, no solo
JFR. No demuestra transporte FE, todos los tipos de maquina,
renderizado, menus, compatibilidad externa ni multiplayer. No se
atribuye una mejora respecto a otros binarios o cargas.

Evidencia: results/machine-grid-405/20261128-structural01;
audit-20261127/mixed-machine-grid-405-structural01.json.

## Automatizacion sostenida: 64 circuitos (2026-11-28)

512 entidades de bloque, 64 infusores con receta fija, 128 tolvas,
64 cofres, 64 tuberias, 64 almacenes XP, 64 generadores y 64 estaciones
Storm. Tres arranques independientes, 15 s calentamiento y 30 s JFR.
La primera admision del verificador rechazo slots de mejora vacios
persistidos por la tuberia; se comprobo el formato real, se corrigio
el verificador y se readmitio el mismo mundo intacto. Prueba adicional
rechaza una mejora real. Huella de plantilla:
64b5f354cc16af086d8b819c7530d1baa2dd0d35c7738b040f42ca9ec51898b4.

| Replica | Media MSPT | p95 MSPT | p99 MSPT | Asignacion B/s |
| --- | ---: | ---: | ---: | ---: |
| 1 | 2.155931 | 3.120349 | 3.585907 | 9926519.467 |
| 2 | 1.434104 | 1.671083 | 1.736723 | 9367278.933 |
| 3 | 1.300966 | 1.724846 | 1.748487 | 9507089.067 |
| Mediana | 1.434104 | 1.724846 | 1.748487 | 9507089.067 |

TPS mediano 20,2. Botellas nuevas 7680/7680/7645; XP consumida
84480/84480/84095; FE generada 244224/244416/243904. En total
23005 botellas, 22865 de ellas trasladadas adicionalmente a cofres,
253055 XP, 732544 FE y 119808 FE de carga adicional en capacitores.
La diferencia entre salida fabricada y depositada queda en los
inventarios; se comprueba cada circuito, no solo la suma global.
Los tres mundos finales se releyeron (1536 posiciones). Identidad
de fuente/runtime/JAR igual a trade-warmed-paired03.
Herramientas 99/99. Los contadores de recursos corresponden al
arranque completo; los tiempos, al servidor sin clientes.
Los capacitores se llenan; no es una prueba de carga indefinida
de bateria ni de interoperabilidad con otros mods. No se comparan
los valores con otro binario.
Evidencia: results/automation/20261128-structural01 y
audit-20261127/automation-64-structural01.json.

## Redstone ignorada: optimizacion estructural aceptada (2026-11-28)

Se a?ade una guarda a PortableMachineBlockEntity.isPausedByRedstone:
el modo IGNORE no consulta hasNeighborSignal. Los modos HIGH_SIGNAL_PAUSES
y LOW_SIGNAL_PAUSES siguen consultando el mundo, sin cache ni cambios
de persistencia. Nueva regresion con se?al fisica, los tres modos
con/sin se?al y recarga NBT. Baseline y candidato check + GameTests
216/216. Mismo mundo de 1024 maquinas, tres arranques independientes
por variante, 15 s calentamiento y 30 s JFR. Comparacion no alternada
con referencia estructural previa, mismo fingerprint y metadatos
exigidos por compare_results.py. Umbral fijado antes del ensayo:
10 % de mejora en una metrica primaria y maximo 1 % de regresion
en la otra. RC0, candidato aceptado.

| Mediana | Original | Candidato | Reduccion |
| --- | ---: | ---: | ---: |
| Media MSPT | 0,732434 | 0,539252 | 26,38 % |
| p95 MSPT | 0,928763 | 0,715021 | 23,01 % |
| Asignacion B/s | 3355443,2 | 1118481,067 | 66,67 % |

Los 3072 estados finales del candidato coinciden con los originales.
La asignacion corresponde al servidor completo y no a bytes exactos
de la guarda; no extrapolar a maquinas activas, clientes u otros mods.
Nueva identidad productiva; las mediciones previas conservan su
identidad historica y no certifican este nuevo JAR. Herramientas 99/99.
Evidencia: audit-20261127/redstone-ignore-staging01 (variantes,
contrato, comparacion, logs, decision y accepted-identity.json) y
results/idle-machines/20261128-redstone-candidate01.

## Calculo de dano con entidades auxiliares bajo demanda (2026-11-28)

Aceptado sobre la identidad de produccion posterior a la guarda de redstone.
CombatEnchantments.effectiveDamageLevel usa el visitante nativo parcheado
EnchantmentHelper.runIterationOnItem: una unica consulta completa de
encantamientos efectivos, conservando el orden de las entradas y las
llamadas Enchantment.modifyDamage de Minecraft 26.3. No se usa
isEnchanted ni NBT como oraculo. Si el conjunto efectivo esta vacio,
no se crean la criatura ni el aldeano auxiliares. La copia del arma
del atacante permanece anterior a la consulta dinamica; no hay cache
entre llamadas. Se mantiene el fallback y diagnostico acotado de Sharpness.

Paridad funcional: 20 combinaciones de cuatro armas y cinco tipos
de entidad contra EnchantmentHelper.modifyDamage; adicion dinamica
de Smite, retirada dinamica de Smite almacenado, una consulta completa
por evaluacion y ausencia de cache despues de retirar el listener.
Baseline y candidato: check + GameTests 217/217; herramientas 99/99.

Tres replicas por variante sobre la misma plantilla de 256 granjas
(21 familias, modo solo XP), 15 s calentamiento y 30 s medicion.
Comparacion no alternada, con referencia nueva sobre el binario
anterior inmediato. Umbral previo: 10 % de mejora en una metrica
primaria, no mas de 1 % de regresion en la otra y asignacion sin
regresion. Se comprobo cada granja persistida, los limites de XP,
cero objetos, identidad de plantilla y diferencia de ticks JFR <=2 %.
Antes de ejecutar el candidato se registro la tolerancia de un ciclo
respecto al rango de la referencia: la duracion de arranque y cierre
varia y no coincide con la ventana JFR. Todas las granjas de cada
replica completan el mismo numero de ciclos.

| Mediana | Original | Candidato | Reduccion |
| --- | ---: | ---: | ---: |
| Media MSPT | 2,186620 | 1,298008 | 40,64 % |
| p95 MSPT | 7,261958 | 4,205708 | 42,09 % |
| p99 MSPT | 8,847204 | 4,685575 | 47,04 % |
| Asignacion B/s | 29639748,267 | 7969177,600 | 73,11 % |

Referencia: ciclos 9216/9472/9216, XP 40949/42079/40877.
Candidato: ciclos 9216/9216/9216, XP 40928/40893/40876.
Los contadores son del arranque completo; no se exige identidad
de la secuencia RNG de botin. Comparador RC0, candidato aceptado.

Exportacion JFR posterior a todas las mediciones, primera replica de
cada variante: muestras de asignacion en granjas 389 -> 74; con
effectiveDamageLevel 316 -> 2; con EntityType.create bajo dicho
metodo 316 -> 0. Atribucion inclusiva y muestral, no contador exacto
de construcciones ni medicion exclusiva de bytes. La asignacion
medida es del servidor entero, no memoria residente.

Limitacion de compatibilidad: la consulta completa precede ahora
a la construccion de entidades auxiliares y ya no se llama al
envoltorio EnchantmentHelper.modifyDamage, sino a los efectos nativos
en el mismo orden. No se acredita equivalencia de efectos laterales
de constructores, listeners externos arbitrarios o mixins de terceros
sobre dicho envoltorio. Revisar esta frontera al actualizar NeoForge
y en pruebas de interoperabilidad. No extrapolar estas cifras a
armas encantadas, clientes ni otras cargas. Nueva identidad de JAR;
los perfiles anteriores se conservan como evidencia historica.

Evidencia: build/performance/results/audit-20261127/lazy-damage-staging01
(variantes, contrato, logs, comparacion, decision, muestras e identidad)
y results/mob-farms/mixed-256-xp-{redstone-baseline,lazy-damage-candidate}01.

## Asignaciones auxiliares de botin: candidato descartado (2026-11-28)

Perfil posterior a lazy-damage: 51/74 muestras de asignacion de
granjas contienen EntityEssenceData.createEntity. No se reutilizan
entidades mutables entre ciclos. Se preparo un candidato agrupado
de cuatro cambios: copia NBT redundante para esencias clasificadas
(conservando copia independiente durante migracion), ruta directa
para botin sin suplementos, referencias nativas sin conjunto
intermedio si no hay modificadores y consultas de encantamientos
sin lambdas capturantes. No se altera el numero de consultas
dinamicas ni la secuencia de RNG intencionadamente.

Dos nuevas regresiones: 256 lotes nativos indexados, propagacion
de fallo del consumidor y restauracion del arma del fake player;
aislamiento de entidades restauradas, tabla propia y preservacion
del NBT original incluso durante migracion legacy. Baseline,
candidato y restauracion: check + GameTests 219/219.

Tres replicas por variante, misma plantilla 256 granjas/21 familias
solo XP, 15 s calentamiento y 30 s medida. Comparacion no alternada.
Cada replica: 9216 ciclos, cero objetos; verificacion persistida RC0.
Criterio previo adicional: asignacion de memoria sin regresion.

| Mediana | Original | Candidato | Variacion |
| --- | ---: | ---: | ---: |
| Media MSPT | 1,113231 | 0,982992 | -11,70 % |
| p95 MSPT | 2,650677 | 2,152430 | -18,80 % |
| p99 MSPT | 2,865158 | 2,603100 | -9,14 % |
| Asignacion B/s | 7270126,933 | 7829367,467 | +7,69 % |

El comparador general acepta las metricas primarias, pero el gate
especifico de asignacion rechaza el conjunto. Se restauran los
cuatro archivos productivos byte a byte, se conservan las dos
regresiones y se verifica identidad de fuente, runtime y JAR
igual a lazy-damage-staging01. No hay mejora productiva nueva.
La variabilidad de la asignacion y el ensayo agrupado impiden
atribuir la regresion a uno de los cuatro cambios. No se extrapola
a otras cargas ni se afirma equivalencia RNG.

Evidencia: build/performance/results/audit-20261127/loot-scratch-staging01
(contrato, variantes, logs, comparacion, decision, restored-identity.json)
y results/mob-farms/mixed-256-xp-loot-{baseline,candidate}01.
Siguiente foco: perfil de infusores/recetas bajo automatizacion real,
en vez de insistir sin evidencia en reutilizar entidades.

## Automatizacion sobre lazy-damage: referencia y perfil (2026-11-28)

Tres arranques secuenciales de 64 circuitos/512 entidades de bloque,
15 s de calentamiento y 30 s de JFR por replica, huella de plantilla
identica a automation/20261128-structural01. Verificacion persistida
3/3 y relectura independiente de 1536 posiciones. Identidad fuente,
runtime y JAR igual a lazy-damage-staging01. Los tests ligeros del
comparador se ejecutaron entre la primera medicion y el inicio de la
segunda; no se exporto JFR durante las ventanas medidas.

| Mediana | Referencia historica | Referencia actual |
| --- | ---: | ---: |
| Media MSPT | 1,434104 | 1,458033 |
| p95 MSPT | 1,724846 | 2,029653 |
| p99 MSPT | 1,748487 | 2,602652 |
| Asignacion B/s | 9507089,067 | 9087658,667 |
| TPS | 20,2 | 20,193269 |

Comparador RC2 por regresion primaria; no es un ensayo A/B alternado
ni atribuye la diferencia al cambio de dano o redstone. Nueva
referencia para candidatos; no nueva optimizacion acreditada.
Deltas de arranque completo: 22964 botellas, 252604 XP consumida,
732032 FE generada, 119808 FE en capacitores. Inputs finitos; sin
clientes ni mods externos. Herramientas 112/112, portabilidad RC0.

Exportacion posterior a todas las mediciones, tres replicas: 97/128
muestras de ejecucion del servidor con frames del mod incluyen
LogisticsNetworkManager.tick (97/243 muestras de ejecucion totales
del hilo servidor); 35/58 muestras de asignacion con frames del mod
incluyen LogisticsPipeBlockEntity.saveAdditional. Son atribuciones
inclusivas y solapadas, no porcentajes de tiempo/bytes exclusivos.
No hay evidencia suficiente para priorizar el sintetizador.
Se prepara un candidato unico para no construir los perfiles activos
que withProfiles descarta en una mejora vacia/no valida. No cambia
NBT, se conservan ambas tablas y las copias de stacks. Candidato aun
sin aplicar ni compilar; exigir paridad NBT y medidas estructurales.

Evidencia: results/automation/20261128-lazy-damage-reference01,
hotspot-summary.json, audit-20261127/automation-64-lazy-damage-reference01.json
y audit-20261127/pipe-save-staging01 (variantes y contrato).

## Serializacion de perfiles de tuberia: candidato rechazado (2026-11-28)

Decision registrada en audit-20261127/pipe-save-staging01/decision.json.
Tres replicas de 64 circuitos frente a lazy-damage-reference01, mismos
mundos iniciales y tiempos. 220/220 GameTests antes, candidato y
restauracion; 192/192 NBT de tuberias identicos en mundos finales y
verificador de recursos RC0. La prueba de persistencia adicional
se conserva. Comparacion no alternada.

| Mediana | Original | Candidato |
| --- | ---: | ---: |
| Media MSPT | 1,458033 | 1,398203 |
| p95 MSPT | 2,029653 | 2,129968 |
| p99 MSPT | 2,602652 | 2,360682 |
| Asignacion B/s | 9087658,667 | 8947848,533 |

RC2: mejora primaria insuficiente y regresion p95 4,94 %.
Fuente, runtime y JAR restaurados a identidad lazy-damage.
No se adopta ni se atribuye una mejora al cambio.

## Siguiente candidato local: comprobacion de vecinos restaurados

En los perfiles de automatizacion, hasRestoredNeighbor contiene
7 muestras de ejecucion (2/3 replicas) y 3 de asignacion (1/3).
Evidencia inclusiva, de baja cobertura; hipotesis, no cuello
demostrado en todas las cargas. Preparada variante que sustituye
el stream por guarda de conjunto vacio y recorrido con retorno
temprano, sin cache ni modificar el conjunto, orden de busqueda,
revisiones o presupuestos. Sin aplicar ni compilar.
Contrato en audit-20261127/route-neighbor-staging01: 5 replicas
por variante (riesgo local), gate estricto de asignacion, rutas
activas de 4096 tuberias y automatizacion, conservacion persistida
y regresiones de descarga/reconexion real de chunks.

## Matriz combinada 405: revalidacion lazy-damage (2026-11-28)

Tres replicas, misma plantilla 8849e81fd698c75b1a12c7ed8b5fa9cb5858b4260ef7c53f62b887f1165ad005,
15 s calentamiento y 30 s JFR. Identidad de fuentes, clases/recursos
y JAR igual a lazy-damage-staging01; 1215 posiciones releidas y
verificacion de cada capa RC0. Comparador estructural con gate de
asignacion RC0 frente a structural01.

| Mediana | Historica | Actual |
| --- | ---: | ---: |
| Media MSPT | 2,223727 | 2,014861 |
| p95 MSPT | 4,156095 | 3,667512 |
| p99 MSPT | 4,921467 | 4,363836 |
| Asignacion B/s | 28101836,800 | 14680064,000 |
| TPS | 20,020020 | 20,020020 |

Media -9,39 %, p95 -11,76 %, asignacion -47,76 %. Produccion
acumulada: 925668 FE, 28946 objetos cantera, 9154 botin zombi,
83453 XP y 29160 ciclos; generadores bloqueados 0 FE adicional.
No se atribuye el resultado a un cambio individual: dos identidades
historicas, comparacion no alternada. Sin clientes, terceros ni
medicion de memoria residente. Deltas del arranque completo,
no exclusivamente de la ventana JFR.

Evidencia: results/machine-grid-405/20261128-lazy-damage-reference01
y audit-20261127/mixed-machine-grid-405-lazy-damage-reference01.json.

## Candidato independiente: enumeracion de un solo slot

AbstractResourceHandlerAdapter.contents aparece en 12 muestras
de ejecucion (3/3 replicas) y 5 de asignacion (2/3) de la referencia
automation. Preparada variante que omite LinkedHashMap/stream para
cero/una ranura; conserva el camino multi-slot, orden, saturacion,
y la frontera de errores de snapshot. Sin aplicar a produccion.
La omision de hashCode presupone el contrato de recursos por valor.
Debe comprobarse comportamiento de proveedores defectuosos y
componentes. Evaluar por separado del candidato route-neighbor;
riesgo estructural (3 replicas por variante, mejora >=10 %, sin
regresion primaria >1 % ni aumento de asignacion).
Evidencia: audit-20261127/single-slot-contents-staging01.

Nueva regresion logistics_contents_cardinality: ranura vacia,
identidad con componentes, agregacion y orden multi-slot, copia
de icono, rollback y clasificacion liquido/gas. Baseline original:
check RC0 y 221/221 GameTests. Primera invocacion PowerShell
interrumpida por redireccion de stderr; reejecucion con cmd RC0.
Variantes Java productivas siguen sin aplicar.

## Enumeracion single-slot: evaluacion y rechazo (2026-11-28)

Tres replicas de automatizacion de 64 circuitos, plantilla y tiempos
iguales a lazy-damage-reference01 (referencia historica, no alternada).
check y 221/221 GameTests en original, candidato y restauracion.
Verificador RC0; 192/192 NBT exactos de tuberias y trabajo comparable.

| Mediana | Original | Candidato |
| --- | ---: | ---: |
| Media MSPT | 1,458033 | 1,769743 |
| p95 MSPT | 2,029653 | 2,594410 |
| p99 MSPT | 2,602652 | 2,673151 |
| Asignacion B/s | 9087658,667 | 7829367,467 |

Asignacion -13,85 %, media +21,38 %, p95 +27,83 %. Comparador
estructural RC2. Variabilidad entre replicas (media 1,204249,
1,769743, 1,994106), no se atribuye causalidad exclusiva.
No se ejecuta segundo escenario ni se amplian casos de borde
para admision: primer gate obligatorio incumplido.
Fuente, runtime y JAR restaurados byte a byte a identidad lazy-damage.
Se conserva regresion logistics_contents_cardinality.
Evidencia: audit-20261127/single-slot-contents-staging01/decision.json
y results/automation/20261128-single-slot-candidate01.

## Candidato independiente: reparto equitativo a un destinatario

En la referencia de automatizacion, tres muestras de asignacion
(una por replica) contienen IdentityHashMap.init bajo shareResource.
Preparada variante igual-single-target (equal-single-target-staging01):
omite el mapa de deduplicacion por identidad exclusivamente cuando
la lista local de destinatarios tiene un elemento. No modifica
la deduplicacion de multiples destinos, guardia source == target,
transacciones, reparto, cursores ni presupuestos.
Sin compilar ni aplicar. Exigir pruebas de alias y conservacion,
check, GameTests y comparacion estructural con baseline fresca.

## Reparto equitativo a un destinatario: evaluacion y rechazo (2026-11-28)

Referencia fresca y candidato, tres replicas consecutivas por variante,
64 circuitos, misma plantilla y JDK, 15 s calentamiento y 30 s JFR.
No es alternancia A/B; no se atribuye causalidad individual.
check y 221/221 GameTests en candidato y restauracion, referencia
identica a la version validada previamente. Verificador RC0 en ambas
series, 192 NBT exactos de tuberias, mediana 607 ticks en ambas.

| Mediana | Original | Candidato |
| --- | ---: | ---: |
| Media MSPT | 1,481563 | 1,575291 |
| p95 MSPT | 2,231858 | 2,362123 |
| p99 MSPT | 2,496751 | 2,532572 |
| Asignacion B/s | 9507089,067 | 9087658,667 |

Asignacion -4,41 %, media +6,33 %, p95 +5,84 %. Gate estructural
RC2; no ejecutar segundo escenario para admision. Fuente, runtime
y JAR restaurados a identidad lazy-damage, byte a byte.
No repetir sin evidencia nueva; no mejora productiva acreditada.
Evidencia: audit-20261127/equal-single-target-staging01/decision.json
y results/automation/20261128-equal-single-target-{baseline,candidate}01.

Regresion adicional logistics_equal_single_target_alias_and_capacity
conservada: alias fuente, capacidad parcial, bloqueo y reanudacion,
transferencia final exacta. check RC0 y 222/222 GameTests sobre la
version restaurada; JAR identico. No se reclama cobertura de
alias multiples por pasada ni agotamiento forzado de presupuesto.
