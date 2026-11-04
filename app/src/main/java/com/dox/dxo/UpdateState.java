package com.dox.dxo;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 更新提示的本地状态。
 *
 * 原版点「忽略」不写任何标记（SplashActivity#O 只有 dismiss + 跳登录页），
 * 所以每次冷启动都会再弹一次。这个项目里改成「忽略过就记住这个版本」，
 * 同一个版本不再打扰，服务端下发更高版本时才会重新提示。
 */
final class UpdateState {

    private static final String FILE = "fuyunbox_update";
    /** 已经忽略过的服务端 versionCode，0 表示还没忽略过 */
    private static final String KEY_IGNORED_VERSION = "ignoredVersion";

    private UpdateState() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** 记录用户点了「忽略」的那个版本 */
    static void ignore(Context context, int version) {
        prefs(context).edit().putInt(KEY_IGNORED_VERSION, version).apply();
    }

    /** 这个版本是不是已经被忽略过 */
    static boolean isIgnored(Context context, int version) {
        return version > 0 && prefs(context).getInt(KEY_IGNORED_VERSION, 0) == version;
    }
}
