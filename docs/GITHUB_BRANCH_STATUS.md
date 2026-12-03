# SA: PC CONTROL — estado de rama

Rama: `feature/android-mouse-capture-v0.3`  
Versión de diagnóstico: `0.4.0-input-route-audit`

## Motivo
En el Moto G60S con Android 12, el teclado USB funciona. El mouse muestra actividad breve, pero luego no produce movimiento utilizable dentro de la app. Las versiones 0.3.1 y 0.3.2 no resolvieron el problema.

## Cambios de 0.4.0
- Intercepta eventos genéricos a nivel de Activity, antes de la ventana.
- Reconoce `SOURCE_MOUSE` y `SOURCE_MOUSE_RELATIVE`.
- Lee `AXIS_RELATIVE_X/Y` y conserva coordenadas/deltas absolutos para mouse normal.
- Escucha altas, cambios y desconexiones con `InputManager.InputDeviceListener`.
- Muestra inventario de dispositivos, fuente, acción, deviceId, captura y eventos recientes.
- Registra callbacks de foco y pointer capture.
- No modifica `main`, APK original ni datos de GTA.

## Qué queremos averiguar en el teléfono
1. ¿Android mantiene al mouse en el inventario de InputManager?
2. ¿Llega `DEVICE_REMOVED` después del período breve de actividad?
3. ¿Activity recibe `HOVER_MOVE` o `MOVE`?
4. ¿La fuente es `SOURCE_MOUSE` (0x2002) o `SOURCE_MOUSE_RELATIVE` (0x20004)?
5. ¿Llegan valores de `AXIS_RELATIVE_X/Y`?
6. ¿Android concede y conserva la captura del puntero?
7. ¿El foco de la Activity cambia cuando el mouse deja de responder?

## Límites
Esta APK es exclusivamente un instrumento de diagnóstico; no es el APK final de GTA y todavía no integra el motor nativo del juego. No se debe declarar resuelto el problema hasta revisar una ejecución real en el Moto G60S.
