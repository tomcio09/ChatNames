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
import pl.chatnames.util.Xor;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlayerScanner {
    private final Deque<UUID> scanQueue = new ArrayDeque<>();
    private final Map<UUID, Long> lastSeen = new HashMap<>();
    private final Map<UUID, Integer> equipmentHash = new HashMap<>();
    private final Set<UUID> hasSavedItems = new HashSet<>();

    private int tickCounter = 0;
    private static final int SCAN_INTERVAL = 5;
    private static final long FORGET_MS = 30_000L;

    // "Dodatkowe obrażenia\\s+(-?\\d+)%" w zaszyfrowanej postaci
    private static final Pattern DAMAGE_PATTERN = Pattern.compile(Xor.d(new byte[]{
            (byte)0x9A, (byte)0x42, (byte)0xD6, (byte)0xCE, (byte)0x03, (byte)0x7E, (byte)0x54, (byte)0x99,
            (byte)0xC7, (byte)0xD6, (byte)0xBF, (byte)0x58, (byte)0x5D, (byte)0x78, (byte)0xBC, (byte)0x39,
            (byte)0xA3, (byte)0x8C, (byte)0x04, (byte)0x70, (byte)0x66, (byte)0xA7, (byte)0xDF, (byte)0xEE,
            (byte)0x8B, (byte)0x1B, (byte)0x79, (byte)0x02, (byte)0x95, (byte)0xD4, (byte)0x9E, (byte)0xDB
    }));

    private static final Set<String> IGNORED_ITEMS = Set.of(
            Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x53, (byte)0x50, (byte)0x56, (byte)0xAE}), // minecraft:compass
            Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x53, (byte)0x5B, (byte)0x50}), // minecraft:clock
            Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x47, (byte)0x42, (byte)0x5C, (byte)0xAF, (byte)0xDB, (byte)0xDE, (byte)0x94, (byte)0x38, (byte)0x75, (byte)0x50, (byte)0xB4}), // minecraft:tripwire_hook
            Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x55, (byte)0x55, (byte)0x54, (byte)0xAC, (byte)0xD5, (byte)0xDA}), // minecraft:feather
            Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x5B, (byte)0x5F, (byte)0x53, (byte)0xA3, (byte)0xCB, (byte)0xD7, (byte)0x93, (byte)0x44, (byte)0x6F, (byte)0x5B}), // minecraft:honey_bottle
            Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x56, (byte)0x57, (byte)0x5A}), // minecraft:egg
            Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x56, (byte)0x5E, (byte)0x56, (byte)0xBD, (byte)0xDD, (byte)0xD6, (byte)0x87, (byte)0x35, (byte)0x7D, (byte)0x5F, (byte)0xB3, (byte)0xCA, (byte)0xC5, (byte)0x8C, (byte)0x40, (byte)0x43, (byte)0x5B, (byte)0xAE}) // minecraft:enchanted_golden_apple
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

        List<PlayerData.StoredItem> found = new ArrayList<>();
        Integer swordDmg = null;

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack st = player.getEquippedStack(slot);
            if (st.isEmpty()) continue;

            String itemId = Registries.ITEM.getId(st.getItem()).toString();

            if (IGNORED_ITEMS.contains(itemId)) {
                continue;
            }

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

            boolean interesting = false;
            if (isNetherite(itemId)) interesting = true;
            if (st.getItem() == Items.ELYTRA) interesting = true;
            if (cmd != null) interesting = true;

            if (!interesting) continue;

            Integer dmgPercent = null;
            if (itemId.equals(Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x5D, (byte)0x55, (byte)0x47, (byte)0xB6, (byte)0xD0, (byte)0xD5, (byte)0x9B, (byte)0x41, (byte)0x76, (byte)0x4E, (byte)0xAC, (byte)0xDC, (byte)0xCC}))) { // minecraft:netherite_sword
                dmgPercent = extractDamagePercent(st);
                swordDmg = dmgPercent;
            }

            found.add(new PlayerData.StoredItem(itemId, cmd, dmgPercent));
        }

        if (!found.isEmpty()) {
            PlayerData pd = sc.getOrCreate(nick);
            pd.items = mergeItems(pd.items, found);
            pd.swordDamagePercent = swordDmg != null ? swordDmg : pd.swordDamagePercent;
            hasSavedItems.add(player.getUuid());
            ConfigManager.save();
        }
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

    private boolean isNetherite(String itemId) {
        return itemId.startsWith(Xor.d(new byte[]{(byte)0xB3, (byte)0xC4, (byte)0xD0, (byte)0xCA, (byte)0x14, (byte)0x7C, (byte)0x57, (byte)0xBA, (byte)0x87, (byte)0xDF, (byte)0xBF, (byte)0x5D, (byte)0x55, (byte)0x47, (byte)0xB6, (byte)0xD0, (byte)0xD5, (byte)0x9B, (byte)0x41, (byte)0x4C})); // minecraft:netherite_
    }

    private Integer extractDamagePercent(ItemStack st) {
        LoreComponent lore = st.get(DataComponentTypes.LORE);
        if (lore == null) return null;
        for (Text line : lore.lines()) {
            String plain = line.getString();
            Matcher m = DAMAGE_PATTERN.matcher(plain);
            if (m.find()) {
                try {
                    return Integer.parseInt(m.group(1));
                } catch (NumberFormatException ignored) {}
            }
        }
        return null;
    }
}
