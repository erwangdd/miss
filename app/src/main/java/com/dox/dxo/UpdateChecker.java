package com.dox.dxo;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 启动页的版本检测（对应原版 Lbi/t0; 里的 b / d / a / f / g / h 几个方法）。
 *
 * 原版的调用链是：
 *   SplashActivity#a1  →  bi/t0#b(boolean) 取更新信息
 *                     →  比较 versionCode，必要时抛「发现新版本更新」
 *
 * bi/t0#b 内部是 RxJava + CountDownLatch 双路（直连 server / OSS）下拉配置，
 * 本项目按之前的实测结论只走 OSS 这一路：
 *
 *   GET https://fyboxs.oss-accelerate.aliyuncs.com/config/update.json
 *   → 响应体是先 AES 再 Base64 的密文
 *   → 解密后是 {"success":true,"code":200,"message":"成功","data":{...}}
 *   → 取 data 反序列化成 UpdateVersionBean
 *
 * OSS 侧的这几个 json 不需要 sign（和 /api/* 不同），直接 GET 就能拿。
 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";

    /** 只走 OSS。直连服务器的 config/update.json 返回内容完全一致，没有实现意义。 */
    private static final String UPDATE_URL =
            "https://fyboxs.oss-accelerate.aliyuncs.com/config/update.json";

    /**
     * 响应体固定密钥。
     * 原版在 Le4/b;->a(密文, 密钥) 里做同一件事，这里按破解出的明文常量写死。
     */
    private static final String RESP_KEY = "XiongDi*BieGaoLe";
    private static final String RESP_IV = "2@s(d&*^e%+adf1s";

    private UpdateChecker() {
    }

    /**
     * 对应原版 Lbi/t0#b(Z)：拉取更新信息。
     *
     * 原版用 CountDownLatch 等 10 秒，超时就是 null；
     * 这里用 HttpURLConnection 的 10 秒超时达到同样效果。
     *
     * @return 成功返回 bean，失败一律返回 null（原版也是 null 就不做任何提示）
     */
    public static UpdateVersionBean fetch() {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(UPDATE_URL).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "chaoxing.com");
            conn.setDoInput(true);

            int code = conn.getResponseCode();
            if (code != 200) {
                Log.w(TAG, "update.json http " + code);
                return null;
            }

            InputStream in = conn.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int len;
            while ((len = in.read(buf)) != -1) {
                bos.write(buf, 0, len);
            }
            in.close();

            String plain = decrypt(new String(bos.toByteArray(), "UTF-8"));
            if (plain == null) {
                return null;
            }
            return parse(plain);
        } catch (Exception e) {
            Log.e(TAG, "fetch update failed", e);
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /** 把 update.json 的 JSON 明文解析成 bean。 */
    private static UpdateVersionBean parse(String json) {
        try {
            JSONObject root = new JSONObject(json);
            if (!root.optBoolean("success", false)) {
                Log.w(TAG, "update.json not success: " + json);
                return null;
            }
            JSONObject data = root.optJSONObject("data");
            if (data == null) {
                return null;
            }
            UpdateVersionBean bean = new UpdateVersionBean();
            bean.setVersion(data.optInt("version", 0));
            bean.setForceUpdate(data.optBoolean("forceUpdate", false));
            bean.setContent(data.optString("content", ""));
            bean.setDownloadUrl(data.optString("downloadUrl", ""));
            bean.setManualDownload(data.optString("manualDownload", ""));
            return bean;
        } catch (Exception e) {
            Log.e(TAG, "parse update failed", e);
            return null;
        }
    }

    /**
     * 响应体解密。
     *
     * 和请求体的区别只在密钥来源：响应用固定 key/iv，请求体用 sign 的头两段。
     * 另一个共同点是「密文第一个 16 字节块要整体反转」——这是原版自己加的混淆，
     * 不做这一步 AES 会解出乱码。
     */
    private static String decrypt(String base64) {
        try {
            byte[] ct = android.util.Base64.decode(base64.trim(), android.util.Base64.DEFAULT);
            if (ct.length < 16) {
                return null;
            }
            // 反转首块 16 字节
            byte[] head = new byte[16];
            System.arraycopy(ct, 0, head, 0, 16);
            for (int i = 0; i < 16; i++) {
                ct[i] = head[15 - i];
            }

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            SecretKeySpec key = new SecretKeySpec(RESP_KEY.getBytes("UTF-8"), "AES");
            IvParameterSpec iv = new IvParameterSpec(RESP_IV.getBytes("UTF-8"));
            cipher.init(Cipher.DECRYPT_MODE, key, iv);
            byte[] pt = cipher.doFinal(ct);
            return new String(pt, "UTF-8");
        } catch (Exception e) {
            Log.e(TAG, "decrypt failed", e);
            return null;
        }
    }

    /** 对应原版 Lbi/t0#d()：当前应用的 versionCode，取不到返回 0。 */
    public static int localVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return info.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 对应原版 SplashActivity#a1 里那段比较逻辑：
     *
     *   if (bean != null && Math.abs(bean.version - localCode) > 1000) bean.setForceUpdate(true);
     *   if (bean.version > localCode) throw new「发现新版本更新」;
     *
     * 也就是说版本号差超过 1000 会被标记成强制更新（原版字段，弹窗本身没用它），
     * 真正决定弹不弹窗的只有 version > 本地 versionCode；
     * 另外本项目加了「忽略过就不再提示同一版本」，
     * 见 UpdateState#isIgnored。
     *
     * @return true 表示需要弹更新框
     */
    public static boolean hasNewVersion(Context context, UpdateVersionBean bean) {
        if (bean == null) {
            return false;
        }
        int local = localVersionCode(context);
        if (Math.abs(bean.getVersion() - local) > 1000) {
            bean.setForceUpdate(true);
        }
        if (bean.getVersion() <= local) {
            return false;
        }
        // 用户点过「忽略」的这个版本不再打扰；服务端发了更高版本才会重新提示
        return !UpdateState.isIgnored(context, bean.getVersion());
    }
}
