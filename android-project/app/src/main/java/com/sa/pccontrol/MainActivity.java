package com.sa.pccontrol;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

public final class MainActivity extends Activity {
    private InputSurface inputSurface;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        inputSurface = new InputSurface(this);
        setContentView(inputSurface);
        inputSurface.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (inputSurface == null) {
            return;
        }
        if (hasFocus) {
            inputSurface.post(() -> {
                inputSurface.requestFocus();
                inputSurface.requestMouseCaptureWhenReady();
            });
        } else {
            NativeInput.releaseAll();
        }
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

    @Override
    protected void onPause() {
        NativeInput.releaseAll();
        if (inputSurface != null && inputSurface.hasPointerCapture()) {
            inputSurface.releasePointerCapture();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        NativeInput.releaseAll();
        super.onDestroy();
    }
}
