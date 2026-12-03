# Alcance propuesto — SA PC CONTROL V1

Esta rama inicia la reconstrucción de SA PC CONTROL como aplicación Android propia.

## Base confirmada

- La referencia visual es `SA_PC_CONTROL_LANDSCAPE_01.apk`, concretamente su pantalla `UI_02 / MOCK_10`.
- La captura de mouse OTG ya se validó antes en el Motorola Moto G60S Android 12 con el diagnóstico 0.4.0: Android concedió Pointer Capture y se observaron eventos relativos.
- El APK GTA AML se conserva como referencia técnica de cómo un juego nativo organiza teclado, gamepad, eventos táctiles y estado de mouse. No se copiarán sus assets ni binarios al proyecto independiente.

## Objetivo de V1

Convertir la maqueta visual en una app Android funcional que:
- Detecte de verdad teclado y mouse USB/OTG con InputManager.
- Procese teclado físico, movimiento del mouse, botones y rueda.
- Mantenga Pointer Capture cuando Android lo conceda y presente un estado de conexión verificable.
- Muestre un inventario real de dispositivos y un historial de eventos real.
- No dibuje joysticks, pads ni botones virtuales de juego.
- Use una interfaz moderna y responsive, inspirada en las cuatro secciones del prototipo: Resumen, Dispositivos, Actividad e Información.

## Límite de plataforma que condiciona el alcance

Una aplicación Android independiente recibe los eventos de entrada cuando su propia ventana tiene el foco. Android no permite que una app ordinaria se apropie del teclado/mouse de otra app y le inyecte eventos globalmente como si fuera esa app. Por tanto:

- V1 puede ser un controlador/administrador independiente y recibir OTG dentro de su propia ventana.
- Para controlar directamente la cámara de GTA mientras GTA es otra aplicación, hará falta una integración dentro del proceso del juego o un mecanismo de sistema especial con permisos explícitos. La maqueta WebView por sí sola no puede hacerlo.

## Principio de desarrollo

No reemplazar la rama principal ni borrar los prototipos anteriores. Mantener el diagnóstico 0.4.0 como referencia de entrada validada. Añadir pruebas y no declarar funciones como operativas hasta verificarlas en el Moto G60S.
