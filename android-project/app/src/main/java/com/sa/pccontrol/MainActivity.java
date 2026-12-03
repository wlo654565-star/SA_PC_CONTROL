package com.sa.pccontrol;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

public final class MainActivity extends Activity implements InputManager.InputDeviceListener {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private InputSurface inputSurface;
    private InputManager inputManager;
    private boolean inputListenerRegistered;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        inputManager = (InputManager) getSystemService(INPUT_SERVICE);
        inputSurface = new InputSurface(this);
        setContentView(inputSurface);
        inputSurface.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        inputSurface.noteLifecycleEvent("Activity.onCreate");
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerInputDeviceListener();
        refreshInputDevices("onResume");
        if (inputSurface != null) {
            inputSurface.noteLifecycleEvent("Activity.onResume");
            inputSurface.post(inputSurface::requestFocus);
        }
    }

    @Override
    protected void onPause() {
        unregisterInputDeviceListener();
        NativeInput.releaseAll();
        if (inputSurface != null) {
            inputSurface.noteLifecycleEvent("Activity.onPause");
            if (inputSurface.hasPointerCapture()) {
                inputSurface.releasePointerCapture();
            }
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        unregisterInputDeviceListener();
        NativeInput.releaseAll();
        if (inputSurface != null) {
            inputSurface.noteLifecycleEvent("Activity.onDestroy");
        }
        super.onDestroy();
    }

    private void registerInputDeviceListener() {
        if (inputManager != null && !inputListenerRegistered) {
            inputManager.registerInputDeviceListener(this, mainHandler);
            inputListenerRegistered = true;
        }
    }

    private void unregisterInputDeviceListener() {
        if (inputManager != null && inputListenerRegistered) {
            inputManager.unregisterInputDeviceListener(this);
            inputListenerRegistered = false;
        }
    }

    private void refreshInputDevices(String reason) {
        if (inputManager == null || inputSurface == null) {
            return;
        }
        int[] deviceIds = inputManager.getInputDeviceIds();
        StringBuilder summary = new StringBuilder();
        summary.append("InputManager devices=").append(deviceIds.length)
                .append(" (").append(reason).append(")");
        for (int deviceId : deviceIds) {
            InputDevice device = inputManager.getInputDevice(deviceId);
            if (device == null) {
                summary.append("\n#").append(deviceId).append(": NULL");
                continue;
            }
            int sources = device.getSources();
            boolean mouse = (sources & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE
                    || (sources & InputDevice.SOURCE_MOUSE_RELATIVE)
                    == InputDevice.SOURCE_MOUSE_RELATIVE;
            boolean keyboard = (sources & InputDevice.SOURCE_KEYBOARD)
                    == InputDevice.SOURCE_KEYBOARD;
            summary.append("\n#").append(device.getId()).append(' ')
                    .append(device.getName())
                    .append(" src=0x").append(Integer.toHexString(sources))
                    .append(mouse ? " [MOUSE]" : "")
                    .append(keyboard ? " [KEYBOARD]" : "")
                    .append(" virtual=").append(device.isVirtual());
        }
        inputSurface.updateDeviceInventory(summary.toString());
    }

    @Override
    public void onInputDeviceAdded(int deviceId) {
        InputDevice device = inputManager != null
                ? inputManager.getInputDevice(deviceId) : null;
        inputSurface.noteDeviceEvent("DEVICE_ADDED", deviceId,
                device != null ? device.getName() : "device unavailable");
        refreshInputDevices("device added");
    }

    @Override
    public void onInputDeviceChanged(int deviceId) {
        InputDevice device = inputManager != null
                ? inputManager.getInputDevice(deviceId) : null;
        inputSurface.noteDeviceEvent("DEVICE_CHANGED", deviceId,
                device != null ? device.getName() : "device unavailable");
        refreshInputDevices("device changed");
    }

    @Override
    public void onInputDeviceRemoved(int deviceId) {
        inputSurface.noteDeviceEvent("DEVICE_REMOVED", deviceId,
                "Android reportó desconexión del dispositivo");
        refreshInputDevices("device removed");
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (inputSurface != null) {
            inputSurface.noteLifecycleEvent("WindowFocus=" + hasFocus);
            if (hasFocus) {
                inputSurface.post(inputSurface::requestFocus);
            } else {
                NativeInput.releaseAll();
            }
        }
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (inputSurface != null && inputSurface.handleActivityGenericMotionEvent(event)) {
            return true;
        }
        return super.dispatchGenericMotionEvent(event);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (inputSurface != null) {
            inputSurface.observeActivityTouchEvent(event);
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (isReservedSystemKey(event.getKeyCode()) || !isPhysicalKeyboardEvent(event)) {
            return super.dispatchKeyEvent(event);
        }
        if (event.getKeyCode() < 0 || event.getKeyCode() >= 512) {
            return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            NativeInput.setKey(event.getKeyCode(), true);
            if (inputSurface != null) {
                inputSurface.noteKeyboardEvent(event.getKeyCode(), true);
            }
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            NativeInput.setKey(event.getKeyCode(), false);
            if (inputSurface != null) {
                inputSurface.noteKeyboardEvent(event.getKeyCode(), false);
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private static boolean isPhysicalKeyboardEvent(KeyEvent event) {
        if (!event.isFromSource(InputDevice.SOURCE_KEYBOARD)) {
            return false;
        }
        InputDevice device = InputDevice.getDevice(event.getDeviceId());
        return device != null && !device.isVirtual()
                && (device.getSources() & InputDevice.SOURCE_KEYBOARD)
                == InputDevice.SOURCE_KEYBOARD;
    }

    private static boolean isReservedSystemKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_BACK
                || keyCode == KeyEvent.KEYCODE_HOME
                || keyCode == KeyEvent.KEYCODE_POWER
                || keyCode == KeyEvent.KEYCODE_VOLUME_UP
                || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                || keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
                || keyCode == KeyEvent.KEYCODE_CALL
                || keyCode == KeyEvent.KEYCODE_ENDCALL;
    }
}
