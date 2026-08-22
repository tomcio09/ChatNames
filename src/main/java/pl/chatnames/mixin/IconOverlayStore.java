package pl.chatnames.mixin;

import net.minecraft.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Trzyma mapowanie treść-wiadomości → ikony do wyrenderowania.
 * Prosty LRU cache.
 */
public class IconOverlayStore {
    private static final int MAX = 500;
    private static final Map<String, List<ItemStack>> map = new LinkedHashMap<>(16, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<ItemStack>> eldest) {
            return size() > MAX;
        }
    };

    public static synchronized void register(String key, List<ItemStack> icons) {
        map.put(key, icons);
    }

    public static synchronized List<ItemStack> get(String key) {
        return map.get(key);
    }
}
