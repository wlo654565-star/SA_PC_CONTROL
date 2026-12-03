# Auditoría comparativa de APK

Fecha: 3 de diciembre de 2026  
Archivos examinados en esta conversación:

1. `GTASA 2.10 AML1.3.0 FLA7.6 Unprot Fix.apk` — referencia original del juego.
2. `SA_PC_CONTROL_LANDSCAPE_01.apk` — APK que se estaba modificando.

## Huellas y estructura

| Dato | GTA 2.10 AML | SA PC CONTROL LANDSCAPE 01 |
|---|---:|---:|
| Tamaño | 38.163.193 bytes | 2.085.523 bytes |
| SHA-256 | `0945b7109f514028bba84733da561c66b9808df39a22e1d8cc8a4afee1c883dd` | `f1a4d93ad6896db25b9568d997fb8f21f135db7838c5caeb1caae4b52c02031e` |
| Entradas ZIP | 291 | 9 |
| Datos sin comprimir | 113.976.339 bytes | 2.108.918 bytes |
| DEX | 7.012.100 bytes | 1.704 bytes |
| Bibliotecas nativas | 7 | 0 |
| Assets | 136 | 2 |

Ambos APK superan la prueba CRC ZIP. Eso valida la estructura del archivo, no su ejecución ni todas las firmas.

## 1. GTA 2.10 AML 1.3.0

Manifiesto:
- Paquete: `com.rockstargames.gtasa`.
- Versión: 2.10, código 34.
- minSdk 24, targetSdk 30, compileSdk 33.
- Actividad del juego: `com.rockstargames.gtasa.GTASA`.
- Lanzador AML: `com.fastman92.main_activity_launcher.MainActivity`.
- Orientación declarada: sensor (no fija horizontal).
- ABI incluida: arm64-v8a.

El APK tiene 7.582 clases y 43.769 métodos DEX definidos. Incluye el motor nativo `libGTASA.so` (54.731.968 bytes), más AML, Social Club, audio, plugin loader, limit adjuster y threadfix. Contiene scripts, recursos del juego, fuentes, texturas, idiomas y seis perfiles de entrada: cuatro perfiles TouchDefault y dos perfiles 360Default.

### Entrada de teclado

La jerarquía principal es:

```text
GTASA
└─ WarMedia
   └─ WarGamepad
      └─ WarBilling
         └─ WarBase
            └─ NvEventQueueActivity
               └─ Activity
```

La ruta de teclado observada en DEX es `NvEventQueueActivity.onKeyDown/onKeyUp()` → `keyEvent(...)` nativo. En `libGTASA.so` existen `AND_KeyboardEvent`, `WarKeyboardInit`, `CHIDKeyboard` y `CHIDKeyboardPC`, con funciones para mappings de teclas.

### Entrada táctil

`WarMedia.onTouchEvent()` → `WarGamepad.onTouchEvent()` → `NvEventQueueActivity.onTouchEvent()` → `touchEvent/multiTouchEvent/multiTouchEvent4` → `AND_TouchEvent`.

Los perfiles TouchDefault y `CTouchInterface` muestran que la interfaz táctil forma parte del runtime del juego, no solo de una pantalla del launcher.

### Gamepad y mouse

`WarGamepad.onGenericMotionEvent()` identifica dispositivo/source, asigna un slot de gamepad y procesa ejes mediante `processJoystickInput()`. Es una ruta centrada en mandos/joysticks. No se encontró en esa cadena una implementación Android de `requestPointerCapture()`, `onCapturedPointerEvent()` ni lectura de `AXIS_RELATIVE_X/Y` para la cámara.

El motor sí contiene funciones nativas relacionadas con mouse: `CPad::UpdateMouse`, `CControllerConfigManager::AffectPadFromMouse`, `LIB_PointerGetCoordinates`, `LIB_PointerGetButton`, `LIB_PointerGetWheel`, `RsMouseEventHandler` y `CPlayerPed::Compute3rdPersonMouseTarget`. Sin embargo, los símbolos no prueban que Android alimente el estado del mouse.

Dos stubs del binario merecen atención:
- `OS_PointerLock(bool)` se desensambla como `ret`.
- `RsMouseSetPos(RwV2d*)` también se desensambla como `ret`.

Por tanto, no hay que confundir la existencia de lógica interna de mouse con una ruta Android completa para un mouse USB OTG.

## 2. SA_PC_CONTROL_LANDSCAPE_01

Manifiesto:
- Paquete: `com.sapccontrol.demo`.
- Versión 1.0, código 1.
- minSdk 23, targetSdk 32, compileSdk 35.
- Una sola actividad: `.MainActivity`.
- Orientación sensor.
- Sin permisos declarados, sin bibliotecas nativas y sin funciones USB Host declaradas.

El DEX tiene 1.704 bytes, una clase (`com.sapccontrol.demo.MainActivity`) y tres métodos definidos: constructor, `onCreate` y `onBackPressed`.

`onCreate()` crea un `WebView`, habilita JavaScript/DOM storage, permite acceso a archivos y contenido, configura un `WebViewClient`, establece el WebView como contenido y carga:

```text
file:///android_asset/index.html
```

El HTML se titula `SA PC CONTROL UI_02` y muestra la marca `UI_02 · MOCK_10`. Tiene cuatro secciones: Resumen, Dispositivos, Actividad e Información. Su único JavaScript alterna las secciones al pulsar los botones de navegación.

El HTML declara expresamente que es una demostración independiente: los estados y registros son ficticios, las tarjetas de teclado y mouse son representaciones visuales, no detecta hardware, no recibe entradas físicas, no se conecta a GTA y no ejecuta acciones externas. No contiene formularios, configuración de teclas, listeners de movimiento de mouse, listeners de teclado, API bridge, JNI o código nativo.

Sus únicas dos piezas visuales son el banner `SA_PC_CONTROL_MOCK_08_BANNER.webp` (1536×864) y el icono `ic_launcher.png` (1254×1254).

## 3. Firmas

El APK GTA contiene un certificado autofirmado con subject `CN=Android` y algoritmo `SHA1withRSA`, que es débil según las políticas modernas de Java. `jarsigner` también informa advertencias sobre entradas firmadas inexistentes. No se debe asumir que sea una firma oficial de Rockstar.

El APK SA PC CONTROL contiene un certificado autofirmado `CN=SA PC CONTROL Demo, O=SA PC CONTROL, C=AR`, RSA 2048 / SHA384withRSA. La firma no tiene timestamp y `jarsigner` informa inconsistencias entre lectura JarFile y JarInputStream. El archivo también tiene APK Signing Block; no había `apksigner` en el entorno para certificar aquí los esquemas v2/v3.

## Conclusión

Los APK son aplicaciones distintas y no dos compilaciones del mismo producto:
- GTA AML es el runtime del juego y sirve como referencia técnica de teclado, gamepad, táctil y motor.
- SA PC CONTROL LANDSCAPE 01 es solamente la maqueta Android/WebView de la interfaz.

El segundo APK sí es una buena referencia visual para nuestra aplicación propia, pero necesita una implementación Android real de dispositivos y eventos físicos. La maqueta actual no contiene esa funcionalidad.
