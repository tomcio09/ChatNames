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

    // Pobieranie liczb z lore (np. "60%", "15%")
    private static final Pattern VALUE_EXTRACTOR = Pattern.compile("(-?\\d+)%");

    private static final Set<String> IGNORED_ITEMS = Set.of(
            Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x19, (byte)0x15, (byte)0x17, (byte)0x0A, (byte)0x1B, (byte)0x09, (byte)0x09}), // minecraft:compass
            Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x19, (byte)0x16, (byte)0x15, (byte)0x19, (byte)0x11}), // minecraft:clock
            Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x0E, (byte)0x08, (byte)0x13, (byte)0x0A, (byte)0x0D, (byte)0x13, (byte)0x08, (byte)0x1F, (byte)0x25, (byte)0x12, (byte)0x15, (byte)0x15, (byte)0x11}), // minecraft:tripwire_hook
            Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x1C, (byte)0x1F, (byte)0x1B, (byte)0x0E, (byte)0x12, (byte)0x1F, (byte)0x08}), // minecraft:feather
            Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x12, (byte)0x15, (byte)0x14, (byte)0x1F, (byte)0x03, (byte)0x25, (byte)0x18, (byte)0x15, (byte)0x0E, (byte)0x0E, (byte)0x16, (byte)0x1F}), // minecraft:honey_bottle
            Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x1F, (byte)0x1D, (byte)0x1D}), // minecraft:egg
            Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x1F, (byte)0x14, (byte)0x19, (byte)0x12, (byte)0x1B, (byte)0x14, (byte)0x0E, (byte)0x1F, (byte)0x1E, (byte)0x25, (byte)0x1D, (byte)0x15, (byte)0x16, (byte)0x1E, (byte)0x1F, (byte)0x14, (byte)0x25, (byte)0x1B, (byte)0x0A, (byte)0x0A, (byte)0x16, (byte)0x1F}) // minecraft:enchanted_golden_apple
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
            // "minecraft:netherite_sword"
            if (itemId.equals(Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x14, (byte)0x1F, (byte)0x0E, (byte)0x12, (byte)0x1F, (byte)0x08, (byte)0x13, (byte)0x0E, (byte)0x1F, (byte)0x25, (byte)0x09, (byte)0x0D, (byte)0x15, (byte)0x08, (byte)0x1E}))) {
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
        // "minecraft:netherite_"
        return itemId.startsWith(Xor.d(new byte[]{(byte)0x17, (byte)0x13, (byte)0x14, (byte)0x1F, (byte)0x19, (byte)0x08, (byte)0x1B, (byte)0x1C, (byte)0x0E, (byte)0x40, (byte)0x14, (byte)0x1F, (byte)0x0E, (byte)0x12, (byte)0x1F, (byte)0x08, (byte)0x13, (byte)0x0E, (byte)0x1F, (byte)0x25}));
    }

    private Integer extractDamagePercent(ItemStack st) {
        LoreComponent lore = st.get(DataComponentTypes.LORE);
        if (lore == null) return null;
        for (Text line : lore.lines()) {
            String plain = line.getString();
            // Sprawdzamy ASCII ("Dodatkowe"), omijając błędy kodowania polskich znaków w skanerze regex
            // "Dodatkowe"
            if (plain.contains(Xor.d(new byte[]{(byte)0x3E, (byte)0x15, (byte)0x1E, (byte)0x1B, (byte)0x0E, (byte)0x11, (byte)0x15, (byte)0x0D, (byte)0x1F}))) {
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
