# SA: PC CONTROL — estado de rama de desarrollo

Rama: `feature/android-mouse-capture-v0.3`

## Motivo
Las pruebas del usuario en Moto G60S Android 12 confirmaron que el mouse USB OTG mueve el cursor de Android, pero no activa la captura ni controla la cámara de GTA San Andreas. Las teclas de alternancia probadas en las APK anteriores no ocultan el cursor.

## Alcance de esta rama
Esta rama publica el proyecto Android independiente de diagnóstico de entrada. Su primera función es comprobar en el teléfono si Android concede `requestPointerCapture()`, si se recibe `onCapturedPointerEvent()` y si llegan deltas relativos X/Y. La pantalla muestra el estado de captura para que el resultado sea inequívoco.

## Límite técnico
Este proyecto todavía NO está integrado con `libGTASA.so`, no parchea GTA y no es un APK final para jugar. No se deben reemplazar archivos de la instalación original. La cámara del juego solo se abordará después de verificar la captura real y definir una interfaz de integración comprobable.

## Requisitos de compilación previstos
- Android Studio
- JDK 17
- Android SDK Platform 35
- Android Gradle Plugin 8.6.1 / Gradle 8.7
- Android NDK 26.1.10909125
- CMake 3.22.1
- ABI arm64-v8a

## Pruebas pendientes en dispositivo
- [ ] Gradle sync y build Android real.
- [ ] Instalar en Moto G60S Android 12.
- [ ] Confirmar que el cursor desaparece al concederse la captura.
- [ ] Confirmar deltas relativos X/Y.
- [ ] Confirmar recuperación de captura al volver a la app.
- [ ] Confirmar liberación de teclas/botones al perder foco.
- [ ] Solo después: diseñar integración legítima con el motor GTA.
