# Cantera común: perfiles por bioma y futuro slot de esencia

Estado implementado (20/11/2026), Minecraft 26.3 / NeoForge.

## Una sola cantera obtenible
La cantera `trading_cells:quarry` es la única cantera que se fabrica, aparece en creativo y tiene categoría REI. Puede trabajar con un **aldeano adulto** en cualquier dimensión. La cantera de piglins anterior ha sido **eliminada también del registro técnico**. Los mundos que todavía contengan esas máquinas o sus objetos pueden perderlos al actualizar. **Haz una copia de seguridad, recupera los contenidos y sustituye todas las canteras antiguas por la cantera común antes de actualizar el mod.**

## Geología local
La cantera consulta **la dimensión y el bioma donde está su propio bloque** en el servidor (sin cargar otros chunks). Los materiales y sus pesos se recalculan al cambiar perfil o recargar datapacks. El catálogo, el filtro y la producción comparten los mismos pesos. Distinguimos:
- Overworld: roca y menas por tier; tierra, césped, grava y variantes del terreno. Desierto: arena y arenisca; badlands: arena roja, arenisca roja, terracota y mayor proporción de oro; taiga antigua: podsol y tierra estéril; campos de hongos: micelio; pantanos: barro y arcilla; montañas: grava, más esmeraldas y nieve donde corresponde; cuevas frondosas: musgo.
- Nether: netherrack, cuarzo, oro del Nether y minerales raros del tier apropiado; deltas de basalto: basalto, piedra negra y magma; valle de almas: arena y tierra de almas, grava; bosques carmesí y distorsionado: el nylium correspondiente. Los suelos que requieren Toque de Seda devuelven normalmente el sustrato vanilla; con Toque de Seda devuelven el bloque especial.
- End: piedra del End. No se infieren minerales en dimensiones desconocidas.

Las proporciones son **reglas explícitas de juego inspiradas en terrenos vanilla**, no una lectura automática de la generación real de menas.

## Dimensiones y biomas de otros mods
Añadir definiciones con `data/<namespace>/quarry_materials/*.json` para los materiales, usando `kind: "overworld"` o `kind: "nether"` según el tipo de catálogo.

Añadir un perfil explícito con `data/<namespace>/quarry_biomes/*.json`:
```json
{
  "dimension": "otro_mod:luna",
  "biome": "otro_mod:desierto_lunar",
  "source_kind": "overworld",
  "materials": {
    "trading_cells:stone": 1000,
    "otro_mod:regolito": 6500
  }
}
```
`materials` mapea identificadores exactos de las definiciones del catálogo a pesos. Los materiales no listados tienen peso cero en esa dimensión/bioma. Un ID no registrado en el catálogo no crea objetos ni recompensas. El perfil se actualiza con datapacks sin requerir conexión a un servidor de otra dimensión. El mundo local debe estar disponible y la cantera instalada en el bioma.

## Slot y futura esencia de bioma
Orden visual de arriba abajo: **pico → aldeano → esencia → mejora de material → velocidad**. Las 27 salidas y el slot de velocidad **conservan índices NBT anteriores**. La nueva esencia se añade al índice `31` para permitir migración aditiva. Acepta solamente objetos del tag `#trading_cells:biome_essences` (vacío por ahora). **No existe todavía un objeto de esencia ni cambia nada al insertarlo**. Los minerales se obtienen del bioma local hasta implementar la selección remota.

Diseño pendiente: una futura esencia deberá identificar dimensión y bioma por IDs registrados y persistentes, usar el perfil autorizado, mostrar el bioma seleccionado, validar ausencia de mods y no cargar chunks remotos. No está implementado ahora.

## Límites y riesgos
- Las regiones subterráneas y variantes exactas de generación se aproximan por perfiles; las rarezas no se deducen automáticamente del sistema de worldgen.
- Biomas o dimensiones desconocidos: si no hay perfil explícito, no se generan materiales en dimensiones de otros mods.
- Las antiguas canteras de piglins ya no existen. Es imprescindible retirar sus bloques y contenido en una versión anterior antes de actualizar; no hay conversión automática de mundos.
- Se mantienen filtros, rareza protegida de escombros ancestrales, Fortuna, Toque de Seda, desgaste del pico y salida transaccional.
