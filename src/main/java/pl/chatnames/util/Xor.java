package pl.chatnames.util;

import java.nio.charset.StandardCharsets;

public final class Xor {
    private static final byte KEY = 0x7A;

    public static String d(byte[] enc) {
        byte[] res = new byte[enc.length];
        for (int i = 0; i < enc.length; i++) {
            res[i] = (byte) (enc[i] ^ KEY);
        }
        return new String(res, StandardCharsets.UTF_8);
    }
}
