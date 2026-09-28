package pl.chatnames.scanner;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlayerScanner {
    private static final int SCAN_INTERVAL = 10;
    private static final int MAX_PLAYERS_PER_TICK = 3;
    private static final double SCAN_RANGE = 64.0;
    private static final Pattern DAMAGE_PATTERN = Pattern.compile("Dodatkowe\\s+(\\d+)%");

    private static final Set<String> IGNORED_ITEMS = Set.of(
            "minecraft:compass", "minecraft:clock", "minecraft:tripwire_hook",
            "minecraft:feather", "minecraft:honey_bottle", "minecraft:egg",
            "minecraft:enchanted_golden_apple"
    );

    private int tickCounter = 0;
    private final List<AbstractClientPlayerEntity> pendingPlayers = new ArrayList<>();
    private int pendingIndex = 0;

    public void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        ConfigManager cfg = ConfigManager.getInstance();
        if (!cfg.getSettings().playerScanEnabled) return;

        ServerConfig sc = cfg.getCurrentServer();
        if (sc == null || !sc.enabled) return;

        tickCounter++;

        if (tickCounter >= SCAN_INTERVAL) {
            tickCounter = 0;
            pendingPlayers.clear();
            pendingIndex = 0;

            List<AbstractClientPlayerEntity> nearby = mc.world.getPlayers();
            for (AbstractClientPlayerEntity p : nearby) {
                if (p == mc.player) continue;
                if (mc.player.squaredDistanceTo(p) > SCAN_RANGE * SCAN_RANGE) continue;
                pendingPlayers.add(p);
            }
        }

        if (pendingPlayers.isEmpty()) return;

        int processed = 0;
        while (pendingIndex < pendingPlayers.size() && processed < MAX_PLAYERS_PER_TICK) {
            AbstractClientPlayerEntity player = pendingPlayers.get(pendingIndex);
            pendingIndex++;
            processed++;

            if (player.isRemoved()) continue;

            String nick = player.getName().getString();
            scanPlayer(nick, player, sc, cfg);
        }

        if (pendingIndex >= pendingPlayers.size()) {
            pendingPlayers.clear();
            pendingIndex = 0;
        }
    }

    private void scanPlayer(String nick, AbstractClientPlayerEntity player, ServerConfig sc, ConfigManager cfg) {
        List<PlayerData.StoredItem> premiumItems = new ArrayList<>();
        List<PlayerData.StoredItem> lowTierItems = new ArrayList<>();
        int netheriteSwordDmg = -1;
        int diamondSwordDmg = -1;

        for (ItemStack stack : player.getHandItems()) {
            processStack(stack, premiumItems, lowTierItems);
        }
        for (ItemStack stack : player.getArmorItems()) {
            processStack(stack, premiumItems, lowTierItems);
        }

        for (PlayerData.StoredItem si : premiumItems) {
            if ("minecraft:netherite_sword".equals(si.itemId) && si.damagePercent > 0) {
                netheriteSwordDmg = Math.max(netheriteSwordDmg, si.damagePercent);
            }
        }
        for (PlayerData.StoredItem si : lowTierItems) {
            if ("minecraft:diamond_sword".equals(si.itemId) && si.damagePercent > 0) {
                diamondSwordDmg = Math.max(diamondSwordDmg, si.damagePercent);
            }
        }

        boolean hasPremium = !premiumItems.isEmpty();
        boolean hasLowTier = !lowTierItems.isEmpty();

        if (!hasPremium && !hasLowTier) return;

        PlayerData pd = cfg.getOrCreatePlayer(nick);

        if (hasPremium) {
            mergeItems(pd.items, premiumItems);
            pd.lowTierItems.clear();
            pd.diamondSwordDamagePercent = -1;
            if (netheriteSwordDmg > pd.swordDamagePercent) {
                pd.swordDamagePercent = netheriteSwordDmg;
            }
        } else if (pd.items.isEmpty()) {
            mergeItems(pd.lowTierItems, lowTierItems);
            if (diamondSwordDmg > pd.diamondSwordDamagePercent) {
                pd.diamondSwordDamagePercent = diamondSwordDmg;
            }
        }

        cfg.save();
    }

    private void processStack(ItemStack stack, List<PlayerData.StoredItem> premium, List<PlayerData.StoredItem> lowTier) {
        if (stack == null || stack.isEmpty()) return;

        String id = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).toString();
        if (IGNORED_ITEMS.contains(id)) return;

        CustomModelDataComponent cmd = stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        int cmdVal = 0;
        if (cmd != null && !cmd.floats().isEmpty()) {
            cmdVal = cmd.floats().getFirst().intValue();
        }

        int dmgPercent = extractDamagePercent(stack);

        PlayerData.StoredItem si = new PlayerData.StoredItem(id, cmdVal, dmgPercent);

        if (cmdVal > 0 || id.startsWith("minecraft:netherite_") || "minecraft:elytra".equals(id)
                || "minecraft:totem_of_undying".equals(id) || "minecraft:golden_hoe".equals(id)
                || "minecraft:golden_axe".equals(id) || "minecraft:blaze_rod".equals(id)) {
            premium.add(si);
        } else if (id.startsWith("minecraft:diamond_") || "minecraft:trident".equals(id)
                || "minecraft:iron_pickaxe".equals(id) || "minecraft:iron_sword".equals(id)
                || "minecraft:iron_axe".equals(id) || "minecraft:iron_shovel".equals(id)
                || "minecraft:iron_hoe".equals(id) || "minecraft:pointed_dripstone".equals(id)) {
            lowTier.add(si);
        }
    }

    private int extractDamagePercent(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return -1;

        for (Text line : lore.lines()) {
            String s = line.getString();
            Matcher m = DAMAGE_PATTERN.matcher(s);
            if (m.find()) {
                try { return Integer.parseInt(m.group(1)); } catch (NumberFormatException ignored) {}
            }
        }
        return -1;
    }

    private void mergeItems(List<PlayerData.StoredItem> existing, List<PlayerData.StoredItem> found) {
        for (PlayerData.StoredItem fi : found) {
            boolean merged = false;
            for (PlayerData.StoredItem ei : existing) {
                if (ei.itemId.equals(fi.itemId) && ei.customModelData == fi.customModelData) {
                    if (fi.damagePercent > ei.damagePercent) {
                        ei.damagePercent = fi.damagePercent;
                    }
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                existing.add(fi);
            }
        }
    }
}
