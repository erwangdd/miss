package com.dox.dxo;

import android.util.Base64;
import android.util.Log;

import java.nio.charset.Charset;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 接口加解密（对应原版 n4.i1 里的 native 加解密，已完全逆向成纯 Java）。
 *
 * 原版请求 / 响应走的是同一套例程，只有密钥来源不同：
 *
 *   请求体：key = sign 的前 16 个字符（ASCII），iv = sign 的 16~32 个字符（ASCII）
 *   响应体：key = 固定串 "XiongDi*BieGaoLe"，iv = 固定串 "2@s(d&*^e%+adf1s"
 *
 * 两边都有一个额外的混淆步骤：加密之后要把密文的第一个 16 字节块整体倒序，
 * 解密之前要先把第一个 16 字节块倒序还原。少了这一步 AES 会解出乱码。
 *
 * 最后统一 Base64 编码 / 解码。
 */
final class ApiCrypto {

    private static final String TAG = "ApiCrypto";

    /** 响应体固定密钥（原版 native 里的常量，已实测验证） */
    static final String RESP_KEY = "XiongDi*BieGaoLe";
    static final String RESP_IV = "2@s(d&*^e%+adf1s";

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int BLOCK = 16;

    private ApiCrypto() {
    }

    /**
     * 请求体加密。
     *
     * @param sign  本次请求的签名（32 位 hex），前 32 个字符正好拆成 key + iv
     * @param plain 明文 JSON
     * @return Base64 密文；失败返回 null
     */
    static String encryptBody(String sign, String plain) {
        if (sign == null || sign.length() < 32 || plain == null) {
            return null;
        }
        try {
            byte[] key = sign.substring(0, 16).getBytes(UTF8);
            byte[] iv = sign.substring(16, 32).getBytes(UTF8);
            byte[] ct = aes(Cipher.ENCRYPT_MODE, plain.getBytes(UTF8), key, iv);
            if (ct == null) {
                return null;
            }
            reverseFirstBlock(ct);
            return Base64.encodeToString(ct, Base64.NO_WRAP);
        } catch (Exception e) {
            Log.e(TAG, "encryptBody failed", e);
            return null;
        }
    }

    /**
     * 响应体解密。
     *
     * 注意：curl / OkHttp 直连拿到的是「单层 Base64」；
     * 而抓包工具 MCP 里看到的 body 会多包一层（Base64 的 Base64），
     * 这里按直连情况处理，只解一层。
     *
     * @return 明文 JSON；失败返回 null
     */
    static String decryptResp(String base64) {
        if (base64 == null) {
            return null;
        }
        try {
            String text = base64.trim();
            if (text.isEmpty()) {
                return null;
            }
            byte[] ct = Base64.decode(text, Base64.DEFAULT);
            if (ct.length < BLOCK) {
                return null;
            }
            reverseFirstBlock(ct);
            byte[] pt = aes(Cipher.DECRYPT_MODE, ct, RESP_KEY.getBytes(UTF8), RESP_IV.getBytes(UTF8));
            return pt == null ? null : new String(pt, UTF8);
        } catch (Exception e) {
            Log.e(TAG, "decryptResp failed", e);
            return null;
        }
    }

    /** 把数组的第一个 16 字节块整体倒序（加密后 / 解密前各做一次） */
    private static void reverseFirstBlock(byte[] data) {
        for (int i = 0; i < BLOCK / 2; i++) {
            byte tmp = data[i];
            data[i] = data[BLOCK - 1 - i];
            data[BLOCK - 1 - i] = tmp;
        }
    }

    private static byte[] aes(int mode, byte[] input, byte[] key, byte[] iv) {
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            return cipher.doFinal(input);
        } catch (Exception e) {
            Log.e(TAG, "aes failed mode=" + mode, e);
            return null;
        }
    }
}
