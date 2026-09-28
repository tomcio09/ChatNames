package pl.chatnames.util;

public class Xor {
    private static final int KEY = 0x7A;

    public static String d(byte[] data) {
        byte[] out = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            out[i] = (byte) (data[i] ^ KEY);
        }
        return new String(out);
    }
}
