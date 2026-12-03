# Análisis del APK y base de desarrollo

Fecha: 2 de diciembre de 2026

## APK original

- Ruta: `SA_PC_CONTROL_LANDSCAPE_01.apk`
- Tamaño: 2.085.523 bytes
- SHA-1 del blob Git: `129e3101f007abf9b70728027f5f5c610ab29347`
- Paquete: `com.sapccontrol.demo`
- Nombre: `SA PC CONTROL`
- Versión declarada: `1.0` (versionCode 3)
- compileSdk: 35
- targetSdk: 32
- Actividad de entrada: `.MainActivity`

## Estructura comprobada del APK

El APK contiene nueve entradas ZIP. Las importantes son:

- `assets/index.html`: interfaz UI_02 MOCK_10, 34.403 bytes descomprimidos.
- `assets/SA_PC_CONTROL_MOCK_08_BANNER.webp`: banner de la interfaz.
- `classes.dex`: 1.704 bytes descomprimidos; la clase de aplicación identificada es `com.sapccontrol.demo.MainActivity`.
- No contiene una biblioteca JNI `.so` en `lib/arm64-v8a/`.

Las cadenas DEX muestran que la actividad crea un WebView, activa JavaScript y DOM Storage y carga `file:///android_asset/index.html`. Por eso el APK original es principalmente un contenedor Android para la interfaz web, no el controlador remoto completo.

## Código fuente anterior encontrado en el repositorio

El ZIP `SA_PC_CONTROL_v0.2.1_LIMPIO.zip` contiene un proyecto Android separado con:
- Java para recibir eventos de teclado físico.
- Captura de mouse físico y sus deltas relativos.
- Adaptador JNI y módulo nativo C con estado de teclas, botones y rueda.
- Proyecto Gradle/NDK y pruebas de escritorio.

El propio paquete v0.2.1 aclara que no se había generado un APK Android, no se había probado en el Moto G60S y no estaba integrado con `libGTASA.so`. El módulo C únicamente almacena el estado de entrada: no lo transmite al PC.

## Trabajo de esta rama

- Se recuperó el proyecto Android/Java/JNI/C del ZIP anterior.
- Se extrajo el HTML MOCK_10 y su banner del APK original.
- Se modificó `MainActivity` para mostrar MOCK_10 en un WebView local.
- Se mantuvo el manejo del teclado físico y se convirtió `InputSurface` en una capa transparente para mouse físico.
- Los toques no se envían al módulo JNI; la capa de entrada devuelve `false` para que la interfaz WebView reciba los toques.

## Lo que todavía falta

Esta rama todavía no es un controlador funcional de GTA. Falta el transporte Android-PC, el programa compañero para Windows/PC, el protocolo de entrada con emparejamiento, los controles táctiles de juego y las pruebas reales de compilación/instalación. No se ha modificado el APK original ni se ha afirmado que exista integración con el motor del juego.
