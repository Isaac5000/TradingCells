---
name: tradingcells-java-architecture
description: Diseña y refactoriza Java, GRASP, SOLID, microkernel, plugins, arquitectura hexagonal y rendimiento de TradingCells.
---

# Arquitectura Java de TradingCells

Lee AGENTS.md y las secciones pertinentes de docs/CODING_STANDARDS.md y ARCHITECTURE.md. Para plugins, consulta docs/architecture/PLUGIN_LIFECYCLE.md. No repitas esos contratos en cada tarea.

## Responsabilidades y fronteras

- GRASP: experto en información (reglas junto a sus datos), creador (composición local), controlador (adaptadores delegan), alta cohesión y bajo acoplamiento.
- Polimorfismo, fabricación pura, indirección y variaciones protegidas solo ante una necesidad real. SOLID, DRY, KISS y YAGNI no justifican capas especulativas.
- kernel/ planifica dependencias sin Minecraft; feature/<id>/ posee sus registros, reglas, adaptadores y pruebas. shared/ contiene conocimiento realmente común.
- PluginDescriptor declara las dependencias directas; DAG sin ciclos. PluginCatalog y ClientPluginCatalog son raíces de composición separadas.
- Dominio puro; aplicación usa puertos; comunicación lateral por dominio público o adapters/api. NeoForge y configuración quedan en adaptadores. No introducir un service locator, reflexión ni buses propios en ticks.
- Un JAR, plugins estáticos; no retirada en caliente ni promesas de aislamiento binario. Conservar IDs, alias, NBT, codecs, slots y recetas.

## Java

Nombres con intención y unidades, imports explícitos, llaves, visibilidad mínima, campos final cuando proceda, records con copias defensivas. Métodos cohesivos; var si el tipo es evidente. Javadoc para invariantes, unidades y efectos. Composición antes que herencia innecesaria; respetar contratos del juego. No cambiar transacciones, orden, sincronización o persistencia por estética.

Evitar clases con responsabilidades dispares y métodos con efectos implícitos; separar cálculo puro de E/S, no cada línea en un método. Usar nombres Java en inglés coherentes con el código existente. Tratar null y ausencia explícitamente según el contrato; respetar equals/hashCode, límites numéricos y unidades. No capturar Exception genérica para silenciar fallos; cerrar recursos con try-with-resources y conservar la causa. Proteger estado mutable y ownership por hilo; no introducir concurrencia ni caches globales sin justificar ciclo de vida e invalidación.

Refactorizar por cambios pequeños verificables, conservar cambios previos, comprobar dependencias reales y actualizar documentación. Usar minecraft-modding para APIs, minecraft-testing para pruebas y revisión. Medir antes de afirmar mejoras de RAM, tiempo de carga o MSPT.

checkArchitecture incluye la barrera de imports explicitos. Conservar Javadoc y corregir referencias obsoletas; no aplicar limpieza masiva de estilo.
