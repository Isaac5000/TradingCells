# Infraestructura de maquinas

Este documento resume los contratos del diagnostico comun y la configuracion interna.
El transporte por capacidades se documenta en `LOGISTICS.md`. La implementacion sigue siendo
la fuente de verdad; `PROJECT_INDEX.md` contiene las rutas concretas.

## Diagnostico comun

Las maquinas exponen una instantanea de solo lectura con estado, motivo, progreso,
XP y ocupacion de salida. Los estados del diagnostico transitorio son
`RUNNING`, `INACTIVE`, `PAUSED`, `BLOCKED` y `DEGRADED`. El ultimo indica
que un canal puede trabajar mientras otro permanece bloqueado; cada feature conserva sus propios
motivos. Jade consume la instantanea sin ejecutar ciclos
ni calcular botin en cliente.

## Configuracion interna y redstone

- El objeto Configurador, su receta y su interaccion se han retirado. Los ajustes
  persistentes existentes y los contratos internos se conservan; no hay otra
  herramienta que copie ajustes de maquinas. La copia de caras de tuberia vive
  exclusivamente en su menu.
- Los contratos internos exigen el mismo ID de bloque y un esquema valido para
  aplicar una configuracion de forma atomica.
- Solo se copian objetivos, filtros y modos configurables. Inventarios,
  trabajadores, entidades, ofertas, XP, progreso, botin pendiente, temporizadores
  y estado aleatorio quedan fuera.
- Una pausa conserva el progreso exacto. Un comparador lee 15 cuando ninguna
  salida activa admite mas produccion y 0 en los demas casos.
- Almacenes, comercio manual e Infusores no aceptan pausa de
  redstone.

## Experiencia por capacidades

El Distribuidor, la tuberia de XP y el Controlador experimentales se han retirado.
La API publica de fluidos conserva la equivalencia de un punto de XP por unidad.
No se expone energia o fluido donde una maquina no los use realmente.

Fuentes actuales: las 21 familias de granjas, Trocador y Autotrocador. Destino:
Infusor Arcano. El Almacen de Experiencia es bidireccional.

## Pagos del Autotrocador

AutotraderPaymentBuffers opera sobre el inventario existente, sin crear un
segundo estado persistente. El diagnostico y el ciclo de comercio comparten
la validacion de ambos costes. El consumo recorre los slots de cada coste
en orden ascendente y solo se realiza tras comprobar tambien la salida.
La seleccion de ofertas devuelve los pagos incompatibles mediante
TradeInventoryReturn: simula toda la devolucion antes de modificar inventarios.
AutotraderBlockEntity conserva la seleccion, las notificaciones y las claves
NBT. Los arrays de slots publicados son copias; las comprobaciones internas
no necesitan copiarlos.

## Profesiones del Trocador y Autotrocador

VillagerPoiAdapter centraliza la lectura y las transiciones de profesion en
el NBT del aldeano. Una carrera con XP positivo o nivel superior a uno se
conserva. Los menores no adquieren profesiones transitorias; cambiar una
profesion invalida las ofertas serializadas sin borrar datos ajenos.
Cada maquina conserva su propia coordinacion del reset, devolucion de pagos,
rollback, cache y sincronizacion. No se modifican las claves de guardado.

## Descuentos comunes de comercio

TradeDiscountPolicy calcula las capas de carrera, curacion y compra temporal.
Las lecturas del NBT de curacion permanecen en ambos trocadores para conservar
el contrato de publicacion por archivo; se conserva el valor original para
comparar el contexto de precio manual. El Trocador aplica reputacion, capas comunes y Heroe de la aldea en su
orden anterior. El Autotrocador limita la reduccion a un precio base minimo de
una unidad, con suma en long. No se cambia el mecanismo de caducidad ni la
identidad de las ofertas, y no se introduce una dependencia con el Convertidor.

## Encapsulacion de slots por cara

Las implementaciones de WorldlyContainer de las maquinas devuelven copias
de los arrays de indices que contienen slots; los arrays vacios no tienen
elementos mutables. Las comprobaciones internas que requieren los arrays
originales usan una funcion privada, sin clonar ni alterar la identidad.
La prueba de capacidades de todas las maquinas comprueba que mutar un
array devuelto no altera consultas posteriores ni las reglas de insercion
o extraccion por cara.

## Compatibilidad y pruebas

Los IDs, NBT y payloads son aditivos y estan fijados por
`tools/release/contracts-1.0.0.json`. REI y Jade siguen siendo opcionales y las
pantallas no entran en el servidor dedicado. Las suites por feature cubren
persistencia, rechazo atomico, redstone y limites enteros. La evidencia y la
cobertura pendiente de las tuberias estan separadas en `LOGISTICS.md`.