package com.sa.pccontrol;

import android.content.Context;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;

/**
 * Transparent hardware-input overlay. Finger input is allowed to reach the WebView below.
 * Only physical mouse events are forwarded to the JNI state module.
 */
final class InputSurface extends View {
    private static final int MOUSE_LEFT = 1;
    private static final int MOUSE_RIGHT = 2;
    private static final int MOUSE_MIDDLE = 3;
    private static final int MOUSE_BACK = 4;
    private static final int MOUSE_FORWARD = 5;

    InputSurface(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(false);
        setLongClickable(false);
        setWillNotDraw(true);
        setBackgroundColor(0x00000000);
    }

    void requestMouseCaptureWhenReady() {
        if (hasWindowFocus() && hasFocus() && !hasPointerCapture()) requestPointerCapture();
    }

    @Override
    public boolean onCapturedPointerEvent(MotionEvent event) {
        return handleMouseEvent(event, true);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        return handleMouseEvent(event, hasPointerCapture()) || super.onGenericMotionEvent(event);
    }

    private boolean handleMouseEvent(MotionEvent event, boolean captured) {
        if (!isPhysicalMouseEvent(event)) return false;
        int action = event.getActionMasked();

        if (action == MotionEvent.ACTION_MOVE && captured) {
            for (int i = 0; i < event.getHistorySize(); i++) {
                NativeInput.addMouseDelta(
                    event.getHistoricalAxisValue(MotionEvent.AXIS_RELATIVE_X, i),
                    event.getHistoricalAxisValue(MotionEvent.AXIS_RELATIVE_Y, i)
                );
            }
            NativeInput.addMouseDelta(
                event.getAxisValue(MotionEvent.AXIS_RELATIVE_X),
                event.getAxisValue(MotionEvent.AXIS_RELATIVE_Y)
            );
            return true;
        }

        if (action == MotionEvent.ACTION_SCROLL) {
            NativeInput.addMouseWheel(event.getAxisValue(MotionEvent.AXIS_VSCROLL));
            return true;
        }

        if (action == MotionEvent.ACTION_BUTTON_PRESS || action == MotionEvent.ACTION_BUTTON_RELEASE) {
            int buttonId = mapButton(event.getActionButton());
            if (buttonId != 0) NativeInput.setMouseButton(buttonId, action == MotionEvent.ACTION_BUTTON_PRESS);
            return true;
        }

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP) {
            NativeInput.setMouseButton(MOUSE_LEFT, action == MotionEvent.ACTION_DOWN);
            return true;
        }
        return true;
    }

    private static boolean isPhysicalMouseEvent(MotionEvent event) {
        if (!event.isFromSource(InputDevice.SOURCE_MOUSE)) return false;
        InputDevice device = InputDevice.getDevice(event.getDeviceId());
        return device != null && !device.isVirtual() &&
            (device.getSources() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE;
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
    public boolean onTouchEvent(MotionEvent event) {
        // Keep touch events out of JNI and let the parent dispatch them to the WebView.
        return false;
    }

    @Override
    public void onPointerCaptureChange(boolean hasCapture) {
        super.onPointerCaptureChange(hasCapture);
    }
}
