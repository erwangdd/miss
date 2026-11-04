package com.dox.dxo;

import android.util.Log;

import org.json.JSONObject;

import java.io.IOException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import okhttp3.Dns;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * 登录接口（对应原版 Ln4/h1#U1 + Ln4/i1 拦截器）。
 *
 * 原版走的是「OkHttp + 自定义 Dns + 自签名证书」这条链，本类完全照搬：
 *
 *   1. 域名 fuyun.jrj.com.cn 在所有公共 DNS 上都查不到（NXDOMAIN），
 *      原版靠 libfyprotect.so 里的 Dns 实现固定返回三个 IP；
 *      这里直接用 okhttp3.Dns 返回同一批 IP。
 *   2. 服务端用的是自签名证书（CN=fuyun.jrj.com.cn），
 *      所以必须关掉证书链校验，否则握手直接失败。
 *   3. 请求头只有两个：sign（32 位 hex）和 timestamp（毫秒）。
 *      sign 由原版 libfyprotect.so 算（见 Signer），Java 复现不了。
 *   4. 请求体 / 响应体都用 ApiCrypto 加解密。
 */
final class LoginApi {

    private static final String TAG = "LoginApi";

    /** 服务器地址。原版这个值来自 /config/app.json 的 apiHost，实测就是这个域名。 */
    static final String BASE_URL = "https://fuyun.jrj.com.cn";

    /**
     * 原版 n4.e（自定义 Dns）对 fuyun.jrj.com.cn 返回的三个 IP，
     * 实测三个都可用（ping 不通但 TCP 443 通）。
     */
    private static final List<String> SERVER_IPS = Arrays.asList(
            "47.76.221.175",
            "47.242.123.150",
            "43.100.72.122"
    );

    private static final String HOST = "fuyun.jrj.com.cn";

    private static final MediaType JSON =
            MediaType.parse("application/json; charset=utf-8");

    private static OkHttpClient sClient;

    private LoginApi() {
    }

    /** 懒创建 OkHttpClient：自定义 Dns + 信任全部证书 + 10 秒超时（原版也是这个量级）。 */
    private static synchronized OkHttpClient client() {
        if (sClient != null) {
            return sClient;
        }
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .dns(new Dns() {
                    @Override
                    public List<java.net.InetAddress> lookup(String hostname) throws java.net.UnknownHostException {
                        if (!HOST.equalsIgnoreCase(hostname)) {
                            // 其它域名照常走系统 DNS
                            return Dns.SYSTEM.lookup(hostname);
                        }
                        List<java.net.InetAddress> result = new ArrayList<>();
                        for (String ip : SERVER_IPS) {
                            try {
                                // 这里不能用 InetAddress.getByName，会再查一次 DNS
                                result.add(java.net.InetAddress.getByAddress(
                                        hostname, ipToBytes(ip)));
                            } catch (Exception e) {
                                Log.w(TAG, "bad ip " + ip, e);
                            }
                        }
                        if (result.isEmpty()) {
                            throw new java.net.UnknownHostException(hostname);
                        }
                        return result;
                    }
                });

        try {
            final TrustManager[] trustAll = new TrustManager[]{new X509TrustManager() {
                @Override
                public void checkClientTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public void checkServerTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }
            }};
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, trustAll, new java.security.SecureRandom());
            builder.sslSocketFactory(ctx.getSocketFactory(), (X509TrustManager) trustAll[0]);
            builder.hostnameVerifier((hostname, session) -> true);
        } catch (Exception e) {
            Log.e(TAG, "setup ssl failed", e);
        }

        sClient = builder.build();
        return sClient;
    }

    private static byte[] ipToBytes(String ip) {
        String[] parts = ip.split("\\.");
        byte[] out = new byte[4];
        for (int i = 0; i < 4; i++) {
            out[i] = (byte) Integer.parseInt(parts[i]);
        }
        return out;
    }

    /**
     * 登录结果。对应原版 Lcom/xiao/jun/bean/sys/k（登录接口 data 字段）。
     */
    static class LoginResult {
        boolean success;
        String message = "";
        long pid;
        String userName = "";
        double score;
        String invitationCode = "";
        String expireTime = "";
        String token = "";
    }

    /**
     * POST /api/user/loginUser
     *
     * 对应原版 Ln4/h1#U1(userName, passWord, callback)。
     * 请求体明文顺序是 {"passWord":"...","userName":"..."}（字母序，Gson 生成的）。
     *
     * @return 永远非 null：网络/解密失败时 success=false 且 message 是原版那句网络错误
     */
    static LoginResult login(String userName, String passWord) {
        LoginResult result = new LoginResult();

        String url = BASE_URL + "/api/user/loginUser";
        String ts = String.valueOf(System.currentTimeMillis());
        // 未登录时 token 传空串
        String sign = Signer.sign(url, "", ts);
        if (sign == null) {
            Log.e(TAG, "sign failed: " + Signer.error());
            result.message = "出现异常错误，请检查网络是否通畅";
            return result;
        }

        String plain = "{\"passWord\":" + JSONObject.quote(passWord)
                + ",\"userName\":" + JSONObject.quote(userName) + "}";
        String body = ApiCrypto.encryptBody(sign, plain);
        if (body == null) {
            result.message = "出现异常错误，请检查网络是否通畅";
            return result;
        }

        Request request = new Request.Builder()
                .url(url)
                .post(RequestBody.create(JSON, body))
                .header("sign", sign)
                .header("timestamp", ts)
                .build();

        Response response = null;
        try {
            response = client().newCall(request).execute();
            ResponseBody rb = response.body();
            String raw = rb == null ? "" : rb.string();
            Log.i(TAG, "login http=" + response.code() + " rawLen=" + raw.length());

            String json = ApiCrypto.decryptResp(raw);
            if (json == null) {
                // 服务端 500 时返回的固定密文，解出来是「内部服务器错误」，这里也走同样逻辑
                Log.w(TAG, "response not decryptable, http=" + response.code());
                result.message = "服务器连接失败";
                return result;
            }
            Log.i(TAG, "login resp plain=" + json);
            parse(json, result);
            return result;
        } catch (IOException e) {
            Log.e(TAG, "login io failed", e);
            result.message = "服务器连接失败";
            return result;
        } finally {
            if (response != null) {
                response.close();
            }
        }
    }

    /** 把响应明文 JSON 填进 result。 */
    private static void parse(String json, LoginResult result) {
        try {
            JSONObject root = new JSONObject(json);
            result.success = root.optBoolean("success", false);
            result.message = root.optString("message", "");
            JSONObject data = root.optJSONObject("data");
            if (data == null) {
                return;
            }
            result.pid = data.optLong("pid", 0);
            result.userName = data.optString("userName", "");
            result.score = data.optDouble("score", 0);
            result.invitationCode = data.optString("invitationCode", "");
            result.expireTime = data.optString("expireTime", "");
            result.token = data.optString("token", "");
        } catch (Exception e) {
            Log.e(TAG, "parse login failed", e);
            result.success = false;
            result.message = "出现异常错误，请检查网络是否通畅";
        }
    }
}
