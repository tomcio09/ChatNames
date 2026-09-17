package pl.chatnames.config;

import java.util.ArrayList;
import java.util.List;

public class PlayerData {
    public String nick;
    public boolean blocked = false;
    public boolean notify = false;
    
    // Itemy premium: netherite, elytra, custom model data
    public List<StoredItem> items = new ArrayList<>();
    
    // Itemy low-tier: diamentowe, tridenty, iron itd.
    public List<StoredItem> lowTierItems = new ArrayList<>();
    
    public Integer swordDamagePercent = null;           // Netherite miecz
    public Integer diamondSwordDamagePercent = null;    // Diamentowy miecz

    public PlayerData() {}

    public PlayerData(String nick) {
        this.nick = nick;
    }

    public static class StoredItem {
        public String itemId;
        public Integer customModelData;
        public Integer damagePercent;

        public StoredItem() {}

        public StoredItem(String itemId, Integer cmd, Integer dmg) {
            this.itemId = itemId;
            this.customModelData = cmd;
            this.damagePercent = dmg;
        }
    }
}
