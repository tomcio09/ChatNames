package pl.chatnames.util;

import java.nio.charset.StandardCharsets;

public final class Xor {
    private static final byte[] K = new byte[]{(byte) 0xDE, (byte) 0xAD, (byte) 0xBE, (byte) 0xEF, (byte) 0x77, (byte) 0x13, (byte) 0x37};

    public static String d(byte[] enc) {
        byte[] res = new byte[enc.length];
        for (int i = 0; i < enc.length; i++) {
            res[i] = (byte) (enc[i] ^ K[i % K.length] ^ (i * 17));
        }
        return new String(res, StandardCharsets.UTF_8);
    }
}
