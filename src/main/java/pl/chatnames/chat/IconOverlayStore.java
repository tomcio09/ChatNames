package pl.chatnames.chat;

import pl.chatnames.config.PlayerData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Przechowuje mapowanie: treść wiadomości (bez kolorów) -> PlayerData
 * używane do renderowania ikonek/procentu miecza jako overlay na chacie.
 */
public class IconOverlayStore {
    private static final int MAX = 500;
    private static final Map<String, PlayerData> map = new LinkedHashMap<>(16, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, PlayerData> eldest) {
            return size() > MAX;
        }
    };

    public static synchronized void register(String key, PlayerData pd) {
        if (key == null) return;
        map.put(key, pd);
    }

    public static synchronized PlayerData get(String key) {
        if (key == null) return null;
        return map.get(key);
    }
}
