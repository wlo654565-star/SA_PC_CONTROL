#ifndef SA_CONTROL_H
#define SA_CONTROL_H

/*
 * SA: PC CONTROL - small native input-state module.
 * This API accepts keyboard and mouse events supplied by an Android app layer.
 * It deliberately contains no touchscreen event API.
 */

#ifdef __cplusplus
extern "C" {
#endif

#if defined(__GNUC__)
#define SAC_EXPORT __attribute__((visibility("default")))
#else
#define SAC_EXPORT
#endif

typedef unsigned int sac_u32;
typedef unsigned long long sac_u64;
typedef int sac_i32;
typedef float sac_f32;

#define SAC_ABI_VERSION 1u
#define SAC_KEY_LIMIT 512u

/* Button IDs accepted by SAControl_SetMouseButton. */
#define SAC_MOUSE_LEFT    1u
#define SAC_MOUSE_RIGHT   2u
#define SAC_MOUSE_MIDDLE  3u
#define SAC_MOUSE_BACK    4u
#define SAC_MOUSE_FORWARD 5u

/*
 * Caller allocates this structure and passes sizeof(SAControlState) to
 * SAControl_ReadState. Key states are a 512-bit bitmap indexed by Android
 * KeyEvent keyCode. Relative mouse movement and wheel values are accumulated
 * until read with consume_relative != 0.
 */
typedef struct SAControlState {
    sac_u32 struct_size;
    sac_u32 abi_version;
    sac_u64 key_down[8];
    sac_u32 mouse_buttons;
    sac_u32 sequence;
    sac_f32 mouse_dx;
    sac_f32 mouse_dy;
    sac_f32 wheel_y;
} SAControlState;

SAC_EXPORT sac_u32 SAControl_GetAbiVersion(void);
SAC_EXPORT sac_u32 SAControl_GetStateSize(void);
SAC_EXPORT void SAControl_Reset(void);
SAC_EXPORT void SAControl_ReleaseAll(void);
SAC_EXPORT sac_i32 SAControl_SetKey(sac_u32 android_key_code, sac_i32 is_down);
SAC_EXPORT sac_i32 SAControl_SetMouseButton(sac_u32 button_id, sac_i32 is_down);
SAC_EXPORT void SAControl_AddMouseDelta(sac_f32 delta_x, sac_f32 delta_y);
SAC_EXPORT void SAControl_AddMouseWheel(sac_f32 vertical_delta);
SAC_EXPORT sac_i32 SAControl_ReadState(SAControlState *out_state,
                                       sac_u32 out_state_size,
                                       sac_i32 consume_relative);

#ifdef __cplusplus
}
#endif
#endif
