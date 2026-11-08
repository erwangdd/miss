package com.dox.dxo.miss;

import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 接口原始返回，对应原版 Lcom/xiao/jun/bean/sys/d。
 *
 * 原版有效成员：
 *   a() —— body 按 UTF-8 转字符串，业务层喂给 bi/n 解析
 *   b() —— 响应头（j2 读 Location 用）
 *   d() —— 原始字节
 *   e() —— HTTP 状态码，默认 -1（没连上）
 *   i(byte[]) —— 异常分支把异常信息塞进 body
 *
 * h4/h#s(Call) 的判定围绕 e()：
 *   e() == -1 / 502 / 503 / 504 / 404 → x0(false) 记一次失败
 *   其它 → x0(true)
 * 所以默认状态码必须是 -1，不能是 200。
 */
public final class ExecResponse {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    /** 对应 sys/d#e()，默认 -1 */
    private int code = -1;
    /** 对应 sys/d 的 body 字节 */
    private byte[] body = new byte[0];
    /** 对应 sys/d#b()，键统一小写，取值只保留第一个 */
    private final Map<String, String> headers = new LinkedHashMap<>();

    /** 对应 sys/d#a() */
    String text() {
        return body == null ? "" : new String(body, UTF8);
    }

    /** 对应 sys/d#d() */
    byte[] bytes() {
        return body == null ? new byte[0] : body;
    }

    /** 对应 sys/d#e() */
    int code() {
        return code;
    }

    void setCode(int code) {
        this.code = code;
    }

    /** 对应 sys/d#i(byte[]) */
    void setBytes(byte[] body) {
        this.body = body == null ? new byte[0] : body;
    }

    /** 对应 sys/d#b()：按名字取响应头，大小写不敏感，没有返回空串 */
    String header(String name) {
        if (name == null) {
            return "";
        }
        String value = headers.get(name.toLowerCase(java.util.Locale.ROOT));
        return value == null ? "" : value;
    }

    void putHeader(String name, String value) {
        if (name == null || value == null) {
            return;
        }
        String key = name.toLowerCase(java.util.Locale.ROOT);
        if (!headers.containsKey(key)) {
            headers.put(key, value);
        }
    }
}
