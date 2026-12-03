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
    private boolean mouseCaptureRequested;
    private boolean hasLastHoverPosition;
    private float lastHoverX;
    private float lastHoverY;
    private float lastDeltaX;
    private float lastDeltaY;
    private int lastSource;
    private int lastDeviceId = -1;
    private String captureStatus = "Esperando captura";
    private String lastInput = "Esperando teclado o mouse USB";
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
            captureStatus = "Solicitud enviada a Android";
            requestPointerCapture();
            invalidate();
        }
    }

    private void requestCaptureAfterMouseActivity() {
        if (!pointerCaptured && !mouseCaptureRequested
                && android.os.Build.VERSION.SDK_INT >= 26
                && isAttachedToWindow() && hasWindowFocus() && hasFocus()) {
            mouseCaptureRequested = true;
            captureStatus = "Mouse detectado; solicitando captura";
            requestPointerCapture();
            invalidate();
        }
    }

    void noteKeyboardEvent(int keyCode, boolean down) {
        keyEvents++;
        lastInput = "Tecla Android " + keyCode + (down ? " pulsada" : " liberada");
        invalidate();
    }

    @Override
    public boolean onCapturedPointerEvent(MotionEvent event) {
        if (!isPhysicalMouseEvent(event)) {
            return false;
        }
        lastSource = event.getSource();
        lastDeviceId = event.getDeviceId();
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            for (int history = 0; history < event.getHistorySize(); history++) {
                addRelativeSample(event.getHistoricalX(0, history),
                        event.getHistoricalY(0, history));
            }
            addRelativeSample(event.getX(0), event.getY(0));
            lastInput = "Movimiento relativo capturado";
            invalidate();
            return true;
        }
        return handleMouseButtonsAndWheel(event);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (!isPhysicalMouseEvent(event)) {
            return super.onGenericMotionEvent(event);
        }

        lastSource = event.getSource();
        lastDeviceId = event.getDeviceId();
        int action = event.getActionMasked();

        if (action == MotionEvent.ACTION_HOVER_ENTER) {
            hasLastHoverPosition = true;
            lastHoverX = event.getX(0);
            lastHoverY = event.getY(0);
            lastInput = "Mouse USB detectado";
            requestCaptureAfterMouseActivity();
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_HOVER_MOVE || action == MotionEvent.ACTION_MOVE) {
            if (hasPointerCapture()) {
                addRelativeSample(event.getX(0), event.getY(0));
                lastInput = "Movimiento relativo recibido";
            } else {
                float x = event.getX(0);
                float y = event.getY(0);
                if (hasLastHoverPosition) {
                    addRelativeSample(x - lastHoverX, y - lastHoverY);
                    lastInput = "Movimiento normal del mouse recibido";
                } else {
                    lastInput = "Mouse detectado; esperando primer desplazamiento";
                    hasLastHoverPosition = true;
                }
                lastHoverX = x;
                lastHoverY = y;
                requestCaptureAfterMouseActivity();
            }
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_HOVER_EXIT) {
            hasLastHoverPosition = false;
            lastInput = "Mouse salió del área de la aplicación";
            invalidate();
            return true;
        }

        return handleMouseButtonsAndWheel(event);
    }

    private boolean handleMouseButtonsAndWheel(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_SCROLL) {
            float wheel = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            NativeInput.addMouseWheel(wheel);
            mouseEvents++;
            lastInput = "Rueda del mouse: " + wheel;
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_BUTTON_PRESS
                || action == MotionEvent.ACTION_BUTTON_RELEASE) {
            int buttonId = mapButton(event.getActionButton());
            if (buttonId != 0) {
                boolean down = action == MotionEvent.ACTION_BUTTON_PRESS;
                NativeInput.setMouseButton(buttonId, down);
                mouseEvents++;
                lastInput = "Botón del mouse " + buttonId
                        + (down ? " pulsado" : " liberado");
            }
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP) {
            boolean down = action == MotionEvent.ACTION_DOWN;
            NativeInput.setMouseButton(MOUSE_LEFT, down);
            mouseEvents++;
            lastInput = "Botón izquierdo " + (down ? "pulsado" : "liberado");
            invalidate();
            return true;
        }
        return false;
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
        if (Float.isNaN(dx) || Float.isInfinite(dx)
                || Float.isNaN(dy) || Float.isInfinite(dy)) {
            return;
        }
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
        if (hasCapture) {
            mouseCaptureRequested = true;
            hasLastHoverPosition = false;
            captureStatus = "ACTIVA: Android concedió la captura";
            lastInput = "Captura del mouse ACTIVA";
        } else {
            mouseCaptureRequested = false;
            captureStatus = "NO ACTIVA: Android no concedió la captura";
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(18, 22, 29));
        float density = getResources().getDisplayMetrics().density;
        float left = 24.0f * density;
        float y = 48.0f * density;

        paint.setColor(Color.WHITE);
        paint.setTextSize(24.0f * density);
        paint.setFakeBoldText(true);
        canvas.drawText("SA: PC CONTROL", left, y, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(14.0f * density);
        y += 32.0f * density;
        canvas.drawText("Diagnóstico de entrada Android · 0.3.1", left, y, paint);
        y += 30.0f * density;
        canvas.drawText("Biblioteca nativa: "
                + (NativeInput.isAvailable() ? "cargada" : "NO disponible"), left, y, paint);
        y += 27.0f * density;
        canvas.drawText("Captura: " + captureStatus, left, y, paint);
        y += 27.0f * density;
        canvas.drawText("Última entrada: " + lastInput, left, y, paint);
        y += 27.0f * density;
        canvas.drawText("Movimiento X: " + lastDeltaX + "  Y: " + lastDeltaY, left, y, paint);
        y += 27.0f * density;
        canvas.drawText("Eventos teclado: " + keyEvents + "  Eventos mouse: " + mouseEvents,
                left, y, paint);
        y += 27.0f * density;
        canvas.drawText("Mouse source: 0x" + Integer.toHexString(lastSource)
                + "  device: " + lastDeviceId, left, y, paint);
        y += 36.0f * density;
        paint.setColor(Color.rgb(255, 205, 100));
        canvas.drawText("Esta versión prueba el mouse; todavía no controla GTA.",
                left, y, paint);
    }
}
