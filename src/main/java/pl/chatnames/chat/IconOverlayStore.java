package pl.chatnames.chat;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class IconOverlayStore {

    private static final int MAX = 500;

    private static final Map<String, String> store = Collections.synchronizedMap(
            new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > MAX;
                }
            }
    );

    public static void put(String lineText, String nick) {
        if (lineText == null || nick == null) return;
        store.put(lineText, nick);
    }

    public static String get(String lineText) {
        if (lineText == null) return null;
        return store.get(lineText);
    }

    public static void clear() {
        store.clear();
    }
}
