# Skills de TradingCells

Las cinco skills mantenidas en `.agents/skills/` son propiedad del proyecto y
se versionan junto al código. No son instalaciones genéricas que deban
actualizarse automáticamente.

| Skill | Uso |
| --- | --- |
| tradingcells-java-architecture | Java, GRASP, SOLID, microkernel, diseño y refactorización |
| minecraft-modding | Desarrollo NeoForge, registros, máquinas, red y persistencia |
| minecraft-resource-pack | Arte conceptual, texturas, modelos, hitboxes y GUI |
| minecraft-testing | TDD, revisión, arquitectura, regresiones y publicación |
| graphify | Navegación del grafo y actualización del índice |

TDD y code-review se integraron en minecraft-testing; minecraft-imagegen se
integró en minecraft-resource-pack. Se eliminaron ejemplos de plataformas
ajenas y scripts genéricos sustituidos por las herramientas del repositorio.
Graphify conserva el flujo local; sus opciones avanzadas se consultan en la
ayuda y documentación de la versión instalada.

Usar el español como idioma de las instrucciones. Conservar los nombres de
APIs, comandos, rutas y términos técnicos en su forma original. Solo redactar
en inglés una sección equivalente si se demuestra una reducción de tokens
con el tokenizador relevante; no confundir bytes, caracteres y tokens.

Las referencias y hashes originales de instalación están en
[upstream-sources.json](upstream-sources.json), únicamente como procedencia
histórica, no como lock de actualización. La guía original Graphify 0.9.92
está en el historial de Git. Las skills actuales son síntesis locales.
Las referencias de Java/GRASP están en ../CODING_STANDARDS.md.

No copiar configuraciones personales, credenciales, caches ni skills
globales a esta carpeta. Las ubicaciones alternativas .codex/skills/,
.claude/skills/ y .github/skills/ siguen ignoradas para evitar duplicaciones.
graphify-out/ versiona únicamente graph.json, graph.html y GRAPH_REPORT.md; el resto es generado localmente.

Para comprobar una nueva skill, revisar que su nombre coincide con el
directorio, que contiene SKILL.md con name y description, que sus referencias
existen y que git check-ignore --no-index no excluye su archivo. Consultar
AGENTS.md para elegir únicamente la skill pertinente.
