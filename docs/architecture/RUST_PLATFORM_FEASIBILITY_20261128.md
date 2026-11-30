# Viabilidad de TradingCells en PumpkinMC (2026-11-28)

Estado: estudio preliminar; no se aprueba una migracion ni se introduce una
dependencia Rust en el mod Java.

## Inventario local

Minecraft 26.3, Java 25, NeoForge. 597 archivos Java y 61756 lineas fisicas
(incluidos comentarios y lineas vacias), 1608 archivos de recursos, 15 plugins
internos, 213 GameTests en la ultima validacion completa.

| Capa | Archivos | Lineas |
| --- | ---: | ---: |
| Kernel | 2 | 132 |
| Dominio | 68 | 2381 |
| Aplicacion | 31 | 740 |
| Adaptadores | 375 | 48602 |
| Plataforma | 121 | 9901 |

La clasificacion es por ruta, no una medida de esfuerzo ni de portabilidad:
los adaptadores incluyen clientes Java que podrian mantenerse. Los recursos
pueden reutilizarse solo tras verificar el formato, licencias y registros.

## Plataforma comunitaria

- PumpkinMC: https://github.com/Pumpkin-MC/Pumpkin . Servidor Rust en desarrollo,
  no una reimplementacion del cliente ni un cargador NeoForge.
- API publicada 0.2.1+26.3-26.51, 2026-10-25:
  https://docs.rs/crate/pumpkin-plugin-api/0.2.1+26.3-26.51
- API de plugins y WIT: https://docs.rs/pumpkin-plugin-api/latest/pumpkin_plugin_api/
  Incluye inventarios, entidades, recetas, scheduler, datos persistentes,
  GUI, paquetes y eventos. No se demuestra que pueda registrar y negociar
  todos los bloques, items, tipos de block entity y payloads propios
  de TradingCells con un cliente NeoForge. Las APIs deben probarse.
- NeoRusty: https://github.com/catlab-design/neorusty . Experimental, objetivo
  1.21.1; compatibilidad Java indicada como pendiente. No es una base
  compatible acreditada para TradingCells 26.3.
- SteelMC: https://steelmc.dev/blog/announcement/ . Alternativa en estudio;
  su anuncio no acredita un cargador compatible de mods.
- Pumpkin server GPLv3; API/WIT MIT o Apache-2.0 segun repositorio. Revisar
  condiciones de distribucion y assets antes de incorporar un fork.

## Estimacion de esfuerzo (horas de ingenieria)

Rangos orientativos, no ofertas comerciales ni tiempos de ejecucion de IA.
Supuesto: desarrollador familiarizado con Rust/Java/Minecraft, pruebas
de integracion, soporte 26.3, recursos propios disponibles. No incluyen
trabajo upstream de alcance desconocido.

| Alcance | Horas iniciales | Sobrecoste recurrente relativo a Java |
| --- | ---: | ---: |
| Prueba de concepto de una maquina | 16-40 | No aplicable |
| Subconjunto reducido | 160-320 | 25-50 % |
| Version funcional amplia con adaptaciones de interfaz | 650-1300 | 40-80 % |
| Paridad NeoForge completa, condicionada a APIs | 1200-2400+ | 60-100 % |

Una version funcional amplia no implica identidad de UI ni interoperabilidad
con mods NeoForge. Con tarifa ilustrativa 35 EUR/h equivale a 22750-45500 EUR;
el coste de desarrollo propio con IA no se deduce de esa cifra. Una semana
de 10 h de mantenimiento Java podria requerir 4-8 h adicionales para una
version amplia. La actualizacion de una API incompatible puede excederlo.
No existe aun evidencia para estimar tokens ni reduccion temporal por IA.

## Arquitectura propuesta y puertas de admision

Mantener un repositorio con el mod Java existente y un workspace Rust separado.
Fuente compartida para IDs, recetas, balance, esquemas de persistencia,
fixtures y vectores de prueba; cada runtime implementa su adaptador. No
duplicar manualmente catalogos cuando puedan generarse y verificarse.
No mover toda la logica a JNI/FFM ni modificar el contrato del JAR solo por
anticipar el port; un nucleo Rust compartido requiere su propio ADR y
benchmark de frontera. No compartir mundos en escritura entre servidores.

1. P0: fijar release/commit de Pumpkin 26.3 y ABI WIT. Compilar plugin WASM
   minimo con permisos acotados y servidor separado, no tocar partidas.
2. P1: generador/almacen XP como vertical completa: colocar, inventario,
   tick, guardar/recargar chunk, romper/recuperar, transacciones y UI.
   Verificar registros personalizados y handshake/payloads del cliente Java.
   Si no hay soporte, distinguir representacion vanilla/resource pack de
   paridad real; no prometer el mismo JAR en Pumpkin.
3. P2: contratos compartidos y pruebas cruzadas; duplicar implementacion de
   reglas solo cuando sea necesario. Validar NBT versionado, saturacion y
   transacciones; migracion de mundo optativa y reversible.
4. P3: tuberias, FE y capacidades de automatizacion, semantica de carga
   de chunks, autoridad y concurrencia; no asumir equivalencia de
   capacidades NeoForge en el servidor Rust.
5. P4: comerciantes, granjas, loot de datapacks, modificadores de terceros,
   encantamientos y combate. Validar contra fixtures y eventos nativos,
   no aproximar silenciosamente las mecanicas.
6. P5: sincronizacion/menus/render con el cliente, modpacks, 2 clientes
   reales, pruebas de persistencia y rendimiento por plataforma.
   Publicacion separada y matriz CI; compatibilidad Bedrock fuera del
   alcance inicial.

Recomendacion: conservar Java como plataforma principal. Solo autorizar P0
y P1 en una rama experimental si se decide iniciar el port. Si el servidor
no permite implementar los contratos esenciales, detener antes de migrar
los otros 14 plugins. Las cifras no son un resultado de una compilacion
Rust ni de una prueba real de Pumpkin.
