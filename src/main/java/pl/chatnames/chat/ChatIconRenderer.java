package pl.chatnames.chat;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import pl.chatnames.config.PlayerData;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ChatIconRenderer {
    public static final int ICON_SIZE = 8;
    public static final int ICON_SPACING = 9;
    public static final int MAX_ICONS = 10;

    public static List<ItemStack> buildIcons(PlayerData pd) {
        List<ItemStack> superPriority = new ArrayList<>();
        List<ItemStack> priority = new ArrayList<>();
        List<ItemStack> rest = new ArrayList<>();

        // Najpierw premium items
        for (PlayerData.StoredItem it : pd.items) {
            ItemStack st = buildStack(it);
            if (st == null || st.isEmpty()) continue;

            if (isSuperPriority(it)) {
                superPriority.add(st);
            } else if (isPriority(it)) {
                priority.add(st);
            } else {
                rest.add(st);
            }
        }
        
        // Jeśli nie ma premium, pokazujemy low-tier
        if (pd.items.isEmpty()) {
            for (PlayerData.StoredItem it : pd.lowTierItems) {
                ItemStack st = buildStack(it);
                if (st == null || st.isEmpty()) continue;
                if (isLowTierPriority(it)) {
                    priority.add(st);
                } else {
                    rest.add(st);
                }
            }
        }

        List<ItemStack> result = new ArrayList<>();
        result.addAll(superPriority);
        result.addAll(priority);
        for (ItemStack st : rest) {
            if (result.size() >= MAX_ICONS) break;
            result.add(st);
        }
        if (result.size() > MAX_ICONS) {
            result = result.subList(0, MAX_ICONS);
        }
        return result;
    }

    private static boolean isSuperPriority(PlayerData.StoredItem it) {
        if (it.itemId == null) return false;
        return it.itemId.endsWith("_sword") && Objects.equals(it.customModelData, 5);
    }

    private static boolean isPriority(PlayerData.StoredItem it) {
        String id = it.itemId;
        if (id == null) return false;
        return id.equals("minecraft:totem_of_undying")
                || id.equals("minecraft:golden_hoe")
                || id.equals("minecraft:golden_axe")
                || id.equals("minecraft:blaze_rod")
                || id.equals("minecraft:elytra");
    }

    private static boolean isLowTierPriority(PlayerData.StoredItem it) {
        String id = it.itemId;
        if (id == null) return false;
        return id.equals("minecraft:diamond_sword")
                || id.equals("minecraft:trident");
    }

    private static ItemStack buildStack(PlayerData.StoredItem it) {
        if (it.itemId == null) return null;
        try {
            Identifier id = Identifier.tryParse(it.itemId);
            if (id == null) return null;
            var item = Registries.ITEM.get(id);
            if (item == Items.AIR) return null;
            ItemStack st = new ItemStack(item);
            if (it.customModelData != null) {
                try {
                    st.set(DataComponentTypes.CUSTOM_MODEL_DATA,
                            new CustomModelDataComponent(
                                    List.of((float) it.customModelData),
                                    List.of(),
                                    List.of(),
                                    List.of()
                            ));
                } catch (Throwable ignored) {}
            }
            return st;
        } catch (Exception e) {
            return null;
        }
    }

    public static void renderIcons(DrawContext ctx, List<ItemStack> icons, int x, int y) {
        var matrices = ctx.getMatrices();
        for (int i = 0; i < icons.size(); i++) {
            ItemStack st = icons.get(i);
            matrices.push();
            matrices.translate(x + i * ICON_SPACING, y, 0);
            matrices.scale(0.5F, 0.5F, 1.0F);
            ctx.drawItem(st, 0, 0);
            matrices.pop();
        }
    }

    public static int totalWidth(int count) {
        if (count <= 0) return 0;
        return count * ICON_SPACING;
    }
}
