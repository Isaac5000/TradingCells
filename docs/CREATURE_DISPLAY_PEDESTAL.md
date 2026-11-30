# Pedestal de modelos de criaturas

Estado vigente (19/11/2026) para `trading_cells:creature_display_pedestal`.

- Colocarlo requiere **dos bloques verticales reemplazables**: el del pedestal y el inmediatamente superior. Una colocación válida consume un solo bloque del inventario.
- La mitad inferior conserva el pedestal y su entidad de bloque. La superior **reserva el espacio para impedir colocar otros bloques, pero carece de colisión y contorno seleccionable**: los jugadores y las entidades pueden atravesarla libremente. No dibuja ninguna vitrina ni carcasa, no almacena objetos, no tiene entidad de bloque ni produce botín por sí sola. Ambas mitades se retiran al destruir el pedestal.
- El modelo en el inventario o tirado al suelo sigue utilizando únicamente la base inferior del pedestal, con su escala actual de objeto; no se añade ninguna pieza decorativa superior al colocar el bloque.
- La criatura se muestra sobre el pedestal y mantiene una orientación **estática**, determinada por la dirección frontal del pedestal al colocarlo. Se ha eliminado el cambio entre rotación y modo estático: Mayús + clic derecho ya no modifica la animación; la extracción e inserción conservan su comportamiento normal.
- El guardado conserva `DisplayModel` y sus componentes. El antiguo dato `DisplayRotating` se ignora al cargar y no vuelve a guardarse.
- **Compatibilidad con partidas existentes:** los pedestales anteriores, guardados sin `half` ni `tall`, se amplían automáticamente a dos bloques al cargar el mundo si el espacio superior está vacío. Si ya hay un bloque encima, se conserva temporalmente el pedestal antiguo sin destruir el techo ni perder el modelo. En ese caso, retíralo y vuelve a colocarlo tras despejar el espacio para aplicar la nueva estructura.
- Al romper cualquiera de las mitades de un pedestal nuevo en supervivencia se obtiene un pedestal y, si hay un modelo, ese modelo una sola vez. En creativo solo se devuelve el modelo, sin duplicar el bloque.

Verificación: `CreatureDisplayPedestalGameTests` cubre colocación, intento de colocar piedra dentro del espacio superior, ausencia de colisión y de barrera seleccionable, migración de pedestales existentes, bloqueo del espacio superior, rotura de ambas mitades, compatibilidad histórica y ausencia de rotación persistente.
