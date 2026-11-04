package com.dox.dxo;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * 平台表下载（对应原版 ForegroundService#p()）。
 *
 * 原版链路：
 *   Lcom/xiao/jun/ui/login/a#I() → C()
 *     → ForegroundService#p()  GET /config/platforms.json
 *     → RxJava map ×3 → 写 LitePal platformconfig 表（267 行）
 *     → 首页 Lah/a#<init> 读表 + Collections.reverse
 *
 * 这个 json 和 update.json 一样放在 OSS 上，不需要 sign，直接 GET 即可；
 * 响应体是「先 AES 再用 Base64」的密文，密钥与接口响应体一致。
 *
 * 拉取失败时保持内置表（PlatformData.ALL），不弹提示、不阻塞登录，
 * 与原版 RxJava onError 分支的行为一致。
 */
final class PlatformLoader {

    private static final String TAG = "PlatformLoader";

    /** 原版 ForegroundService#p() 里的地址，走阿里云 OSS 加速域名 */
    private static final String PLATFORMS_URL =
            "https://fyboxs.oss-accelerate.aliyuncs.com/config/platforms.json";

    private PlatformLoader() {
    }

    /**
     * 同步拉取并写入 PlatformData 内存表。必须在子线程调用。
     *
     * @return 成功解析到的条数；失败返回 0（调用方不需要处理）
     */
    static int load() {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(PLATFORMS_URL).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "chaoxing.com");
            conn.setDoInput(true);

            int code = conn.getResponseCode();
            if (code != 200) {
                Log.w(TAG, "platforms.json http " + code);
                return 0;
            }

            InputStream in = conn.getInputStream();
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int len;
            while ((len = in.read(buf)) != -1) {
                bos.write(buf, 0, len);
            }
            in.close();

            String plain = ApiCrypto.decryptResp(new String(bos.toByteArray(), "UTF-8"));
            if (plain == null) {
                Log.w(TAG, "platforms.json decrypt failed");
                return 0;
            }

            List<PlatformData> list = parse(plain);
            if (list.isEmpty()) {
                return 0;
            }
            PlatformData.setRemote(list);
            Log.i(TAG, "platforms.json loaded " + list.size());
            return list.size();
        } catch (Throwable t) {
            // 原版 RxJava 的 onError 也只是打日志，不打扰用户
            Log.w(TAG, "platforms.json load failed", t);
            return 0;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /** 解析解密后的明文：{"success":true,"code":200,"message":"成功","data":[{...}]} */
    private static List<PlatformData> parse(String plain) {
        List<PlatformData> list = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(plain);
            if (!root.optBoolean("success")) {
                Log.w(TAG, "platforms.json success=false: " + root.optString("message"));
                return list;
            }
            JSONArray data = root.optJSONArray("data");
            if (data == null) {
                return list;
            }
            for (int i = 0; i < data.length(); i++) {
                JSONObject o = data.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                list.add(new PlatformData(
                        o.optInt("pid"),
                        o.optString("title"),
                        o.optString("platform"),
                        o.optString("search"),
                        o.optString("openLink"),
                        o.optBoolean("usable"),
                        o.optBoolean("free"),
                        o.optString("ico")));
            }
        } catch (Throwable t) {
            Log.w(TAG, "platforms.json parse failed", t);
            list.clear();
        }
        return list;
    }
}
