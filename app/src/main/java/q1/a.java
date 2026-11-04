package q1;

import android.util.Base64;

/**
 * 原版 q1.a 在本项目的等价实现（只保留被用到的那一个方法）。
 *
 * 原版这三个方法是：
 *     a(String, int)        -> Base64 解码（内部调用 b）
 *     b(byte[], int)        -> 取整个数组去解码
 *     c(byte[], int, int, int) -> 真正的解码循环（内部是 q1.a$b）
 *
 * 我们这里只需要「把 Base64 字符串解成 byte[]」，
 * 直接交给 android.util.Base64 即可，flags 传 0 和原版默认行为一致。
 */
public final class a {

    private a() {
    }

    public static byte[] a(String str, int flags) {
        return Base64.decode(str, flags);
    }

    public static byte[] b(byte[] bArr, int flags) {
        return Base64.decode(bArr, flags);
    }
}
