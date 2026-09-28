package pl.chatnames.chat;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class IconOverlayStore {
    private static final int MAX = 500;
    private static final Map<String, String> cache = Collections.synchronizedMap(
            new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > MAX;
                }
            }
    );

    public static String getNickForLine(String lineStr, String chatFormat) {
        if (lineStr == null || lineStr.isEmpty()) return null;
        String res = cache.get(lineStr);
        if (res != null) {
            return res.isEmpty() ? null : res;
        }

        ChatFormatParser.ParseResult parsed = ChatFormatParser.parse(lineStr, chatFormat);
        String nick = (parsed != null && parsed.nick() != null) ? parsed.nick() : "";
        cache.put(lineStr, nick);
        return nick.isEmpty() ? null : nick;
    }

    public static void clear() {
        cache.clear();
    }
}
