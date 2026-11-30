# TradingCells — sistema unificado Forge Energy (FE)

**Implementación:** 22 de noviembre de 2026 · **Minecraft:** 26.3 · **NeoForge:** 26.3.0.103
**Objetivo:** que un único sistema de energía alimente el generador, las redes, el cargador, los condensadores y las armas eléctricas, respetando las partidas existentes.

## Flujo energético

```text
Combustibles sólidos (una ranura)
             │ combustión
             ▼
     Generador de FE
     búfer 32.000 FE
       │         │
       │         └──→ tuberías / máquinas externas (Energy.BLOCK)
       ▼
 Estación de carga (storm_station, sin cambiar su modelo)
     búfer 4.096 FE
       │ 64 FE cada 5 ticks
       ▼
 Condensador voltaico
   hasta 1.024 FE (Energy.ITEM)
       │ inserción física en el arma
       ▼
 Porra eléctrica / Soldador de arco
    gasto FE por operación
```

Toda la energía transportada y consumida se contabiliza en FE. No existe una conversión independiente de «cargas de tormenta». Para mantener la compatibilidad se conserva la API interna `StormChargeData.charge()` como lectura de FE, y `setCharge()` como escritura de FE.

## 1. Generador de combustible

**ID:** `trading_cells:fuel_generator`. Es un bloque nuevo; no sustituye la estación de carga `trading_cells:storm_station`.

- **Una ranura de combustible sólido**; solo acepta objetos validados por `FuelGeneratorFuels`.
- **Producción:** 4 FE por tick de combustión. Un combustible solo se consume al comenzar un ciclo, no por simple inserción en la GUI.
- **Almacenamiento interno:** 32.000 FE, guardado en `StoredFE`.
- **Salida:** `Capabilities.Energy.BLOCK`, con hasta 128 FE por transferencia. **No acepta FE entrantes**, evitando recirculaciones indebidas.
- **Entrega:** intenta transferir energía a las seis máquinas contiguas que acepten `Energy.BLOCK` mediante transacciones `Transaction.openRoot()`; redes compatibles también pueden extraer energía desde su capacidad de bloque.
- **Búfer lleno:** la combustión se pausa y conserva sus ticks restantes; no desperdicia combustible ni produce energía de más.
- **Persistencia:** combustible restante, `BurnRemaining`, `BurnTotal` y `StoredFE`. Su proceso se ejecuta en el servidor.
- **Automatización:** inserción de sólidos por los lados superiores y laterales; extracción energética por todas las caras. Una ranura GUI para combustible, barras de FE y de combustión.
- **Receta:** `CRC / IFI / CIC` con cobre, redstone, hierro y horno.

| Combustible | Ticks por objeto | FE por objeto |
| --- | ---: | ---: |
| Carbón / carbón vegetal | 1.600 | 6.400 |
| Bloque de carbón | 16.000 | 64.000 |
| Vara de blaze | 2.400 | 9.600 |
| Bloque de algas secas | 4.001 | 16.004 |
| Tronco / tablas | 300 | 1.200 |
| Bambú | 50 | 200 |
| Palo | 100 | 400 |

Se admite de momento este **conjunto acotado de combustibles sólidos**. No se consume lava en cubos ni combustibles con recipientes retornables, para evitar pérdida de envases. La tabla indica energía total potencial, aunque el búfer almacena como máximo 32.000 FE simultáneamente.

### Auditoria de combustible y FE (Minecraft 26.3)

Esta tabla utiliza los valores de combustion NORMAL del juego original,
comprobados contra los proveedores JSON incluidos en el JAR de
Minecraft 26.3 (data/minecraft/context_int_provider/cooking/).
La conversion **4 FE por tick** pertenece a TradingCells; NeoForge no
impone una equivalencia fija entre combustible y energia FE.

Se corrigieron dos diferencias reales con los datos de Minecraft:
**bambu = 50 ticks** (antes 100) y **bloque de algas secas = 4001
ticks** (antes 4000). El resto de combustibles admitidos ya coincide.
Un carbon permite producir **6400 FE**, equivalentes al contenido
de **6,25 condensadores de 1.024 FE** si toda la energia se transfiere.
El bloque de carbon puede producir 64000 FE; el buffer de 32000 FE
no limita el total, porque la combustion se pausa cuando se llena.

La conversion se comprueba con pruebas automaticas frente a los
datos originales del juego y con GameTests sobre la produccion y
conservacion de FE. La economia FE se ha escalado proporcionalmente: el coste de las
armas ahora es de 4 FE/uso y la capacidad del condensador es de
1.024 FE, conservando sus 256 usos nominales. El cargador pasa
a 4.096 FE de buffer y hasta 64 FE cada 5 ticks.

### Aspecto y eficiencia

Carcasa industrial negra, cobre en los marcos y cian en los indicadores, con un símbolo de combustión frontal. El modelo estático utiliza **1 cubo, 6 caras y 4 PNG de 16x16**, sin iluminación dinámica, animación ni multibloques. Tiene un panel GUI propio de 216×180. El generador no hace búsquedas amplias de entidades: solo revisa las seis posiciones vecinas cuando tiene FE disponibles.

## 2. Condensador voltaico: ahora energía de NeoForge

**ID conservado:** `trading_cells:voltaic_capacitor`, incluida la redirección del identificador heredado `advanced_voltaic_capacitor`. **Capacidad actualizada:** 1.024 FE (antes 256 FE).

`MachineItemCapabilityRegistration` registra `Capabilities.Energy.ITEM` sobre el condensador. `VoltaicEnergyHandler` opera mediante `ItemAccess.exchange()` y el contexto de transacción NeoForge, de modo que los conductos o accesorios pueden insertar y extraer FE del **ítem real de inventario**, respetando rollback y datos personalizados.

**Migración de partidas:**
- Al leer una batería sin el nuevo valor, `StormChargeData` consulta `TradingCellsStormCharge` (legado).
- En la primera escritura, utiliza `TradingCellsFE` y retira la clave anterior.
- Las baterias sin TradingCellsFEVersion conservan su porcentaje de carga: **1 unidad antigua = 4 FE nuevas**. En la primera escritura se graba la version 2 y la conversion no se repite.
- Los demás componentes y etiquetas personalizadas del condensador se conservan.
- Los objetos ya instalados en las armas mantienen su batería física y su energía.

Cuando se opera sobre `ItemAccess.forStack`, el acceso es una envoltura aislada: el cargador y las armas propagan al ítem original los cambios **ya confirmados**. Cuando el ítem reside en un slot real, el sistema de transferencia actualiza ese slot a través de la capacidad directamente.

## 3. Estación de carga existente

**ID y apariencia anteriores conservados:** `trading_cells:storm_station`. Sigue siendo una máquina de **una sola posición de batería**.

Recibe energía desde el generador o desde tuberías (`Energy.BLOCK`), con búfer 4.096 FE y entrada hasta 1.024 FE por transferencia. Cada cinco ticks, transfiere hasta 64 FE a la batería mediante su `Energy.ITEM` real, y descuenta esa misma cantidad del búfer. No se reintroducen fragmentos de tormenta como combustible.

Las ranuras históricas ya ocupadas pueden recuperarse sin generar nueva energía.

## 4. Armas eléctricas

La porra eléctrica y el soldador de arco no tienen un almacenamiento energético invisible adicional: cada arma contiene **un condensador físico** que puede extraerse y volver a cargarse.

- **Porra:** descontará FE de la batería instalada al ejecutar un golpe eléctrico. El coste base pasa a ser 4 FE antes de los modificadores de encantamientos.
- **Soldador:** continúa consumiendo una operación energética por segundo de funcionamiento. El coste base es 4 FE por segundo; no recibe energía gratis al atacar.
- **Irrompibilidad:** mantiene la política anterior de no descontar FE si la modificación de daño la cancela.
- **Reparación (Mending):** conserva el comportamiento anterior de añadir FE mediante XP si la batería está instalada; esta excepción es explícita y no depende de la estación.
- **Recarga:** se conserva el mecanismo de cargar/expulsar una batería física y su animación; no se duplica energía ni se genera una batería ficticia.

### Balance energetico (23/11/2026)

- **Produccion:** 4 FE/tick; un carbon genera 6.400 FE totales.
- **Condensador:** 1.024 FE de capacidad, equivalentes a 256 usos a 4 FE.
- **Porra electrica:** un golpe cargado consume 4 FE; nunca funciona con 1-3 FE.
- **Soldador:** 4 FE al activarlo y 4 FE por cada segundo adicional.
- **Estacion:** hasta 64 FE por cada cinco ticks, con buffer 4.096 FE.
- **Irrompibilidad:** cancela un coste entero de 4 FE (no deja costes fraccionarios).
- **Reparacion:** restaura 2 usos por XP, es decir, 8 FE por XP; el
  arma sigue mostrando una durabilidad equivalente a 256 usos.

El generador puede alimentar 6 baterias completas y un cuarto de otra
con un carbon. La generacion tarda 256 ticks en producir una bateria
vacia de 1.024 FE si no hay otras cargas. Aumentar la velocidad del
cargador no cambia la produccion real del generador. En mundos antiguos
se convierte al nuevo formato la carga guardada de cada bateria;
los buffers existentes de las maquinas ya usan FE reales y no se
multiplican. El guardado utiliza TradingCellsFEVersion = 2 para
evitar conversiones dobles y mantiene las etiquetas de otros mods.

## 5. Persistencia, transacciones y compatibilidad

- Las transferencias del generador a otra capacidad `Energy.BLOCK` se confirman juntas: si el receptor no acepta, no se extrae del generador.
- La carga o descarga de una batería a través de `Energy.ITEM` usa la API transaccional de NeoForge.
- La energía guardada en batería, cargador y generador sobrevive a la serialización.
- Se conservan los identificadores de bloques y objetos anteriores, y no se reemplazan mundos guardados.
- Un generador sin combustible no crea FE. Un cargador sin batería o con batería llena no consume FE. Una batería vacía no permite disparar ni efectuar golpes eléctricos.
- No se afirma una mejora de FPS sin mediciones reales: el ahorro de geometría es verificable por el generador de recursos, no por un benchmark gráfico.

## 6. Recursos y pruebas

Archivos principales:

- `feature/energy/adapters/minecraft/FuelGenerator{Block,BlockEntity,Menu,Fuels}.java`
- `feature/energy/adapters/minecraft/VoltaicEnergyHandler.java`
- `feature/energy/adapters/api/StormChargeData.java`
- `feature/energy/adapters/minecraft/StormStationBlockEntity.java`
- `feature/combat/adapters/minecraft/StormWeaponItem.java`
- `feature/energy/adapters/output/client/FuelGeneratorScreen.java`
- `tools/generate_fuel_generator_resources.py`
- `tools/test_fuel_generator_fe.py`
- `src/gameTest/java/com/cosmocraft/trading_cells/gametest/feature/combat/StormGameTests.java`

```powershell
python tools/generate_fuel_generator_resources.py
python -m unittest tools.test_fuel_generator_fe -q
python tools/generate_fuel_generator_resources.py --check
.\gradlew.bat check --offline --console=plain
.\gradlew.bat runGameTestServer --offline --console=plain
```

Los GameTests específicos comprueban la migración desde la batería antigua, transacciones confirmadas/anuladas, extracción de FE desde inventario real, gasto en arma, combustión de carbón, guardado y reanudación del generador, compatibilidad de capacidades, y conservación de FE desde el generador hasta el condensador.

**Inspección manual pendiente:** probar con tuberías de otros mods, ver la GUI en pantalla en distintas resoluciones y comprobar el aspecto en Minecraft. Los GameTests son una prueba de comportamiento del servidor, no una captura visual ni una prueba con todas las redes de terceros.

**Sin commit.**


## Ajustes visuales de las dos consolas (22/11/2026)

Los dos menus electricos comparten ahora franjas de contenido de 216x180.
La etiqueta de FE se dibuja dentro del panel y no sobre su separador;
barras, ranura principal e indicador secundario tienen bandas verticales
independientes. Las 36 ranuras del inventario y la ranura de la maquina
tienen marco y fondo en el PNG generado, en lugar de renderizarse como
iconos sobre un rectangulo negro o con 36 fills por fotograma.

La estacion presenta "Bateria: actual / max FE" o "Sin condensador".
El generador presenta "Combustion: porcentaje%" y una barra naranja que
representa el tiempo restante, no un contador ambiguo de objetos. Ambas
pantallas usan texto ajustado al ancho, con un limite de escala de 0.9
para FE y 0.85 para el indicador secundario. Todos los recursos se
regeneran con sus scripts y sus coordenadas se comprueban con pruebas
especificas. El consumo de FE, la receta y el guardado no cambian.

### Modelo de un unico cubo: seis caras y hitbox completa

El generador es un cubo completo de 16x16x16. No tiene geometria
interior ni piezas extruidas. Su modelo JSON contiene exclusivamente
las seis caras exteriores. Las tuberias pueden encontrarse con
superficies planas por las seis direcciones.

El detalle se pinta en cuatro texturas opacas de 16x16:
- Frontal negro con marco de grafito, pantalla FE cian superior y ventana de combustion naranja inferior.
- Laterales y trasera con puerto FE centrado y simetrico.
- Cubierta de grafito con contacto energetico cian integrado.
- Base oscura de mantenimiento, sin adornos extruidos.

Presupuesto final: **1 cubo, 6 caras, 4 texturas 16x16**.
Antes habia 6 cubos y 36 caras (originalmente 8/48).

La seleccion, colision y oclusion de luz reutilizan la misma forma
estatica de Minecraft (Shapes.block()) en todas las orientaciones.
Se elimina la hitbox de jaula heredada. Solo este bloque tiene
occlusion de sombra de bloque solido, sin alterar otras maquinas.
Los puertos FE, la produccion, los combustibles y los guardados
permanecen sin cambios. Se comprueba en NeoForge GameTests.

### Revision cyberpunk (27/11/2026)

Las cuatro texturas opacas de 16x16 comparten la paleta del cargador:
negro mate, grafito, gris azulado y cian. El naranja queda restringido
a la ventana de combustion inferior; la pantalla FE queda encima,
separada por una franja oscura. Los puertos laterales y superior son
centrados y planos. Sin cobre visible ni magenta, sin luces dinamicas
ni nuevas capas. Se conserva el modelo de seis caras, hitbox completa,
GUI, receta y economia FE. Las pruebas comprueban la paleta compartida
y la restriccion de los colores calientes a la camara de combustion.

### Consolas cyberpunk compartidas (27/11/2026)

Los dos fondos GUI de 216x180 se generan con tools/energy_console_gui.py.
La paleta es la misma de las carcasas: negro, grafito, gris azulado y cian.
Se retiran los marcos y contactos de cobre, con lineas cian discretas
y mayor margen inferior. Los indicadores FE y bateria son cian; solo
la barra y etiqueta de combustion mantienen un tono calido. Las 36
ranuras del inventario y la ranura activa siguen en sus coordenadas
anteriores y se pintan en el PNG. Los marcos de recuperacion heredada
usan la misma paleta. No cambian las reglas de energia, el modelo 3D,
la hitbox ni las recetas. Las pruebas verifican que ambos fondos son
identicos, que no contienen colores ajenos a la paleta y que mantienen
las posiciones de etiquetas, barras y ranuras.

### Plugin Energy independiente

El generador, cargador, condensador, reglas de FE y sus renderizadores se
encuentran en feature/energy. EnergyPlugin registra las capacidades
transaccionales y EnergyRegistrationAdapter conserva los mismos IDs,
incluido el alias antiguo del condensador. Combat depende de la API
StormChargeData y de StormChargeRules, no de las maquinas ni su registro.
Logistics descubre FE por la API estandar de NeoForge. No cambia el
balance, las claves NBT ni el formato de las partidas.

### Mantenibilidad del codigo (27/11/2026)

EnergyConsole es el propietario cliente de la geometria y los colores de
las dos barras FE. MachineScreenUtil.scaledProgress usa multiplicacion long,
limita el valor a la capacidad y devuelve cero ante capacidad o extension
invalida. Se conservan las coordenadas originales y los PNG. El generador
separa startBurn() del consumo por tick y mantiene el orden de sincronizacion.
VoltaicEnergyHandler reutiliza una unica copia del recurso por operacion;
ItemAccess.exchange sigue siendo la frontera de commit/rollback. Los menus
mantienen sus indices persistentes y calculan el final del inventario desde
slots.size(). No cambian el balance FE, IDs, recetas ni las claves NBT.

## Extension industrial

La pestana Electronica agrupa generador, cargador, condensador y cinco
maquinas de produccion. La industria consume FE por tick activo y el
sintetizador tambien XP liquida; ver [ELECTRONICS.md](ELECTRONICS.md).
Se conserva la produccion del generador de 4 FE/t.
