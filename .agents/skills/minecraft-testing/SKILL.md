---
name: minecraft-testing
description: Aplica TDD, revisa código y especificación, ejecuta pruebas Java, Python, GameTests, cliente y validación de arquitectura/publicación de TradingCells.
---

# Pruebas y revisión

Lee AGENTS.md, PROJECT_INDEX.md y el contrato afectado. Identifica el límite público que observará la prueba. Reutiliza fixtures y herramientas existentes; no añadir dependencias de pruebas ni sustituir los verificadores ejecutables por otro framework sin necesidad.

## TDD y oráculos

Para corregir un fallo, reproducirlo; para una regla nueva, definir caso y resultado independiente. Rojo -> verde -> refactor, en slices pequeños. Probar comportamiento por API pública, no métodos privados ni implementación. Evitar mocks de colaboradores internos y resultados calculados con la misma lógica bajo prueba. Probar estados inválidos, bordes, rollback, conservación de recursos, persistencia y lado servidor cuando proceda. No cambiar el oráculo para ocultar regresiones.

## Seleccionar pruebas

- Dominio: src/test/java, DomainRulesVerification y verificaciones del dueño; verifyDomainRules.
- Arquitectura: checkArchitecture incluye checkPluginBoundaries. Comprobar DAG, API pública, separación cliente y referencias cualificadas.
- Recursos: tools/test_*.py, generadores --check y checkProjectResources; tareas específicas en PROJECT_INDEX.md.
- GameTests: src/gameTest/java/.../gametest/feature/<feature>/; cada suite devuelve GameTestCase y TradingCellsGameTests.collectTests() la incorpora. El registro real usa RegisterEvent (TEST_FUNCTION) y RegisterGameTestsEvent (entorno e instancia); no añadir JSON de registro ni @GameTestHolder legacy por defecto. Reutilizar gametest/shared y fixtures de src/gameTest/resources. Probar éxito explícito y esperar condiciones observables.
- Ejecutar runGameTestServer si cambia lifecycle, gameplay, persistencia o red. Revisar RC y número real de pruebas. No repetir campañas acreditadas sin cambios; investigar fallos intermitentes.
- Cliente: verificar pantallas, modelos y orientación en cliente real; usar matriz de docs/GRAPHICS_BACKENDS.md. No afirmar validación visual a partir del servidor.
- Rendimiento: mismo workload, configuración y versiones; consultar tools/performance/README.md y RESULTS.md.
- check para cambios funcionales; no ejecuta GameTests por sí solo. clean releaseCheck solo para publicación. Verificar JAR, contratos congelados y portabilidad. Usar el wrapper y tareas reales del build; offline solo si las dependencias ya están disponibles.

## Revisión de código

Revisar diff de la tarea, incluidos archivos nuevos, sin descartar trabajo ajeno. Dos ejes separados: estándares (CODING_STANDARDS.md, arquitectura) y especificación (petición y contratos). Buscar acoplamiento, nombres ambiguos, duplicación real, responsabilidades dispersas, abstracciones especulativas, cadenas de mensajes y herencia injustificada. Distinguir infracciones verificables de heurísticas. Priorizar pérdidas de datos, fallos de servidor, seguridad, regresiones y rendimiento; citar archivo/símbolo y evidencia. Si no hay especificación, declarar límite. Informar pruebas ejecutadas, resultados y pendientes; nunca declarar éxito no observado.
