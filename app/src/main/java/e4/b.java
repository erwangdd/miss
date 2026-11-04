package e4;

import q1.a;

/**
 * 原版 e4.b 在本项目的等价实现（字符串解密入口）。
 *
 * 原版整类只有两个成员：
 *     static final r1.a a = new r1.a();        // <clinit> 里建好
 *     static String a(String 密文, String 密钥)  // 解密
 *
 * 反编译出来的字节码就是：
 *     q1.a.a(密文, 0) -> byte[]
 *     q1.a.a(密钥, 0) -> byte[]
 *     new r1.a().a(密文, 密钥) -> String
 *
 * 也就是把两个 Base64 串解成字节，再交给 native r1.a 解密。
 * 原版里大量 Le4/b;->a("...","...") 的调用就是这一条链。
 *
 * 注意：本项目按用户要求不搬运这套字符串加密，业务文案一律写明文。
 * 这里保留它，只是因为 native 的签名函数 g() 内部会调它来解出
 * 请求路径之类的内容，删掉的话签名会直接抛 NoClassDefFoundError。
 */
public final class b {

    private static final r1.a a = new r1.a();

    private b() {
    }

    /**
     * @param cipher Base64 密文
     * @param key    Base64 密钥
     * @return 解密后的明文字符串
     */
    public static String a(String cipher, String key) {
        return a.a(
                q1.a.a(cipher, 0),
                q1.a.a(key, 0)
        );
    }
}
