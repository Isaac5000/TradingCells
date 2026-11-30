---
name: graphify
description: Consulta y actualiza el grafo local de TradingCells para explorar código, dependencias, arquitectura y relaciones entre archivos; responde a /graphify.
---

# Graphify en TradingCells

Con graphify-out/graph.json presente, ejecutar primero graphify query "<pregunta>" antes de buscar o leer código. Usar un presupuesto pequeño y ampliar si falta contexto. El grafo es índice, no fuente de verdad: confirmar símbolos y aristas importantes en código y pruebas.

```text
graphify query "<pregunta>" --budget 500
graphify path "<A>" "<B>"
graphify explain "<concepto>"
graphify update .
graphify --help
```

Para navegación amplia, usar graphify-out/wiki/index.md si existe; GRAPH_REPORT.md solo para auditoría amplia o si las consultas no bastan. Si falta el grafo o está obsoleto, consultar código directamente y explicar el límite; no tratar ausencia de una arista como prueba de independencia. Tras cambios de código ejecutar graphify update . y comprobar RC. No modificar AGENTS.md ni instalar herramientas por el mero hecho de consultar el grafo.

El CLI local realiza la extracción AST; no usar backend semántico externo ni enviar código a servicios sin autorización. Versionar solo graph.json, graph.html y GRAPH_REPORT.md como snapshot del código; los caches y metadatos locales permanecen ignorados. No confundir aristas inferidas con evidencia comprobada. Para operaciones avanzadas solicitadas, consultar ayuda de la versión instalada y la documentación upstream; no ejecutar exportaciones, hooks o instalaciones por defecto.
