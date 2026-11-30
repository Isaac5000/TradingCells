# Viabilidad de TradingCells para Horizon (2026-11-28)

Estado: analisis de viabilidad; no se inicia un port ni se a?ade dependencia
a NeoForge. Complementa RUST_PLATFORM_FEASIBILITY_20261128.md (Pumpkin).

## Plataforma y evidencia

Horizon reimplementa cliente y servidor de Minecraft 26.3 en Rust. A
diferencia de Pumpkin (servidor), permite plantear un port de menus y
renderizado en el mismo ecosistema. No ejecuta los JAR Java de NeoForge.

Documentacion consultada el 2026-11-28:
- https://github.com/horizon-rust/horizon
- https://github.com/horizon-rust/horizon-server
- https://playhorizon.dev/docs/faq
- https://playhorizon.dev/docs/mod-code
- https://playhorizon.dev/docs/content-mods
- https://github.com/horizon-rust/horizon/blob/main/docs/modpacks.md
- https://github.com/horizon-rust/horizon/issues/3911
- https://github.com/horizon-rust/horizon/issues/7386

La documentacion de mod-code actual describe Hooks, ServerHost/ClientHost,
Parts, Attachments y capacidades item/fluid/energy. Admite crates Rust
nativos y WASM; el SDK se fija al build y cargo horizon-mod fits/update
comprueba incompatibilidades. El manifest horizon-mod.toml y .hmod
permiten recursos/registries; content-only copia templates vanilla, no
implementa por si solo las maquinas de TradingCells. Las notas antiguas
de modpacks/roadmap contienen faltas historicas y no deben tratarse como
lista exacta de APIs ausentes hoy. Tampoco se demuestra paridad por
existencia de un nombre en el SDK. Algunas paginas enlazadas no pudieron
abrirse; se usaron las paginas publicas accesibles y el indice de gaps.

El servidor/cliente debe acordar registros de contenido, tipos de menu
y mods instalados. La compatibilidad vanilla de Horizon no implica
compatibilidad con un mundo modificado de TradingCells ni con modpacks
NeoForge. Revisar licencias por commit: el pie de la web documenta
LGPL-3.0-or-later para trabajo nuevo y MIT para trabajo anterior al cambio;
la FAQ conserva una referencia antigua a MIT. No asumir una sola
licencia sin verificar LICENSE del commit elegido.

## Precedente de maquinaria: Voltz

El informe del contribuidor del 6 de noviembre en el issue #3911 describe
Voltz con maquinas, energia, tuberias, cantera y redes de almacenamiento
funcionando con el Nightly 66f3981. La prueba es reportada por su autor,
no una reproduccion propia. Usaba hooks de block entity, tick, contenedor,
menu y persistencia, con modelos simples y algunos accesos a internals.
La parte de recursos 0.3.0 esta documentada en https://playhorizon.dev/mods/voltz.
El registro actual https://github.com/horizon-rust/horizon-mods conserva el
catalogo pre-SDK en archive/native-v1/mods y describe nuevos paquetes
.hmod con SDK firmado y fijado. Por tanto no dar por admitido el codigo
Voltz antiguo en el SDK nuevo; es evidencia de viabilidad conceptual,
no de compatibilidad actual. Examinar el ejemplo y sus limitaciones al
fijar el SDK para H0.

## Inventario local y reutilizacion

597 archivos Java, 61756 lineas fisicas, 15 plugins, 1608 archivos
de recursos. Kernel/domain/application: 101 archivos, 3253 lineas.
Adaptadores/plataforma: 496 archivos, 58503 lineas. Los limites de
arquitectura son utiles para portar reglas, no indican reutilizacion
binaria ni esfuerzo proporcional al numero de lineas.

| Recursos | Cantidad | Tratamiento |
| --- | ---: | --- |
| Texturas | 386 | Reutilizar tras comprobar formatos y licencias |
| Modelos | 908 | Validar padres, loaders y formatos |
| Blockstates e item models (definiciones) | 108 | Adaptar registros y propiedades |
| Recetas vanilla (63 shaped, 5 smithing_transform, 1 shapeless) | 69 | Validar resolucion de IDs/tags |
| Recetas propias (9 infusion, 4 estabilizacion, 1 decapitacion) | 14 | Implementar sus codecs/comportamiento |
| Loot tables | 31 | Verificar tablas, condiciones y modificadores |
| Encantamientos | 4 | Verificar efectos y hooks |
| Loot modifiers NeoForge | 2 | Rehacer integracion |
| JSON de assets con indicios neoforge: o loader propio | 43 | Heuristica, inspeccion individual |

Las categorias de indicios pueden solaparse. No se ha ejecutado el
portador ni probado los recursos en Horizon.

## Matriz por subsistema

| Plugins | Necesidades del runtime | Riesgo inicial |
| --- | --- | --- |
| energy, experience | block entity, tick, inventario/energia, GUI, NBT, drop | Medio |
| captures | serializacion de entidades, componentes, uso, render | Alto |
| logistics | grafo, transferencia transaccional, chunks, UI y networking | Alto |
| converter, breeders, incubators | slots, recetas, spawn/state, progreso, menus | Medio-alto |
| infusion | receta propia, encantamientos, XP, transaccion | Alto |
| farmer, ironfarm, quarry | reglas, loot, tool damage, datapacks, colas | Alto |
| trader | ofertas vanilla, reputacion, descuentos, pagos y sincronizacion | Alto |
| mobfarm, combat, silktouch | loot dinamico, entidades, XP, dano y efectos, eventos | Muy alto |

machinecontrol es funcionalidad compartida, no un plugin adicional
del catalogo. Jade/REI son integraciones opcionales Java; no se
promete que funcionen en Rust. Sustituirlas por superficies Horizon
si existen, conservando interfaces equivalentes cuando sea posible.

## Estimacion de ingenieria

Horas-persona para desarrollador familiarizado con Java/Rust/Minecraft,
incluyen implementacion y QA. Supone que las APIs esenciales existen
en el build fijado. No incluye desarrollo indeterminado upstream,
paridad completa de modpacks, ni una promesa de rendimiento con IA.

| Fase | Min h | Max h |
| --- | ---: | ---: |
| PoC vertical de una maquina | 24 | 60 |
| Registros, recursos y contratos | 100 | 180 |
| Energia, XP, logistica | 120 | 230 |
| Capturas, comercio, reproduccion y maquinaria | 200 | 400 |
| Granjas, canteras, encantamientos, combate | 180 | 350 |
| Interfaces, render, multiplayer y QA | 150 | 300 |
| TOTAL funcional amplio | 774 | 1520 |

Tarifa ilustrativa 35 EUR/h: 27090-53200 EUR de trabajo equivalente.
Con 20 h/mes de mantenimiento Java, 50-90 % inicial implica 10-18 h
extra/mes; 30-60 % una vez estabilizados contratos implica 6-12 h.
No son estadisticas, solo escenarios de planificacion. El coste
puede crecer sin cota razonable si faltan APIs criticas.

## Orden y arquitectura de port

Conservar Java como version de produccion. Un repositorio con un
workspace Rust separado, contratos versionados de IDs, recetas,
persistencia, balance y vectores de pruebas; dos implementaciones
nativas de dominio, sin JNI/FFM anticipado. Compartir recursos
mediante generacion determinista, no dos copias editadas a mano.
No compartir mundos vivos ni hacer conversion destructiva.

H0: fijar build/SDK, verificar licencia y toolchain, compilar mod minimo;
admitir recursos propios; leer rustdoc y cargo horizon-mod hooks.
H1: almacenamiento XP o generador real, IDs originales, estados,
capacidad externa, interfaz, guardar/reabrir chunk, romper/recuperar
estado; dos clientes Horizon con mismo contenido y pruebas de
autoridad. Comparar con fixture Java; no admitir solo un bloque
decorativo. Si falla una dependencia esencial, registrar gap y parar
antes del port masivo.
H2: derivar contratos comunes de pruebas Java existentes, port de kernel,
energia/XP y transferencia. Verificar saturacion y rollback.
H3: portar maquinas, capturas, comercio, loot, combate y eventos.
H4: menus, renderizado, sincronizacion, migracion reversible de mundos,
regresiones, rendimiento, CI fijado por plataforma y release separada.

Horizon es mas apropiado para estudiar paridad cliente+servidor;
Pumpkin sigue siendo candidato si solo interesa servidor Rust.
No se ha instalado, compilado ni ejecutado Horizon en este estudio;
ningun hito H0-H4 puede declararse superado. No iniciar migracion
ni modificar Java para una arquitectura hipotetica hasta aprobar H1.
