package pl.chatnames.config;

import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class PlayerData {
    public String nick;
    public boolean blocked = false;
    public boolean notify = false;
    public List<StoredItem> items = new ArrayList<>();
    public Integer swordDamagePercent = null; // null jeśli brak

    public PlayerData() {}

    public PlayerData(String nick) {
        this.nick = nick;
    }

    public static class StoredItem {
        public String itemId; // np. "minecraft:netherite_sword"
        public Integer customModelData; // null jeśli brak
        public Integer damagePercent; // dla mieczy

        public StoredItem() {}

        public StoredItem(String itemId, Integer cmd, Integer dmg) {
            this.itemId = itemId;
            this.customModelData = cmd;
            this.damagePercent = dmg;
        }
    }
}
