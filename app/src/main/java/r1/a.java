package r1;

/**
 * 原版 r1.a 在本项目的等价实现。
 *
 * 原版是一个 native 字符串解密器：
 *     a(byte[] 密文, byte[] 密钥) -> String 明文
 *     b(byte[] 密文, byte[] 密钥) -> byte[] 明文   （static native）
 *
 * 两个方法体都在 libfyprotect.so 里，<clinit> 里调
 * Frotect.classesInit0(2) 注册，id = 2。
 *
 * 看起来像「项目自己写的加解密」而不是标准算法，所以我们不重写算法，
 * 直接沿用原版 .so。反正签名已经依赖这个库了，顺带复用没有额外成本。
 */
public final class a {

    static {
        com.xiao.jun.Frotect.classesInit0(2);
    }

    /** 解密成字符串 */
    public native String a(byte[] bArr, byte[] bArr2);

    /** 解密成字节数组 */
    public static native byte[] b(byte[] bArr, byte[] bArr2);
}
