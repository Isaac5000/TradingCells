# Estabilizador de esencia - analizador de laboratorio

Estado de referencia: 20 de noviembre de 2026. Proyecto TradingCells.

## Aspecto actual

Un instrumento de sobremesa de **8 cubos y 42 caras** en un bloque Minecraft 16x16x16.
Su acabado es negro/antracita, con panel y sensores cian. La base es unica:
no existen cristales, barras, techos, ni emisores volumetricos.

La paleta adopta el contraste de las otras maquinas del mod:
carcasa #262B31, superficie #1F2429, zocalo #16191D y pantalla cian.
Los cuatro receptaculos usan intensidades distintas de cian, sin violeta,
verde, ambar, blanco ni colores aleatorios. Las **10 texturas 16x16 son opacas**.

El dibujo de cada apoyo consiste en circulos concentricos y cuatro marcas
cardinales formados por pares de pixeles reflejados alrededor del centro
(7,5; 7,5) de la textura. Se eliminan el ruido aleatorio, las marcas
asimétricas y los brillos sueltos. Los marcos y el panel son horizontamente
simetricos; carcasa, bandejas y lente tambien son verticalmente simetricas.

## Receptaculos y previsualizaciones reales

| Muestra | Slot | Centro X,Z (0-16) | Base |
| --- | ---: | --- | --- |
| Vial de esencia | 0 | 4,0 / 5,0 | Cian turquesa |
| Amatista | 1 | 8,0 / 7,4 | Cian claro |
| Reactivo | 2 | 12,0 / 5,0 | Cian profundo |
| Nucleo estabilizado | 3 | 8,0 / 2,6 | Cian brillante |

Los cuatro soportes son cuadrados de 3,2 x 3,2 unidades,
con superficie a Y=3,9. Se mantienen el cuerpo base, modulo posterior,
brazo y cabezal; no se crean cubos adicionales. X/Z en el renderer
coinciden con el centro exacto de cada receptaculo y las vistas de items
se inclinan 65 grados en X para mostrarse apoyadas en vez de erguidas
y desplazadas en perspectiva. Ajustadas las Y de las cuatro vistas para
que el borde inferior se situe cerca de la cara superior de los soportes.
Las vistas permanecen fijas: sin giro continuo, oscilacion ni objetos falsos.

El nucleo terminado aparece solo cuando la salida real (slot 3)
contiene el ItemStack estabilizado. Los slots de salida secundarios
4/5 no se representan. El inventario, recetas, guardado, sincronia
y procesado no se modifican.

## Hitbox y rendimiento

La seleccion y colision en EssenceStabilizerBlock utilizan las mismas
ocho cajas del JSON generado; se precalculan las cuatro orientaciones.
El GameTest essence_stabilizer_lab_hitbox incluye las nuevas posiciones.
Se preserva la transformacion del modelo de inventario.

El presupuesto sigue siendo 8 cubos, 42 caras y 10 texturas.
Esto no equivale a una medida directa de FPS: las cuatro vistas de
ItemStack tienen su propio coste de renderizado.

## Regeneracion y verificaciones

```powershell
python tools/generate_essence_stabilizer_model.py
python -m unittest tools.test_essence_stabilizer_model -q
python tools/generate_essence_stabilizer_model.py --check
.\gradlew.bat checkEssenceStabilizer3DAssets compileJava compileGameTestJava --offline --console=plain
graphify update .
```

El generador produce el modelo
src/main/resources/assets/trading_cells/models/block/essence_stabilizer.json
y las texturas en
src/main/resources/assets/trading_cells/textures/block/.

Las pruebas incluyen la coincidencia exacta de hitbox/modelo, ausencia
de intersecciones, simetria horizontal y vertical, cuatro anclajes,
paleta negra/cian, opacidad y presupuesto de geometria.

**Pendiente**: inspeccion en Minecraft del tamaño y perspectiva de los
cuatro items reales; la variacion entre modelos de item requiere
comprobacion visual y no se garantiza con los tests de coordenadas.

## Reposicionamiento posterior de los apoyos (20/11/2026)

Los cuatro soportes y sus previsualizaciones se desplazan 1,25 unidades
hacia el fondo (eje Z positivo, orientacion local norte). No cambian X,
Y, escala, inclinacion, textura, dimensiones ni numero de cubos. Las nuevas
coordenadas centrales X/Z son: esencia 4/6,25, amatista 8/8,65,
reactivo 12/6,25 y nucleo 8/3,85. El nucleo queda separado del borde
delantero (Z minimo 2,25), mientras el soporte mas posterior termina
en Z=10,25 frente al modulo de laboratorio que empieza en Z=10,5.
La seleccion y colision mantienen igualdad exacta con el modelo; la
prueba de regresion confirma desplazamiento uniforme y espacio libre.
