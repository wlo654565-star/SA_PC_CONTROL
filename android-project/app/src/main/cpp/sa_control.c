#include "sa_control.h"

/* Keep this module freestanding: no libc or Android-private imports. */
static volatile sac_u32 g_lock = 0u;
static SAControlState g_state = {
    sizeof(SAControlState), SAC_ABI_VERSION,
    {0u, 0u, 0u, 0u, 0u, 0u, 0u, 0u},
    0u, 0u, 0.0f, 0.0f, 0.0f
};

static void state_lock(void) {
#if defined(__aarch64__)
    sac_u32 loaded;
    sac_u32 failed;
    const sac_u32 one = 1u;
    do {
        __asm__ __volatile__(
            "1: ldaxr %w0, [%2]\n"
            "cbnz %w0, 1b\n"
            "stxr %w1, %w3, [%2]\n"
            "cbnz %w1, 1b\n"
            : "=&r"(loaded), "=&r"(failed)
            : "r"(&g_lock), "r"(one)
            : "memory");
    } while (failed != 0u);
#else
    while (__atomic_exchange_n(&g_lock, 1u, __ATOMIC_ACQUIRE) != 0u) {
        /* Very short critical sections; no callbacks or system calls here. */
    }
#endif
}

static void state_unlock(void) {
#if defined(__aarch64__)
    const sac_u32 zero = 0u;
    __asm__ __volatile__("stlr %w1, [%0]" :: "r"(&g_lock), "r"(zero) : "memory");
#else
    __atomic_store_n(&g_lock, 0u, __ATOMIC_RELEASE);
#endif
}

static sac_f32 clamp_delta(sac_f32 value) {
    /* Reject NaN so one malformed input cannot poison accumulated deltas. */
    if (value != value) return 0.0f;
    if (value > 32768.0f) return 32768.0f;
    if (value < -32768.0f) return -32768.0f;
    return value;
}

static sac_u32 button_mask(sac_u32 button_id) {
    if (button_id < SAC_MOUSE_LEFT || button_id > SAC_MOUSE_FORWARD) return 0u;
    return 1u << (button_id - 1u);
}

SAC_EXPORT sac_u32 SAControl_GetAbiVersion(void) {
    return SAC_ABI_VERSION;
}

SAC_EXPORT sac_u32 SAControl_GetStateSize(void) {
    return (sac_u32)sizeof(SAControlState);
}

SAC_EXPORT void SAControl_Reset(void) {
    state_lock();
    g_state.struct_size = (sac_u32)sizeof(SAControlState);
    g_state.abi_version = SAC_ABI_VERSION;
    for (sac_u32 i = 0u; i < 8u; ++i) g_state.key_down[i] = 0u;
    g_state.mouse_buttons = 0u;
    g_state.mouse_dx = 0.0f;
    g_state.mouse_dy = 0.0f;
    g_state.wheel_y = 0.0f;
    ++g_state.sequence;
    state_unlock();
}

SAC_EXPORT void SAControl_ReleaseAll(void) {
    state_lock();
    for (sac_u32 i = 0u; i < 8u; ++i) g_state.key_down[i] = 0u;
    g_state.mouse_buttons = 0u;
    g_state.mouse_dx = 0.0f;
    g_state.mouse_dy = 0.0f;
    g_state.wheel_y = 0.0f;
    ++g_state.sequence;
    state_unlock();
}

SAC_EXPORT sac_i32 SAControl_SetKey(sac_u32 android_key_code, sac_i32 is_down) {
    if (android_key_code >= SAC_KEY_LIMIT) return -2;
    const sac_u32 word = android_key_code >> 6;
    const sac_u32 bit = android_key_code & 63u;
    const sac_u64 mask = ((sac_u64)1u) << bit;
    state_lock();
    if (is_down) g_state.key_down[word] |= mask;
    else g_state.key_down[word] &= ~mask;
    ++g_state.sequence;
    state_unlock();
    return 0;
}

SAC_EXPORT sac_i32 SAControl_SetMouseButton(sac_u32 button_id, sac_i32 is_down) {
    const sac_u32 mask = button_mask(button_id);
    if (mask == 0u) return -2;
    state_lock();
    if (is_down) g_state.mouse_buttons |= mask;
    else g_state.mouse_buttons &= ~mask;
    ++g_state.sequence;
    state_unlock();
    return 0;
}

SAC_EXPORT void SAControl_AddMouseDelta(sac_f32 delta_x, sac_f32 delta_y) {
    state_lock();
    g_state.mouse_dx = clamp_delta(g_state.mouse_dx + delta_x);
    g_state.mouse_dy = clamp_delta(g_state.mouse_dy + delta_y);
    ++g_state.sequence;
    state_unlock();
}

SAC_EXPORT void SAControl_AddMouseWheel(sac_f32 vertical_delta) {
    state_lock();
    g_state.wheel_y = clamp_delta(g_state.wheel_y + vertical_delta);
    ++g_state.sequence;
    state_unlock();
}

SAC_EXPORT sac_i32 SAControl_ReadState(SAControlState *out_state,
                                       sac_u32 out_state_size,
                                       sac_i32 consume_relative) {
    if (out_state == (SAControlState *)0) return -1;
    if (out_state_size < (sac_u32)sizeof(SAControlState)) return -2;
    state_lock();
    *out_state = g_state;
    if (consume_relative) {
        g_state.mouse_dx = 0.0f;
        g_state.mouse_dy = 0.0f;
        g_state.wheel_y = 0.0f;
    }
    state_unlock();
    return 0;
}
