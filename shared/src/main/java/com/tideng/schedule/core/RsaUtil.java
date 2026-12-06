package com.tideng.schedule.core;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import javax.crypto.Cipher;

/**
 * 学校登录页的加密方式：RSA 1024 位、PKCS#1 v1.5、每字段单独加密、结果 base64。
 * 公钥写死在学校那个 JsEncryptHelper.js 里，跟浏览器用的是同一把。
 *
 * 这一段是纯 Java，不碰任何安卓 API，以后想搬到电脑上跑也能原样用。
 */
public final class RsaUtil {

    /** 学校 JsEncryptHelper.js 里的 publicKey，原样搬过来 */
    public static final String PUB_KEY_B64 =
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCC0hrRIjb3noDWNtbDpANbjt5Iwu2NFeDwU16Ec87ToqeoIm2KI+cOs81JP9aTDk/jkAlU97mN8wZkEMDr5utAZtMVht7GLX33Wx9XjqxUsDfsGkqNL8dXJklWDu9Zh80Ui2Ug+340d5dZtKtd+nv09QZqGjdnSp9PTfFDBY133QIDAQAB";

    private RsaUtil() {
    }

    /**
     * 加密一个字符串，返回 base64 密文（1024 位公钥固定 172 个字符）。
     * 加密失败直接抛 RuntimeException —— 这一步失败说明公钥坏了，不该静默。
     */
    public static String encrypt(String plain) {
        if (plain == null) plain = "";
        try {
            byte[] der = Base64.getDecoder().decode(PUB_KEY_B64);
            PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] out = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new RuntimeException("RSA 加密失败：" + e.getMessage(), e);
        }
    }
}
