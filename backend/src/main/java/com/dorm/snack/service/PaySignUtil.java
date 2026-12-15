package com.dorm.snack.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 对齐微信支付 APIv3 的签名 / 验签与 AES-256-GCM 资源解密。
 * 注意：课程项目没有微信商户资质，这里使用 Mock 商户号与 Mock APIv3 密钥，
 * 仅复用其协议格式，不代表真实微信支付环境。
 */
@Component
public class PaySignUtil {

    private final String apiV3Key;
    private static final SecureRandom RANDOM = new SecureRandom();

    public PaySignUtil(@Value("${app.pay.api-v3-key}") String apiV3Key) {
        this.apiV3Key = apiV3Key;
    }

    /** 微信 v3 签名串：timestamp\nnonce\nbody\n，使用 HMAC-SHA256 代替商户私钥 RSA。 */
    public String sign(String timestamp, String nonce, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(apiV3Key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal((timestamp + "\n" + nonce + "\n" + body + "\n").getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalStateException("签名失败", e);
        }
    }

    public boolean verify(String timestamp, String nonce, String body, String signature) {
        String expected = sign(timestamp, nonce, body);
        return expected.equals(signature);
    }

    public String nonce() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).substring(0, 16);
    }

    public String encryptResource(String plainJson) {
        try {
            byte[] nonce = new byte[12];
            RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(apiV3Key.getBytes(StandardCharsets.UTF_8), "AES"),
                    new GCMParameterSpec(128, nonce));
            cipher.updateAAD("transaction".getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plainJson.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted) + "|" + Base64.getEncoder().encodeToString(nonce);
        } catch (Exception e) {
            throw new IllegalStateException("加密资源失败", e);
        }
    }

    public String decryptResource(String ciphertext, String nonceBase64, String associatedData) {
        try {
            byte[] data = Base64.getDecoder().decode(ciphertext);
            byte[] nonce = Base64.getDecoder().decode(nonceBase64);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,
                    new SecretKeySpec(apiV3Key.getBytes(StandardCharsets.UTF_8), "AES"),
                    new GCMParameterSpec(128, nonce));
            cipher.updateAAD((associatedData == null ? "" : associatedData).getBytes(StandardCharsets.UTF_8));
            return new String(cipher.doFinal(data), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("解密回调资源失败", e);
        }
    }
}
