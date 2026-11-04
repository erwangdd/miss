package com.dox.dxo;

import android.util.Log;

import java.net.URI;

/**
 * 请求签名（对应原版的 n4.i1#g）。
 *
 * 原版签名算法已经完全逆向清楚，公式是：
 *
 *     sign = MD5( path + token + X + timestamp + 固定盐 )
 *
 * 其中：
 *   path      —— 只取 URL 的路径部分，比如 /api/user/loginUser；
 *   token     —— 登录后才有，未登录是空串；
 *   X         —— 6~7 位小写十六进制，是 timestamp 的确定性函数，
 *                但函数体在 libfyprotect.so 里，纯 Java 无法复现
 *                （已验证：同一 timestamp 跨进程必得同一个 X，
 *                但不同 timestamp 之间没有可拟合的简单规律）；
 *   timestamp —— 毫秒时间戳字符串；
 *   固定盐    —— 0ADd5fe58+-?>^%535231。
 *
 * 服务端会自己重算这个 X 来校验 sign，所以我们没法自己编造。
 * 结论：签名必须交给原版 libfyprotect.so 算。
 *
 * 调用时只要用同一个 timestamp 反复调 g()，返回值是稳定的，可以放心用。
 */
public final class Signer {

    private static final String TAG = "Signer";

    private static boolean sLoaded;
    private static boolean sOk;
    private static String sError = "";

    private Signer() {
    }

    /**
     * 加载原版签名库。加载成功返回 true。
     *
     * 只加载 fyprotect，不用加载 fybox：libfybox 是界面/业务侧的加固，
     * 和签名无关。
     */
    public static synchronized boolean ensureLoaded() {
        if (sLoaded) {
            return sOk;
        }
        sLoaded = true;
        try {
            System.loadLibrary("fyprotect");
            // 触发 n4.i1 的 <clinit>，在里面注册 id=17 的 native 方法。
            Class.forName("n4.i1");
            sOk = true;
        } catch (Throwable t) {
            sOk = false;
            sError = t.getClass().getSimpleName() + ": " + t.getMessage();
            Log.e(TAG, "load fyprotect failed", t);
        }
        return sOk;
    }

    /** 返回签名库加载失败的原因，供日志展示 */
    public static String error() {
        return sError;
    }

    /**
     * 计算请求签名。
     *
     * @param url   完整请求 URL，内部只取 path 参与签名
     * @param token 登录后的 token，未登录传 null
     * @param ts    毫秒时间戳字符串，必须和请求头 timestamp 一致
     * @return 32 位小写十六进制签名；失败返回 null
     */
    public static String sign(String url, String token, String ts) {
        if (!ensureLoaded()) {
            return null;
        }
        if (url == null || ts == null) {
            return null;
        }
        try {
            n4.i1 worker = new n4.i1(new n4.i1.a() {
                @Override
                public com.xiao.jun.bean.sys.k c() {
                    // 原版这里返回系统信息 bean（用于设备指纹），
                    // 但签名路径上并没有读它的字段，给个空对象就够。
                    return new com.xiao.jun.bean.sys.k();
                }
            });
            return worker.g(URI.create(url), token, ts);
        } catch (Throwable t) {
            sError = t.getClass().getSimpleName() + ": " + t.getMessage();
            Log.e(TAG, "sign failed url=" + url, t);
            return null;
        }
    }
}
