# Electronica y virtualizacion

## Alcance

La pestana creativa Electronics / Electronica (`trading_cells:electronics_tab`)
agrupa el generador de combustible, el cargador, el condensador voltaico,
cinco maquinas y 36 componentes, además del taladro petrolífero y el cubo de crudo (ver `OIL.md`). Se utiliza la placa de circuito como icono.
Los tres objetos existentes conservan sus IDs, recetas, datos y capacidades.

El plugin `electronics` posee registros, recetas internas y adaptadores. No
depende directamente de otros plugins: usa los contratos de FE, inventario
y fluido XP de NeoForge y la infraestructura comun de maquinas. Los bloques
comparten tipo de entidad, menu y pantalla; el tipo de maquina se deriva del
bloque (sin segundo identificador persistido). No hay entidades simuladas ni
nuevos hilos en la fabricacion.

## Progresion

1. Generador, prensa y refinadora: recetas de mesa con materiales vanilla.
2. Litografia: laminas, oblea de silicio, redstone y catalejo.
3. Ensambladora: laminas, microchip, redstone y dispensador.
4. Sintetizador cuantico: procesador, memoria, bobina, interfaz, diamante
   y obsidiana llorosa.
5. Nucleo de virtualizacion y componentes para futuras recetas.

Las cinco recetas de construccion son aditivas y se registran bajo
`data/trading_cells/recipe/electronics/`. El hash de las recetas historicas
no cambia. Todavia no se sustituyen ingredientes de las granjas.

## Procesamiento y costes iniciales

El coste FE se paga por tick activo, no al insertar ingredientes.
Sin entrada valida, espacio de salida, XP necesaria o FE suficiente no
se consume energia. El progreso se pausa si faltan FE o XP o si la salida
esta bloqueada. Cambiar a una receta incompatible descarta progreso
pagado; no se devuelven FE ya consumidos. Al completar se consumen los
ingredientes y XP exactamente una vez y se anade el producto. Los componentes
modificados (nombre personalizado u otros componentes de ItemStack) se
rechazan para evitar perder datos.

| Maquina | FE/t activo | Ticks | FE por lote |
| --- | ---: | ---: | ---: |
| Prensa industrial | 20 | 40 | 800 |
| Refinadora de materiales | 40 | 100 | 4000 |
| Maquina de litografia | 80 | 200 | 16000 |
| Ensambladora electronica | 120 | 100 | 12000 |
| Sintetizador cuantico | 256 | 400 | 102400 |

Cada maquina almacena 16000 FE y acepta hasta 1024 FE por transferencia,
sin extraccion externa. El sintetizador dispone tambien de 16000 XP
liquida, entrada unicamente (una unidad = un punto). El generador actual
produce 4 FE/t, por lo que las maquinas pueden funcionar por intervalos
con su bufer o requieren varios generadores para sostener su ritmo maximo.
No se modifica el rendimiento del generador en esta entrega.

## Recetas internas

Las ranuras de entrada se leen **de izquierda a derecha**. Las no usadas
deben estar vacias. Los ingredientes sobrantes permanecen en la maquina.
La salida es la ranura derecha. Las recetas iniciales se encuentran en
`IndustrialRecipes.java`; REI las presenta directamente desde ese catalogo
inmutable. No son todavia recetas de datapack.

| Maquina | Entrada 1 | Entrada 2 | Entrada 3 | Resultado | XP |
| --- | --- | --- | --- | --- | ---: |
| Prensa | 1 lingote de cobre | - | - | 2 laminas de cobre | 0 |
| Prensa | 1 lingote de hierro | - | - | 2 laminas de hierro | 0 |
| Prensa | 1 lingote de oro | - | - | 2 laminas de oro | 0 |
| Refinadora | 2 cuarzos | - | - | 2 obleas de silicio | 0 |
| Litografia | 1 oblea | 1 lamina de oro | 2 redstone | 2 microchips logicos | 0 |
| Ensambladora | 1 lamina de cobre | 1 oblea | 1 redstone | 2 placas de circuito | 0 |
| Ensambladora | 2 laminas de cobre | 1 lamina de hierro | - | 2 bobinas | 0 |
| Ensambladora | 1 lamina de cobre | 1 cuarzo | 1 redstone | 2 microcondensadores | 0 |
| Ensambladora | 2 fragmentos de amatista | 2 lapislazuli | - | 2 cristales de memoria | 0 |
| Ensambladora | 1 placa de circuito | 2 microchips | 1 microcondensador | 1 procesador | 0 |
| Ensambladora | 1 placa de circuito | 1 microchip | 2 cristales de memoria | 1 modulo de memoria | 0 |
| Ensambladora | 1 placa de circuito | 1 microchip | 1 lamina de oro | 1 interfaz de E/S | 0 |
| Sintetizador | 1 procesador | 1 diamante | 2 cristales de memoria | 1 coprocesador cuantico | 1000 |
| Sintetizador | 2 bobinas | 1 obsidiana llorosa | 2 fragmentos de amatista | 1 matriz de contencion | 1500 |
| Sintetizador | 1 coprocesador | 1 matriz | 1 modulo de memoria | 1 nucleo de virtualizacion | 3000 |

## Estandar universal de componentes

Se conservan las 15 recetas e identificadores originales y se añaden
21 componentes como objetos simples, apilables y sin tickers ni capacidades
propias. Cuatro niveles (6/9/15/6): materiales, electrónica elemental,
módulos funcionales y tecnología avanzada. No se modifican recetas
históricas ni se crean máquinas nuevas. La celda energética es un
ingrediente, no sustituye al condensador voltaico ni almacena FE.
Las recetas son abstracciones de Minecraft, no instrucciones industriales
reales. El coste por lote y el número de ranuras permanecen iguales.

Etiquetas públicas: `#trading_cells:electronics/components`,
`#trading_cells:electronics/tier_0` a `tier_3` y
`#trading_cells:electronics/<id>` (36 etiquetas por componente).
Estas etiquetas permiten a otros mods emplear o ampliar las familias
en sus propias recetas; las recetas internas posicionales siguen
requiriendo los ítems concretos para preservar sus contratos.
El catálogo se indexa una vez por máquina y primer ingrediente, y
mantiene el orden de declaración de las recetas candidatas.
No se presupone una mejora de rendimiento sin medición.

### 21 recetas adicionales

| Máquina | Entrada 1 | Entrada 2 | Entrada 3 | Resultado | XP |
| --- | --- | --- | --- | --- | ---: |
| Prensa | 1 × lámina de cobre | - | - | 4 × Cable conductor | 0 |
| Refinadora | 2 × bola de slime | - | - | 2 × Material aislante | 0 |
| Litografía | 1 × oblea de silicio | 1 × lámina de oro | 2 × cuarzo | 2 × Microchip analógico | 0 |
| Litografía | 1 × oblea de silicio | 1 × lámina de cobre | 2 × redstone | 2 × Semiconductor de potencia | 0 |
| Ensambladora | 2 × cuarzo | 1 × lámina de oro | 1 × Cable conductor | 2 × Cristal oscilador | 0 |
| Ensambladora | 2 × cristal | 1 × cuarzo | - | 2 × Lente óptica | 0 |
| Ensambladora | 1 × placa de circuito | 1 × microchip lógico | 1 × Microchip analógico | 1 × Unidad de control | 0 |
| Ensambladora | 1 × Semiconductor de potencia | 2 × microcondensador | 1 × bobina electromagnética | 1 × Regulador de potencia | 0 |
| Ensambladora | 1 × Regulador de potencia | 1 × Unidad de control | 1 × Semiconductor de potencia | 1 × Controlador de potencia | 0 |
| Ensambladora | 2 × lámina de cobre | 2 × microcondensador | 1 × Material aislante | 1 × Celda energética | 0 |
| Ensambladora | 1 × Microchip analógico | 1 × placa de circuito | 1 × Cristal oscilador | 1 × Módulo sensorial | 0 |
| Ensambladora | 1 × Módulo sensorial | 1 × Unidad de control | 1 × brújula | 1 × Módulo de navegación | 0 |
| Ensambladora | 1 × interfaz de E/S | 1 × Cristal oscilador | 1 × bobina electromagnética | 1 × Módulo de comunicaciones | 0 |
| Ensambladora | 2 × bobina electromagnética | 2 × lámina de hierro | 1 × Cable conductor | 1 × Motor eléctrico | 0 |
| Ensambladora | 1 × Motor eléctrico | 1 × lámina de hierro | 1 × Unidad de control | 1 × Actuador electromecánico | 0 |
| Ensambladora | 1 × Lente óptica | 1 × Microchip analógico | 1 × placa de circuito | 1 × Módulo optoelectrónico | 0 |
| Ensambladora | 1 × interfaz de E/S | 2 × cristal | 1 × polvo de piedra luminosa | 1 × Módulo de visualización | 0 |
| Ensambladora | 1 × bobina electromagnética | 1 × lámina de hierro | 1 × Material aislante | 1 × Transductor acústico | 0 |
| Sintetizador | 4 × Cable conductor | 1 × diamante | 2 × fragmento de amatista | 2 × Superconductor | 1000 |
| Sintetizador | 1 × matriz de contención | 2 × Superconductor | 1 × Controlador de potencia | 1 × Emisor de campo energético | 2000 |
| Sintetizador | 1 × coprocesador cuántico | 2 × módulo de memoria | 1 × Unidad de control | 1 × Núcleo de inteligencia artificial | 3000 |

Distribución final: prensa 4, refinadora 2, litografía 3,
ensambladora 21 y sintetizador 6. REI consume el mismo catálogo.
Las nuevas piezas se integran en la pestaña creativa por nivel.
No se incorporan todavía como requisitos de productos históricos.

### Máquinas especializadas futuras

No son necesarias para fabricar el estándar. Si crecen las recetas de
electromecánica, una bobinadora (bobinas, motores, actuadores) podría
dividir el cuello de botella de la ensambladora. Una procesadora de
polímeros y materiales aislantes o una máquina óptica solo se justificarían
si incorporan procesos o familias de recetas propias suficientemente
amplios. La progresión actual no requiere más bloques ni animaciones.

## Automatizacion y persistencia

Entrada de objetos superior y lateral; salida por debajo mediante el
contrato comun de inventarios. Las tuberias usan capacidades nativas.
No se extraen FE ni XP de la maquina. La pantalla sincroniza FE, progreso
y XP por ContainerData. Los datos persistidos incluyen cuatro ranuras,
StoredFE, IndustrialProgress, IndustrialRecipe y StoredExperience
(solo sintetizador). Se reutiliza la pausa de redstone y la portabilidad
de bloques. La colision sigue siendo de cubo completo; la seleccion
y oclusion corresponden al modelo detallado en las cuatro orientaciones.
La consola tiene dos distribuciones, con un color de progreso por maquina:
prensa y refinadora tienen una entrada y una salida; litografia,
ensambladora y sintetizador tienen tres entradas y una salida. La cantidad
maxima se deriva del catalogo real de recetas. El tipo de menu original
industrial_machine se conserva y se agrega industrial_machine_compact.
Cada cliente construye la cantidad correcta de slots antes de sincronizar
los datos; el slot persistido de salida sigue siendo el 3. No se modifica
el inventario interno de cuatro posiciones ni su NBT. Shift-click emplea
los limites reales del menu y no existen ranuras invisibles interactivas.

## Recursos y pruebas

`tools/generate_electronics_resources.py --check` valida los 131 PNG propios
(36 sprites, 85 materiales/paneles, dos fondos de consola, cinco atlas
moviles y tres texturas de cristal), los cinco modelos de mundo, cinco
modelos de inventario completos, tres cristales y seis clases de geometria
generadas. `tools/electronics_machine_geometry.py`
es la fuente unica de la geometria, verifica volumenes estaticos sin
solapamiento interior y elimina caras internas completamente cubiertas. Los modelos,
blockstates, definiciones de item, loot, etiquetas de minado y los dos
idiomas se validan en checkProjectResources. El generador de recursos no
modifica PNG ajenos. `ElectronicsGameTests` cubre catalogo creativo,
recetas de construccion, conservacion de FE/XP, rollback, persistencia
y una cadena representativa de fabricacion. Las pruebas adicionales
verifican el catalogo de 36 recetas, las 20 orientaciones de los modelos,
y la cardinalidad de menus en ambos lados, el mapeo de salida y shift-click.
Las cinco maquinas priorizan las piezas que explican su funcion: piston y
matriz de prensa, deposito y valvula, objetivo y oblea, brazo y placa,
nucleo y emisores. Las superficies estructurales son discretas; los acentos
se reservan para partes funcionales. Se eliminan los adornos redundantes.
Cada cara usa UV de densidad nativa (un texel por unidad de modelo); los
paneles especiales se dibujan al tamano exacto y se rellenan por extension
de bordes, sin reescalado. Solo se marcan cullface en limites del bloque.
El testElectronicsArt comprueba los JSON y PNG generados de forma
independiente: densidad UV, visibilidad ortogonal de elementos clave,
solapamientos, opacidad, padding y presupuesto geometrico. No hay elementos
fuera del bloque; se conservan las colisiones originales. La inspeccion
ortogonal no sustituye una captura real del cliente.

## Prensa industrial: diseno de hierro y acero

Chasis grafito de 18 piezas fijas, guias cromadas, carcasa del cilindro,
paneles cian, mesa y matriz inferior de hierro. El modelo de inventario
incluye el cabezal y collar de reposo (20 piezas), sin renderer de item.
Los materiales de la prensa son propios.
Los paneles conservan densidad de un texel por unidad de modelo.

El modelo de mundo no contiene ninguna copia fija del cabezal. Un unico
conjunto movil de tres cuboides nativos (matriz, collar y vastago) usa un
atlas opaco de 64x32 con UV a escala nativa. Se desplaza como unidad rigida
hasta tres unidades; el vastago se retrae dentro de la carcasa opaca y
mantiene el contacto con ella durante todo el recorrido. El extremo
inferior de la matriz coincide con la mesa al final de la carrera. Solo
la interseccion mecanica oculta del vastago con la carcasa es intencional.
La forma de seleccion conserva la postura de reposo y la colision es
siempre de bloque completo. No cambia la mecanica de fabricacion.

El ciclo visual de 40 ticks usa descenso suave, contacto breve y retorno.
Se conserva la sincronizacion de actividad y ancla del servidor mediante
paquetes vanilla de BlockEntity. No hay claves nuevas de guardado, payload
propio ni ticker de cliente. La pausa y el bloqueo muestran reposo.

El dispatcher nativo comprueba el frustum antes de extraer estado. Solo
las prensas activas a 32 bloques o menos calculan su fase. Para que nunca
falte el cabezal, una prensa visible inactiva o lejana tambien presenta
el conjunto movil en reposo: esto requiere un envio de geometria por
prensa visible, aunque no se calcula animacion. No se modifica el chunk
por fotograma. El metal recibe luz del bloque y de la abertura frontal
mediante LightCoordsUtil.max, sin luminosidad artificial ni fullbright.
Los ModelPart se reutilizan sin modificar su estado. No se promete
oclusion exacta detras de paredes, ni coste cero de seleccion del motor.

Pruebas: electronics_press_motion verifica ciclo, ancla, pausa, bloqueo,
reanudacion, sincronizacion inicial y conservacion de FE. testElectronicsArt
comprueba la separacion mundo/inventario, envolvente libre, continuidad y
atlas nativo. Pendiente de inspeccion real en cliente, prueba multijugador
y medicion A/B de rendimiento grafico.

## Refinadora de materiales: reactor de cristalizacion termica

Crisol refractario con paredes laterales y trasera elevadas, revestimiento
interior mas claro, calentadores laterales, semilla y extractor vertical.
Los dos conductos comparten acabado de acero y acoplamientos cian.
Los paneles de las bombas, las vetas, los reflejos del cristal y los
acabados de las piezas moviles se reflejan horizontalmente sin reescalar.
El frontal translucido conserva su baja opacidad. La pantalla de temperatura queda
integrada bajo el motor, separada del indicador de estado inferior.

El modelo de mundo tiene 33 piezas fijas, 129 caras, mas el cristal.
El modelo de inventario tiene 39 piezas visibles y la ventana. Siete
ModelPart compartidos representan crisol, indicador, semilla, eje, cristal,
calentadores y pantalla termica. El cristal tiene seccion escalonada
de tres cuboides, azul grisaceo y veta longitudinal; su radio maximo
es raiz de cinco unidades. Las texturas verticales no contienen iconos
que se deformen durante el crecimiento.

IndustrialMotion conserva la sincronizacion anterior. RefineryMotion
calcula la coreografia a partir del lote de 100 ticks:

- 0-15% (0,75 s): calentamiento.
- 15-25% (0,50 s): inmersion de la semilla hasta y=6.
- 25-70% (2,25 s): crecimiento hasta 4,5 unidades y media vuelta.
  El nivel fundido baja de y=6 a y=5,5.
- 70-85% (0,75 s): elevacion del lingote completo y enfriamiento.
- 85-100% (0,75 s): transferencia por el techo (hasta 95%) y retorno
  de la semilla y nivel de crisol (95-100%).

La altura visible del cristal se recorta al techo opaco; el eje conecta
la semilla con la carcasa y el retorno comienza dentro de esta. La
transferencia al corte de obleas queda abstraida por la receta. El
calentamiento cambia el color de fundido, resistencias y pantalla; el
cristal cambia a un tono frio durante la elevacion. No se representan
temperaturas reales ni se modifica la luz del mundo.

Pausa, bloqueo y falta de FE conservan la fase. Se mantienen las
transiciones por red, autoridad del servidor, persistencia, colision
completa, receta de 2 cuarzos a 2 obleas y 4000 FE por lote. Solo las
maquinas visibles y cercanas calculan su fase (32 bloques); las lejanas
muestran reposo. No se introducen tickers cliente, paquetes por fotograma,
cambios de BlockState ni simulacion fisica. Los dos conjuntos dinamicos
adicionales tienen coste de render, pendiente de medicion.

testElectronicsArt comprueba envolvente, crisol, techo opaco, UV, atlas,
ventana y simetria de texeles de las caras de mundo e inventario. electronics_refinery_motion comprueba hitos, continuidad de
1001 fases, nivel fundido, conservacion de progreso y receta/FE.
Pendiente: inspeccion de cliente y medicion A/B OpenGL/Vulkan.

## Litografia: estacion de exposicion optica

Camara simetrica de grafito y acero, barras cian, paneles de control,
refrigeracion trasera, objetivo optico escalonado y ventana translucida de
10x8 texeles. 22 piezas fijas (98 caras) y modelo de inventario de 27
piezas (120 caras), mas la ventana independiente. La plataforma conserva
su recorrido horizontal de una unidad de modelo en ambos ejes. La oblea
facetada tiene media unidad de espesor visual en mundo e inventario;
la forma de seleccion conserva su envolvente conservadora entera.
El atlas 256x256 contiene cinco superficies de silicio de 64x64, con
cuatro microcircuitos, pistas y contactos grabados de forma acumulativa.
Los UV de las caras superiores se asignan al construir las mallas y
comparten coordenadas entre cuboides; no hay modificaciones por fotograma.
El inventario usa la misma superficie limpia de 64x64. Los laterales y
el resto del modelo conservan su densidad nativa. La plataforma tiene
un alojamiento oscuro texturizado, sin geometria adicional. Solo se
presenta una malla de oblea por fotograma.

LithographyMotion usa la fase del lote de 200 ticks: 0-20% alineacion,
20-70% exposicion y revelado acumulativo en cuatro regiones (32, 44,
56 y 70%); 70-85% inspeccion/retorno con circuito completo; 85-93%
descenso de la oblea; 93-95% intercambio oculto; 95-100% ascenso de la
oblea limpia. El cambio de patron a liso se realiza al 94%, sin enviar
geometria de oblea mientras quede enrasada con el plato opaco. El descenso
es una abstraccion visual de la transferencia interna, no un mecanismo
fisico simulado ni una nueva ranura funcional. El laser solo se dibuja
durante exposicion activa. El nucleo blanco mide 0,125 unidades de modelo y tiene alfa maximo 235;
el halo violeta mide 0,4375 unidades y tiene alfa 24/255. La lente conserva
su abertura emisiva; el foco circular pixelado mide 0,75 unidades, usa
una textura de 8x8 con alfa radial y queda a 1/64 unidad sobre el silicio. El haz
se extiende hasta esa superficie sin cambiar el grosor ni la iluminacion
del mundo. El indicador comparte los cinco estados industriales y la
pausa conserva el progreso, apagando el haz.

Se reutilizan IndustrialMotion y el renderer de las otras dos maquinas.
Solo se calcula la fase a menos de 32 bloques y tras el descarte nativo
por frustum; las maquinas visibles lejanas conservan el modelo de reposo.
No hay tickers de cliente, luz dinamica, particulas ni paquetes por
fotograma. La receta de una oblea, una placa de oro y dos redstone produce
dos microchips logicos; 16000 FE por lote, diez segundos a 20 TPS. No
cambian inventario, persistencia, colision ni logistica.

Pruebas graficas: simetria de caras, envolvente de plataforma y haz,
contacto optico en extremos, cristal, atlas y orientaciones. GameTest
electronics_lithography_motion comprueba 1001 fases, pausa, reanudacion,
bloqueo, carga inicial, produccion y conservacion de FE. Pendiente la
inspeccion visual en cliente real y medicion A/B de coste grafico.

## Ensambladora electronica: montaje de componentes

Chasis de acero y grafito, dos alimentadores con bobinas, consolas,
camara translucida, portico cromado, cabezal telescopico y modulo de
reflujo. La placa verde lleva una superficie de 48x48 texeles, pistas
y contactos dorados; el resto conserva la densidad de bloque. El modelo
de inventario presenta el cabezal centrado, la placa y ambos componentes
en sus alimentadores. El cristal se compone con el modelo opaco para
las cuatro orientaciones. Las bobinas son decorativas y permanecen fijas.

AssemblerMotion define una coreografia de 100 ticks: el cabezal se
desplaza horizontalmente a dos alimentadores, baja la boquilla,
captura un componente, sube, lo traslada sobre la placa y lo deposita.
Los componentes de muestra pasan entre alimentador, boquilla y placa
sin duplicarse. El vastago se extiende desde el motor fijo al cabezal,
no se desconecta de este. El desplazamiento lateral se realiza retraido.
Al finalizar, el modulo de reflujo cambia de color; la placa y las piezas
descienden detras del soporte opaco y se sustituyen ocultas. Los
alimentadores se reponen visualmente al comenzar el siguiente lote.
No se simula soldadura fisica ni se crean entidades de objetos.

La animacion es una representacion generica del montaje, incluida en
recetas que no usan una placa real como ingrediente (bobinas, capacitores
y cristales). Se conservan las siete recetas, las ranuras y el consumo
de 120 FE/t durante 100 ticks (12000 FE por lote). No se afirma que cada
muestra grafica corresponda a un ingrediente exacto.

IndustrialMotion reutiliza la sincronizacion por transiciones y fase
congelada al pausar/bloquear/faltar energia. Se usa el renderer nativo
compartido, sin ticker cliente ni paquetes por fotograma. Las mallas y
el atlas 128x128 se reutilizan; el calculo de fase queda limitado al
frustum y 32 bloques. No se introduce luz dinamica. La ventana, el
contraste de las piezas, la continuidad visual y el coste grafico
requieren una prueba real del cliente.

testElectronicsArt comprueba la envolvente de desplazamiento, contacto,
texturas y orientaciones. electronics_assembler_motion comprueba 1001
fases, continuidad, transferencia de componentes de muestra, pausa,
reanudacion, bloqueo, carga inicial, produccion y conservacion de FE.

## Refinamiento universal de la ensambladora

Se mantiene un solo ciclo para todas las recetas. La guia del portico,
carretes y cintas se distinguen por sus texturas; los carretes no giran.
La placa mide media unidad de grosor sobre el soporte elevado, conserva
la superficie de 48x48 y su cara superior sigue en y=6. Los componentes
miden 0,75 x 0,5 x 1 unidades con contactos dorados de 16x16 en su cara
superior. El vastago de una unidad y la punta de media unidad conservan
contacto exacto con la pieza en y=6,5 durante recogida y deposito.
Las UV de las mallas finas se remapean una vez al construirlas; las
formas de seleccion conservan sus envolventes enteras.

La animacion mantiene el recorrido anterior, calcula ambas coordenadas
con una sola busqueda de intervalo y una salida directa en reposo.
El modulo termico existente pulsa tras cada deposito, sin mallas
emisivas ni luz dinamica adicional. Durante la retirada, placa y piezas
se comprimen juntas hacia el soporte opaco y se intercambian ocultas.
Los repuestos avanzan por las cintas desde el interior de los carretes
entre .96 y 1, sin piezas ni envios adicionales. Es una representacion
visual generica, no una simulacion literal de cada ingrediente.

Se mantienen las ocho submissions maximas, las siete mallas compartidas
y el atlas movil 128x128; se agregan tres texturas estaticas netas de
16x16 y dos caras de inventario previamente ocultas. No hay perfiles,
nuevos tickers, paquetes, estados por maquina, ni cambio de recetas/FE.
No se afirma igualdad de RAM, CPU o GPU sin una nueva campana A/B.
La validacion de assets y GameTests no sustituye la inspeccion real.

## Candidato modular de ensamblado (no integrado)

La condicion de aceptacion es no aumentar RAM, CPU o GPU frente a la
animacion unica. El prototipo se conserva fuera de src, en
`build/performance/results/assembler-modular-staging01/`. Incluye hashes,
parche, originales, fuentes candidatas y pruebas detached. No es el
estado de produccion ni cambia el JAR distribuido.

El candidato comparte cuatro operaciones (montaje, bobinado, prensado y
tratamiento), seleccionadas por perfil de receta con ID estable. Una receta
nueva sin perfil conocido usa montaje. Reutiliza las mallas y el atlas
actuales, y no introduce un interprete, tick de cliente ni bus de red.
Propaga un identificador visual solo en las transiciones y etiqueta inicial;
no lo persiste. Los perfiles no agregan busquedas de receta al tick:
se asignan a la definicion existente. El candidato si agrega referencias
de perfil y ramas, por lo que no acredita paridad de memoria o CPU por
construccion. Los modelos alternativos son aproximaciones pendientes de
revision visual. Igual numero maximo de envios no demuestra igualdad de
coste GPU.

Gate previo: compilar detached, comprobar equivalencia de montaje, perfiles
y fallback, y medir el calculo de fase en JVM independientes. Gate final:
GameTests completos con todas las siete recetas y transiciones, incluidos
cambio de receta sin cambio de modo, carga, falta de FE, pausa y bloqueo.
Medir servidor y cliente A/B, misma plantilla y binario identificado, con
1, 64, 256 y 1024 maquinas cargadas, activas/inactivas, dentro/fuera del
frustum y dentro/fuera de los 32 bloques; verificar cantidad de instancias
realmente renderizadas, no asumir que todas son visibles. OpenGL y Vulkan
efectivos, replicas alternadas, CPU, RAM residente, GPU por fotograma,
VRAM y asignaciones. El comparador estricto no admite metricas ausentes.
La aceptacion requiere inspeccion del cliente, no solo GameTests.
Mantener la animacion anterior mientras falte evidencia o haya regresiones.

Cribado del 2026-11-28: la primera revision fue rechazada (reposo +321,84%
a +449,54% de tiempo transcurrido). La segunda revision evita buscar
intervalos en fase cero. Cinco JVM independientes, nueve rondas alternas
por escenario, 1048576 evaluaciones por ronda, 10001 fases por perfil:
montaje -17,93% a -23,64%, mixto -10,02% a -15,01%, reposo -36,66%
a -42,91%; asignacion observada 32 bytes por ronda en ambas versiones
(incluye instrumentacion). El contador de CPU por hilo resulto demasiado
grueso para la prueba y sus primeras series no son evidencia admisible.
Los porcentajes validos son tiempo transcurrido de un calculo aislado,
no CPU del juego ni FPS. Ambas revisiones compilaron detached. La segunda
supera el cribado, no la admision final. decision.json conserva resultados
y hashes; fuentes productivas verificadas sin cambios y JAR anterior
conservado. No se ha ejecutado la matriz grafica del candidato.

Continuacion: 240/240 GameTests del candidato aislado (233 anteriores y
7 recetas nuevas), clases overlay-main y overlay-test acreditadas por
NeoForge en gametest-candidate03.log. Recolector WDDM por proceso integrado
en herramientas de desarrollo y 24 escenarios registrados; primera
plantilla de una maquina idle visible verificada. La carga externa
observada del motor GPU llego a 93%, por lo que no se admite una campana
comparativa bajo estas condiciones. La primera prueba OpenGL corta
obtuvo contadores reales pero fue rechazada por resolucion y recuento
de estados; se corrigio el punto de observacion a la extraccion de
render. La segunda prueba OpenGL 1920x1080 obtuvo 3899 estados de
fotograma y una maquina cercana visible durante toda la ventana; el
recolector entrego CPU, RSS, GPU, VRAM y memoria compartida. El pico
de GPU externo del 68% invalida su uso como comparacion. Evidencia en
smoke-gl-02/runs.csv; una sola replica de 8 segundos, no admision.
No se promociona el candidato. JAR original y SHA preservados.

Validacion posterior del 28-11-2026: GPU liberada, piloto OpenGL a
1920x1080 con 64 ensambladoras activas y visibles (64/64 durante las
seis replicas validas), tres replicas por brazo, 10 s de calentamiento
y 15 s de medicion, orden A/B, B/A, A/B. Pico de carga GPU ajena
<=14% en todas las replicas validas. Se corrigio el cierre del recolector
para obtener una muestra posterior al final de la ventana; se conservaron
dos ensayos no admisibles por cobertura y latencia de consulta.
El comparador estricto devolvio RC2: RECHAZADO. Medianas original/candidato:
CPU 4.054688/4.725168%, RSS 1731201024/1699074048 bytes,
GPU por fotograma 0.287965/0.370411 ms, VRAM dedicada
494280704/496365568 bytes, fotograma medio 0.785196/1.349890 ms,
p95 1.615700/2.536800 ms y FPS 976.516850/552.410126.
Asignaciones JFR 295065441.363/168226109.661 bytes/s.
Existe variabilidad entre arranques; no se atribuye causalidad a una
operacion concreta. No se ejecuta el resto de la matriz ni Vulkan
porque ya falla el requisito estricto. Se conserva la animacion unica
y el JAR original. Evidencia: decision.json, ab-gl-64-active-02/
y ab-gl-64-active-02-resume.log en el directorio de staging.



## Sintetizador cuantico: camara de sintesis

Modelo de 22 piezas fijas con marco de acero y grafito, devanados
violetas con bordes metalicos, conductos cian, consola con pantalla y
refrigeracion trasera. El inventario incorpora las cinco piezas de
la camara (27 piezas). La seleccion conserva la configuracion de
reposo y la colision completa. La camara frontal permanece abierta.
El nucleo de 4x4x4 unidades representa un cristal facetado dentro de
una jaula metalica mediante arte opaco de 16x16 por cara, con fondo
oscuro y esquinas cian; no es una jaula hueca tridimensional.
Los emisores tienen sectores octogonales en la textura y los contactos
laterales se estrechan de cuatro a dos unidades en profundidad;
los soportes conservan su anchura. Las caras detalladas de anillos
y lentes reutilizan espacio libre del atlas 128x64 y remapean las UV
solo durante la construccion de la malla. Los anillos siguen siendo
plataformas solidas, no aros fisicamente huecos.

Sintesis universal de 400 ticks. Elevacion maxima 1,5 unidades entre
fases .08 y .25, dos vueltas completas entre .25 y .90, descenso
entre .90 y 1. El nucleo aterriza completo al final del ciclo, sin
desaparicion prematura. El campo comienza a cargarse en .05, aumenta
hasta .38 y presenta tres pulsos crecientes con picos en .47, .67 y
.86 (intensidades .82, .90 y 1); se descarga entre .90 y 1.
Solo se evalua el intervalo de pulso activo. Los anillos y electrodos
cambian de intensidad y el nucleo conserva mayor brillo minimo para
mantener legible el marco metalico. Las bobinas y consola son
decorativas, sin nuevos estados, particulas o luces del mundo.
El haz axial opaco tiene 0,25 unidades de anchura y conecta los emisores
entre y=5 e y=11. El nucleo opaco oculta el tramo central por profundidad,
sin recalcular ni desplazar los extremos. Se usa una franja de 8x8 del
atlas existente con centro blanco y bordes violetas, tintada con el campo.
Aparece con intensidad >0,035 y se apaga durante pausa, bloqueo, reposo
o a distancia. Dos arcos laterales simetricos de tres tramos, de grosor
0,125, conectan los contactos con el nucleo solo cuando el campo alcanza
0,94 (pulso final). Las tapas de los extremos no se renderizan en las
interfaces para evitar caras coplanares. No afectan seleccion, colision
ni modelo de inventario.
Se selecciona una de tres mallas de campo preconstruidas que comparten
los cuboides de emisores y haz; solo se envia esa malla y la del nucleo.
Dos submissions maximas, mismo render type opaco, mismo atlas 128x64,
sin nuevas texturas, asignaciones explicitas por fotograma ni paquetes.
El coste geometrico dinamico pasa de 30 caras en reposo a 34 con haz y
62 durante la descarga; las comparaciones reales de recursos siguen
siendo necesarias. Cuatro texturas estaticas detalladas sustituyeron tres
anteriores en la revision previa.

Se reutiliza IndustrialMotion y el renderer existente: no hay ticker
cliente, perfiles por receta ni paquetes por fotograma. La fase solo
se evalua dentro del frustum y 32 bloques. Falta de XP y salida
bloqueada congelan fase; falta de FE y pausa tambien. Conserva las
tres recetas, 256 FE/t, 102400 FE por lote, 1000/1500/3000 XP,
inventarios y persistencia. El coste respecto al modelo estatico
anterior no es cero y requiere mediciones reales. Las pruebas de
geometria verifican la envolvente de giro y los recursos; las pruebas
de servidor verifican fase, transiciones, XP y sincronizacion.

## REI opcional

Cinco categorias, con la maquina como icono y workstation. Los 36 displays
se crean a partir del mismo catalogo de procesamiento: solo las ranuras
utilizadas por cada receta,
cantidades, salida, FE/t, FE por lote, segundos y XP cuando corresponda.
La flecha de la consola abre solo su categoria. No se habilita la transferencia
automatica de recetas; el servidor sigue validando los ingredientes. No se
introducen dependencias REI en el registro comun ni en las entidades de bloque.

Pendiente: inspeccion visual y funcionamiento REI en cliente real, recetas
internas configurables por datapack, balance del consumo y nuevas recetas
de granjas virtuales. No se afirma una mejora de rendimiento.
