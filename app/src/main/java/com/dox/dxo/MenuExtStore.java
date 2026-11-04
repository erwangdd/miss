package com.dox.dxo;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 任务页「全屏」按钮的展开状态。
 *
 * 对应原版：
 *   ih/r#h（boolean，构造函数里默认 true）
 *   ih/r#M(Z)         写入字段
 *   ih/r#C(View)      点击时翻转字段，然后 bi/c0#i("menu_ext_view", "1"/"0") 持久化
 *   ih/q#S2(...)      建页时用 bi/c0#e("menu_ext_view") 读回来：
 *                     读到的串非空才用（等于 "1" 为展开，否则收起），空串就走默认展开
 *
 * 原版存在 SharedPreferences「<包名>_private」里，这里沿用同样的键名，放在本项目自己的文件里。
 */
public final class MenuExtStore {

    private static final String FILE = "app_private";
    private static final String KEY_MENU_EXT_VIEW = "menu_ext_view";

    private MenuExtStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** 对应原版 bi/c0#e(String)：没存过返回空串。 */
    private static String read(Context context) {
        return prefs(context).getString(KEY_MENU_EXT_VIEW, "");
    }

    /**
     * 对应原版 ih/q#S2 里那段判断：
     * 读到的值为空 → 默认展开；否则只有等于 "1" 才展开。
     */
    public static boolean isExtendShown(Context context) {
        String value = read(context);
        if (value == null || value.isEmpty()) {
            return true;
        }
        return "1".equalsIgnoreCase(value);
    }

    /** 对应原版 bi/c0#i(String, String)。 */
    public static void setExtendShown(Context context, boolean shown) {
        prefs(context).edit().putString(KEY_MENU_EXT_VIEW, shown ? "1" : "0").apply();
    }
}
