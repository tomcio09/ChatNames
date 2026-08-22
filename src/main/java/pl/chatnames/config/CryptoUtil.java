package pl.chatnames.config;

import pl.chatnames.util.Xor;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

public class CryptoUtil {
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256;

    private static final byte[] EMBEDDED_SALT = new byte[]{
            (byte) 0xA3, (byte) 0x7F, (byte) 0x12, (byte) 0xB4,
            (byte) 0x9C, (byte) 0x2D, (byte) 0xE8, (byte) 0x51,
            (byte) 0x66, (byte) 0xF3, (byte) 0x08, (byte) 0xAA,
            (byte) 0x4D, (byte) 0xC7, (byte) 0x91, (byte) 0x2E
    };

    private static SecretKey cachedKey;

    private static SecretKey getKey() throws Exception {
        if (cachedKey != null) return cachedKey;
        String hwId = getHardwareId();
        PBEKeySpec spec = new PBEKeySpec(hwId.toCharArray(), EMBEDDED_SALT, PBKDF2_ITERATIONS, KEY_LENGTH);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(Xor.d(new byte[]{(byte)0x8E, (byte)0xEE, (byte)0xEF, (byte)0xAA, (byte)0x4B, (byte)0x44, (byte)0x4C, (byte)0xA3, (byte)0xC0, (byte)0xD6, (byte)0xBE, (byte)0x44, (byte)0x4E, (byte)0x45, (byte)0x99, (byte)0xDA, (byte)0xE6, (byte)0xA6, (byte)0x46})); // PBKDF2WithHmacSHA256
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        cachedKey = new SecretKeySpec(keyBytes, Xor.d(new byte[]{(byte)0x9F, (byte)0xE6, (byte)0xED})); // AES
        return cachedKey;
    }

    private static String getHardwareId() {
        StringBuilder sb = new StringBuilder();
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0xB1, (byte)0xDC, (byte)0x90, (byte)0xD1, (byte)0x16, (byte)0x72, (byte)0x56}), "?")); // os.name
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0xB1, (byte)0xDC, (byte)0x90, (byte)0xDE, (byte)0x05, (byte)0x7E, (byte)0x5B}), "?")); // os.arch
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0xAA, (byte)0xDC, (byte)0x9B, (byte)0xCD, (byte)0x59, (byte)0x73, (byte)0x5C, (byte)0x9A}), "?")); // user.name
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0xAA, (byte)0xDC, (byte)0x9B, (byte)0xCD, (byte)0x59, (byte)0x75, (byte)0x5E, (byte)0x9A, (byte)0xC8}), "?")); // user.home
        return sb.toString();
    }

    public static String encrypt(String data) throws Exception {
        SecretKey key = getKey();
        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);
        Cipher cipher = Cipher.getInstance(Xor.d(new byte[]{(byte)0x9F, (byte)0xE6, (byte)0xED, (byte)0xD0, (byte)0x30, (byte)0x5E, (byte)0x7E, (byte)0xDF, (byte)0xDE, (byte)0xD0, (byte)0xBD, (byte)0x13, (byte)0x77, (byte)0x5B, (byte)0xBA, (byte)0xDC, (byte)0xDB})); // AES/GCM/NoPadding
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        byte[] ciphertext = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        byte[] combined = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
        return Base64.getEncoder().encodeToString(combined);
    }

    public static String decrypt(String encoded) throws Exception {
        SecretKey key = getKey();
        byte[] combined = Base64.getDecoder().decode(encoded);
        byte[] iv = new byte[GCM_IV_LENGTH];
        System.arraycopy(combined, 0, iv, 0, iv.length);
        byte[] ciphertext = new byte[combined.length - iv.length];
        System.arraycopy(combined, iv.length, ciphertext, 0, ciphertext.length);
        Cipher cipher = Cipher.getInstance(Xor.d(new byte[]{(byte)0x9F, (byte)0xE6, (byte)0xED, (byte)0xD0, (byte)0x30, (byte)0x5E, (byte)0x7E, (byte)0xDF, (byte)0xDE, (byte)0xD0, (byte)0xBD, (byte)0x13, (byte)0x77, (byte)0x5B, (byte)0xBA, (byte)0xDC, (byte)0xDB})); // AES/GCM/NoPadding
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        byte[] plain = cipher.doFinal(ciphertext);
        return new String(plain, StandardCharsets.UTF_8);
    }
}
