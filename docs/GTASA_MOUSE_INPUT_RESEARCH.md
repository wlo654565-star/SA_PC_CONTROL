# GTA SA 2.10 — investigación de entrada de mouse OTG

Fecha: 2026-12-03  
Rama de trabajo: `rebuild/sa-pc-control-v1`

## Objetivo

Conectar el mouse físico USB/OTG con la cámara del GTA San Andreas Android 2.10 AML 1.3.0, manteniendo el teclado físico y sin convertir SA PC CONTROL en una aplicación controladora separada.

## Archivo base verificado

Archivo local examinado: `GTASA 2.10 AML1.3.0 FLA7.6 Unprot Fix.apk`

- SHA-256: `0945b7109f514028bba84733da561c66b9808df39a22e1d8cc8a4afee1c883dd`
- Tamaño: 38.163.193 bytes
- ABI nativa: `arm64-v8a`
- Biblioteca del juego: `lib/arm64-v8a/libGTASA.so`
- SHA-256 de `libGTASA.so`: `92b3714534742cf8e31eba35dbfd5e83871ecb5b936f5519d9b6ef3562234f9e`

El APK original se mantiene intacto. No se ha parcheado ni firmado una copia de salida en esta etapa.

## Hallazgos binarios verificados

Los siguientes valores son direcciones virtuales (VMA) de símbolos dentro de `libGTASA.so`, no offsets del archivo APK:

| Símbolo | VMA | Tamaño | Observación |
|---|---:|---:|---|
| `OS_PointerGetNumber()` | `0x320844` | 8 | Devuelve 2 |
| `OS_PointerLock(bool)` | `0x32084c` | 4 | Stub: instrucción `ret` |
| `OS_PointerGetType(int)` | `0x320850` | 16 | Consulta tipo para índice de puntero |
| `LIB_PointerGetCoordinates(int,int*,int*,float*)` | `0x326fec` | 80 | Lee el estado de `pointers` |
| `LIB_PointerGetButton(int,int)` | `0x32703c` | 48 | Lee uno de tres campos de botón |
| `LIB_PointerGetWheel(int)` | `0x32706c` | 36 | Lee el valor de rueda |
| `CPad::UpdateMouse()` | `0x4dad60` | 336 | Consume estado de botones/ratón |
| `CControllerConfigManager::AffectPadFromMouse()` | `0x4c7704` | 176 | Traduce acciones del mouse al pad |
| `CPlayerPed::Compute3rdPersonMouseTarget(bool)` | `0x5c6f1c` | 872 | Lógica de objetivo/cámara con mouse |
| `RsMouseSetPos(RwV2d*)` | `0x5d490c` | 4 | Stub: instrucción `ret` |
| `RsMouseEventHandler(RsEvent,void*)` | `0x5d4950` | 32 | Despacha un callback registrado |

### Estructura de estado del puntero

El símbolo global `pointers` está en VMA `0x8b5028` y ocupa 480 bytes. El getter de coordenadas calcula una separación de `0x78` bytes por índice, coherente con dos entradas de 120 bytes.

La descompilación muestra estos accesos relativos para cada entrada:
- `+0x00`, `+0x04`, `+0x08`: los tres valores usados por el getter de botones.
- `+0x0c`: valor devuelto como X.
- `+0x10`: valor devuelto como Y.
- `+0x14`: tercer valor entregado por el getter.
- `+0x74`: valor devuelto por el getter de rueda.

Los desplazamientos están verificados en el código máquina. No se asignan nombres semánticos a los campos todavía porque falta comprobar el ciclo completo de escritura/lectura y sincronización.

También existen los símbolos `lockPointer` (`0x8b4eb8`), `resetPointer` (`0x8b4eb9`) y `MousePointerStateHelper` (`0xc1de3c`). No se modificarán hasta confirmar todos sus usos.

### Ruta JNI investigada

`WarGamepad_ProcessTouchpadAsPointer` está en VMA `0x33256c`. Su desensamblado obtiene la clase del objeto y llama a un método Java mediante JNI; no escribe directamente el arreglo global `pointers`. Por lo tanto, no se debe tratar este método como una función nativa de inyección de coordenadas del mouse.

## Hallazgo crítico de Android

El juego tiene funciones internas para consumir estado de mouse, pero `OS_PointerLock` y `RsMouseSetPos` son stubs en este binario. Por eso la presencia de funciones de cámara/mouse no demuestra que un mouse USB llegue a ellas.

La integración debe tener dos partes separadas y comprobables:

1. **Capa Android:** capturar el mouse de la ventana del juego, solicitar pointer capture cuando corresponda y leer deltas relativos, botones y rueda. La captura no debe hacerse desde una aplicación controladora separada.
2. **Capa nativa dentro del proceso:** transferir esos eventos a la ruta de estado que consume GTA, con sincronización segura y sin escribir memoria global basándose únicamente en offsets.

El APK de diagnóstico SA PC CONTROL 0.4.0 demuestra el patrón de captura/lectura Android, pero su biblioteca `SAControl` guarda los eventos en su propio estado. Ese estado no está conectado al proceso ni a los datos de `libGTASA.so`.

## Ruta elegida para el siguiente prototipo

Evaluar un plugin AML arm64 para GTA SA 2.10 y una pequeña modificación de la Activity/DEX del juego para iniciar la captura y enviar eventos al plugin. El SDK público AML PSDK declara soporte para GTA SA 2.10 (64-bit) y requiere Android NDK/C++17. La compatibilidad exacta con esta compilación AML 1.3.0 debe validarse antes de instalarlo.

No se habilitará un parche que altere la cámara hasta comprobar:
- que el juego recibe eventos relativos reales, no solo el movimiento del cursor;
- que los botones y la rueda se liberan correctamente al perder foco o pausar;
- que el estado se consume en el hilo esperado del juego;
- que el plugin se carga y descarga sin cierres;
- que el APK conserva recursos, bibliotecas y datos originales.

## Verificaciones disponibles en este entorno

- SHA-256 del APK y de `libGTASA.so`: verificados.
- Arquitectura ELF: AArch64.
- Símbolos y direcciones anteriores: leídos de la tabla ELF.
- Instrucciones de los dos stubs: inspeccionadas con desensamblado.
- No hay Android SDK/NDK, Gradle, Apktool ni JADX instalados en este entorno de ejecución. Por ese motivo no se declara compilado un plugin ni reconstruido un APK en esta etapa.

## Estado

**Investigación de la ruta nativa completada; puente Android → estado de mouse del motor pendiente.**  
No existe todavía un APK SA PC CONTROL final ni debe instalarse esta investigación como si fuera un mod terminado.
