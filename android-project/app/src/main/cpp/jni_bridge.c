#include <jni.h>
#include "sa_control.h"

JNIEXPORT jint JNICALL
Java_com_sa_pccontrol_NativeInput_nativeGetAbiVersion(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    return (jint)SAControl_GetAbiVersion();
}

JNIEXPORT void JNICALL
Java_com_sa_pccontrol_NativeInput_nativeReset(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    SAControl_Reset();
}

JNIEXPORT void JNICALL
Java_com_sa_pccontrol_NativeInput_nativeReleaseAll(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    SAControl_ReleaseAll();
}

JNIEXPORT jint JNICALL
Java_com_sa_pccontrol_NativeInput_nativeSetKey(JNIEnv *env, jclass clazz,
                                               jint key_code, jboolean is_down) {
    (void)env;
    (void)clazz;
    if (key_code < 0) return (jint)-2;
    return (jint)SAControl_SetKey((sac_u32)key_code,
                                  is_down == JNI_TRUE ? 1 : 0);
}

JNIEXPORT jint JNICALL
Java_com_sa_pccontrol_NativeInput_nativeSetMouseButton(JNIEnv *env, jclass clazz,
                                                       jint button_id,
                                                       jboolean is_down) {
    (void)env;
    (void)clazz;
    if (button_id < 0) return (jint)-2;
    return (jint)SAControl_SetMouseButton((sac_u32)button_id,
                                          is_down == JNI_TRUE ? 1 : 0);
}

JNIEXPORT void JNICALL
Java_com_sa_pccontrol_NativeInput_nativeAddMouseDelta(JNIEnv *env, jclass clazz,
                                                      jfloat dx, jfloat dy) {
    (void)env;
    (void)clazz;
    SAControl_AddMouseDelta((sac_f32)dx, (sac_f32)dy);
}

JNIEXPORT void JNICALL
Java_com_sa_pccontrol_NativeInput_nativeAddMouseWheel(JNIEnv *env, jclass clazz,
                                                      jfloat wheel) {
    (void)env;
    (void)clazz;
    SAControl_AddMouseWheel((sac_f32)wheel);
}
