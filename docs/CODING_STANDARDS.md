# Estándar de código y mantenibilidad

**Ámbito:** TradingCells, Java 25, NeoForge 26.3, un JAR. Este documento
complementa AGENTS.md y ARCHITECTURE.md. Los contratos existentes y el código
compilado son la fuente de verdad. Los patrones son herramientas de diseño,
no objetivos cuantitativos.

## Convenciones Java

| Aspecto | Norma del proyecto |
| --- | --- |
| Nombres | Clases PascalCase, métodos y variables camelCase, constantes UPPER_SNAKE_CASE. Expresar unidades: ticks, FE, points. |
| Formato | Cuatro espacios, llaves incluso en guardas, anotaciones en línea propia en código nuevo, imports explícitos y ordenados. Evitar nombres completamente cualificados salvo colisiones. |
| Métodos | Una intención y un nivel de abstracción. Extraer por responsabilidad, no por un límite arbitrario de líneas. |
| Encapsulación | Menor visibilidad posible; publicar solo contratos necesarios. Evitar exponer colecciones mutables. |
| Valores | final cuando proceda; records para datos de valor; copiar defensivamente colecciones. Un record no garantiza inmutabilidad profunda. |
| Tipos | var si el tipo se deduce del inicializador. Usar tipos explícitos en fronteras y firmas públicas. |
| Errores | Validar entradas e invariantes. Fallar temprano en errores de configuración; no ocultar errores de programación. En datapacks y red tratar datos inválidos según los contratos de seguridad existentes. |
| Documentación | Javadoc para contratos públicos: unidades, límites, lado cliente/servidor, efectos, excepciones relevantes. Comentarios para explicar decisiones, no repetir el código. |
| Complejidad | Preferir composición, biblioteca estándar y control de flujo directo. Introducir interfaces solo con una frontera o variación real. |
| Compatibilidad | No cambiar IDs, alias, codecs, NBT, recetas, slots ni configuración durante una refactorización. |

No aplicar automáticamente un formateador a todo el repositorio. Se preserva
el estilo de los archivos no afectados. No incorporar frameworks empresariales,
dependencias de análisis o lenguajes experimentales sin una necesidad demostrada.

## GRASP: asignación de responsabilidades

| Patrón | Decisión en TradingCells |
| --- | --- |
| Experto en información | StormChargeData conoce el estado del condensador; ExperienceTransferRules conoce los cálculos de transferencia. |
| Creador | El propietario registra sus bloques y crea sus servicios en *Composition. NeoForge crea las instancias que exige el loader. |
| Controlador | Menús, payloads y eventos reciben solicitudes; validan y delegan a la máquina o caso de uso. No trasladar lógica al cliente. |
| Bajo acoplamiento | Combat consume la API de Energy; Logistics usa capacidades estándar. No acceder al registro privado de otro plugin. |
| Alta cohesión | Energy contiene almacenamiento, producción y carga de FE. El kernel solo resuelve el grafo. |
| Polimorfismo | NeoForgePlugin y capacidades FE/ítems/fluidos permiten variantes mediante contratos comunes; no convertir cada condicional simple en clases. |
| Fabricación pura | ExperienceTransferRules y los adaptadores resuelven responsabilidades compartidas sin inflar entidades del dominio. |
| Indirección | Puertos de aplicación y adaptadores separan Minecraft del dominio. No introducir otro intermediario si una llamada directa cumple el contrato. |
| Variaciones protegidas | Encapsular NBT, APIs de registro, codecs, render y configuración; el dominio no conoce NeoForge. |

GRASP y SOLID se complementan. SRP y alta cohesión protegen los motivos de
cambio; DIP y bajo acoplamiento protegen fronteras; OCP, LSP e ISP guían
variaciones reales, no jerarquías especulativas. DRY solo para conocimiento
compartido, KISS para evitar complejidad accidental y YAGNI para evitar
funciones imaginarias. No eliminar duplicación superficial si las reglas
pueden evolucionar independientemente.

## Fronteras y rendimiento

- Dominio puro, sin Minecraft, NeoForge ni adaptadores.
- Aplicación depende de puertos y dominio; adaptadores traducen APIs.
- Los plugins declaran dependencias laterales reales y acíclicas.
- El núcleo no contiene gameplay, registros de bloques ni código gráfico.
- NeoForge es autoridad de lifecycle; el servidor, de gameplay y persistencia.
- Las transferencias conservan commit/rollback y cantidades; no sustituir
  ItemAccess por copias desconectadas de la transacción.
- No introducir búsquedas de servicios, reflexión o despacho de eventos
  genéricos por tick. Mantener budgets, snapshots y caches justificados.
- No cambiar la semántica de despertar máquinas, sincronizar inventarios
  o invalidar caches para satisfacer una métrica de estilo.
- Medir tiempo de arranque, memoria y MSPT con el mismo workload antes de
  declarar una optimización. Consultar tools/performance/README.md.

## Ejemplos de refactorizacion verificada

- EnergyConsole: compartir geometria y paleta de barras entre las dos
  pantallas FE, sin introducir una jerarquia adicional.
- MachineScreenUtil: acotar valores antes de operar; usar long para
  multiplicaciones que pueden superar int. Comprobar limites con
  ScreenLayoutDomainVerification.
- MachineExperienceAccount: normalizar el coste antes de restar el saldo.
  InfusionExperienceDomainVerification reproduce el desbordamiento con
  Integer.MIN_VALUE y verifica las notificaciones de cambios.
- VoltaicEnergyHandler: reutilizar el mismo snapshot durante el calculo y
  el intercambio transaccional; nunca omitir ItemAccess.exchange.
- FuelGeneratorBlockEntity: separar inicio de combustible de tick activo
  sin alterar la secuencia de sincronizacion ni las claves persistentes.

Una clase larga es un candidato a inspeccion, no un defecto por si sola.
Revisar FarmerCropStackAdapter, AutotraderBlockEntity,
VillagerTradingCellBlockEntity y LogisticsNetworkManager por contratos
cohesivos antes de proponer extracciones. No aplicar limites arbitrarios
de longitud ni formateo masivo.

## Higiene automatizada de imports

checkArchitecture incluye checkJavaImportHygiene y testJavaImportHygiene.
El control local comprueba imports explicitos duplicados o sin referencia
textual en las fuentes productivas, incluidos comentarios y Javadoc.
Es deliberadamente conservador; no interpreta comodines, ni sustituye
javac o un analizador semantico. No instalar nuevas dependencias de lint
ni reformatear el repositorio entero por este control.

## Revisión de una modificación

1. Identificar contrato y responsable. Leer Graphify, código, pruebas y ADR.
2. Detectar olor concreto: clase que acumula motivos de cambio, dependencia
   privada, duplicación de conocimiento, método de difícil lectura.
3. Escoger el menor cambio que corrija el olor. Mantener invariantes.
4. Ejecutar pruebas de dominio y arquitectura; añadir casos negativos cuando
   se modifica una frontera. No cambiar el oráculo para ocultar un fallo.
5. Ejecutar check y los GameTests pertinentes. Verificar cliente real cuando
   cambian registros gráficos o pantallas.
6. Actualizar documentación y grafo; explicar decisiones y limitaciones.

## Referencias y skills investigadas (27/11/2026)

- VirtusLab, java-best-practices:
  https://www.skills.sh/virtuslab/agent-skills/java-best-practices
  — Java moderno, métodos cohesivos, composición y GRASP.
- Jabrena/plinth, 121-java-object-oriented-design:
  https://www.skills.sh/jabrena/plinth/121-java-object-oriented-design
  — diseño OO, encapsulación, SOLID y olores de código.
- Google Java Style Guide: https://google.github.io/styleguide/javaguide.html
  — nombres, formato e imports. Adaptar al estilo local de cuatro espacios.
- Oracle Java SE 25, Record: https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Record.html
  — alcance de la inmutabilidad y semántica de records.
- Université de Nantes, GRASP: https://gl.univ-nantes.io/design/slides/grasp.html
  — principios de responsabilidad de Craig Larman.
- Martin Fowler, Plugin: https://martinfowler.com/eaaCatalog/plugin.html
  — separación de la configuración de implementaciones.
- Joshua Bloch, Effective Java; Craig Larman, Applying UML and Patterns;
  Richards y Ford, Fundamentals of Software Architecture: referencias bibliográficas.

Las dos skills externas se han identificado y consultado como referencias;
no se han instalado ni ejecutado sus scripts. La skill local
tradingcells-java-architecture es una síntesis original adaptada a este mod,
no una copia de una skill de terceros. Complementa minecraft-modding y minecraft-testing (que integra TDD y revisión de código).
Ver [skills del proyecto](skills/README.md).
