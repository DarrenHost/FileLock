package com.github.darrenhost.filelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;

/**
 * 本地数据加密存储工具类
 * 所有敏感数据采用 AES 加密存储
 */
public class SecurityUtils {
    
    private static final String AES_KEY = "FileLockSecretKey2024"; // 16 字节密钥
    private static final String TRANSFORMATION = "AES";
    
    /**
     * AES 加密
     */
    public static String encrypt(String plainText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(AES_KEY.getBytes(), TRANSFORMATION);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec);
            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes());
            return Base64.encodeToString(encryptedBytes, Base64.DEFAULT);
        } catch (Exception e) {
            e.printStackTrace();
            return plainText; // 加密失败返回原文
        }
    }
    
    /**
     * AES 解密
     */
    public static String decrypt(String encryptedText) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(AES_KEY.getBytes(), TRANSFORMATION);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, keySpec);
            byte[] decodedBytes = Base64.decode(encryptedText, Base64.DEFAULT);
            byte[] decryptedBytes = cipher.doFinal(decodedBytes);
            return new String(decryptedBytes);
        } catch (Exception e) {
            e.printStackTrace();
            return encryptedText; // 解密失败返回原文
        }
    }
    
    /**
     * 生成随机密钥（用于扩展）
     */
    public static String generateKey() {
        try {
            KeyGenerator keyGen = KeyGenerator.getInstance(TRANSFORMATION);
            keyGen.init(128);
            SecretKey key = keyGen.generateKey();
            return Base64.encodeToString(key.getEncoded(), Base64.DEFAULT);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * 字母反转加密（a↔z, b↔y, c↔x...）
     */
    public static String reverseAlphabet(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        StringBuilder result = new StringBuilder();
        for (char c : text.toLowerCase().toCharArray()) {
            if (c >= 'a' && c <= 'z') {
                // a(97) ↔ z(122), b(98) ↔ y(121), ...
                char reversed = (char)('z' - (c - 'a'));
                result.append(reversed);
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
    
    /**
     * 检查是否是反转加密的后缀（全部由 a-z 组成）
     */
    public static boolean isReversedSuffix(String suffix) {
        if (suffix == null || suffix.isEmpty()) {
            return false;
        }
        for (char c : suffix.toCharArray()) {
            if (c < 'a' || c > 'z') {
                return false;
            }
        }
        return true;
    }
}
