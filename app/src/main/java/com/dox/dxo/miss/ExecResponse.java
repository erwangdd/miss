package com.dox.dxo.miss;

import java.nio.charset.Charset;

/**
 * 接口原始返回，对应原版 Lcom/xiao/jun/bean/sys/d（下文简称「响应包装」）。
 *
 * 原版这个类只有 4 个有效成员：
 *   a() —— 把字节按 UTF-8 转字符串，业务层拿它去喂 bi/n 解析
 *   d() —— 原始字节，图片 / 验证码走这里
 *   e() —— HTTP 状态码，默认 -1（表示压根没连上）
 *   i(byte[]) —— 异常分支里把异常信息塞进 body，方便上层统一读
 *
 * h4/h#s(Call) 的判定就是围绕 e() 做的：
 *   e() == -1 / 502 / 503 / 504 / 404 → x0(false) 记一次失败
 *   其它 → x0(true)
 * 所以这个类的默认状态码必须是 -1，不能是 200。
 */
public final class ExecResponse {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    /** 对应 sys/d#e()，默认 -1：没发出去 / 没拿到响应 */
    private int code = -1;
    /** 对应 sys/d 的 body 字节 */
    private byte[] body = new byte[0];

    /** 对应 sys/d#a()：body 按 UTF-8 转字符串 */
    String text() {
        return body == null ? "" : new String(body, UTF8);
    }

    /** 对应 sys/d#d()：原始字节 */
    byte[] bytes() {
        return body == null ? new byte[0] : body;
    }

    /** 对应 sys/d#e()：HTTP 状态码 */
    int code() {
        return code;
    }

    void setCode(int code) {
        this.code = code;
    }

    /** 对应 sys/d#i(byte[])：异常分支把 message 塞进来 */
    void setBytes(byte[] body) {
        this.body = body == null ? new byte[0] : body;
    }
}
