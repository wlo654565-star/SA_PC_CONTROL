# SA: PC CONTROL

Proyecto Android independiente para diagnosticar teclado y mouse USB OTG en el Motorola Moto G60S con Android 12.

## Estado de la rama

La rama `feature/android-mouse-capture-v0.3` contiene la aplicación de auditoría de entrada **0.4.0**. Esta versión no intenta corregir el comportamiento por intuición: registra el trayecto real de los eventos para identificar dónde se pierden.

## Qué registra la versión 0.4.0

- Inventario de dispositivos de Android mediante `InputManager`.
- Altas, cambios y desconexiones con `InputDeviceListener`.
- Eventos genéricos interceptados en `Activity.dispatchGenericMotionEvent()`.
- Fuentes `SOURCE_MOUSE` y `SOURCE_MOUSE_RELATIVE`.
- Acciones hover, move, scroll y botones.
- Ejes absolutos X/Y y relativos `AXIS_RELATIVE_X/Y`.
- Eventos recibidos por `onCapturedPointerEvent()`.
- Cambios de foco y resultado de `requestPointerCapture()`.

Documentación oficial:
- https://developer.android.com/reference/android/app/Activity#dispatchGenericMotionEvent(android.view.MotionEvent)
- https://developer.android.com/reference/android/view/InputDevice#SOURCE_MOUSE_RELATIVE
- https://developer.android.com/reference/android/view/MotionEvent#AXIS_RELATIVE_X
- https://developer.android.com/reference/android/hardware/input/InputManager.InputDeviceListener

## Abrir en Android Studio

Abrir la carpeta `android-project/`.

Requisitos:
- JDK 17
- Android SDK Platform 35
- Android Gradle Plugin 8.6.1
- Gradle 8.7
- Android NDK 26.1.10909125
- CMake 3.22.1
- ABI arm64-v8a

## Prueba que necesitamos en el Moto G60S

1. Instalar la APK 0.4.0.
2. Conectar teclado y mouse por OTG.
3. Abrir la aplicación y mantenerla al frente.
4. Mover el mouse dentro de la pantalla durante unos 15 segundos.
5. Comprobar si el inventario mantiene el dispositivo listado.
6. Comprobar si el registro muestra `HOVER_MOVE`, `MOVE`, `SOURCE_MOUSE_RELATIVE`, `DEVICE_REMOVED` o `POINTER_CAPTURE`.
7. Enviar una captura completa de la pantalla.

## Interpretación

- Si aparece `DEVICE_REMOVED`, Android informa que el dispositivo se desconectó: hay que investigar la conexión OTG/alimentación/controlador, no el procesamiento de la Activity.
- Si el mouse permanece en inventario pero no hay eventos en `Activity.dispatchGenericMotionEvent()`, el problema está antes del código de la vista (ruta de entrada del sistema, foco, área de ventana o driver).
- Si aparecen eventos en Activity pero no en ejes/deltas, hay que ajustar la interpretación de fuente/acción/ejes.
- Si aparecen deltas y la captura se pierde, revisar el callback de captura y los cambios de foco.
- Si llegan deltas correctamente, recién entonces diseñaremos la integración de entrada con el motor.

## Límites

Esta es una aplicación de diagnóstico; todavía no controla GTA ni se conecta a `libGTASA.so`. No modifica el APK original ni los datos del juego. La prueba real en el teléfono sigue pendiente.
