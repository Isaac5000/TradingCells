# Petróleo crudo

La feature energy posee el fluido, sus yacimientos y el taladro; no depende
en Java de electrónica ni logística. La receta del taladro usa componentes
electrónicos registrados, mientras que energía y transporte usan capacidades.

## Generación

- Overworld: bolsas selladas de 10 fuentes de crudo (10.000 mB iniciales),
  entre Y=-48 y Y=24. Un intento por cada 3 chunks de media antes de
  verificar la geometría. Se exigen piedra natural y una envolvente sólida;
  no se sustituyen menas ni estructuras ni se cruzan límites de chunk.
- Roca base petrolífera: un intento por cada 10 chunks de media. Se
  sustituye un bloque de roca base accesible desde arriba entre las capas
  minY+1 y minY+4 (Y=-63 a -60 en el Overworld normal). Nunca se sustituye
  la capa inferior. Las tasas son intentos, no garantías de aparición.
- Los dos yacimientos se generan durante la decoración de chunks nuevos.
  No se modifica retroactivamente el terreno existente.
- La roca base tiene objeto en el inventario creativo de electrónica,
  sin receta ni loot en supervivencia, dureza -1, resistencia 3.600.000,
  pistones inmóviles e inmunidades vanilla de roca base relevantes.
  Comandos y creativo pueden modificar el mundo como con roca base normal.

## Fluido

IDs `trading_cells:crude_oil`, `trading_cells:flowing_crude_oil`,
`trading_cells:crude_oil_bucket`. Sin regeneración de fuentes; cubos de
1.000 mB. Texturas propias animadas negro/marrón con reflejos cobrizos,
sin transparencia ni iluminación emitida. Movimiento propio del fluido:
aceleración 0,016 y arrastre horizontal 0,72; permite nadar y salir por
un borde como en agua, sin convertir el crudo en agua. Flujo cada 20 ticks, caída
de nivel 2. No se define todavía destilación ni contaminación.

La cámara sumergida usa niebla marrón oscura propia del crudo,
con alcance ambiental máximo de 2,8 bloques. Se aplica solo bajo la
superficie mediante la extensión de cliente nativa de NeoForge.

## Torre petrolífera multibloque

El controlador conserva el ID trading_cells:oil_drill, la receta original,
el bloque entidad, StoredFE, StoredOil, OilProgress y el control redstone.
Los cuatro bloques nuevos son oil_rig_frame, oil_rig_motor,
oil_rig_energy_port y oil_rig_output_port. No tienen block entities ni tickers.
La torre mide 3 de ancho, 3 de fondo y 4 de alto. Contiene 1 controlador,
20 armazones, 1 motor, 1 entrada de FE y 1 salida de crudo. Patron local,
primera fila hacia el frente del controlador:

    y=0   y=1   y=2   y=3
    F.F   F.F   F.F   FFF
    ECO   .-.   .-.   FMF
    F.F   F.F   F.F   FFF

Los puertos sustituyen los dos armazones centrales de la base; el motor
se coloca lateralmente contra el marco superior, sin bloque provisional.
Las torres del patron anterior requieren recolocar las dos conexiones y
bajar el motor un nivel; el controlador y sus datos no se modifican.

C controlador, F armazón, E entrada FE, O salida crudo, M motor,
- aire requerido, . libre. Se gira con la orientación del controlador.
En REI, consultar las recetas del controlador o los usos de una pieza y
seleccionar Multibloques. La escena usa modelos de bloque reales con
profundidad; las flechas cambian de capa, el boton izquierdo rota,
el derecho desplaza la escena en pantalla y 1/+
alterna entre capa aislada y acumulada. El cursor selecciona la geometria
del bloque visible; el contorno cian representa aire obligatorio.
La fila inferior indica los materiales totales. Clic derecho con ambas
manos vacias abre la misma escena en una pantalla nativa sin REI.
El armazon usa un perfil vertical continuo y brazos horizontales solo
cuando conecta con piezas vecinas; el patron se valida con las nuevas posiciones.
El motor queda dentro de la corona superior, unido a los cuatro brazos.
Los perfiles sin otro armazon encima terminan a la altura de los brazos;
los perfiles intermedios mantienen toda la altura del bloque.
No hay entidades adicionales ni transferencia automatica de recetas.
Los gestos se capturan mediante eventos de pantalla Pre de NeoForge solo
si comienzan dentro del visor; se liberan al soltar o cerrar la pantalla.
Se usan las constantes InputConstants de Minecraft (izquierdo=1, derecho=3
 en 26.3), no los codigos GLFW antiguos. Esto evita la asimetria de arrastre
 por foco de los contenedores de Minecraft.
Los puertos se resuelven
sin cargar chunks; una ambigüedad entre controladores cargados se rechaza.
Un puerto previamente consultado rechaza operaciones cuando falta una
pieza. El controlador no expone capacidades de energía ni fluidos
directamente. El crudo se vacía mediante el puerto de salida o cubos
compatibles.

La búsqueda vertical recorre la columna del controlador hasta minY,
con 64 celdas por tick durante una exploración y 100 ticks de espera
entre exploraciones sin resultado. No excava ni modifica terreno.
El yacimiento identificado se comprueba durante la operación.
El eje desciende un bloque por tick, con 20 FE por bloque adicional
al primer bloque (el primer ciclo incluye el contacto inmediato).
Una vez llegado al destino, consume 20 FE/t durante 100 ticks
(2.000 FE por 1.000 mB); búfer 16.000 FE, tanque 8.000 mB.
Se detiene al faltar estructura, yacimiento, FE o espacio.
RigDepth y RigDeployed se guardan con el mundo; se reinician al
transportar el controlador, preservando los recursos y progreso pagado.
No hay bloques de eje ni eliminación de terreno: la geometría animada
se dibuja con dos mallas compartidas, escaladas a la profundidad real.
La broca gira a 4 grados por tick, con fase continua al pausar y reanudar;
el eje exterior permanece fijo y el descenso se interpola entre ticks.
La rotación se calcula a menos de 32 bloques del eje; la distancia de
dibujo del eje es 64 bloques. El servidor sincroniza cambios de estado
mediante el paquete nativo de block entity, no cada tick.
Jade conserva las barras FE y crudo (#251B17) y muestra la profundidad
o estructura incompleta. El modelo estático del controlador usa 12 piezas
con el orificio central de 8x8 unidades para el eje. Su selección, colisión
y oclusión se derivan del modelo. Generador: tools/generate_oil_drill.py --check.

## Pruebas

OilGameTests valida registro de recursos, fuentes finitas, generación
directa en un fixture restaurado, dureza y protección, capacidad, FE,
rollback de fluidos, pausa y guardado. Las probabilidades de generación
y la apariencia en cliente requieren una inspección de mundo real.

## Natación en lava con protección

La resistencia al fuego efectiva de un jugador (incluido un efecto oculto)
permite usar el movimiento nativo del agua al nadar en lava, incluido
el descenso con la tecla de agacharse. La niebla
usa las distancias de agua adaptada del bioma, conserva el color de lava
y no altera daño, etiquetas, fluidos ni inmunidad. Sin protección se
conserva la mecánica vanilla. No se infiere inmunidad a partir de armaduras
que solo cancelan daño mediante eventos externos.

## Combustión del crudo

El fuego en contacto o un encendedor convierte la celda de crudo en
un bloque de llamas sin loot. La propagación ocurre por las seis caras
tras 8 ticks; la celda se consume 24 ticks después. Las bolsas separadas,
la roca base y los depósitos de máquinas no se consumen. Los ticks de
bloque vanilla conservan la combustión al guardar y descargar chunks;
la frontera espera si un vecino no está cargado. No hay escaneo global.
La resistencia al fuego efectiva impide el encendido por lava y apaga
el fuego previo al entrar, sin alterar otros tipos de daño.

El modelo del yacimiento referencia directamente la textura
\`minecraft:block/bedrock\`, con una abertura de crudo superpuesta solo en la cara superior y
transparencia binaria. Los paquetes de recursos pueden cambiar la roca
base sin cambiar el identificador ni la geometría de colisión.
El fuego normal también alcanza crudo expuesto un bloque por debajo de
su borde horizontal (como una charca junto a césped en llamas). No
atraviesa la cubierta de una bolsa sellada. La comprobación es local,
al colocar fuego o durante sus ticks normales.
