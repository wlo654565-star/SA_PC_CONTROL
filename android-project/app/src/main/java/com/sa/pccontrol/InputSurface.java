package com.sa.pccontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

final class InputSurface extends View {
    private static final int MOUSE_LEFT = 1;
    private static final int MOUSE_RIGHT = 2;
    private static final int MOUSE_MIDDLE = 3;
    private static final int MOUSE_BACK = 4;
    private static final int MOUSE_FORWARD = 5;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean pointerCaptured;
    private String lastInput = "Esperando teclado o mouse USB";
    private float lastDeltaX;
    private float lastDeltaY;
    private long keyEvents;
    private long mouseEvents;

    InputSurface(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setKeepScreenOn(true);
    }

    void requestMouseCaptureWhenReady() {
        if (android.os.Build.VERSION.SDK_INT >= 26
                && isAttachedToWindow()
                && hasWindowFocus()
                && hasFocus()
                && !hasPointerCapture()) {
            requestPointerCapture();
        }
    }

    void noteKeyboardEvent(int keyCode, boolean down) {
        keyEvents++;
        lastInput = "Tecla Android " + keyCode + (down ? " pulsada" : " liberada");
        invalidate();
    }

    @Override
    public boolean onCapturedPointerEvent(MotionEvent event) {
        return handleMouseEvent(event, true);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        return handleMouseEvent(event, hasPointerCapture());
    }

    private boolean handleMouseEvent(MotionEvent event, boolean captured) {
        if (!isPhysicalMouseEvent(event)) {
            return false;
        }

        int action = event.getActionMasked();
        boolean handled = false;

        if (action == MotionEvent.ACTION_MOVE && captured) {
            for (int history = 0; history < event.getHistorySize(); history++) {
                addRelativeSample(
                        event.getHistoricalAxisValue(MotionEvent.AXIS_RELATIVE_X, history),
                        event.getHistoricalAxisValue(MotionEvent.AXIS_RELATIVE_Y, history));
            }
            addRelativeSample(
                    event.getAxisValue(MotionEvent.AXIS_RELATIVE_X),
                    event.getAxisValue(MotionEvent.AXIS_RELATIVE_Y));
            handled = true;
        }

        if (action == MotionEvent.ACTION_SCROLL) {
            float wheel = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            NativeInput.addMouseWheel(wheel);
            mouseEvents++;
            lastInput = "Rueda del mouse: " + wheel;
            handled = true;
        }

        if (action == MotionEvent.ACTION_BUTTON_PRESS
                || action == MotionEvent.ACTION_BUTTON_RELEASE) {
            int buttonId = mapButton(event.getActionButton());
            if (buttonId != 0) {
                NativeInput.setMouseButton(
                        buttonId, action == MotionEvent.ACTION_BUTTON_PRESS);
                mouseEvents++;
                lastInput = "Botón del mouse " + buttonId
                        + (action == MotionEvent.ACTION_BUTTON_PRESS
                        ? " pulsado" : " liberado");
            }
            handled = true;
        } else if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP) {
            NativeInput.setMouseButton(MOUSE_LEFT, action == MotionEvent.ACTION_DOWN);
            mouseEvents++;
            lastInput = "Botón izquierdo "
                    + (action == MotionEvent.ACTION_DOWN ? "pulsado" : "liberado");
            handled = true;
        }

        if (handled) {
            invalidate();
        }
        return true;
    }

    private static boolean isPhysicalMouseEvent(MotionEvent event) {
        if (!event.isFromSource(InputDevice.SOURCE_MOUSE)) {
            return false;
        }
        InputDevice device = InputDevice.getDevice(event.getDeviceId());
        return device != null && !device.isVirtual()
                && (device.getSources() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE;
    }

    private void addRelativeSample(float dx, float dy) {
        NativeInput.addMouseDelta(dx, dy);
        mouseEvents++;
        lastDeltaX = dx;
        lastDeltaY = dy;
    }

    private static int mapButton(int androidButton) {
        switch (androidButton) {
            case MotionEvent.BUTTON_PRIMARY:
                return MOUSE_LEFT;
            case MotionEvent.BUTTON_SECONDARY:
                return MOUSE_RIGHT;
            case MotionEvent.BUTTON_TERTIARY:
                return MOUSE_MIDDLE;
            case MotionEvent.BUTTON_BACK:
                return MOUSE_BACK;
            case MotionEvent.BUTTON_FORWARD:
                return MOUSE_FORWARD;
            default:
                return 0;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return true;
    }

    @Override
    public void onPointerCaptureChange(boolean hasCapture) {
        super.onPointerCaptureChange(hasCapture);
        pointerCaptured = hasCapture;
        lastInput = hasCapture ? "Captura del mouse ACTIVA" : "Captura del mouse pendiente";
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(18, 22, 29));
        float density = getResources().getDisplayMetrics().density;
        float left = 24.0f * density;
        float y = 52.0f * density;

        paint.setColor(Color.WHITE);
        paint.setTextSize(25.0f * density);
        paint.setFakeBoldText(true);
        canvas.drawText("SA: PC CONTROL", left, y, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(15.0f * density);
        y += 38.0f * density;
        canvas.drawText("Diagnóstico de entrada Android · 0.3-dev", left, y, paint);
        y += 34.0f * density;
        canvas.drawText("Biblioteca nativa: "
                + (NativeInput.isAvailable() ? "cargada" : "NO disponible"), left, y, paint);
        y += 28.0f * density;
        canvas.drawText("Captura del mouse: "
                + (pointerCaptured ? "ACTIVA" : "NO ACTIVA"), left, y, paint);
        y += 28.0f * density;
        canvas.drawText("Última entrada: " + lastInput, left, y, paint);
        y += 28.0f * density;
        canvas.drawText("Movimiento relativo X: " + lastDeltaX
                + "  Y: " + lastDeltaY, left, y, paint);
        y += 28.0f * density;
        canvas.drawText("Eventos teclado: " + keyEvents
                + "  Eventos mouse: " + mouseEvents, left, y, paint);
        y += 42.0f * density;
        paint.setColor(Color.rgb(255, 205, 100));
        canvas.drawText("Aplicación de diagnóstico: todavía no está conectada a GTA.",
                left, y, paint);
        y += 27.0f * density;
        canvas.drawText("Los eventos táctiles no se envían al módulo nativo.", left, y, paint);
    }
}
