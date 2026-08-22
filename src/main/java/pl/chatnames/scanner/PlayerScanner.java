package pl.chatnames.scanner;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registries.Registries;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlayerScanner {
    // Kolejka: nowi gracze do zeskanowania
    private final Deque<UUID> scanQueue = new ArrayDeque<>();
    // Kiedy ostatnio widziani
    private final Map<UUID, Long> lastSeen = new HashMap<>();
    // Ostatni "hash" equipmentu (do wykrywania zmian held/armor)
    private final Map<UUID, Integer> equipmentHash = new HashMap<>();
    // Kto ma zapisane itemy w configu (żeby nie tracić gdy zniknie z zasięgu)
    private final Set<UUID> hasSavedItems = new HashSet<>();

    private int tickCounter = 0;
    private static final int SCAN_INTERVAL = 20; // 1 gracz co sekundę
    private static final long FORGET_MS = 30_000L;

    private static final Pattern DAMAGE_PATTERN = Pattern.compile("Dodatkowe obrażenia\\s+(-?\\d+)%");

    public void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        tickCounter++;

        // Zbierz graczy w zasięgu wzroku (~64 blocks)
        double range = 64.0;
        List<AbstractClientPlayerEntity> nearby = new ArrayList<>();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            if (p.squaredDistanceTo(mc.player) <= range * range) {
                nearby.add(p);
            }
        }

        long now = System.currentTimeMillis();

        // Aktualizuj lastSeen dla widocznych
        for (AbstractClientPlayerEntity p : nearby) {
            UUID id = p.getUuid();
            boolean isNew = !lastSeen.containsKey(id);
            lastSeen.put(id, now);

            if (isNew && !scanQueue.contains(id)) {
                scanQueue.addLast(id);
            }

            // Wykryj zmianę equipmentu
            int hash = computeEquipmentHash(p);
            Integer old = equipmentHash.get(id);
            if (old == null || old != hash) {
                equipmentHash.put(id, hash);
                if (!isNew && !scanQueue.contains(id)) {
                    scanQueue.addLast(id);
                }
            }
        }

        // Zapomnij graczy poza zasięgiem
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

        // Skanuj powoli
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
            CustomModelDataComponent cmdComp = st.get(DataComponentTypes.CUSTOM_MODEL_DATA);
            Integer cmd = null;
            if (cmdComp != null) {
                // W 1.21.4 komponent zawiera listę floatów, weź pierwszą
                if (!cmdComp.floats().isEmpty()) {
                    cmd = cmdComp.floats().get(0).intValue();
                } else if (!cmdComp.strings().isEmpty()) {
                    try {
                        cmd = Integer.parseInt(cmdComp.strings().get(0));
                    } catch (Exception ignored) {}
                }
            }

            boolean interesting = false;
            if (isNetherite(itemId)) interesting = true;
            if (st.getItem() == Items.ELYTRA) interesting = true;
            if (cmd != null) interesting = true;

            if (!interesting) continue;

            Integer dmgPercent = null;
            // Miecz netherite - szukaj lore
            if (itemId.equals("minecraft:netherite_sword")) {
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
        // Dodaj nowe, unikaj duplikatów
        List<PlayerData.StoredItem> result = new ArrayList<>(existing);
        for (PlayerData.StoredItem ni : found) {
            boolean dup = false;
            for (PlayerData.StoredItem ex : result) {
                if (Objects.equals(ex.itemId, ni.itemId) && Objects.equals(ex.customModelData, ni.customModelData)) {
                    dup = true;
                    // aktualizuj damage jeśli nowy jest
                    if (ni.damagePercent != null) ex.damagePercent = ni.damagePercent;
                    break;
                }
            }
            if (!dup) result.add(ni);
        }
        return result;
    }

    private boolean isNetherite(String itemId) {
        return itemId.startsWith("minecraft:netherite_");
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
