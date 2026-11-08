package com.dox.dxo.miss;

import android.content.Context;
import android.util.Log;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import okhttp3.Dns;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * 每条任务专属的 HTTP 客户端，对应原版 Lfi/f。
 *
 * ★ 这个类存在的唯一理由就是「多任务隔离」★
 *
 * 原版 h4/h#V(boolean) 里每条任务懒建一个 new fi.f(...)，fi.f 自己持有
 * OkHttpClient + CookieJar + 参数缓存，所以：
 *   - 两个「欢乐豆」任务同时跑，A 的登录 cookie 不会串到 B 的请求里；
 *   - host 轮换、UA、Referer 也是各自一份；
 *   - 一个任务被 interrupt() 停掉，不影响另一个。
 *
 * 所以本项目绝对不能用静态单例 client，也不能用全局 cookie 表。
 * 一个 TaskHttpClient 实例 = 一个任务 = 一套连接池 + 一套 cookie。
 *
 * 与 h4/h#V 对齐的参数：
 *   connect / read / write / call 四个超时          → 30s（原版 j=60，这里按 30s 的保守值）
 *   Proxy.NO_PROXY                                  → 不走系统代理
 *   cache(null)                                     → 不落磁盘缓存
 *   retryOnConnectionFailure(true)                   → 交给 h4/h#v 的 while 重试再兜一层
 *   忽略证书 + hostnameVerifier 恒真                  → 平台用的是 IP 直连 + 自签证书
 *   自定义 Dns                                      → 平台 host 是 4 个域名的池子，直接交给系统 DNS
 */
public final class TaskHttpClient {

    private static final String TAG = "TaskHttpClient";

    private static final MediaType FORM =
            MediaType.parse("application/x-www-form-urlencoded; charset=utf-8");
    private static final MediaType JSON =
            MediaType.parse("application/json; charset=utf-8");

    /** Cookie 按 host 分开存：同一个 client 里只会有一个目标 host，但仍按 host 分组更接近原版 */
    private final Map<String, LinkedHashMap<String, String>> cookieStore =
            Collections.synchronizedMap(new LinkedHashMap<String, LinkedHashMap<String, String>>());

    private final OkHttpClient client;

    /** 当前使用的 host（含协议），对应 h4/h 的字段 b；域名改写的目标 */
    private volatile String baseHost = "";
    /** 对应 h4/h#z：只加一个 User-Agent */
    private volatile String userAgent = "";
    /**
     * 对应 ga/b#z 在 User-Agent 之外补的那两个头（X-Requested-With / Referer）。
     * 每个任务自己一份，不会互相污染。
     */
    private final Map<String, String> extraHeaders = new LinkedHashMap<>();
    /** 日志前缀，便于区分两个同平台任务 */
    private final String tag;

    TaskHttpClient(Context context, String tag, String baseHost) {
        this.tag = tag == null ? "" : tag;
        this.baseHost = baseHost == null ? "" : baseHost;
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(30, TimeUnit.SECONDS)
                .proxy(Proxy.NO_PROXY)
                .cache(null)
                .retryOnConnectionFailure(true)
                .followRedirects(true)
                .followSslRedirects(true)
                // 每次请求前注入 cookie + 改写 host，等于原版 d.x(this)
                .addInterceptor(new HostAndCookieInterceptor());

        // 平台用 IP 直连、自签证书，必须关掉校验（原版同样是 trustAll）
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
            ctx.init(null, trustAll, new SecureRandom());
            builder.sslSocketFactory(ctx.getSocketFactory(), (X509TrustManager) trustAll[0]);
            builder.hostnameVerifier((hostname, session) -> true);
        } catch (Exception e) {
            Log.e(TAG, "setup ssl failed", e);
        }

        this.client = builder.build();
    }

    /** 对应 h4/h#X()：换 host 之后同步给客户端（域名改写目标） */
    void setBaseHost(String host) {
        this.baseHost = host == null ? "" : host;
    }

    String getBaseHost() {
        return baseHost;
    }

    /** 对应 h4/h#z：只注入 User-Agent 一个头 */
    void setUserAgent(String ua) {
        this.userAgent = ua == null ? "" : ua;
    }

    /** 对应 ga/b#z 里在 UA 之外补的头：X-Requested-With、Referer */
    void putHeader(String name, String value) {
        if (name == null || name.length() == 0) {
            return;
        }
        synchronized (extraHeaders) {
            if (value == null || value.length() == 0) {
                extraHeaders.remove(name);
            } else {
                extraHeaders.put(name, value);
            }
        }
    }

    // ------------------------------------------------------------------
    // 对外请求方法
    // ------------------------------------------------------------------

    /** GET，path 是相对路径（"/Wap/User/GetUserInfo"）或绝对 URL */
    ExecResponse get(String path) {
        return get(path, null);
    }

    /** GET + query 参数 */
    ExecResponse get(String path, Map<String, String> query) {
        HttpUrl url = buildUrl(path, query);
        if (url == null) {
            return failed("bad url: " + path);
        }
        return execute(new Request.Builder().url(url).get());
    }

    /** POST 表单，对应 Retrofit 的 @FormUrlEncoded */
    ExecResponse postForm(String path, Map<String, String> fields) {
        HttpUrl url = buildUrl(path, null);
        if (url == null) {
            return failed("bad url: " + path);
        }
        FormBody.Builder body = new FormBody.Builder();
        if (fields != null) {
            for (Map.Entry<String, String> entry : fields.entrySet()) {
                body.add(entry.getKey(), entry.getValue() == null ? "" : entry.getValue());
            }
        }
        return execute(new Request.Builder().url(url).post(body.build()));
    }

    /** POST 原始体（登录以外的接口用得上） */
    ExecResponse post(String path, String body, MediaType type) {
        HttpUrl url = buildUrl(path, null);
        if (url == null) {
            return failed("bad url: " + path);
        }
        RequestBody rb = RequestBody.create(type == null ? JSON : type,
                body == null ? "" : body);
        return execute(new Request.Builder().url(url).post(rb));
    }

    // ------------------------------------------------------------------
    // Cookie，对应 h4/h#o(String) / p(String, String)
    // ------------------------------------------------------------------

    /**
     * 对应 h4/h#o(String cookie)：把 "a=b; c=d" 这样的串塞进当前 host 的 cookie 表。
     * 原版用 split("; ") 再 split("=")，这里照抄，避免值里带 = 被截断。
     */
    void putCookieHeader(String rawCookie) {
        if (rawCookie == null || rawCookie.trim().length() == 0) {
            return;
        }
        String host = hostOf(baseHost);
        LinkedHashMap<String, String> jar = jarOf(host);
        for (String part : rawCookie.split("; ")) {
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String name = part.substring(0, eq).trim();
            String value = part.substring(eq + 1).trim();
            if (name.length() == 0) {
                continue;
            }
            jar.put(name, value);
        }
        Log.i(TAG, tag + " 成功保存" + jar.size() + "条Cookie");
    }

    /** 对应 h4/h#p(String url, String cookie)：按指定 url 的 host 注入 */
    void putCookie(String url, String rawCookie) {
        if (url == null) {
            return;
        }
        String host = hostOf(url);
        LinkedHashMap<String, String> jar = jarOf(host);
        for (String part : rawCookie == null ? new String[0] : rawCookie.split("; ")) {
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            jar.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
        }
    }

    /** 当前 host 的 cookie 串，调试用 */
    String cookieHeader() {
        return cookieHeaderOf(hostOf(baseHost));
    }

    private LinkedHashMap<String, String> jarOf(String host) {
        LinkedHashMap<String, String> jar = cookieStore.get(host);
        if (jar == null) {
            jar = new LinkedHashMap<>();
            cookieStore.put(host, jar);
        }
        return jar;
    }

    private String cookieHeaderOf(String host) {
        LinkedHashMap<String, String> jar = cookieStore.get(host);
        if (jar == null || jar.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : jar.entrySet()) {
            if (sb.length() > 0) {
                sb.append("; ");
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

    /** 从响应头里吸收 Set-Cookie */
    private void absorbCookies(String host, Response response) {
        List<String> setCookies = response.headers("Set-Cookie");
        if (setCookies == null || setCookies.isEmpty()) {
            return;
        }
        LinkedHashMap<String, String> jar = jarOf(host);
        for (String header : setCookies) {
            // 只取第一段 name=value，属性（Path/Expires/Domain）全部丢弃，
            // 因为原版 fi/f 的 CookieJar 也只把它当「会话 cookie」用
            String first = header.split(";", 2)[0];
            int eq = first.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            jar.put(first.substring(0, eq).trim(), first.substring(eq + 1).trim());
        }
        Log.i(TAG, tag + " 成功保存" + jar.size() + "条Cookie");
    }

    // ------------------------------------------------------------------
    // 内部
    // ------------------------------------------------------------------

    private ExecResponse execute(Request.Builder builder) {
        ExecResponse out = new ExecResponse();
        Request request = builder.build();
        Response response = null;
        try {
            response = client.newCall(request).execute();
            out.setCode(response.code());
            for (String name : response.headers().names()) {
                out.putHeader(name, response.header(name));
            }
            ResponseBody body = response.body();
            out.setBytes(body == null ? new byte[0] : body.bytes());
        } catch (SocketException e) {
            // 连接被断，交给上层 h4/h#v 的 while 重试
            Log.w(TAG, tag + " socket: " + e.getMessage());
            out.setBytes(msgBytes(e));
        } catch (IOException e) {
            Log.w(TAG, tag + " io: " + e.getMessage());
            out.setBytes(msgBytes(e));
        } catch (Exception e) {
            Log.w(TAG, tag + " fail: " + e.getMessage());
            out.setBytes(msgBytes(e));
        } finally {
            if (response != null) {
                response.close();
            }
        }
        return out;
    }

    private static byte[] msgBytes(Exception e) {
        String msg = e.getMessage();
        return msg == null ? new byte[0] : msg.getBytes();
    }

    private ExecResponse failed(String msg) {
        ExecResponse out = new ExecResponse();
        out.setBytes(msg.getBytes());
        return out;
    }

    private HttpUrl buildUrl(String path, Map<String, String> query) {
        String full;
        if (path == null) {
            return null;
        }
        if (path.toLowerCase(Locale.ROOT).startsWith("http")) {
            full = path;
        } else {
            String base = baseHost == null ? "" : baseHost;
            while (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
            full = base + (path.startsWith("/") ? path : "/" + path);
        }
        HttpUrl url = HttpUrl.parse(full);
        if (url == null || query == null) {
            return url;
        }
        HttpUrl.Builder b = url.newBuilder();
        for (Map.Entry<String, String> entry : query.entrySet()) {
            b.addQueryParameter(entry.getKey(), entry.getValue() == null ? "" : entry.getValue());
        }
        return b.build();
    }

    private static String hostOf(String url) {
        if (url == null) {
            return "";
        }
        HttpUrl parsed = HttpUrl.parse(url);
        if (parsed != null) {
            return parsed.host();
        }
        return url;
    }

    /**
     * 对应 h4/h#intercept 的两个职责：
     *   1. 域名改写：请求 URL 的 host 与当前 baseHost 不一致时，改写成当前 host
     *      （原版判据里有 hosts.size() <= 1 的前提，这里 host 池就是单值，等价）
     *   2. 注入 Cookie 和 User-Agent（原版 z(Request.Builder) 只加 UA，cookie 由 fi/f 的 CookieJar 管）
     */
    private final class HostAndCookieInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();
            HttpUrl url = request.url();

            // ---- 1. 域名改写 ----
            String target = baseHost;
            if (target != null && target.length() > 0) {
                HttpUrl base = HttpUrl.parse(target);
                if (base != null && !base.host().equalsIgnoreCase(url.host())) {
                    HttpUrl rewritten = url.newBuilder()
                            .scheme(base.scheme())
                            .host(base.host())
                            .port(base.port())
                            .build();
                    request = request.newBuilder().url(rewritten).build();
                    url = rewritten;
                }
            }

            // ---- 2. 注入 UA / Cookie ----
            Request.Builder rb = request.newBuilder();
            if (userAgent != null && userAgent.length() > 0) {
                rb.header("User-Agent", userAgent);
            }
            synchronized (extraHeaders) {
                for (Map.Entry<String, String> entry : extraHeaders.entrySet()) {
                    rb.header(entry.getKey(), entry.getValue());
                }
            }
            String cookie = cookieHeaderOf(url.host());
            if (cookie.length() > 0) {
                rb.header("Cookie", cookie);
            }

            Response response = chain.proceed(rb.build());
            absorbCookies(url.host(), response);
            return response;
        }
    }
}
