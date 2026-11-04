package com.xiao.jun.util.encrypt;

/**
 * 原版 com.xiao.jun.util.encrypt.StringEncoding 的等价实现。
 *
 * 原版里就三个成员，全部与 XOR 有关：
 *     <clinit>  : Frotect.classesInit0(1)（id = 1）
 *     xor(II[B[B)[B : private static native
 *     xor([B[B)[B   : public  static native
 *
 * 两个方法体都在 libfyprotect.so 里。签名链（n4.i1#g）内部会走到
 * 这里来做字符串解密，所以类必须存在且方法签名一致，否则 native
 * 抛 NoClassDefFoundError / NoSuchMethodError。
 *
 * 按用户要求，我们自己的业务代码不使用这套加密，一律写明文；
 * 这个类只是为了让原版签名逻辑跑得起来。
 */
public final class StringEncoding {

    static {
        com.xiao.jun.Frotect.classesInit0(1);
    }

    private static native byte[] xor(int i, int i2, byte[] bArr, byte[] bArr2);

    public static native byte[] xor(byte[] bArr, byte[] bArr2);
}
