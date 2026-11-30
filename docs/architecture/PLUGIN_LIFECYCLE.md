# Microkernel: ciclo de vida y guía de extensión

## Decisión (ADR TC-001)

**Estado:** aceptada e implementada, con aislamiento por paquetes y tests.
**Contexto:** múltiples capacidades funcionales relacionadas, Minecraft
26.3/NeoForge, necesidad de conservar partidas existentes.
**Decisión:** microkernel de planificación puro + plugins estáticos internos
+ arquitectura hexagonal por capacidad. Un único MOD_ID trading_cells y JAR.
**Alternativas:** monolito sin fronteras, varios mods publicados, carga dinámica
con classloaders independientes. Se descartan por coste y compatibilidad.
**Consecuencia:** composición explícita, dependencias comprobadas y evolución
local; no existe aislamiento binario ni retirada dinámica de contenido.
Gradle multiproyecto es una opción futura, no una condición para esta decisión.

## Vista estática

~~~mermaid
flowchart TD
    Bootstrap[TradingCells / TradingCellsClient] --> Catalog[Catalogos NeoForge]
    Catalog --> Plan[PluginDescriptor / PluginPlan]
    Catalog --> Features[16 plugins internos]
    Features --> API[Dominio / API publica]
    Features --> Platform[Adaptadores NeoForge y shared]
    Platform --> Game[Minecraft / NeoForge]
~~~

Las flechas representan conocimiento, no una ruta obligatoria de ejecución
de cada operación. PluginPlan no referencia Features ni Platform.

## Orden de inicialización

~~~mermaid
sequenceDiagram
    participant M as TradingCells
    participant R as Registration
    participant C as PluginCatalog
    participant K as PluginPlan
    participant P as Plugins
    participant N as NeoForge
    M->>R: init(modBus)
    R->>C: registerContent
    C->>K: validar y ordenar descriptores
    K-->>C: orden inmutable
    C->>P: registerContent (orden DAG)
    R->>R: declarar creative tabs
    R->>C: registerListeners (prioridad)
    R->>N: conectar DeferredRegister y listener de capacidades
    M->>C: registerGameEvents
    M->>M: registrar config e instalar settings
    N->>C: registerCapabilities
    C->>P: registerCapabilities (orden DAG)
~~~

Antes del registro por plugin se declara el fluido XP compartido.
La inscripción de listeners no significa que todos los eventos se hayan
ejecutado ni que los registros están listos. Las capacidades se registran
cuando NeoForge emite el evento correspondiente. No invocar get() de un
DeferredHolder antes de la fase permitida por el loader.

El catálogo captura un descriptor inmutable por plugin, resuelve todo
el grafo y conserva la lista tipada ordenada. Las dependencias obligatorias
deben existir; las opcionales solo afectan el orden si el proveedor está
presente. Tanto unas como otras usan identificadores válidos. El mensaje
de error de ciclo muestra la cadena circular real. Un plugin no puede
depender de sí mismo ni declarar dos veces una misma dependencia.

El orden topológico respeta el orden de declaración cuando el recorrido
lo permite y recorre primero los requeridos y después los opcionales.
La prioridad de listeners preserva el orden histórico de tooltips;
no altera el orden del contenido. Se espera que NeoForge ejecute la
inicialización una vez: no hay hot reload ni protocolo de rollback de
registros globales después de una excepción de un callback.

## Cliente

TradingCellsClient está restringido a Dist.CLIENT. ClientPluginCatalog
referencia únicamente hooks cliente y los ejecuta según el plan común.
Los subscribers anotados ya existentes siguen sus eventos nativos.
No referenciar clases cliente desde PluginCatalog, NeoForgePlugin o
los puntos de composición comunes. Las integraciones REI y Jade siguen
siendo opcionales. Compilar no demuestra que todos los eventos cliente
funcionen: comprobar menús, modelos y render en cliente real.

## Grafo de dependencias directas

~~~mermaid
flowchart LR
    Combat --> Energy
    MobFarm --> Combat
    MobFarm --> Captures
    Trader --> Captures
    Converter --> Captures
    Breeders --> Captures
    Incubators --> Captures
    Infusion --> Captures
    Farmer --> Captures
    IronFarm --> Captures
    Quarry --> Captures
~~~

Experience, Logistics, Electronics y SilkTouch no tienen dependencias laterales directas.
Energy y Captures tampoco. MobFarm depende transitivamente de Energy.
El grafo describe referencias Java directas; no representa todas las
relaciones de recetas, datapacks, red, mixins o integración. La plataforma
es responsable de las fronteras globales: registros, creative tabs,
configuración y codecs; se conserva su acoplamiento explícito de composición.
No hay una garantía de que un plugin pueda compilarse o ejecutarse solo.

## Añadir o modificar una feature

- Elegir un propietario funcional existente; crear otro plugin solo si
  tiene una responsabilidad coherente.
- Colocar reglas independientes en domain; use cases y puertos en application
  si existe coordinación real; Minecraft en adapters.
- Implementar *Plugin en adapters/bootstrap, con PluginDescriptor y las
  fases necesarias. Mantener los valores de id en minúsculas ASCII y
  usar listas de dependencias explícitas.
- Registrar la instancia en PluginCatalog; si hay cliente, añadir el hook
  separado en ClientPluginCatalog. El verificador actual exige una entrada
  cliente por cada plugin incluido (puede no tener registros específicos).
- Componer servicios desde el *Composition de su dueño. No volver a crear
  FeatureComposition global. Los consumidores dependen de interfaces.
- Publicar contratos estrechos en adapters/api o dominio público si otra
  feature realmente los necesita; actualizar descriptor y tests. No
  exportar implementaciones de registro, menús o entidades.
- Conservar namespaces, IDs, alias y rutas de recursos. No inventar registros
  alternativos para soportar una desactivación no implementada.
- Verificar checkArchitecture, verifyDomainRules y check. Para cambios del
  lifecycle, persistencia o gameplay ejecutar runGameTestServer. Revisar
  el contrato de publicación y el único JAR. Actualizar Graphify.

## Comprobaciones y límites

PluginKernelVerification prueba resolución, duplicados, ausencias, opcionales,
ciclos, validación de IDs, diagnósticos e inmutabilidad. checkPluginBoundaries
contrasta referencias Java directas y descriptores, prohíbe fronteras privadas,
comprueba cobertura de catálogos y pureza del kernel. checkArchitecture
conserva las reglas hexagonales anteriores. Es análisis de fuentes, no un
analizador semántico de bytecode: reflexión, mixins y relaciones de datos
requieren revisión independiente. No se usa reflexión propia para descubrir
plugins. Los 204 GameTests existentes verifican comportamiento y persistencia
del servidor; el cliente y benchmarks requieren sus propias campañas.
