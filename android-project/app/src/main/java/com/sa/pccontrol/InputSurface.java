package com.sa.pccontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayDeque;
import java.util.Locale;

final class InputSurface extends View {
    private static final int MOUSE_LEFT = 1;
    private static final int MOUSE_RIGHT = 2;
    private static final int MOUSE_MIDDLE = 3;
    private static final int MOUSE_BACK = 4;
    private static final int MOUSE_FORWARD = 5;
    private static final int MAX_LOG_LINES = 7;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ArrayDeque<String> logLines = new ArrayDeque<>();
    private boolean pointerCaptured;
    private boolean mouseCaptureRequested;
    private boolean hasLastHoverPosition;
    private boolean hasLastAbsolutePosition;
    private long lastCaptureRequestMs;
    private float lastHoverX;
    private float lastHoverY;
    private float lastAbsoluteX;
    private float lastAbsoluteY;
    private float lastDeltaX;
    private float lastDeltaY;
    private float lastRelativeAxisX;
    private float lastRelativeAxisY;
    private int lastSource;
    private int lastAction = -1;
    private int lastDeviceId = -1;
    private int genericEventCount;
    private int mouseEventCount;
    private int relativeSourceCount;
    private int capturedEventCount;
    private int mouseTouchEventCount;
    private String captureStatus = "Esperando mouse USB";
    private String lastInput = "Conectá el mouse por OTG";
    private String deviceInventory = "Inventario: esperando InputManager";
    private String lifecycleStatus = "Activity creada";
    private long keyEvents;

    InputSurface(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setKeepScreenOn(true);
        appendLog("InputSurface creada");
    }

    void requestMouseCaptureWhenReady() {
        captureStatus = hasPointerCapture()
                ? "CAPTURA ACTIVA"
                : "Esperando primer evento del mouse";
        pointerCaptured = hasPointerCapture();
        invalidate();
    }

    void noteKeyboardEvent(int keyCode, boolean down) {
        keyEvents++;
        lastInput = "Tecla Android " + keyCode + (down ? " DOWN" : " UP");
        appendLog(lastInput);
    }

    void noteLifecycleEvent(String event) {
        lifecycleStatus = event;
        appendLog(event);
    }

    void updateDeviceInventory(String inventory) {
        deviceInventory = inventory == null ? "Inventario no disponible" : inventory;
        appendLog(deviceInventory.replace('\n', ' '));
    }

    void noteDeviceEvent(String event, int deviceId, String detail) {
        appendLog(event + " id=" + deviceId + " " + detail);
        lastInput = event + " id=" + deviceId;
        invalidate();
    }

    boolean handleActivityGenericMotionEvent(MotionEvent event) {
        if (!isMouseMotionSource(event)) {
            return false;
        }
        genericEventCount++;
        mouseEventCount++;
        recordEventMetadata(event);
        appendLog("ACTIVITY " + describeEvent(event));

        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_HOVER_ENTER) {
            establishAbsolutePosition(event);
            lastInput = "HOVER_ENTER recibido por Activity";
            requestCaptureAfterMouseActivity();
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_HOVER_MOVE) {
            handleAbsoluteMouseMovement(event, "HOVER_MOVE");
            requestCaptureAfterMouseActivity();
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_HOVER_EXIT) {
            hasLastHoverPosition = false;
            hasLastAbsolutePosition = false;
            lastInput = "HOVER_EXIT recibido por Activity";
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_MOVE) {
            handleMoveEvent(event, false);
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_SCROLL) {
            float vertical = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            float horizontal = event.getAxisValue(MotionEvent.AXIS_HSCROLL);
            NativeInput.addMouseWheel(vertical);
            lastInput = "SCROLL V=" + vertical + " H=" + horizontal;
            appendLog(lastInput);
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_BUTTON_PRESS
                || action == MotionEvent.ACTION_BUTTON_RELEASE) {
            handleActionButton(event);
            invalidate();
            return true;
        }

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP) {
            handlePrimaryButton(event);
            invalidate();
            return true;
        }

        lastInput = "Evento mouse no mapeado: " + actionName(action);
        invalidate();
        return true;
    }

    void observeActivityTouchEvent(MotionEvent event) {
        if (!isMouseMotionSource(event)) {
            return;
        }
        mouseTouchEventCount++;
        recordEventMetadata(event);
        appendLog("ACTIVITY_TOUCH " + describeEvent(event));
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            NativeInput.setMouseButton(MOUSE_LEFT, true);
            lastInput = "Mouse ACTION_DOWN";
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            NativeInput.setMouseButton(MOUSE_LEFT, false);
            lastInput = "Mouse " + actionName(action);
        } else if (action == MotionEvent.ACTION_BUTTON_PRESS
                || action == MotionEvent.ACTION_BUTTON_RELEASE) {
            handleActionButton(event);
        }
        invalidate();
    }

    @Override
    public boolean onCapturedPointerEvent(MotionEvent event) {
        capturedEventCount++;
        mouseEventCount++;
        recordEventMetadata(event);
        appendLog("CAPTURED " + describeEvent(event));
        if (!isMouseMotionSource(event)) {
            lastInput = "Captured callback con source inesperado";
            invalidate();
            return true;
        }

        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            handleMoveEvent(event, true);
            lastInput = "Movimiento recibido por onCapturedPointerEvent";
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_SCROLL) {
            float wheel = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
            NativeInput.addMouseWheel(wheel);
            lastInput = "Rueda capturada: " + wheel;
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_BUTTON_PRESS
                || action == MotionEvent.ACTION_BUTTON_RELEASE) {
            handleActionButton(event);
            invalidate();
            return true;
        }
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP) {
            handlePrimaryButton(event);
            invalidate();
            return true;
        }
        lastInput = "Captured: " + actionName(action);
        invalidate();
        return true;
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        if (handleActivityGenericMotionEvent(event)) {
            return true;
        }
        return super.onGenericMotionEvent(event);
    }

    @Override
    public boolean onHoverEvent(MotionEvent event) {
        if (isMouseMotionSource(event)) {
            return handleActivityGenericMotionEvent(event);
        }
        return super.onHoverEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        observeActivityTouchEvent(event);
        return true;
    }

    @Override
    public void onPointerCaptureChange(boolean hasCapture) {
        super.onPointerCaptureChange(hasCapture);
        pointerCaptured = hasCapture;
        mouseCaptureRequested = false;
        hasLastHoverPosition = false;
        hasLastAbsolutePosition = false;
        captureStatus = hasCapture
                ? "ACTIVA: Android concedió pointer capture"
                : "INACTIVA: cursor normal / captura liberada";
        lastInput = hasCapture ? "Pointer capture concedido" : "Pointer capture no activo";
        appendLog("POINTER_CAPTURE=" + hasCapture);
        invalidate();
    }

    private void requestCaptureAfterMouseActivity() {
        long now = SystemClock.uptimeMillis();
        if (pointerCaptured || mouseCaptureRequested
                || android.os.Build.VERSION.SDK_INT < 26
                || !isAttachedToWindow() || !hasWindowFocus() || !hasFocus()
                || now - lastCaptureRequestMs < 1500L) {
            return;
        }
        mouseCaptureRequested = true;
        lastCaptureRequestMs = now;
        captureStatus = "Solicitud de pointer capture enviada";
        appendLog("requestPointerCapture() solicitado");
        requestPointerCapture();
        postDelayed(() -> {
            boolean active = hasPointerCapture();
            if (!active && mouseCaptureRequested) {
                mouseCaptureRequested = false;
                captureStatus = "Solicitud no concedida (timeout 900 ms)";
                appendLog("TIMEOUT: hasPointerCapture=false");
                invalidate();
            }
        }, 900L);
        invalidate();
    }

    private static boolean isMouseMotionSource(MotionEvent event) {
        int source = event.getSource();
        boolean absoluteMouse =
                (source & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE;
        boolean relativeMouse =
                (source & InputDevice.SOURCE_MOUSE_RELATIVE)
                        == InputDevice.SOURCE_MOUSE_RELATIVE;
        return absoluteMouse || relativeMouse;
    }

    private boolean isRelativeMouseSource(MotionEvent event) {
        return (event.getSource() & InputDevice.SOURCE_MOUSE_RELATIVE)
                == InputDevice.SOURCE_MOUSE_RELATIVE;
    }

    private void handleMoveEvent(MotionEvent event, boolean capturedCallback) {
        if (isRelativeMouseSource(event) || capturedCallback || hasPointerCapture()) {
            processRelativeMotion(event);
            return;
        }
        handleAbsoluteMouseMovement(event, "ACTION_MOVE");
    }

    private void processRelativeMotion(MotionEvent event) {
        float totalX = 0.0f;
        float totalY = 0.0f;
        int historySize = event.getHistorySize();
        for (int history = 0; history < historySize; history++) {
            float[] sample = readRelativeAxes(event, history);
            totalX += sample[0];
            totalY += sample[1];
        }
        float[] current = readRelativeAxes(event, -1);
        totalX += current[0];
        totalY += current[1];
        if (totalX != 0.0f || totalY != 0.0f) {
            addRelativeSample(totalX, totalY);
        }
        lastInput = "RELATIVE_MOVE dx=" + totalX + " dy=" + totalY;
        lastRelativeAxisX = current[0];
        lastRelativeAxisY = current[1];
        relativeSourceCount++;
        appendLog(lastInput + " source=0x" + Integer.toHexString(event.getSource()));
    }

    private float[] readRelativeAxes(MotionEvent event, int historyPosition) {
        float x;
        float y;
        if (historyPosition >= 0) {
            x = event.getHistoricalAxisValue(
                    MotionEvent.AXIS_RELATIVE_X, 0, historyPosition);
            y = event.getHistoricalAxisValue(
                    MotionEvent.AXIS_RELATIVE_Y, 0, historyPosition);
            if (x == 0.0f && y == 0.0f) {
                x = event.getHistoricalX(0, historyPosition);
                y = event.getHistoricalY(0, historyPosition);
            }
        } else {
            x = event.getAxisValue(MotionEvent.AXIS_RELATIVE_X, 0);
            y = event.getAxisValue(MotionEvent.AXIS_RELATIVE_Y, 0);
            if (x == 0.0f && y == 0.0f) {
                x = event.getAxisValue(MotionEvent.AXIS_X, 0);
                y = event.getAxisValue(MotionEvent.AXIS_Y, 0);
            }
        }
        return new float[]{x, y};
    }

    private void handleAbsoluteMouseMovement(MotionEvent event, String label) {
        float x = event.getX(0);
        float y = event.getY(0);
        if (hasLastAbsolutePosition) {
            addRelativeSample(x - lastAbsoluteX, y - lastAbsoluteY);
        }
        lastAbsoluteX = x;
        lastAbsoluteY = y;
        lastHoverX = x;
        lastHoverY = y;
        hasLastAbsolutePosition = true;
        hasLastHoverPosition = true;
        lastInput = label + " abs=(" + x + "," + y + ")";
    }

    private void establishAbsolutePosition(MotionEvent event) {
        lastAbsoluteX = event.getX(0);
        lastAbsoluteY = event.getY(0);
        lastHoverX = lastAbsoluteX;
        lastHoverY = lastAbsoluteY;
        hasLastAbsolutePosition = true;
        hasLastHoverPosition = true;
    }

    private void handleActionButton(MotionEvent event) {
        int buttonId = mapButton(event.getActionButton());
        if (buttonId == 0) {
            lastInput = "Botón no reconocido: " + event.getActionButton();
            return;
        }
        boolean down = event.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS;
        NativeInput.setMouseButton(buttonId, down);
        lastInput = "Mouse button " + buttonId + (down ? " DOWN" : " UP");
        appendLog(lastInput);
    }

    private void handlePrimaryButton(MotionEvent event) {
        boolean down = event.getActionMasked() == MotionEvent.ACTION_DOWN;
        NativeInput.setMouseButton(MOUSE_LEFT, down);
        lastInput = "Primary mouse " + (down ? "DOWN" : "UP");
        appendLog(lastInput);
    }

    private void recordEventMetadata(MotionEvent event) {
        lastSource = event.getSource();
        lastAction = event.getActionMasked();
        lastDeviceId = event.getDeviceId();
    }

    private void addRelativeSample(float dx, float dy) {
        if (Float.isNaN(dx) || Float.isInfinite(dx)
                || Float.isNaN(dy) || Float.isInfinite(dy)) {
            appendLog("DELTA descartado: NaN/Infinity");
            return;
        }
        NativeInput.addMouseDelta(dx, dy);
        lastDeltaX = dx;
        lastDeltaY = dy;
    }

    private void appendLog(String line) {
        logLines.addLast(line);
        while (logLines.size() > MAX_LOG_LINES) {
            logLines.removeFirst();
        }
        invalidate();
    }

    private String describeEvent(MotionEvent event) {
        return "a=" + actionName(event.getActionMasked())
                + " src=0x" + Integer.toHexString(event.getSource())
                + " id=" + event.getDeviceId()
                + " x=" + format(event.getX(0))
                + " y=" + format(event.getY(0))
                + " rel=(" + format(event.getAxisValue(MotionEvent.AXIS_RELATIVE_X))
                + "," + format(event.getAxisValue(MotionEvent.AXIS_RELATIVE_Y)) + ")"
                + " buttons=0x" + Integer.toHexString(event.getButtonState());
    }

    private static String format(float value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static String actionName(int action) {
        switch (action) {
            case MotionEvent.ACTION_DOWN: return "DOWN";
            case MotionEvent.ACTION_UP: return "UP";
            case MotionEvent.ACTION_MOVE: return "MOVE";
            case MotionEvent.ACTION_CANCEL: return "CANCEL";
            case MotionEvent.ACTION_OUTSIDE: return "OUTSIDE";
            case MotionEvent.ACTION_HOVER_MOVE: return "HOVER_MOVE";
            case MotionEvent.ACTION_SCROLL: return "SCROLL";
            case MotionEvent.ACTION_HOVER_ENTER: return "HOVER_ENTER";
            case MotionEvent.ACTION_HOVER_EXIT: return "HOVER_EXIT";
            case MotionEvent.ACTION_BUTTON_PRESS: return "BUTTON_PRESS";
            case MotionEvent.ACTION_BUTTON_RELEASE: return "BUTTON_RELEASE";
            default: return "ACTION_" + action;
        }
    }

    private static int mapButton(int androidButton) {
        switch (androidButton) {
            case MotionEvent.BUTTON_PRIMARY: return MOUSE_LEFT;
            case MotionEvent.BUTTON_SECONDARY: return MOUSE_RIGHT;
            case MotionEvent.BUTTON_TERTIARY: return MOUSE_MIDDLE;
            case MotionEvent.BUTTON_BACK: return MOUSE_BACK;
            case MotionEvent.BUTTON_FORWARD: return MOUSE_FORWARD;
            default: return 0;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(17, 22, 30));
        float density = getResources().getDisplayMetrics().density;
        float left = 20.0f * density;
        float y = 33.0f * density;
        float line = 21.0f * density;

        paint.setColor(Color.WHITE);
        paint.setTextSize(21.0f * density);
        paint.setFakeBoldText(true);
        canvas.drawText("SA: PC CONTROL · INPUT AUDIT 0.4.0", left, y, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(12.0f * density);

        y += line * 1.4f;
        drawLine(canvas, "Native bridge: "
                + (NativeInput.isAvailable() ? "OK" : "NO DISPONIBLE"), left, y, density);
        y += line;
        drawLine(canvas, "Focus: " + lifecycleStatus, left, y, density);
        y += line;
        drawLine(canvas, "Pointer capture: " + captureStatus, left, y, density);
        y += line;
        drawLine(canvas, "Última entrada: " + lastInput, left, y, density);
        y += line;
        drawLine(canvas, "Eventos: generic=" + genericEventCount
                + " mouse=" + mouseEventCount + " captured=" + capturedEventCount
                + " relativeSource=" + relativeSourceCount
                + " mouseTouch=" + mouseTouchEventCount + " keyboard=" + keyEvents,
                left, y, density);
        y += line;
        drawLine(canvas, "Source=0x" + Integer.toHexString(lastSource)
                + " action=" + actionName(lastAction) + " deviceId=" + lastDeviceId,
                left, y, density);
        y += line;
        drawLine(canvas, "Delta: X=" + format(lastDeltaX) + " Y=" + format(lastDeltaY)
                + " axisRelative=(" + format(lastRelativeAxisX) + ","
                + format(lastRelativeAxisY) + ")", left, y, density);
        y += line * 1.2f;

        paint.setColor(Color.rgb(145, 205, 255));
        drawLine(canvas, "DISPOSITIVOS DETECTADOS", left, y, density);
        y += line;
        for (String inventoryLine : deviceInventory.split("\n")) {
            if (y > canvas.getHeight() - line * (MAX_LOG_LINES + 1)) {
                break;
            }
            drawLine(canvas, inventoryLine, left, y, density);
            y += line;
        }

        y += line * 0.5f;
        paint.setColor(Color.rgb(255, 210, 130));
        drawLine(canvas, "EVENTOS RECIENTES", left, y, density);
        y += line;
        paint.setColor(Color.LTGRAY);
        for (String logLine : logLines) {
            if (y > canvas.getHeight() - line) {
                break;
            }
            drawLine(canvas, logLine, left, y, density);
            y += line;
        }
    }

    private void drawLine(Canvas canvas, String text, float x, float y, float density) {
        float maxWidth = canvas.getWidth() - x * 2.0f;
        String output = text == null ? "" : text;
        while (paint.measureText(output) > maxWidth && output.length() > 8) {
            output = output.substring(0, output.length() - 4) + "...";
        }
        canvas.drawText(output, x, y, paint);
    }
}
