# Correcciones de la auditoría de diseño (15/11/2026)

Auditoría base: `TradingCells_auditoria_diseno_2026-11-15.md`.
Estado: **correcciones integradas localmente, sin commit ni push, versión no certificada para distribución**.

## Cambios con evidencia

| Referencia | Resultado |
| --- | --- |
| TC-01 | Generador de mejoras escribe/comprueba `mob_farm_quantity`, conservando el PNG artístico original `tools/assets/upgrade_bases/mob_farm_capacity.png` como entrada deliberada. No se reescribieron los PNG finales. |
| TC-02 | Modelos, items y recetas generados bajo `quantity_*_upgrade`. Se mantienen los alias de registro antiguos. |
| TC-03 | `check` ahora ejecuta `checkUpgradeFamilyTextures` y `checkMobSimulationResources`. La prueba de upgrades exige que el generador responsable aporte cada item, modelo y receta canónicos; rechaza rutas antiguas. |
| TC-04 | Estado transitorio `DEGRADED` si un canal funcionó y otro está en error o sin salida; `BLOCKED` si ninguno produce. No se cambia el NBT del bloque ni el esquema persistido. GameTests para ambos escenarios. |
| TC-05 | README, roadmap, contrato de extensiones y documentación de macOS/CI sincronizados. |
| TC-08 | Handlers con prioridad explícita, desempate estable por registro, rechazo de implementaciones duplicadas y registro cerrado tras iniciar simulaciones. Contrato explicado en `ENTITY_INTERACTION_FARM.md`; regresión de registro tardío. |
| TC-10 | Los GameTests quedan habilitados también en eventos `pull_request` del workflow. No hay evidencia de ejecución remota de este cambio hasta publicarlo en Git. |
| TC-12 | `clean releaseCheck` local correcto en compilaciones limpias; dos JAR idénticos en SHA-256 y una tercera compilación con 185 GameTests, también idéntica. Esto **no** valida una instalación ajena al entorno de desarrollo. |

## Verificaciones locales

- `gradlew.bat check`: correcto con 68/68 pruebas Python y ambos generadores incluidos.
- `gradlew.bat runGameTestServer`: 185/185 GameTests, incluida la comprobación del diagnóstico parcial.
- `gradlew.bat clean releaseCheck`: correcto, JAR único; `SHA-256: 42186B20B50C238390E6886E84E58CA672C4E924570512342AA6CF57F3A11020`.
- Dos compilaciones limpias previas dieron el mismo SHA-256; la última tercera lo mantiene con la ampliación de GameTests.

Los fallos provocados en pruebas de entrega de huevos son inyecciones intencionadas, no excepciones inesperadas de la suite.

## Riesgos no transformados sin evidencia

**TC-06 (lotes de interacciones).** Cada ciclo puede ejecutar hasta 32 operaciones por canal. Antes de introducir un planificador nuevo hay que medir simultaneidad (por ejemplo 16, 64, 128 y 256 granjas), cuantiles MSPT, asignaciones y distribución por tick. Hay que probar la invariancia de botín, desgaste, consumibles, bloqueos y pendientes entre descargas/recargas.

**TC-07 (invalidaciones globales).** Se conserva la invalidación por revisión y el comportamiento existente de transferencias; sustituirlo por componentes independientes sin medir ni probar separación/fusión podría dejar rutas obsoletas o violar equidad. Probar redes separadas, cambios de chunks, bifurcaciones, múltiples proveedores y reparto circular antes de introducir cachés parciales. Guardar el número de rutas recalculadas e invalidaciones por escenario.

**TC-09 (clases grandes).** La longitud no es una prueba de responsabilidades incorrectas. Refactorizar únicamente una sección cuya independencia y equivalencia estén demostradas, preservando los contratos de NBT/red/recursos.

**TC-11 (rendimiento de alta carga).** Los baselines históricos de `tools/performance/RESULTS.md` no certifican esta candidata. El entorno actual no contiene plantillas de benchmarking preconstruidas. Usar copias de mundos y `tools/performance/prepare_template_manifest.py` y `run_server_benchmark.py` con hashes idénticos entre baseline y candidato, cambiando una sola variable por comparación. No reportar cifras de rendimiento no medidas.

## Aceptación de publicación todavía pendiente

- CI remota sobre un commit concreto; sin commit/push en esta tarea.
- Instalación del JAR en cliente limpio y servidor dedicado.
- Matriz visual OpenGL/Vulkan con y sin REI; Jade opcional; interfaces EN/ES.
- Prueba multijugador real, mods compatibles y persistencia de un mundo preexistente.
- Baselines de alta densidad y revisión de cuellos de botella con sus perfiles reales.
- `docs/RELEASE_CHECKLIST.md` no debe marcar como comprobada ninguna prueba ausente.

El cambio de generadores no permite considerar que los PNG originales estén aprobados de nuevo por revisión visual; solo demuestra igualdad de píxeles con los recursos ya distribuidos.
