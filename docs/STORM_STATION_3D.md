# Estación de carga — diseño industrial detallado con una batería

**Fecha:** 22 de noviembre de 2026. **Bloque existente:** `trading_cells:storm_station`. **Entorno:** Minecraft 26.3, NeoForge 26.3.0.103 y Java 25.

## Diseño actual

Restaurada la **versión más elaborada** de la estación de cobre, negro/grafito y cian, con una única bandeja de carga central para el condensador. El aspecto reproduce la estructura industrial anterior sin recuperar los dos receptáculos funcionales: se conservan pilares frontales, contactos de cobre, guías, travesaños superiores, equipo posterior con pantalla, coronación metálica, indicador superior pintado, láminas transparentes laterales y cubierta transparente.

Los iconos cian, las placas de cobre y los tornillos se pintan en PNG de 16×16, evitando fabricar un cubo extra por cada detalle. Los cristales utilizan `minecraft:cutout`, con centro transparente y sin panel delante de la batería.

| Componente | Versión elaborada inicial | Versión elaborada de **un slot** |
| --- | ---: | ---: |
| Cuboides | 30 | **22** |
| Caras del modelo | 134 | **96** |
| Texturas de 16×16 | 14 | **10** |
| Bandejas funcionales visibles | 2 (fragmentos y batería) | **1 batería** |
| Objetos reales en el mundo | 2 | **1 batería** |
| Volúmenes de hitbox | 30 | **19 para seleccion + 1 cubo completo de colision** |
| Renderizado | Cutout | Cutout |

Esta version conserva la estructura elaborada, pero reduce cuatro relieves interiores a dos. Sigue siendo mas detallada que el modelo intermedio de 10 cubos y 49 caras. No se ha medido el rendimiento real en el cliente. La hitbox se mantiene simplificada para limitar el coste de colisiones a pesar de la mayor complejidad visual.

## Una sola posición de carga

- Solo el **slot 1 histórico** admite una batería o condensador voltaico recargable.
- El bloque muestra un único objeto real sobre la bandeja **X=8, Z=6**, sin objetos falsos, giro automático ni flotación. El renderizador ajusta la altura a la superficie Y=3,35 de la nueva bandeja.
- Hay dos **electrodos de cobre** a los lados de esa misma batería, no dos posiciones para colocar baterías.
- El antiguo slot de fragmentos de tormenta y los otros slots históricos se conservan únicamente para retirar objetos de partidas existentes, pero no reciben nuevos materiales. No hay ningún dibujo de entrada de cristales y tampoco se consumen.
- La interfaz tiene una sola ranura funcional y los indicadores de FE y carga, con el mismo fondo gráfico negro/cian/cobre.

## Funcionamiento FE conservado

La infraestructura de NeoForge y la capacidad de entrada se conservan; desde el 23/11 se han escalado proporcionalmente los valores FE de `StormStationBlockEntity`. La estación recibe FE por `Capabilities.Energy.BLOCK`, mantiene un búfer de 4.096 FE, acepta hasta 1.024 FE por transferencia y dedica hasta 64 FE cada cinco ticks a cargar la batería (1 FE por unidad). No extrae FE hacia redes externas ni consume fragmentos. Se mantienen la persistencia, las transacciones y la migración de inventarios.

Se conserva el identificador `storm_station`, las cuatro orientaciones, los bloques colocados en los mundos existentes, la interacción, la interfaz, las recetas y los usos de las baterías.

El nuevo condensador almacena **1.024 FE** y el cargador proporciona
**64 FE cada 5 ticks**, frente a 256 FE y 16 FE por ciclo
en la version anterior. Las partidas existentes retienen sus
valores FE en el buffer y las baterias antiguas conservan el
mismo porcentaje de carga mediante su migracion versionada.

## Geometría y colisión

El generador `tools/generate_storm_station_model.py` es la fuente de verdad y produce el modelo en `src/main/resources/assets/trading_cells/models/block/storm_station.json`, 10 texturas `station_*.png` y el fondo de interfaz. `tools/generate_storm_resources.py` llama a ese generador para evitar que vuelvan los modelos antiguos de cubo sencillo.

El modelo tiene 22 elementos sin intersecciones volumetricas ni caras
coplanares duplicadas. La seleccion reproduce **19 cuboides solidos**
del modelo, incluidas las piezas independientes de los marcos.
La colision utiliza **un solo bloque completo** para impedir el paso.
Ambas formas estan precalculadas en las cuatro orientaciones.
La oclusion de luz usa **7 volumenes distintos** para base, carcasa
trasera, pilares delanteros, travesano y guias superiores. Excluye el cristal para no cerrar el
hueco central. El modelo tiene ambient occlusion habilitada; el
resultado luminoso necesita confirmacion en el cliente.

## Menu y relieves (22/11/2026)

Los relieves interiores se reducen a **dos**, uno a cada lado de
la bateria. El titulo ocupa Y=7-18, FE Y=25-34 y su barra Y=37-42.
La revision de capturas ha fijado franjas sin solapamientos:
rotulo FE en Y=26-35, barra superior en Y=35-42,
ranura principal con borde Y=44-62 (contenido Y=45-61),
rotulo de bateria en Y=64-73, barra inferior en Y=74-80.
El inventario comienza con su rotulo en Y=84 y sus 36 ranuras
en Y=96, 114, 132 y 154. El marco inferior comienza en Y=95.
Las ranuras antiguas de recuperacion se colocan en la misma
fila que la bateria; solo aparecen cuando contienen objetos.
Todos los fondos de ranura son estaticos en el PNG.
El fondo es regenerable; la carga FE y el unico slot no cambian.


## Revision estetica y UV (22/11/2026)

La captura en el mundo mostraba las 16 unidades UV de cada textura
estiradas sobre todas las caras, incluso sobre postes de menos de
una unidad de ancho y sobre la pantalla panoramica. Se ha eliminado
este comportamiento del generador: cada cara usa ahora una ventana
centrada de la textura 16x16 con exactamente la proporcion de su
ancho y alto en coordenadas de modelo. Las lineas de cobre, la
pantalla, el rayo frontal y el indicador superior dejan de estirarse de forma
no uniforme. El pictograma del monitor se ha redibujado dentro de
su franja panoramica visible.

En la revision historica del 22/11, seleccion y colision
compartian ocho cajas precalculadas (base, bandeja, modulo trasero,
columnas, travesano y dos guias). La mejora del 23/11 sustituye
aquella aproximacion por una seleccion precisa de 19 piezas y
una colision completa de coste constante. La oclusion de luz utiliza otra
forma precalculada de **7 cajas**, ignorando las laminas de cristal
y el detalle minimo. El centro de la bandeja sigue libre.

La comprobacion real de GameTests detecto una limitacion de la
configuracion original de las maquinas: noOcclusion() fuerza
una forma de oclusion vacia, aunque el bloque tenga su propio
getOcclusionShape(). Solo la estacion de carga usa ahora el
constructor villagerShadowed() de MachineBlockProperties y
la forma de oclusion selectiva deja de ser vacia. La propiedad
noOcclusion() se conserva en todas las demas maquinas.

Presupuesto visual tras integrar los iconos: **22 elementos, 96 caras,
10 texturas 16x16 y un solo condensador renderizado**. No hay
animaciones nuevas ni reconstruccion de malla por tick. El aspecto
de las sombras y el rendimiento en FPS deben comprobarse jugando:
las pruebas automatizadas comprueban los datos UV y las formas,
no una captura de pantalla ni un benchmark de GPU.

## Emblemas integrados en superficies existentes (22/11/2026)

- El rayo del pie ya no ocupa una plaquita sobresaliente. Se dibuja
  en station_chassis.png, textura de la cara frontal de la base, dentro
  del rango UV visible de tres pixeles de altura.
- La bateria y su fondo ya no son dos capas: station_monitor.png
  compone marco, fondo y pictograma sobre la cara norte del mismo
  rear analyzer housing. Se elimina front facing LCD display.
- El indicador superior se dibuja en station_sensor.png, aplicado
  directamente sobre la cubierta de cobre, sin upper optic mount.

Las tres decoraciones comparten la superficie de su material base,
sin desplazar las caras para simular etiquetas. Se han retirado
los dos PNG generados station_bolt.png y station_monitor_frame.png
que ya no se referencian; las texturas antiguas controladas por Git
se preservan.

Se conserva el ID, la energia FE y la unica bateria real. La forma de
colision tenia entonces ocho cajas precalculadas; desde el 23/11
tiene una caja completa, mientras la oclusion mantiene siete.
Los tests verifican el mapeado UV, las texturas y las piezas ausentes;
el resultado grafico debe confirmarse en el cliente Minecraft.

## Uniformidad de cobre y simetria de dibujos (22/11/2026)

El travesano horizontal delantero y ambos carriles superiores usan ahora
texturas exclusivamente de cobre (station_copper y station_copper_trim),
igual que pilares, pies, capuchones y conductores traseros. Los detalles
de energia se mantienen cian en los dibujos de los paneles, pero no
colorean las barras estructurales. Se elimina la textura sobrante
station_cyan_bar porque ningun elemento del modelo la utiliza.

Se han centrado los patrones pixel a pixel en los PNG de 16x16:
- El rayo electrico del pie y sus indicadores laterales se reflejan
  perfectamente sobre el eje vertical X=7.5.
- El dibujo de la bateria en la carcasa posterior tiene un terminal
  central, borde y barras interiores equilibrados en ambas mitades.
- El alojamiento de la unica bateria presenta anillos concentricos
  simetricos tanto horizontal como verticalmente.
- El indicador del techo tiene fondo de cobre, con un nucleo cian
  simetrico en horizontal y vertical.

Los tests comparan las imagenes completas con sus reflejos, comprueban
los colores de todos los elementos del marco exterior y conservan
el posicionamiento UV proporcional. No cambian las cajas de colision,
la forma de oclusion ni la capacidad de carga por FE.

## Estado de colision y seleccion (23/11/2026)

La estacion tiene dos formas independientes y estaticas:
la **seleccion** reproduce exactamente las **19 piezas solidas**
del JSON (base, bandeja, dos guias, contactos, pantalla, corona,
conectores traseros, postes, pies, capiteles y barras superiores),
sin incorporar los tres paneles transparentes.

La **colision** pasa a ser un unico Shapes.block() completo en las
cuatro orientaciones. Antes el jugador podia entrar por el hueco
central porque solo las barras y la base tenian volumen fisico.
Ahora el bloque impide el paso incluso a traves del cristal o el
frontal abierto, sin ningun recalculo por tick. El contorno
de seleccion permanece detallado para poder apuntar a los marcos.
La oclusion de luz sigue utilizando siete cajas precalculadas,
conservando sombras mas parecidas a la estructura real.

El modelo, las texturas, el unico slot de bateria y el sistema FE
no cambian. Los GameTests comprueban cuatro orientaciones,
colision de cubo completo, contorno selectivo y ausencia de paso.

## Pruebas

```powershell
python tools/generate_storm_station_model.py
python -m unittest tools.test_storm_station_model -q
python tools/generate_storm_station_model.py --check
.\gradlew.bat checkStormStation3DAssets compileJava compileGameTestJava --offline --console=plain
.\gradlew.bat runGameTestServer --offline --console=plain
```

`tools/test_storm_station_model.py` verifica el modelo restaurado, el único soporte, la alineación de la batería, los materiales y las transparencias, el presupuesto de geometría, los bloques existentes y el mantenimiento de las capacidades FE. Los GameTests de NeoForge comprueban transacciones, carga, recuperación, guardado y cuatro orientaciones.

**Pendiente de inspección visual en Minecraft:** vista frontal/diagonal, recorte de cristales, detalles de cobre, icono de inventario y posición de la batería. La compilación y las pruebas no equivalen a capturas ni FPS medidos.

**No se realiza commit.**

## Barras superiores conectadas al modulo trasero (22/11/2026)

Los dos carriles superiores de cobre llegan ahora hasta Z=11.8, la
cara delantera del modulo posterior; antes terminaban en Z=11.5,
dejando un hueco de 0.3 unidades. Se sincronizan ambas hitboxes
de colision y oclusion, sin agregar piezas, ni cambiar el slot o
funcionamiento FE. Un test de regresion comprueba el contacto con
las tapas delanteras y la corona trasera.

## Icono trasero de bateria reconocible (22/11/2026)

El panel trasero lleva una bateria vertical con contacto superior,
contorno cerrado y dos barras de carga. Todo se dibuja sobre el
station_monitor.png de la carcasa posterior, sin placas ni cubos
extra. Es simetrico en X, y todos sus pixeles estan dentro de la
ventana UV. La geometria, hitbox y alimentacion FE permanecen iguales.
Una prueba verifica terminal, contorno, barras y simetria pixel a pixel.

## Silueta horizontal de bater?a (22/11/2026)

La prueba visual del usuario mostro que el icono vertical anterior parecia
una U con asa, no una bateria. Se sustituyo por un simbolo horizontal
convencional: carcasa metalica de cobre cerrada, tres segmentos cian de
carga sobre fondo negro y borne positivo pequeno a la derecha.
La asimetria del borne es intencional; el marco y los indicadores restantes
siguen centrados. Todo esta integrado en station_monitor.png sin ninguna
capa ni cubo nuevo. Se a?adi? una prueba pixel a pixel del terminal,
carcasa y las tres celdas.

## Borne lateral reducido (22/11/2026)

Se reduce el terminal positivo derecho de la bateria de dos a un pixel
de ancho en station_monitor.png: ocupa solo X=12, Y=7..8. El pixel X=13
en esas filas vuelve al gris del marco, con continuidad del borde.
No se modifica el resto del icono, el fondo, la geometria, la hitbox,
ni la carga FE. Las pruebas verifican los pixeles de cobre y gris.

## Cyberpunk visual revision (27/11/2026)

Current design supersedes the copper appearance documented above.
The charger uses graphite and matte black, cyan charging traces and
small magenta accents. The 16x16 material textures are painted directly
onto existing solid faces, with no decal overlays or dynamic lights.
The front remains open, the two side panes retain cutout alpha, and the
former glass roof is replaced by a solid graphite lid. Wider front
columns (1.4 model units) and connected upper rails preserve symmetry.
The battery display retains a distinct right terminal and three cells.

Current budget: 22 elements, 95 rendered faces, ten 16x16 textures.
Selection follows all 20 solid model elements; the full-cube collision
prevents players and entities from entering the bay. Eight cached
occlusion volumes include the new roof, with four cardinal rotations.
The item renderer, FE storage/transfer, recipes, menu and registry ID
remain unchanged. No emissive shaders or additional render passes.

### Restrained cyan revision

The magenta accents of the preceding design were removed, leaving
only graphite, black and cyan on all ten block textures. The actual
capacitor now stands upright at the center of the charging pad,
with its bottom aligned to Y=3.35 using the real item model bounds
and FIXED display scale. No pitch, roll, or animation. The larger
preview remains inside the pad and below the roof. Geometry, hitbox,
GUI and FE behavior are unchanged.

### Interfaz a juego con la carcasa

La consola de carga utiliza el mismo fondo grafito/cian que el generador
de combustible, generado por tools/energy_console_gui.py. Mantiene sus
216x180 pixeles, ranura central, barras FE y bateria, y 36 ranuras
del jugador. La geometria y la colision no se modifican.
