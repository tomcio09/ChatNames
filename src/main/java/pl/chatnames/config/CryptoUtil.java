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
        SecretKeyFactory factory = SecretKeyFactory.getInstance(Xor.d(new byte[]{(byte)0x2A, (byte)0x38, (byte)0x31, (byte)0x3E, (byte)0x3C, (byte)0x48, (byte)0x2D, (byte)0x13, (byte)0x0E, (byte)0x12, (byte)0x32, (byte)0x17, (byte)0x1B, (byte)0x19, (byte)0x29, (byte)0x32, (byte)0x3B, (byte)0x48, (byte)0x4F, (byte)0x4C})); // PBKDF2WithHmacSHA256
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        cachedKey = new SecretKeySpec(keyBytes, Xor.d(new byte[]{(byte)0x3B, (byte)0x3F, (byte)0x29})); // AES
        return cachedKey;
    }

    private static String getHardwareId() {
        StringBuilder sb = new StringBuilder();
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0x15, (byte)0x09, (byte)0x54, (byte)0x14, (byte)0x1B, (byte)0x17, (byte)0x1F}), "?")); // os.name
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0x15, (byte)0x09, (byte)0x54, (byte)0x1B, (byte)0x08, (byte)0x19, (byte)0x12}), "?")); // os.arch
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0x0F, (byte)0x09, (byte)0x1F, (byte)0x08, (byte)0x54, (byte)0x14, (byte)0x1B, (byte)0x17, (byte)0x1F}), "?")); // user.name
        sb.append(System.getProperty(Xor.d(new byte[]{(byte)0x0F, (byte)0x09, (byte)0x1F, (byte)0x08, (byte)0x54, (byte)0x12, (byte)0x15, (byte)0x17, (byte)0x1F}), "?")); // user.home
        return sb.toString();
    }

    public static String encrypt(String data) throws Exception {
        SecretKey key = getKey();
        byte[] iv = new byte[GCM_IV_LENGTH];
        new SecureRandom().nextBytes(iv);
        Cipher cipher = Cipher.getInstance(Xor.d(new byte[]{(byte)0x3B, (byte)0x3F, (byte)0x29, (byte)0x55, (byte)0x3D, (byte)0x39, (byte)0x37, (byte)0x55, (byte)0x34, (byte)0x15, (byte)0x2A, (byte)0x1B, (byte)0x1E, (byte)0x1E, (byte)0x13, (byte)0x14, (byte)0x1D})); // AES/GCM/NoPadding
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
        Cipher cipher = Cipher.getInstance(Xor.d(new byte[]{(byte)0x3B, (byte)0x3F, (byte)0x29, (byte)0x55, (byte)0x3D, (byte)0x39, (byte)0x37, (byte)0x55, (byte)0x34, (byte)0x15, (byte)0x2A, (byte)0x1B, (byte)0x1E, (byte)0x1E, (byte)0x13, (byte)0x14, (byte)0x1D})); // AES/GCM/NoPadding
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
        byte[] plain = cipher.doFinal(ciphertext);
        return new String(plain, StandardCharsets.UTF_8);
    }
}
