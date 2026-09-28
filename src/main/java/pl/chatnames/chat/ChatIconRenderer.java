package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import pl.chatnames.config.PlayerData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChatIconRenderer {

    private static final int MAX_ICONS = 10;

    private static final Set<String> SUPER_PRIORITY = Set.of();
    private static final Set<String> PRIORITY_PREMIUM = Set.of(
            "minecraft:totem_of_undying", "minecraft:golden_hoe", "minecraft:golden_axe",
            "minecraft:blaze_rod", "minecraft:elytra"
    );
    private static final Set<String> PRIORITY_LOW_TIER = Set.of(
            "minecraft:diamond_sword", "minecraft:trident"
    );

    public static void renderIcons(DrawContext context, MinecraftClient mc, PlayerData pd, int startX, int y) {
        TextRenderer tr = mc.textRenderer;
        int x = startX;

        boolean hasPremium = !pd.items.isEmpty();

        if (hasPremium && pd.swordDamagePercent > 0) {
            String pct = "§c" + pd.swordDamagePercent + "%";
            context.drawTextWithShadow(tr, Text.literal(pct), x, y + 4, 0xFFFFFF);
            x += tr.getWidth(pd.swordDamagePercent + "%") + 3;
        } else if (!hasPremium && pd.diamondSwordDamagePercent > 0) {
            String pct = "§b" + pd.diamondSwordDamagePercent + "%";
            context.drawTextWithShadow(tr, Text.literal(pct), x, y + 4, 0xFFFFFF);
            x += tr.getWidth(pd.diamondSwordDamagePercent + "%") + 3;
        }

        List<PlayerData.StoredItem> items = hasPremium ? pd.items : pd.lowTierItems;
        if (items.isEmpty()) return;

        List<PlayerData.StoredItem> sorted = buildSortedIcons(items, hasPremium);

        context.getMatrices().push();
        float iconScale = 0.5f;

        int count = 0;
        for (PlayerData.StoredItem si : sorted) {
            if (count >= MAX_ICONS) break;

            ItemStack stack = getStack(si);
            context.getMatrices().push();
            context.getMatrices().translate(x, y - 2, 0);
            context.getMatrices().scale(iconScale, iconScale, 1.0f);
            context.drawItem(stack, 0, 0);
            context.getMatrices().pop();

            x += 10;
            count++;
        }

        context.getMatrices().pop();
    }

    private static List<PlayerData.StoredItem> buildSortedIcons(List<PlayerData.StoredItem> items, boolean premium) {
        List<PlayerData.StoredItem> superP = new ArrayList<>();
        List<PlayerData.StoredItem> priority = new ArrayList<>();
        List<PlayerData.StoredItem> rest = new ArrayList<>();

        Set<String> seen = new HashSet<>();
        Set<String> prioritySet = premium ? PRIORITY_PREMIUM : PRIORITY_LOW_TIER;

        for (PlayerData.StoredItem si : items) {
            String key = si.itemId + ":" + si.customModelData;
            if (seen.contains(key)) continue;
            seen.add(key);

            if (si.customModelData > 0) {
                superP.add(si);
            } else if (prioritySet.contains(si.itemId)) {
                priority.add(si);
            } else {
                rest.add(si);
            }
        }

        List<PlayerData.StoredItem> result = new ArrayList<>();
        result.addAll(superP);
        result.addAll(priority);
        result.addAll(rest);
        return result;
    }

    private static ItemStack getStack(PlayerData.StoredItem si) {
        try {
            Identifier id = Identifier.of(si.itemId);
            return new ItemStack(Registries.ITEM.get(id));
        } catch (Exception e) {
            return new ItemStack(Items.BARRIER);
        }
    }
}
