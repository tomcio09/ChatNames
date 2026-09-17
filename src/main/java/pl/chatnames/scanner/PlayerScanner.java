package pl.chatnames.scanner;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlayerScanner {
    private final Deque<UUID> scanQueue = new ArrayDeque<>();
    private final Map<UUID, Long> lastSeen = new HashMap<>();
    private final Map<UUID, Integer> equipmentHash = new HashMap<>();
    private final Set<UUID> hasSavedItems = new HashSet<>();

    private int tickCounter = 0;
    private static final int SCAN_INTERVAL = 2; // Szybsze skanowanie
    private static final long FORGET_MS = 30_000L;

    private static final Pattern VALUE_EXTRACTOR = Pattern.compile("(-?\\d+)%");

    private static final Set<String> IGNORED_ITEMS = Set.of(
            "minecraft:compass",
            "minecraft:clock",
            "minecraft:tripwire_hook",
            "minecraft:feather",
            "minecraft:honey_bottle",
            "minecraft:egg",
            "minecraft:enchanted_golden_apple"
    );

    public void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        tickCounter++;

        double range = 64.0;
        List<AbstractClientPlayerEntity> nearby = new ArrayList<>();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            if (p.squaredDistanceTo(mc.player) <= range * range) {
                nearby.add(p);
            }
        }

        long now = System.currentTimeMillis();

        for (AbstractClientPlayerEntity p : nearby) {
            UUID id = p.getUuid();
            boolean isNew = !lastSeen.containsKey(id);
            lastSeen.put(id, now);

            if (isNew && !scanQueue.contains(id)) {
                scanQueue.addLast(id);
            }

            int hash = computeEquipmentHash(p);
            Integer old = equipmentHash.get(id);
            if (old == null || old != hash) {
                equipmentHash.put(id, hash);
                if (!isNew && !scanQueue.contains(id)) {
                    scanQueue.addLast(id);
                }
            }
        }

        Iterator<Map.Entry<UUID, Long>> it = lastSeen.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (now - e.getValue() > FORGET_MS) {
                UUID id = e.getKey();
                if (!hasSavedItems.contains(id)) {
                    it.remove();
                    equipmentHash.remove(id);
                    scanQueue.remove(id);
                }
            }
        }

        if (tickCounter % SCAN_INTERVAL == 0 && !scanQueue.isEmpty()) {
            UUID id = scanQueue.pollFirst();
            AbstractClientPlayerEntity target = findPlayer(mc, id);
            if (target != null) {
                scanPlayer(target);
            }
        }
    }

    private AbstractClientPlayerEntity findPlayer(MinecraftClient mc, UUID id) {
        if (mc.world == null) return null;
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p.getUuid().equals(id)) return p;
        }
        return null;
    }

    private int computeEquipmentHash(AbstractClientPlayerEntity p) {
        int h = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack st = p.getEquippedStack(slot);
            if (!st.isEmpty()) {
                h = 31 * h + Registries.ITEM.getId(st.getItem()).toString().hashCode();
                CustomModelDataComponent cmd = st.get(DataComponentTypes.CUSTOM_MODEL_DATA);
                if (cmd != null) {
                    h = 31 * h + cmd.hashCode();
                }
            }
        }
        return h;
    }

    private void scanPlayer(AbstractClientPlayerEntity player) {
        ServerConfig sc = ConfigManager.getCurrentServer();
        if (sc == null) return;

        String nick = player.getGameProfile().getName();
        if (nick == null) return;

        List<PlayerData.StoredItem> premiumFound = new ArrayList<>();
        List<PlayerData.StoredItem> lowTierFound = new ArrayList<>();
        Integer netheriteSwordDmg = null;
        Integer diamondSwordDmg = null;

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack st = player.getEquippedStack(slot);
            if (st.isEmpty()) continue;

            String itemId = Registries.ITEM.getId(st.getItem()).toString();

            if (IGNORED_ITEMS.contains(itemId)) continue;

            CustomModelDataComponent cmdComp = st.get(DataComponentTypes.CUSTOM_MODEL_DATA);
            Integer cmd = null;
            if (cmdComp != null) {
                try {
                    var floats = cmdComp.floats();
                    if (floats != null && !floats.isEmpty()) {
                        cmd = floats.get(0).intValue();
                    }
                } catch (Exception ignored) {}
            }

            ItemCategory category = classifyItem(itemId, cmd, st);
            if (category == ItemCategory.NONE) continue;

            Integer dmgPercent = null;
            if (itemId.equals("minecraft:netherite_sword")) {
                dmgPercent = extractDamagePercent(st);
                netheriteSwordDmg = dmgPercent;
            } else if (itemId.equals("minecraft:diamond_sword")) {
                dmgPercent = extractDamagePercent(st);
                diamondSwordDmg = dmgPercent;
            }

            PlayerData.StoredItem storedItem = new PlayerData.StoredItem(itemId, cmd, dmgPercent);
            if (category == ItemCategory.PREMIUM) {
                premiumFound.add(storedItem);
            } else {
                lowTierFound.add(storedItem);
            }
        }

        boolean hasPremium = !premiumFound.isEmpty();
        boolean hasLowTier = !lowTierFound.isEmpty();

        if (hasPremium || hasLowTier) {
            PlayerData pd = sc.getOrCreate(nick);
            
            if (hasPremium) {
                pd.items = mergeItems(pd.items, premiumFound);
                if (netheriteSwordDmg != null) pd.swordDamagePercent = netheriteSwordDmg;
                // Jeśli ma premium, wyczyść lowTier - to lepszy gracz
                pd.lowTierItems.clear();
                pd.diamondSwordDamagePercent = null;
            } else if (hasLowTier) {
                // Tylko lowTier - ale nie nadpisuj jeśli miał premium wcześniej
                if (pd.items.isEmpty()) {
                    pd.lowTierItems = mergeItems(pd.lowTierItems, lowTierFound);
                    if (diamondSwordDmg != null) pd.diamondSwordDamagePercent = diamondSwordDmg;
                }
            }
            
            hasSavedItems.add(player.getUuid());
            ConfigManager.save();
        }
    }

    private enum ItemCategory { PREMIUM, LOW_TIER, NONE }

    private ItemCategory classifyItem(String itemId, Integer cmd, ItemStack st) {
        // PREMIUM: netherite, elytra, custom model data
        if (isNetherite(itemId)) return ItemCategory.PREMIUM;
        if (st.getItem() == Items.ELYTRA) return ItemCategory.PREMIUM;
        if (cmd != null) return ItemCategory.PREMIUM;

        // LOW-TIER: diamentowe zbroje/narzędzia/miecz, trident, iron pickaxe, dripstone itp.
        if (isDiamond(itemId)) return ItemCategory.LOW_TIER;
        if (itemId.equals("minecraft:trident")) return ItemCategory.LOW_TIER;
        if (isIronTool(itemId)) return ItemCategory.LOW_TIER;
        if (itemId.equals("minecraft:pointed_dripstone")) return ItemCategory.LOW_TIER;

        return ItemCategory.NONE;
    }

    private boolean isNetherite(String itemId) {
        return itemId.startsWith("minecraft:netherite_");
    }

    private boolean isDiamond(String itemId) {
        return itemId.startsWith("minecraft:diamond_");
    }

    private boolean isIronTool(String itemId) {
        return itemId.equals("minecraft:iron_pickaxe")
                || itemId.equals("minecraft:iron_sword")
                || itemId.equals("minecraft:iron_axe")
                || itemId.equals("minecraft:iron_shovel")
                || itemId.equals("minecraft:iron_hoe");
    }

    private List<PlayerData.StoredItem> mergeItems(List<PlayerData.StoredItem> existing, List<PlayerData.StoredItem> found) {
        List<PlayerData.StoredItem> result = new ArrayList<>(existing);
        for (PlayerData.StoredItem ni : found) {
            boolean dup = false;
            for (PlayerData.StoredItem ex : result) {
                if (Objects.equals(ex.itemId, ni.itemId) && Objects.equals(ex.customModelData, ni.customModelData)) {
                    dup = true;
                    if (ni.damagePercent != null) ex.damagePercent = ni.damagePercent;
                    break;
                }
            }
            if (!dup) result.add(ni);
        }
        return result;
    }

    private Integer extractDamagePercent(ItemStack st) {
        LoreComponent lore = st.get(DataComponentTypes.LORE);
        if (lore == null) return null;
        for (Text line : lore.lines()) {
            String plain = line.getString();
            if (plain.contains("Dodatkowe")) {
                Matcher m = VALUE_EXTRACTOR.matcher(plain);
                if (m.find()) {
                    try {
                        return Integer.parseInt(m.group(1));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return null;
    }
}
