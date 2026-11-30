# Equipo electrico

## Contrato actual, revisado el 2026-11-22

El equipo electrico utiliza FE de NeoForge 26.3 de extremo a extremo:
generador de combustible, estacion, condensador y armas. Los datos
anteriores se migran conservando energia y componentes. Ver
[FE_ENERGY_SYSTEM.md](FE_ENERGY_SYSTEM.md) para combustible, consumo,
capacidad, automatizacion y compatibilidad.
Las referencias historicas de octubre documentan el comportamiento anterior.

## Historial de equipo electrico, 2026-10-16

- Fulgurita retirada por peticion expresa: bloque, objeto, generacion natural,
  descarga, loot y recursos. Un mundo que la contenga pierde ese contenido al
  actualizar; no se registra un alias que mantenga la mecanica retirada.
- IDs conservados: `storm_shard`, `voltaic_capacitor`, `storm_station`,
  `electric_baton`, `electric_arc_welder`. Solo existe un condensador, de 256
  cargas. `advanced_voltaic_capacitor` queda como alias de lectura, sin objeto,
  receta ni entrada creativa separados; conserva componentes y carga guardados.
- No hay descarga pasiva. El condensador ahora expone Energy.ITEM y
  conserva su valor historico como FE: TradingCellsStormCharge se lee
  en mundos antiguos y se migra a TradingCellsFE al escribir. Los
  nombres y demas componentes del ItemStack permanecen intactos.
  Reparacion en un arma sigue convirtiendo XP en FE si la bateria esta instalada.
- Receta: redstone_block arriba, diamond/copper_block/diamond en medio y
  copper_ingot abajo. Apariencia azul de la antigua version de 256 cargas.
  Retirados la receta avanzada y el serializador `capacitor_upgrade`.

## Estacion de carga (NeoForge FE)

La implementacion y las pruebas estan detalladas en
[STORM_STATION_3D.md](STORM_STATION_3D.md).
El bloque mantiene el ID storm_station; el condensador de 256 usos
ahora almacena 1.024 FE, y la estacion sigue cargandolo con NeoForge,
sin consumir fragmentos de tormenta.

- Una sola entrada activa, ranura 1, para condensadores.
- Capabilities.Energy.BLOCK recibe FE por todos los lados mediante
  transacciones del sistema de transferencia NeoForge.
- Buffer de 4.096 FE, entrada max. 1.024 FE por operacion, sin extraccion externa.
- Un uso electrico cuesta 4 FE. Hasta 64 FE cada 5 ticks
  mientras haya energia y la bateria no este llena.
- Se conserva la carga de la bateria, el guardado del bloque y la
  compatibilidad de slots 0/2/3 para recuperar contenido de mundos antiguos.
  No se admiten mas fragmentos en la estacion; los fragmentos que ya
  hubiera guardados pueden retirarse sin que creen energia.
- La GUI muestra la unica bateria activa y los indicadores FE/carga.
  La seleccion utiliza 19 volumenes precalculados que siguen
  exactamente los marcos y soportes del modelo. La colision usa una
  caja completa de bloque: el jugador y las entidades no pueden atravesarla.
  Las sombras mantienen siete volumenes simplificados ya precalculados.
  El bloque visual mantiene su estructura industrial (22 cubos,
  96 caras y 10 texturas 16x16), con vidrio cutout lateral y superior.
- Las recetas del bloque y los usos de fragmentos de tormenta en otras
  mecanicas permanecen inalterados.

## Generador de FE

La nueva maquina trading_cells:fuel_generator consume combustibles solidos
y produce **4 FE/tick** durante la combustion. Usa una ranura de combustible,
almacena hasta 32.000 FE y entrega un maximo de 128 FE por transferencia
por su capacidad Energy.BLOCK. Puede alimentar la estacion de carga si se
coloca junto a ella o mediante redes compatibles. Al llenarse el bufer
interrumpe la combustion sin desperdiciar ticks de combustible.

Tiene receta, modelo de 1 cubo/6 caras, 4 texturas de 16x16,
GUI de energia y combustion y guardado de inventario/FE/progreso.
La lista exacta de combustibles y valores esta en
[FE_ENERGY_SYSTEM.md](FE_ENERGY_SYSTEM.md).

## Condensadores y armas: una sola energia

El condensador voltaico conserva la autonomia de **256 usos**, pero su
capacidad fisica es ahora **1.024 FE** (4 FE por uso) y expone
Capabilities.Energy.ITEM de NeoForge mediante transferencias
transaccionales. La estacion carga esa capacidad; la porra y el soldador
consumen FE desde la bateria fisica instalada, sin carga ficticia.
Se mantienen las operaciones anteriores de expulsar/recargar la bateria,
Irrompibilidad y Reparacion. Las recetas de armas no se cambian.

## Ajuste proporcional de energia (23/11/2026)

La conversion del generador se mantiene en 4 FE/tick. La capacidad
de cada condensador es ahora 1.024 FE y todas las operaciones
electricas cuestan cuatro veces mas: 4 FE por golpe electrico
o por segundo del soldador. Una bateria cargada permite los mismos
256 usos nominales que antes. El cargador dispone de 4.096 FE
internos, admite 1.024 FE por transferencia y proporciona 64 FE
cada 5 ticks. Los buffers de maquina ya guardados mantienen sus
FE reales.

Las baterias de partidas anteriores se adaptan en su primera
lectura: valores previos 0..256 se transforman en 0..1.024.
La primera escritura guarda la version 2, con conversion de una
sola vez y sin modificar otros componentes NBT. La pantalla de
durabilidad de las armas representa 256 usos, no 1.024 puntos
de desgaste: Reparacion restaura 2 usos (8 FE) por XP,
y la probabilidad de Irrompibilidad permanece intacta.

## Armas

- Pulsacion corta de R (al soltar antes de 12 ticks): si hay bateria, la
  expulsa y encadena descarga de 30 ticks con carga de 30 ticks; si no hay,
  inicia directamente la carga. Sin recambio cargado, solo expulsa.
  Tecla configurable en Controles, categoria Trading Cells: equipo.
  Mantenerla 12 ticks (0,6 s) solo cancela y expulsa, tenga o no carga;
  soltar despues no recarga. Otra pulsacion corta puede cargar inmediatamente.
  La bateria vuelve al inventario o cae delante del jugador si no cabe.
  El recambio se elige antes de devolver la bateria usada para no seleccionarla
  por accidente. Su ranura se revalida al iniciar y completar la carga.
  Seleccion de municion de
  Minecraft: manos primero, despues inventario; solo condensadores con carga.
  `minecraft:charged_projectiles` guarda la bateria completa. Hasta terminar
  no se retira el recambio. Cancelar, perder la fuente o cambiar de objeto no consume.
  Soltar el arma o desconectarse cancela la operacion pendiente.
  Al completar la recarga se comprueba que el arma siga sin bateria; si ha
  recibido otra durante la animacion, se cancela sin consumir el recambio.
  Una bateria descargada permanece dentro del arma.
- Descarga visual: 30 ticks con el mismo recorrido de carga reproducido al
  reves, incluidos mano opuesta y condensador, en ambas perspectivas y brazos.
  La bateria real se devuelve una sola vez al expulsar; terminar o cancelar la
  animacion no devuelve objetos de nuevo. La descarga solicitada por pulsacion
  corta encadena la carga; mantener R nunca la encadena.
  `TradingCellsStormUnloading` es estado visual transitorio y comparte inicio y
  propietario de la recarga. `TradingCellsStormReloadAfterUnload` y
  `TradingCellsStormReloadSourceSlot` guardan la continuacion transitoria.
  Dejar de sostener el arma, soltar o desconectarse lo
  limpia con las reglas existentes de recarga.
- Recetas de armas: porra usa lingote de cobre en vez de pararrayos; soldador
  usa dos lingotes de cobre y fragmento de tormenta central en vez del bloque
  de redstone. Patrones, IDs y receta de estacion sin cambios.
- Soldador cargado: clic derecho dispara. Porra: clic izquierdo golpea como
  espada. Recarga de ambos exclusivamente con su tecla; no necesita mantener
  clic derecho. Disparar no gasta baterias de reserva.
- Soldador: clic izquierdo no inicia minado, rompe bloques ni ataca entidades,
  tanto en supervivencia como en creativo. Se cancela tambien el gesto de golpe
  del cliente; clic derecho y R conservan sus funciones.
- Ambas armas muestran una barra de durabilidad vanilla proporcional a la bateria instalada,
  con colores de verde (llena) a amarillo y rojo (agotada),
  incluso llena o vacia; sin bateria no hay barra. La carga es la fuente unica:
  no existe desgaste paralelo del arma ni se destruye al agotarse.
- Irrompible aplica el efecto vanilla de ahorro de durabilidad a cada cargo
  electrico. Una operacion ahorrada sigue funcionando, pero una bateria vacia
  nunca habilita un disparo/golpe electrico. Reparacion usa la seleccion normal
  de equipo y los orbes de XP vanilla: dos cargas por XP, sin superar capacidad;
  XP restante llega al jugador. Sin bateria no gasta XP ni crea un condensador.
  Carga y componentes se conservan al expulsar, guardar y recargar.
- Porra: dano base 1 sin carga y 16 con carga (+15 electricos), antes de
  modificadores vanilla como criticos, armadura o encantamientos. Consume una
  carga por golpe acertado antes de Irrompible; conserva velocidad de espada de
  hierro, sin su segundo cargo de desgaste vanilla.
- Soldador: alcance 8 bloques, choque con bloques y primera entidad viva en
  trayectoria. Pulsar consume inmediatamente una carga, aunque se suelte antes
  del primer tick. Cada 20 ticks consume otra; agotarse interrumpe el uso.
  Cada carga prepaga su segundo; no se reintegra una fraccion no utilizada.
- Cuatro pulsos de 2 puntos de dano por segundo, sin cooldown de heridas
  vanilla, respetando armadura y eventos. Efecto de rayo una vez por segundo;
  solo los objetivos supervivientes reciben la conversion NeoForge despues del
  dano. La criatura resultante conserva como maximo la salud posterior al golpe.
  Un golpe letal no transforma ni genera un segundo botin.
- Haz continuo blanco-cian con ramificaciones, generado desde estado de uso
  sincronizado. Su origen comparte la transformacion real del modelo, incluida
  mano, postura, perspectiva y movimiento de camara. No hay un offset mundial
  estimado. Geometria Blaze3D neutral, sin particulas enviadas por cada cuadro.
- Soldador sujeto por la empunadura inferior con una mano, por autorizacion
  posterior del usuario. La otra conserva su postura normal salvo al recargar.
  Arma vertical y mano opuesta siguiendo la bateria lateral durante la recarga;
  admite zurdos. Los hombros no se trasladan ni se estiran los brazos.
  Ajuste 2026-10-15: encaje 1,5 unidades de modelo mas arriba en el mango,
  cerca del cuerpo del arma, en
  tercera persona, en ambos brazos y todos los estados. Postura del brazo y
  primera persona intactas; trayectoria de la mano de recarga sigue el nuevo encaje.
  Revision 2026-10-16: retirado por peticion del usuario el giro hacia el pecho
  y la bajada del brazo; ajuste posterior deja el brazo recto hacia delante,
  sin inclinacion lateral fija, siguiendo la mirada. Conserva ese agarre alto
  y los hombros fijos; recarga y primera persona no cambian. El condensador tambien usa la barra
  vanilla de verde a rojo, igual que su carga visible dentro de las armas.
  El giro de la mano cargada acerca el alojamiento al alcance de la otra mano.
  En primera persona el condensador descansa sobre la palma, sin quedar oculto
  dentro de su volumen. Se respeta la anchura de los modelos de piel slim.
- Sonidos propios: bucle de arco mientras se dispara y descarga al golpear con
  la porra cargada. Ambos usan `electricity.ogg`, grabacion aportada por el
  usuario, convertida de estereo a mono para audio posicional. El arco conserva
  2 s; la porra usa un recorte de 0,3 s (seis ticks de golpe), con desvanecimiento
  final de 40 ms. Fuente intacta en `tools/assets/storm/electricity.ogg`.
  Un bucle por jugador,
  sin paquetes por fotograma. Se detiene al soltar, agotarse o salir del mundo.

Los efectos usan el evento NeoForge y `Entity.thunderHit` con un LightningBolt
de contexto que nunca se incorpora al mundo ni recibe ticks. Hay conversiones,
carga de creeper y efectos sobre la entidad; no hay rayo del cielo, destello
meteorologico ni fuego de area. Para este rayo artificial, el cuerpo base de
`Entity.thunderHit` no anade fuego ni sus cinco puntos de dano: solo cuenta el
dano propio del arma. Esto evita cocinar al pollo. Rayos naturales, fuego previo
y efectos de encantamientos conservan su comportamiento. Mods dependientes de un rayo real en el mundo
quedan fuera de este contrato. Explosion de creeper cargado deja un fragmento;
el loot de muerte y Botin no cambian.

## Recursos y validacion

Revision 2026-10-16: `check releaseCheck` correctos, 168 GameTests, registro
`artifacts/storm-chest-charge-final-check.log`. Pruebas de carga/barra, colores
iguales en arma y condensador, Irrompible, Reparacion con orbes reales en ambas
manos, XP sobrante, bateria vacia/ausente, persistencia y expulsion. Minado y
ataques bloqueados en supervivencia/creativo; desgaste vanilla sin doble cobro.
OpenGL+REI/derecha y Vulkan sin REI/izquierda verificados en
`artifacts/storm-chest-charge-opengl` y `artifacts/storm-chest-charge-vulkan`:
agarre alto, postura hacia el pecho, recarga/descarga, vistas extremas, barra
verde/amarilla/roja/vacia de los tres objetos y gesto de ataque cancelado.
Las recetas retiradas del mundo plantilla siguen produciendo avisos de carga
preexistentes; no se han modificado ese mundo fuente, las texturas ni GitHub.

Revision posterior 2026-10-11: dano base 1/total cargado 16, pulsaciones separadas
para expulsar/recargar y audio del usuario integrados. `check releaseCheck`
correctos, 158 GameTests. Evidencia: `artifacts/revision-machines-final-check.log`;
OpenGL+REI/derecha y Vulkan sin REI/izquierda en `artifacts/revision-machines-*`.
Vorbis validado: 48 kHz, mono, 2 s; fuente original conservada sin cambios.
No se ha evaluado manualmente el volumen o timbre escuchandolo en el juego.

Bloques: PNG 16x16 en `textures/block/storm/`. Armas 3D con atlas propio 128x64
en `textures/item/storm/industrial_materials.png`, generado desde la fuente
`tools/assets/storm/industrial_materials.png`. Metal envejecido, esmalte rojizo,
laton y goma inspirados en las referencias del usuario; soldador alargado con
celda azul, horquilla y asa, porra con jaula de electrodos. Perfiles octogonales
y alojamiento de bateria izquierdo. Prismas cerrados y tapas trianguladas en
OBJ, mediante el cargador estandar de NeoForge; eliminan las esquinas abiertas
de las tapas cuadradas anteriores. Once estados de insercion comparten atlas;
no crean texturas por fotograma. Los condensadores conservan `materials.png`.
Generadores: `tools/generate_storm_resources.py`, `tools/storm_mesh.py` y
`tools/generate_storm_sounds.py` (ffmpeg convierte la grabacion original a mono).
Los soportes de las asas quedan 0,2 unidades hacia dentro de las tapas para
evitar caras coplanares. Icono del soldador desplazado 3 px a la derecha en GUI;
no se han retocado los PNG para estos ajustes.

Arte creado con imagegen integrado; reduccion autorizada. Prompts: cuadricula
metalica cian 3x3 vacia, frontal ortografico; atlas industrial 4x2 de acero
oscuro/plata/esmalte rojo/celda azul/goma/laton/ambar/ceramica, sin logotipos.
Fuentes: `tools/assets/matter_synthesizer/grid.png` y atlas anterior;
exportaciones 16x16 y 128x64 respectivamente.

Revision validada: NeoForge estable 26.2.0.90, Minecraft sin cambios.
Fuente: https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml
Comprobada el 2026-10-10. Sin cambios en workflows de GitHub.

### Correccion posterior del agarre, 2026-10-11

Retirado el apoyo permanente de la segunda mano: la solucion anterior desplazaba
el hombro para compensar la distancia y atravesaba el arma al girar la vista.
La recarga ahora resuelve el giro de la mano principal manteniendo ambos hombros
en su origen. Sin cambios en carga, consumo, IDs, recetas, sonido ni disparo.

`checkGraphicsBackendIndependence checkProjectResources check releaseCheck`
correctos; 158 GameTests. Registro: `artifacts/storm-single-grip-check.log`.
OpenGL+REI/derecha y Vulkan sin REI/izquierda: `artifacts/storm-single-grip-opengl`
y `artifacts/storm-single-grip-vulkan`. Capturas de inventario, asas, recarga y
vistas a +/-65 grados de inclinacion y +/-55 grados laterales. Hombros fijos
comprobados en los registros; la fixture local conserva esa comprobacion.
La matriz no certifica todos los skins, poses especiales ni mods de animacion.

### Cierre inicial de la revision del 2026-10-11

158 GameTests, `check releaseCheck` y comprobacion de recursos correctos:
`artifacts/storm-reload-verified.log`. Incluye recarga sin consumo anticipado,
cancelacion, prioridad de mano secundaria, sustitucion, persistencia, alias,
receta con cobre, expulsion parcial y agotada, e inventario lleno sin duplicados.
Catalogo actualizado explicitamente a 82 recetas; sin nuevas tareas de GitHub.
El validador existente ahora reconoce referencias del cargador OBJ estandar.

OpenGL con REI/mano derecha/espanol y Vulkan sin REI/mano izquierda/ingles,
1280x720, escala automatica: modelos, recarga vertical, manos y haz revisados.
La fixture usa la tecla registrada (no solo invoca al servidor), comprueba
su presencia en Controles y prueba mantener para expulsar seguido de pulsacion
rapida para recargar. Evidencias: `artifacts/storm-reload-verified-opengl` y
`artifacts/storm-reload-verified-vulkan`. JAR con 29 mallas compartiendo atlas,
dos OGG y cero recursos activos de `advanced_voltaic_capacitor`.
Sonidos empaquetados y registrados; no se ha realizado una evaluacion auditiva
manual del timbre o volumen. La matriz grafica no certifica todos los drivers.

### Cierre anterior, 2026-10-10

158 GameTests y `check releaseCheck` correctos en
`artifacts/storm-neoforge90-final.log`. Cobertura nueva: prioridad de bateria
cargada, cancelacion/reemplazo/persistencia, mejora conservando componentes,
cuatro impactos/s y criatura convertida, aliento de dragon sin tocar el modelo.
La prueba de punteria fija tambien la rotacion de cabeza del jugador simulado.

OpenGL con REI/mano derecha/espanol y Vulkan sin REI/mano izquierda/ingles,
1280x720, escala automatica: inventario, agarre y recarga en ambas perspectivas,
haz conectado a la horquilla, cuadrantes de ambas mesas y menus correctos.
Evidencias: `artifacts/storm-industrial-final-opengl` y
`artifacts/storm-industrial-vulkan`. Backend/version confirmados en registros.
La plantilla visual antigua avisa de recetas retiradas del recetario guardado;
no son errores nuevos de recursos ni de carga del mod.

### Hito anterior

Antes de recarga: capacidad/clamp, carga anterior, 16 cargas por fragmento,
exceso perdido, bateria llena, persistencia de progreso, recuperacion antigua,
rollback, consumo desde inventario, bonus de porra, pulsaciones cortas,
cadencia, agotamiento y ausencia de rayos reales. 156 GameTests correctos.
`check releaseCheck` correctos; registro `artifacts/storm-rework-check.log`.
OpenGL con REI/mano derecha y Vulkan sin REI/mano izquierda comprobados a
1280x720, escala automatica: arma quieta/activa, primera/tercera persona,
materiales, haz sostenido en dos fotogramas y menus. Evidencia local:
`artifacts/storm-rework-opengl-2` y `artifacts/storm-rework-vulkan`.
Backends reales confirmados en registros. El JAR no contiene fulgurita ni
modelos visuales retirados. Sin tareas nuevas de GitHub ni pruebas por PNG.
Esta matriz no certifica todos los drivers o combinaciones de mods.

### Aislamiento de GameTests (2026-11-28)

La repeticion concurrente de storm_charged_explosion_drop evidencio
interferencia entre escenarios vecinos (19 fallos de 40). Se usa una
estructura exclusiva de pruebas de 33 x 3 x 33, con creeper centrado,
sin cambiar la detonacion, loot, reglas ni oraculo de un fragmento
a tick 60. Resultado 40/40, mas tres campa?as completas de 213/213.
La prueba de botin letal paso otras 40 repeticiones sin cambios; su
fallo historico sigue sin causa demostrada. Los recursos de prueba
no se publican en el JAR. Ver auditoria 20261127 y storm-isolation01.

### Ampliacion del recinto Storm para botin letal

El caso storm_lethal_hits_raw_loot comparte el recinto de combate;
se amplian sus dimensiones a 33 x 8 x 33 para mantener el haz libre.
Se exige chunk central cargado y con entidades en ticking.
40/40 repeticiones dirigidas, 213/213 antes y despues de la
comparacion comercial. Los fallos historicos coinciden con cruce
del limite de chunk respecto al origen; causalidad no demostrada.
Se mantienen dano, botin crudo y ausencia de conversion tras muerte.
