# SA: PC CONTROL

Proyecto de desarrollo para entrada de teclado y mouse USB OTG en Android, con destino final de compatibilidad de control para GTA San Andreas.

## Estado actual

La rama `feature/android-mouse-capture-v0.3` contiene un proyecto Android independiente de diagnóstico. Comprueba la captura del puntero de Android y recibe desplazamiento relativo del mouse, rueda, botones y teclado físico.

**Importante:** esta aplicación de diagnóstico todavía no está conectada a `libGTASA.so` y no implementa todavía la cámara dentro de GTA. No sustituye ni modifica la instalación original del juego.

## Abrir el proyecto

Abrir la carpeta `android-project/` desde Android Studio.

Requisitos:
- JDK 17
- Android SDK Platform 35
- Android Gradle Plugin 8.6.1
- Gradle 8.7
- Android NDK 26.1.10909125
- CMake 3.22.1
- ABI arm64-v8a

## Primera validación en el teléfono

1. Compilar e instalar la aplicación de diagnóstico.
2. Conectar teclado y mouse USB OTG.
3. Abrir la aplicación y esperar a que la ventana tenga foco.
4. Comprobar que el estado indique `Captura del mouse: ACTIVA`.
5. Mover el mouse y comprobar que cambien los deltas relativos X/Y.
6. Si la captura no se concede, registrar modelo Android, estado de captura y eventos recibidos antes de modificar la integración.

## Arquitectura

- `MainActivity.java`: ciclo de vida, orientación horizontal y teclado físico.
- `InputSurface.java`: `requestPointerCapture()`, `onCapturedPointerEvent()`, deltas relativos y filtrado de eventos táctiles.
- `NativeInput.java`: interfaz JNI.
- `src/main/cpp/`: módulo C de estado de entrada y puente JNI.

## Seguridad del proyecto

El APK original de GTA se conserva intacto. La integración con el motor se realizará solo después de validar la captura Android y documentar una interfaz de integración comprobable. No se asumirán offsets, direcciones ni ABI privados.
