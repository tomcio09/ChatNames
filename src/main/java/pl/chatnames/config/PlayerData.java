package pl.chatnames.config;

import java.util.ArrayList;
import java.util.List;

public class PlayerData {
    public boolean blocked = false;
    public boolean notify = false;
    public List<StoredItem> items = new ArrayList<>();
    public List<StoredItem> lowTierItems = new ArrayList<>();
    public int swordDamagePercent = -1;
    public int diamondSwordDamagePercent = -1;
    public long addedTimestamp = System.currentTimeMillis();

    public static class StoredItem {
        public String itemId;
        public int customModelData;
        public int damagePercent;

        public StoredItem() {}

        public StoredItem(String itemId, int customModelData, int damagePercent) {
            this.itemId = itemId;
            this.customModelData = customModelData;
            this.damagePercent = damagePercent;
        }
    }
}
