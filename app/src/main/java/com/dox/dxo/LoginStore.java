package com.dox.dxo;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 登录态存储。
 *
 * 对应原版 bi.c0 里的 SharedPreferences（文件名 com.xiao.jun_private），
 * 原版在这里存了 username / password / token / userId 等。
 * 本项目沿用同样的键名，只是把文件名换成自己的。
 *
 * 原版的写入时机（Lcom/xiao/jun/ui/login/a）：
 *   I()          → userId + token（SysConfig#updateValues）
 *   a$a#onComplete → username + password
 * 这里合并成一个 save 方法，一次写完。
 */
final class LoginStore {

    private static final String FILE = "fuyunbox_private";

    /** 本项目调试用的账号密码（原版本机 SharedPreferences 里存的就是这两个）。 */
    static final String DEFAULT_USER = "13424160616";
    static final String DEFAULT_PWD = "110909";

    private static final String KEY_USER_NAME = "username";
    private static final String KEY_PASSWORD = "password";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_EXPIRE = "expireTime";
    private static final String KEY_SCORE = "score";
    private static final String KEY_INVITE = "invitationCode";
    private static final String KEY_PID = "pid";

    private LoginStore() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /**
     * 登录页打开时把上次的账号密码填进去（原版实测也是自动填好的）。
     *
     * 首次安装 SharedPreferences 是空的，原版这时候输入框是空的；
     * 本项目为了省事，直接把实测用的账号密码作为默认值填上，
     * 跟「原版已经保存过账号密码」的效果一样，点「登陆」即可。
     */
    static void fillAccount(Context context, android.widget.EditText user, android.widget.EditText pwd) {
        SharedPreferences p = prefs(context);
        String u = p.getString(KEY_USER_NAME, "");
        String w = p.getString(KEY_PASSWORD, "");
        if (u == null || u.isEmpty()) {
            u = DEFAULT_USER;
        }
        if (w == null || w.isEmpty()) {
            w = DEFAULT_PWD;
        }
        if (user != null && user.getText() != null && user.getText().length() == 0) {
            user.setText(u);
        }
        if (pwd != null && pwd.getText() != null && pwd.getText().length() == 0) {
            pwd.setText(w);
        }
    }

    /** 登录成功后保存账号密码 + 服务器下发的用户信息。 */
    static void saveLogin(Context context, String userName, String passWord,
                          LoginApi.LoginResult data) {
        SharedPreferences.Editor edit = prefs(context).edit();
        edit.putString(KEY_USER_NAME, userName);
        edit.putString(KEY_PASSWORD, passWord);
        if (data != null) {
            edit.putString(KEY_TOKEN, data.token == null ? "" : data.token);
            edit.putString(KEY_USER_ID, String.valueOf(data.pid));
            edit.putString(KEY_EXPIRE, data.expireTime == null ? "" : data.expireTime);
            edit.putString(KEY_SCORE, String.valueOf(data.score));
            edit.putString(KEY_INVITE, data.invitationCode == null ? "" : data.invitationCode);
            edit.putString(KEY_PID, String.valueOf(data.pid));
        }
        // 原版 bi.c0#i 用的是 commit()，这里保持一致
        edit.commit();
    }

    static String token(Context context) {
        return prefs(context).getString(KEY_TOKEN, "");
    }

    static String userName(Context context) {
        return prefs(context).getString(KEY_USER_NAME, "");
    }

    static String userId(Context context) {
        return prefs(context).getString(KEY_USER_ID, "");
    }

    /**
     * 会员到期时间，服务器下发的是「2024-07-06 11:42:40」这种带时分秒的格式。
     * 对应原版「我的」页 ch.h#s() 返回的那串文字里的日期部分。
     */
    static String expireTime(Context context) {
        return prefs(context).getString(KEY_EXPIRE, "");
    }

    /** 推广积分，原版「我的」页显示的是去掉小数点的整数（0.0 → 0）。 */
    static String scoreText(Context context) {
        String raw = prefs(context).getString(KEY_SCORE, "");
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        try {
            double d = Double.parseDouble(raw);
            if (d == Math.rint(d)) {
                return String.valueOf((long) d);
            }
            return String.valueOf(d);
        } catch (Exception e) {
            return raw;
        }
    }

    /** 邀请码，服务器下发 6 位（实测 Z27Y6）；没登录过时返回空串。 */
    static String invitationCode(Context context) {
        return prefs(context).getString(KEY_INVITE, "");
    }

    /** 是否处于已经拿到 token 的登录状态（对应原版 ForegroundService#y()）。 */
    static boolean isLoggedIn(Context context) {
        String t = token(context);
        return t != null && !t.isEmpty();
    }

    /** 退出登录时清掉 token，但保留账号密码（原版退出后登录页还能自动填）。 */
    static void clearToken(Context context) {
        prefs(context).edit().remove(KEY_TOKEN).remove(KEY_USER_ID).apply();
    }
}
