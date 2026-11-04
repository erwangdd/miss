package com.dox.dxo;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 「通知设置」里保存的配置。
 *
 * 对应原版：
 *   声音开关 / 震动开关 / 声音类型 → 存在 Lcom/xiao/jun/bean/sys/SysConfig（数据库）
 *   声音播放次数 → SharedPreferences 键 soundPromptNumber
 *   震动频率次数 → SharedPreferences 键 vibratePromptNumber
 *   音量类型     → SharedPreferences 键 soundVolumeType，
 *                  值 play_ring_type（来电音量）/ play_media_type（媒体音量）
 *
 * 本项目没有数据库，SysConfig 那三项也一起放进 SharedPreferences，键名保持原样。
 */
public final class SysNotifyConfigStore {

    private static final String FILE = "sys_config";

    /** 原版 Lbi/l0 的静态字段 f / g / h，解密后就是下面这三个字符串。 */
    private static final String KEY_VOLUME_TYPE = "soundVolumeType";
    private static final String VALUE_RING = "play_ring_type";
    private static final String VALUE_MEDIA = "play_media_type";

    /** 原版 SysConfig 的三个字段。 */
    private static final String KEY_ENABLE_SOUND = "enableSound";
    private static final String KEY_ENABLE_VIBRATE = "enableVibrate";
    private static final String KEY_SOUND_TYPE = "soundType";
    /** 原版 SharedPreferences 里的两个次数。 */
    private static final String KEY_SOUND_PROMPT_NUMBER = "soundPromptNumber";
    private static final String KEY_VIBRATE_PROMPT_NUMBER = "vibratePromptNumber";

    private SysNotifyConfigStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** 对应原版 SysConfig#isEnableSound()，构造函数里默认 true。 */
    public static boolean isEnableSound(Context context) {
        return prefs(context).getBoolean(KEY_ENABLE_SOUND, true);
    }

    public static void setEnableSound(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLE_SOUND, enabled).apply();
    }

    /** 对应原版 SysConfig#isEnableVibrate()，构造函数里默认 true。 */
    public static boolean isEnableVibrate(Context context) {
        return prefs(context).getBoolean(KEY_ENABLE_VIBRATE, true);
    }

    public static void setEnableVibrate(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLE_VIBRATE, enabled).apply();
    }

    /** 对应原版 SysConfig#getSoundType()：存的是 i4.f 的 index（0~4），默认 0。 */
    public static int getSoundTypeIndex(Context context) {
        return prefs(context).getInt(KEY_SOUND_TYPE, 0);
    }

    public static void setSoundTypeIndex(Context context, int index) {
        prefs(context).edit().putInt(KEY_SOUND_TYPE, index).apply();
    }

    /**
     * 对应原版 Ldh/a#<init> 里读 soundPromptNumber：
     * 取字符串、parseInt，空了或解析失败就保持 1。
     */
    public static int getSoundPromptNumber(Context context) {
        return parseIntOrOne(prefs(context).getString(KEY_SOUND_PROMPT_NUMBER, ""));
    }

    public static void setSoundPromptNumber(Context context, int number) {
        prefs(context).edit().putString(KEY_SOUND_PROMPT_NUMBER, String.valueOf(number)).apply();
    }

    public static int getVibratePromptNumber(Context context) {
        return parseIntOrOne(prefs(context).getString(KEY_VIBRATE_PROMPT_NUMBER, ""));
    }

    public static void setVibratePromptNumber(Context context, int number) {
        prefs(context).edit().putString(KEY_VIBRATE_PROMPT_NUMBER, String.valueOf(number)).apply();
    }

    /** 对应原版 Lbi/l0#s(Context)：soundVolumeType 等于 play_ring_type 就是「来电音量」。 */
    public static boolean isRingVolume(Context context) {
        String value = prefs(context).getString(KEY_VOLUME_TYPE, "");
        return VALUE_RING.equalsIgnoreCase(value == null ? "" : value);
    }

    /** 对应原版 Ldh/a#A() 保存时写 soundVolumeType 的那一段。 */
    public static void setRingVolume(Context context, boolean ring) {
        prefs(context).edit()
                .putString(KEY_VOLUME_TYPE, ring ? VALUE_RING : VALUE_MEDIA)
                .apply();
    }

    private static int parseIntOrOne(String value) {
        if (value == null || value.isEmpty()) {
            return 1;
        }
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return 1;
        }
    }
}
