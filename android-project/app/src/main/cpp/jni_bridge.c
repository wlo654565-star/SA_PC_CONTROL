#include <jni.h>
#include "sa_control.h"

/*
 * JNI adapter for the Java package com.sa.pccontrol.NativeInput.
 * This is the only Java/native boundary. It forwards keyboard and mouse
 * input to the tested C state module; there are deliberately no touch APIs.
 */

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
                                               jint android_key_code,
                                               jboolean is_down) {
    (void)env;
    (void)clazz;
    if (android_key_code < 0) return (jint)-2;
    return (jint)SAControl_SetKey((sac_u32)android_key_code,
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
                                                      jfloat delta_x,
                                                      jfloat delta_y) {
    (void)env;
    (void)clazz;
    SAControl_AddMouseDelta((sac_f32)delta_x, (sac_f32)delta_y);
}

JNIEXPORT void JNICALL
Java_com_sa_pccontrol_NativeInput_nativeAddMouseWheel(JNIEnv *env, jclass clazz,
                                                      jfloat vertical_delta) {
    (void)env;
    (void)clazz;
    SAControl_AddMouseWheel((sac_f32)vertical_delta);
}

JNIEXPORT jint JNICALL
Java_com_sa_pccontrol_NativeInput_nativeReadState(JNIEnv *env, jclass clazz,
                                                  jlongArray key_words,
                                                  jintArray mouse_values,
                                                  jfloatArray relative_values,
                                                  jboolean consume_relative) {
    (void)clazz;
    if (env == NULL || key_words == NULL || mouse_values == NULL ||
        relative_values == NULL) {
        return (jint)-1;
    }
    if ((*env)->GetArrayLength(env, key_words) < 8 ||
        (*env)->GetArrayLength(env, mouse_values) < 2 ||
        (*env)->GetArrayLength(env, relative_values) < 3) {
        return (jint)-2;
    }

    SAControlState state;
    const sac_i32 result = SAControl_ReadState(
        &state, (sac_u32)sizeof(state),
        consume_relative == JNI_TRUE ? 1 : 0);
    if (result != 0) return (jint)result;

    jlong words[8];
    jint mouse[2];
    jfloat relative[3];
    for (sac_u32 i = 0; i < 8; ++i) words[i] = (jlong)state.key_down[i];
    mouse[0] = (jint)state.mouse_buttons;
    mouse[1] = (jint)state.sequence;
    relative[0] = (jfloat)state.mouse_dx;
    relative[1] = (jfloat)state.mouse_dy;
    relative[2] = (jfloat)state.wheel_y;

    (*env)->SetLongArrayRegion(env, key_words, 0, 8, words);
    (*env)->SetIntArrayRegion(env, mouse_values, 0, 2, mouse);
    (*env)->SetFloatArrayRegion(env, relative_values, 0, 3, relative);
    if ((*env)->ExceptionCheck(env)) return (jint)-3;
    return (jint)0;
}
