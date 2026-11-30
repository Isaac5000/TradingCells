# Trading Cells: indice de rutas

Este archivo localiza codigo con pocas lecturas. Las decisiones y el estado viven
en `PROJECT_CONTEXT.md`; los contratos detallados, en `ARCHITECTURE.md` y `docs/`.

- Estándar de Java y GRASP: docs/CODING_STANDARDS.md.
- Ciclo de vida de plugins y ADR TC-001: docs/architecture/PLUGIN_LIFECYCLE.md.
- Auditoria por componentes: docs/architecture/COMPONENT_REVIEW_20261127.md.
- Skills locales: docs/skills/README.md y .agents/skills/.

## Ruta de consulta

1. Elige una fila de feature.
2. Busca el simbolo concreto solo bajo esa ruta y sus integraciones indicadas.
3. Abre tests de la misma feature antes de editar.
4. Amplia a codigo compartido solo cuando exista una dependencia real.

Excluir siempre de busquedas amplias: `.gradle/`, `build/`, `logs/`, `run/` y
`run-server/`.

## Entorno y entradas

- Minecraft `26.3.0`, NeoForge `26.3.0.103`, Java 25, Gradle 9.8.0, mod `1.0.0`.
- Arranque comun/cliente: `platform/neoforge/bootstrap/{TradingCells,TradingCellsClient}.java`.
- Microkernel: `kernel/{PluginDescriptor,PluginPlan}.java`; catalogos: `platform/neoforge/bootstrap/{PluginCatalog,ClientPluginCatalog}.java`.
- Registro global: `platform/neoforge/registration/Registration.java`; registro y composicion local: `feature/*/adapters/bootstrap/`.
- Configuracion: `platform/neoforge/bootstrap/Config.java` y `docs/CONFIGURATION.md`.
- Red: `platform/neoforge/network/`.

Todas las rutas Java siguientes parten de
`src/main/java/com/cosmocraft/trading_cells/`.

## Features

| Feature | Ruta principal | Contrato o ancla util |
| --- | --- | --- |
| Capturas | `feature/captures/` | `CapturedMobStackAdapter`, `CaptureInteractionAdapter` |
| Combate | `feature/combat/` | encantamientos, Decapitacion y armas; `docs/ELECTRIC_EQUIPMENT.md` |
| Energia | `feature/energy/` | generador, baterias, cargador, API FE y petroleo; `docs/FE_ENERGY_SYSTEM.md`, `docs/OIL.md` |
| Electronica | `feature/electronics/` | cinco maquinas FE, componentes, virtualizacion y pestana creativa; `docs/ELECTRONICS.md` |
| Comercio | `feature/trader/` | Trader, Autotrader y trueque de piglins |
| Criaderos | `feature/breeders/` | variantes aldeano/piglin; `docs/BREEDERS.md` |
| Incubadoras | `feature/incubators/` | crecimiento de capturas |
| Cultivos | `feature/farmer/` | `FarmerCropStackAdapter`, Fortuna, soportes, render y `docs/FARMER_CROP_DATAPACKS.md` |
| Cantera universal | `feature/quarry/` | Perfiles de bioma/dimensión y suelos, catálogo ponderado, slot de esencia reservado y retirada completa de la máquina antigua de piglins (migración manual requerida): `docs/QUARRY_BIOMES.md`, `docs/FIXES_20261012.md` |
| Conversion | `feature/converter/` | infeccion, curacion, ofertas y descuentos |
| Hierro | `feature/ironfarm/` | ciclos, salidas y multiplicadores |
| Simulacion de entidades | `feature/mobfarm/` | granja general, esencias, modulos y catalogo dinamico; `docs/ESSENCE_AUTOMATION.md`, `docs/ENTITY_INTERACTION_FARM.md` (granja independiente), `docs/CREATURE_DISPLAY_PEDESTAL.md` (pedestal de dos bloques), `docs/ESSENCE_STABILIZER_3D.md` (modelo tridimensional y render de tres entradas), `docs/ENTITY_SIMULATION_REWORK.md` (historial) |
| Experiencia | `feature/experience/` | almacenamiento, calculo y fluido XP |
| Logistica | `feature/logistics/` | tuberias, mejoras, reglas, canales, marcador y terminales; `docs/LOGISTICS.md` |
| Sintetizador | `feature/infusion/` | ID `arcane_infuser`, `ArcaneInfuserBlockEntity`; `docs/ARCANE_INFUSER.md` |
| Control de maquinas | `feature/machinecontrol/`, `platform/neoforge/machine/` | contratos internos y redstone; objeto Configurador retirado |
| Toque de Seda II | `feature/silktouch/` | `SilkTouchTwo*`, `PreservedSpawner*`; `docs/SILK_TOUCH_II.md` |

La estructura de capas y las dependencias permitidas estan en `ARCHITECTURE.md`.

## Fronteras compartidas

| Responsabilidad | Ruta |
| --- | --- |
| Maquinas, persistencia, diagnostico y configuracion | `platform/neoforge/machine/`, `docs/MACHINE_INFRASTRUCTURE.md` |
| Menus y dibujo comun | `platform/neoforge/menu/`, `platform/neoforge/client/screen/` |
| REI opcional | `platform/neoforge/integration/rei/` |
| Jade opcional | `platform/neoforge/integration/jade/` |
| Catalogos dinamicos | `platform/neoforge/catalog/` |
| Catalogo de granjas | `feature/mobfarm/adapters/minecraft/`, `docs/MOB_FARM_DATAPACKS.md` |
| Alcance actual de granjas | `docs/MOB_FARM_ROADMAP.md` |
| Fluido XP | `platform/neoforge/fluid/` |
| Reglas puras temporizadas | `shared/machines/domain/model/` |
| Reglas puras de granjas | `shared/mobfarm/domain/model/` |
| Mixins comunes | `src/main/resources/trading_cells.mixins.json` |

## Recursos y pruebas

- Assets: `src/main/resources/assets/trading_cells/`.
- Interfaces: `textures/gui/container/<block_id>/` y `textures/gui/sprites/`;
  convencion, consumidores y auditoria en `docs/GUI_RESOURCES.md`.
- Datos y recetas: `src/main/resources/data/trading_cells/`.
- Unitarios/contratos puros: `src/test/java/`.
- GameTests: `src/gameTest/java/.../gametest/feature/<feature>/`; fixtures en
  `gametest/shared/`.
- Indice de herramientas: `tools/README.md`; recursos en `tools/generate_*` y
  `tools/validate_project_resources.py`.
- Rendimiento: `tools/performance/README.md`; resultados y descartes en
  `tools/performance/RESULTS.md`.
- Publicacion: `docs/RELEASE_CHECKLIST.md` y `docs/releases/1.0.0-validation.md`.

## Validacion dirigida

| Cambio | Comprobacion minima |
| --- | --- |
| Python, CI, rutas o tooling | `python tools/check_portability.py` |
| Dominio puro | `gradlew.bat verifyDomainRules` / `./gradlew verifyDomainRules` |
| Arquitectura Java | `checkArchitecture` |
| Renderizado | `checkGraphicsBackendIndependence` y matriz de `docs/GRAPHICS_BACKENDS.md` |
| Recursos, modelos o recetas | `checkProjectResources` y generador afectado con `--check` |
| Logistica | `checkLogisticsResources`; GameTests `feature/logistics/` |
| Canteras | GameTests `feature/quarry/` (biomas, rareza, slot 31 y guardado); fixture `machine-fixes` comprueba pausa, seleccion y modos de filtro |
| Estabilizador 3D | `checkEssenceStabilizer3DAssets`, `testEssenceStabilizer3DModel`; comprobar aparte en cliente |
| Simulacion de entidades | `checkMobSimulationResources`, `testLogisticsResourceValidation`; GameTests `feature/mobfarm/`, `feature/machine/ProductionMachineGameTests`; fixtures `essence-automation`, `interaction-farm`, `machine-fixes`, `simulation`, `simulation-models` |
| Persistencia o mecanica | suite GameTest afectada y `runGameTestServer` |
| Cambio normal completo | `check` |
| Candidata publicable | `clean releaseCheck` |

## Invariantes rapidos

- No cambiar IDs, claves NBT, payloads, recetas congeladas ni formatos persistentes
  sin migracion explicita.
- El servidor decide recetas, XP, botin y transferencias; el cliente presenta.
- REI y Jade siguen opcionales; el servidor dedicado no carga clases cliente.
- Renderizado solo mediante APIs neutrales de Blaze3D, nunca backend concreto.
- No reintroducir optimizaciones rechazadas sin medicion equivalente y repetible.