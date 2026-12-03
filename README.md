# SA: PC CONTROL

Proyecto Android para desarrollar una interfaz móvil y un puente de entrada para controlar GTA San Andreas de PC.

## Estado de la rama de desarrollo

- APK original conservado: `SA_PC_CONTROL_LANDSCAPE_01.apk`.
- Proyecto Android fuente recuperado: `android-project/`.
- Interfaz UI_02 MOCK_10 recuperada: `android-project/app/src/main/assets/index.html`.
- Análisis y límites actuales: `docs/APK_ANALYSIS_AND_BASELINE.md`.

La rama combina la UI MOCK_10 con el puente Java/JNI/C anterior para entrada de teclado y mouse físicos. Aún no contiene el transporte al PC ni un agente de entrada para Windows; tampoco se ha conectado al motor de GTA. No es todavía un APK final.

## Entorno de compilación declarado por el proyecto fuente

- Android Gradle Plugin 8.6.1
- Gradle 8.7
- Android SDK Platform 35
- Android NDK 26.1.10909125
- CMake 3.22.1
- Java 17 o compatible
