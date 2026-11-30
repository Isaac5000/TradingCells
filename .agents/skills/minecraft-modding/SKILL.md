---
name: minecraft-modding
description: Implementa y depura bloques, objetos, máquinas, entidades, menús, eventos, recetas, red, capacidades y persistencia en TradingCells con NeoForge.
---

# Desarrollo del mod

TradingCells usa Minecraft 26.x, NeoForge, Java 25 y Gradle. Comprueba gradle.properties y build.gradle: son la fuente de versiones. No copiar ejemplos de Fabric, Bukkit, Forge 1.20.1 ni APIs antiguas de NeoForge. Contrastar firmas con código existente, fuentes del JAR de desarrollo y documentación oficial de la versión.

## Localizar y diseñar

Consulta PROJECT_INDEX.md, AGENTS.md y tradingcells-java-architecture. Trabaja sobre el plugin propietario en src/main/java/com/cosmocraft/trading_cells/feature/. Conserva el MOD_ID trading_cells y el único JAR.

- Registro: declarar entradas en los DeferredRegister compartidos de Registration desde el adaptador propietario; *Plugin activa sus declaraciones. No crear registros paralelos ni duplicar listeners. Resolver holders mediante suppliers o en la fase permitida; conservar los ResourceKey de propiedades y alias.
- Bloques y objetos: propiedades, item, creative tab, blockstate/modelos, definición de item, idioma, receta, loot y tags según corresponda. Usar Identifier y formatos actuales, no rutas legacy plurales.
- Máquinas: reutilizar PortableMachineBlockEntity, controles, inventarios, diagnóstico y menús existentes. Revisar docs/MACHINE_INFRASTRUCTURE.md. Verificar orientación, guardado, carga, rotura y drop.
- Capacidades: usar NeoForge para FE, ítems y fluidos. Mantener ItemAccess, Transaction y rollback reales; no duplicar recursos ni mutar una copia desconectada. Respetar límites, conservación y cara.
- Red: validar permisos, distancia, menú, índices y cantidades en servidor. Conservar codecs y registros de payloads. Ejecutar mutaciones del mundo en el hilo autorizado por el loader; no acceder al mundo desde tareas asíncronas. Cliente presenta; servidor decide.
- Persistencia: verificar ValueInput/ValueOutput, claves, valores por defecto y migraciones existentes; no perder metadata de ItemStack ni confundir guardado con sincronización al cliente. Probar recarga de chunks y datos antiguos si cambia el formato.
- Cliente: registros y renderizadores en adaptadores cliente; evitar dependencias de clases cliente en servidor dedicado. Usar Blaze3D neutral; REI y Jade opcionales.
- Rendimiento: trabajo acotado, evitar escaneos y asignaciones por tick sin necesidad, respetar caches e invalidación. Medir con tools/performance/README.md.

## Verificar

Usar el wrapper del proyecto (Windows .\gradlew.bat; Linux ./gradlew). Primero compileJava y las tareas de PROJECT_INDEX.md; después minecraft-testing. Para texturas/modelos, usar minecraft-resource-pack. No regenerar recursos aprobados por defecto. No actualizar loader ni dependencias como efecto lateral.
