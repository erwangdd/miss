package com.dox.dxo;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 系统设置里的三个开关。
 *
 * 对应原版的 Lhh/b（SystemConfigViewModel）+ Lcom/xiao/jun/bean/sys/SysConfig：
 *   左右滑动切换页面   → SysConfig.userInputEnabled（键名 userInputEnabled）
 *   任务状态自动排序   → SysConfig.autoSortStateEnabled（键名 autoSortStateEnabled）
 *   开启批量极速启动   → 原版存的是 fastBatchStartup 这个键，值为 "open" / 空
 *
 * 原版把配置写进数据库；这里项目没有数据库，改用 SharedPreferences 保存，
 * 键名保持和原版一致，方便以后对照。
 */
public final class SysConfigStore {

    private static final String FILE = "sys_config";
    private static final String KEY_USER_INPUT = "userInputEnabled";
    private static final String KEY_AUTO_SORT = "autoSortStateEnabled";
    private static final String KEY_FAST_START = "fastBatchStartup";

    private SysConfigStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** 对应原版 SysConfig#isUserInputEnabled()。原版构造函数里默认 false（关）。 */
    public static boolean isUserInputEnabled(Context context) {
        return prefs(context).getBoolean(KEY_USER_INPUT, false);
    }

    /** 对应原版 Lhh/b#C(Z)：只在「还没被强制关掉」时写入。 */
    public static void setUserInputEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_USER_INPUT, enabled).apply();
    }

    /** 对应原版 SysConfig#isAutoSortStateEnabled()。原版构造函数里默认 true（开）。 */
    public static boolean isAutoSortStateEnabled(Context context) {
        return prefs(context).getBoolean(KEY_AUTO_SORT, true);
    }

    /** 对应原版 Lhh/b#z(Z)。 */
    public static void setAutoSortStateEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_AUTO_SORT, enabled).apply();
    }

    /**
     * 对应原版 Lhh/b#A(Z)：
     *   打开时写入 "open"，关闭时写入空字符串（原版就是这么存的）。
     */
    public static boolean isFastBatchStartup(Context context) {
        return "open".equals(prefs(context).getString(KEY_FAST_START, ""));
    }

    public static void setFastBatchStartup(Context context, boolean enabled) {
        prefs(context).edit().putString(KEY_FAST_START, enabled ? "open" : "").apply();
    }
}
