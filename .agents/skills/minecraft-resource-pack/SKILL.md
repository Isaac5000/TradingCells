---
name: minecraft-resource-pack
description: Diseña arte conceptual, pixel art, PNG, modelos 3D, hitboxes, interfaces, texturas, sonidos, idiomas y recursos de TradingCells; integra y verifica los assets.
---

# Recursos y arte

Consulta PROJECT_INDEX.md, docs/GUI_RESOURCES.md, docs/GRAPHICS_BACKENDS.md y el contrato de la máquina afectada. Usa assets/trading_cells y data/trading_cells bajo src/main/resources; verifica el formato de la versión real. Conservar IDs y rutas existentes. No editar PNG aprobados sin autorización ni generar todo el catálogo para un cambio local.

## Arte conceptual frente a implementación

Si se pide una imagen nueva o edición, usar la herramienta de imagen disponible con la referencia visible; si se pide código, modelos JSON o texturas integradas, entregar los recursos reales, no una ilustración que los simule. Si no se puede guardar el resultado en el proyecto, declararlo. Para conceptos: silueta legible, vistas ortogonales, paleta y escala explícitas; revisar a tamaño real y corregir errores.

## Modelos y texturas

- Pixel art normalmente 16x16 para bloques, bordes limpios, UV coherentes y continuidad entre caras/instancias. No reescalar con interpolación.
- Máquinas energéticas: grafito/negro/cian, naranja reservado a combustión. No imponer esta paleta a familias con estilo propio.
- Minimizar cubos, caras internas, capas solapadas y transparencias. Evitar z-fighting al tocar superficies y en animaciones.
- Mantener separados selección, colisión y oclusión; reproducir geometría y rotaciones cardinales según contrato. No sustituir colisión completa por huecos sin petición.
- Verificar modelos, blockstates, items/<id>.json, texturas y referencias. Para animaciones, comprobar <nombre>.png.mcmeta; para sonido, sounds.json y evento; para idiomas, actualizar los idiomas soportados conservando claves, parámetros y formatos. No usar recursos de un pack de otra versión.
- Generadores en tools/generate_* son la fuente cuando el recurso es procedural. Inspeccionar primero, generar solo el afectado y validar con --check.

## Interfaces y render

Mantener posiciones de slots y bandas de texto, contraste, hitboxes y escala GUI. Reutilizar fondos y sprites compartidos; probar etiquetas largas, inventario, orientación, ítems visibles y animación. No introducir luces dinámicas o render costoso sin razón. Las pruebas estáticas no sustituyen la inspección real del cliente.

Ejecutar checkProjectResources, el generador y pruebas dirigidas indicadas en PROJECT_INDEX.md. Si se modifica Java, aplicar minecraft-modding y minecraft-testing.
