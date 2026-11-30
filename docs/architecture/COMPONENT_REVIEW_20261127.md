# Auditoría de mantenibilidad por componentes — 27/11/2026

## Alcance y criterio

Inventario de 15 plugins con código Java; revisión dirigida de clases
grandes, cálculos, estado, adaptadores, persistencia y fronteras. No equivale
a una inspección exhaustiva de cada línea de las 582 clases del inventario
previo. Se conservan los IDs, NBT, recetas y contratos de red.
No se aplica formateo masivo ni se extraen clases por tamaño.

## Cambios de esta campaña

| Plugin | Evidencia y cambio | Estado |
| --- | --- | --- |
| trader | AutotraderBlockEntity y VillagerTradingCellMenu duplicaban la planificación de devolución, mezcla y commit de 36 slots. TradeInventoryReturn unifica el algoritmo. VillagerTradingCellBlockEntity y AutotraderBlockEntity compartían el mismo resetUsedOffers; TradeOfferRestock lo centraliza. | Refactorizado; prueba pública de selección de oferta. |
| farmer | FarmerCropStackAdapter calculaba la edad con multiplicación int. FarmerCycle.growthStage es una regla pura con long y entradas acotadas; conserva la distribución discreta anterior. | Refactorizado y probado. |
| quarry | QuarryMaterialCatalog acumulaba pesos de roca en int y multiplicaba por 80. El catalogo acumula en long; QuarryRockWeights conserva reparto 80:20. El total que no cabe en las dos entradas int se satura al máximo representable con esa proporción. | Corregido y probado. |
| logistics | LogisticsNetworkManager y AbstractResourceHandlerAdapter duplicaban la suma saturada. NetworkAmounts concentra la política no negativa. Se conserva el presupuesto, orden, cursores transaccionales y política de rutas. | Refactorizado y probado. |
| breeders | BreederScreen repetía aritmética de barra. Usa MachineScreenUtil.scaledProgress. | Corregido; comprobación visual pendiente. |
| converter | ConverterScreen dividía por duración sin guarda local. Usa scaledProgress; ConverterCycle sigue coordinando las transiciones del servidor. | Corregido; comprobación visual pendiente. |
| incubators | IncubatorScreen repetía aritmética de barra. Usa scaledProgress. | Corregido; comprobación visual pendiente. |
| ironfarm | IronFarmScreen repetía aritmética de barra sin guarda local. Usa scaledProgress. IronFarmBlockEntity conserva activity, TimedProcess y OrderedOutputInserter. | Corregido; comprobación visual pendiente. |
| combat | DecapitationRules mantiene probabilidades acotadas. Revisados reload/trace y conversión. Se ajusta la preparación de la prueba del soldador: entidades fijas, colocación por encima del suelo, apuntado explícito al reemplazo, diagnóstico de rayo. No cambia daño ni código de producción del plugin. | Revisión dirigida; prueba de fixture. |
| captures | CapturedMobStackAdapter centraliza lectura/copia de datos y variantes de aldeano/piglin; la distinción es funcional, no una razón por sí misma para introducir polimorfismo. CapturerDurability acota mínimo. | Inspección de API y dominio; no se justifica un cambio en ese alcance. |
| energy | StormChargeRules y la refactorización previa de FE se conservan. Capacidades y transacciones son la frontera; no se vuelve a modificar un flujo acreditado sin evidencia nueva. | Revisión dirigida; sin cambios en esta campaña. |
| experience | ExperienceStorageBlockEntity es event-driven y separa sincronización en dos palabras. ExperienceTransferRules comparte cálculos con infusión. | Revisión dirigida; preservar protocolo y capacidad. |
| infusion | ArcaneInfusionService delega XP a regla compartida; processTick comprueba receta, XP y salida antes de consumir. Los IDs de acciones de XP permanecen separados por contrato. | Revisión dirigida; no unificar codecs por similitud. |
| mobfarm | MobFarmRules limita tiers y utiliza long para reescalado; EssenceClassification normaliza atributos. MobFarmCatalog publica snapshots y revisiones. | Revisión dirigida; revisar posteriormente publicación/reload y adaptadores de simulación. |
| silktouch | SilkTouchTwoDropAdapter concentra filtros y sanitización de estados/NBT; PreservedSpawnerItemAdapter valida marcador, tipo y datos. | Revisión dirigida; no mover lógica de seguridad sin pruebas de ciclo completo. |

## Hallazgos y verificaciones

- checkArchitecture y checkPluginBoundaries protegen los límites declarados.
- Pruebas nuevas en FarmerDomainVerification, QuarryDomainVerification y
  LogisticsPresentationVerification: límites int/long, valores negativos,
  reparto y saturación.
- trade_payment_return_atomic verifica por la API pública del menú una
  devolución que no cabe, conservación de componentes y retorno completo.
  El primer diseño del fixture fue rechazado por FML por compartir paquete
  con el mod; se corrigió sin exponer helpers privados.
- La primera campaña completa tras el ajuste de paquete ejecutó 205
  GameTests: 204 pasaron, falló storm_welder_damage_conversion en su
  precondición de apuntado. La nueva prueba de Comercio pasó.
- Las pruebas de daño no se debilitan; el cambio posterior de fixture
  conserva las expectativas y comprueba el objetivo convertido.

## Revisión pendiente por contrato (no por longitud)

1. FarmerCropStackAdapter: separar catálogo vanilla, descubrimiento,
   descriptores y render/harvest solo tras caracterizar recargas, orden
   y fallback; estudiar publicación conjunta de catálogos y revisión.
2. AutotraderBlockEntity / VillagerTradingCellBlockEntity: separar
   ciclo de vida del proxy, precios/restock y guardado, manteniendo
   la identidad del aldeano, ofertas, revisión de menú y rollback.
3. LogisticsNetworkManager: distinguir topología, scheduling, agregación
   y transferencia; comprobar prioridades, presupuestos, orden y cursores
   con las pruebas existentes antes de extraer. WeakHashMap contiene
   valores que referencian su ServerLevel; el evento Unload ya realiza
   retirada explícita. No declarar una fuga sin reproducirla.
4. QuarryMaterialCatalog / QuarryBlockEntity: caracterizar recarga de
   datapacks, caché por bioma/herramienta/revisión, lotes pendientes y
   probabilidades protegidas antes de dividirlos.
5. Revisar por separado render, menús y codecs de los plugins con
   inspección parcial, y ejecutar cliente real para cambios visuales.

No se realizan mediciones de RAM, tiempo de carga o MSPT en esta campaña.

## Cierre de la campana

- Compilacion Java y GameTests, verifyDomainRules, checkArchitecture y check: correctos.
- Una segunda ejecucion de servidor reprodujo el fallo de punteria del soldador.
  El diagnostico registro un rayo dirigido al centro de la vaca, sin objetivo.
  Se anadio una espera acotada a la visibilidad de la entidad en el indice
  del servidor, seguida de los oraculos de impacto y dano sin relajarlos.
- Ultima ejecucion runGameTestServer: 205/205, RC0. No basta una ejecucion
  positiva para demostrar que ha desaparecido toda intermitencia.
- Graphify update .: RC0, 9486 nodos, 32693 aristas y 303 comunidades.
  El extractor no analiza correctamente dos scripts Gradle; la compilacion
  real y check son la evidencia para dichos scripts.
- Sin commits, cambios de recursos aprobados ni benchmarks. La inspeccion
  grafica del cliente y las extracciones restantes siguen pendientes.


## Continuacion: catalogos, presupuestos e higiene Java

- FarmerVanillaCatalog contiene la tabla fija de cultivos y sus reglas
  originales. FarmerCropStackAdapter pasa de 1396 a 1031 lineas; conserva
  descubrimiento, recarga, cosecha y adaptacion de estados.
  Los constructores y tipos internos necesarios para la fabrica tienen
  acceso de paquete, no se convierten en una API publica.
- QuarryVanillaMaterials contiene las definiciones fijas y las dos
  variantes de roca profunda. QuarryMaterialCatalog conserva orden,
  descubrimiento, revision y seleccion. La tabla se ordena con el mismo
  comparador. Los valores de velocidad y los pesos por tier se comparten
  desde QuarryMaterialDefinition. No se modifica el balance.
- LogisticsNetworkManager separa refresco de conexiones, avance de rutas
  y extracciones programadas, conservando su orden. NetworkWorkBudget
  encapsula los presupuestos del mundo, cara, topologia y terminales;
  reinicializa una vez por tick, no en cada consumidor. Se prueba el
  agotamiento y el no-rellenado dentro del mismo tick.
- checkJavaImportHygiene elimina y previene imports explicitos claramente
  inutilizados y duplicados en codigo productivo: 41 retirados en 34
  archivos. Se conservan referencias en comentarios/Javadoc y se omiten
  casos ambiguos de escapes Unicode. No es un analizador semantico Java.
  testJavaImportHygiene prueba cinco casos; ambas tareas forman parte de
  checkArchitecture y, transitivamente, check.
- Validacion funcional antes de la limpieza de imports: check y
  runGameTestServer, 205/205, RC0. Tras limpiar imports y anadir la nueva
  barrera: compileJava y checkArchitecture, RC0 (590 fuentes Java).
- Pendiente: separar politica de proxies comerciales, publicacion de
  catalogos, scheduling/rutas y otros contratos por clases. Sin mediciones
  de rendimiento ni comprobacion de cliente.
