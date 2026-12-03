package com.sa.pccontrol;

final class NativeInput {
    private static final boolean AVAILABLE;

    static {
        boolean loaded = false;
        try {
            System.loadLibrary("SAControl");
            loaded = nativeGetAbiVersion() == 1;
            if (loaded) {
                nativeReset();
            }
        } catch (UnsatisfiedLinkError | SecurityException error) {
            loaded = false;
        }
        AVAILABLE = loaded;
    }

    private NativeInput() {
    }

    static boolean isAvailable() {
        return AVAILABLE;
    }

    static void releaseAll() {
        if (AVAILABLE) {
            nativeReleaseAll();
        }
    }

    static int setKey(int androidKeyCode, boolean isDown) {
        return AVAILABLE ? nativeSetKey(androidKeyCode, isDown) : -99;
    }

    static int setMouseButton(int buttonId, boolean isDown) {
        return AVAILABLE ? nativeSetMouseButton(buttonId, isDown) : -99;
    }

    static void addMouseDelta(float deltaX, float deltaY) {
        if (AVAILABLE) {
            nativeAddMouseDelta(deltaX, deltaY);
        }
    }

    static void addMouseWheel(float delta) {
        if (AVAILABLE) {
            nativeAddMouseWheel(delta);
        }
    }

    private static native int nativeGetAbiVersion();
    private static native void nativeReset();
    private static native void nativeReleaseAll();
    private static native int nativeSetKey(int androidKeyCode, boolean isDown);
    private static native int nativeSetMouseButton(int buttonId, boolean isDown);
    private static native void nativeAddMouseDelta(float deltaX, float deltaY);
    private static native void nativeAddMouseWheel(float verticalDelta);
}
