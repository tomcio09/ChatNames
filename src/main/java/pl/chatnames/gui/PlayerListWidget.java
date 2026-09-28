package pl.chatnames.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.client.gui.widget.ButtonWidget;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class PlayerListWidget extends ElementListWidget<PlayerListWidget.PlayerEntry> {

    private final PlayerListScreen parentScreen;

    public PlayerListWidget(MinecraftClient client, int width, int height, int top, int bottom, int itemHeight, PlayerListScreen parentScreen) {
        super(client, width, height, top, itemHeight);
        this.parentScreen = parentScreen;
    }

    public void addPlayerEntry(String nick, PlayerData data, PlayerListScreen.Mode mode) {
        this.addEntry(new PlayerEntry(nick, data, mode, this));
    }

    public void clearEntries() {
        this.clearEntries(); // Poprawna metoda w ElementListWidget (wyczyszczenie listy)
    }

    @Override
    public int getRowWidth() {
        return this.width - 40;
    }

    @Override
    protected int getScrollbarX() {
        return this.width - 14;
    }

    public static class PlayerEntry extends ElementListWidget.Entry<PlayerEntry> {
        private final String nick;
        private final PlayerData data;
        private final PlayerListScreen.Mode mode;
        private final PlayerListWidget widget;
        private final List<net.minecraft.client.gui.Element> children = new ArrayList<>();

        private ButtonWidget notifyButton;
        private ButtonWidget deleteButton;

        public PlayerEntry(String nick, PlayerData data, PlayerListScreen.Mode mode, PlayerListWidget widget) {
            this.nick = nick;
            this.data = data;
            this.mode = mode;
            this.widget = widget;

            if (mode == PlayerListScreen.Mode.ITEMS || mode == PlayerListScreen.Mode.LOW_TIER) {
                notifyButton = ButtonWidget.builder(
                        Text.literal(data.notify ? "§aNot" : "§7Not"),
                        b -> {
                            data.notify = !data.notify;
                            b.setMessage(Text.literal(data.notify ? "§aNot" : "§7Not"));
                            ConfigManager.getInstance().save();
                            widget.parentScreen.refreshList();
                        }
                ).dimensions(0, 0, 30, 20).build();
                children.add(notifyButton);

                deleteButton = ButtonWidget.builder(
                        Text.literal("§cX"),
                        b -> {
                            if (mode == PlayerListScreen.Mode.ITEMS) {
                                data.items.clear();
                                data.swordDamagePercent = -1;
                            } else {
                                data.lowTierItems.clear();
                                data.diamondSwordDamagePercent = -1;
                            }
                            ConfigManager.getInstance().save();
                            widget.parentScreen.refreshList();
                        }
                ).dimensions(0, 0, 20, 20).build();
                children.add(deleteButton);
            }

            if (mode == PlayerListScreen.Mode.BLOCKED) {
                deleteButton = ButtonWidget.builder(
                        Text.literal("§cX"),
                        b -> {
                            data.blocked = false;
                            ConfigManager.getInstance().save();
                            widget.parentScreen.refreshList();
                        }
                ).dimensions(0, 0, 20, 20).build();
                children.add(deleteButton);
            }
        }

        @Override
        public List<? extends net.minecraft.client.gui.Element> children() {
            return children;
        }

        @Override
        public List<? extends net.minecraft.client.gui.Selectable> selectableChildren() {
            List<net.minecraft.client.gui.Selectable> sel = new ArrayList<>();
            for (net.minecraft.client.gui.Element e : children) {
                if (e instanceof net.minecraft.client.gui.Selectable s) sel.add(s);
            }
            return sel;
        }

        @Override
        public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float delta) {
            MinecraftClient mc = MinecraftClient.getInstance();
            TextRenderer tr = mc.textRenderer;

            int iconX = x + 2;
            int textX = x + 4;

            if (mode == PlayerListScreen.Mode.ITEMS || mode == PlayerListScreen.Mode.LOW_TIER) {
                List<PlayerData.StoredItem> items = (mode == PlayerListScreen.Mode.ITEMS) ? data.items : data.lowTierItems;
                if (!items.isEmpty()) {
                    PlayerData.StoredItem first = items.get(0);
                    ItemStack icon = getIconStack(first);
                    context.drawItem(icon, iconX, y + 1);
                    textX = iconX + 18;
                }
            }

            String displayNick = nick;
            if (mode == PlayerListScreen.Mode.ITEMS && data.swordDamagePercent > 0) {
                displayNick = nick + " §c" + data.swordDamagePercent + "%";
            } else if (mode == PlayerListScreen.Mode.LOW_TIER && data.diamondSwordDamagePercent > 0) {
                displayNick = nick + " §b" + data.diamondSwordDamagePercent + "%";
            }

            int nickColor = switch (mode) {
                case BLOCKED -> 0xFF5555;
                case ITEMS -> 0xFFAA00;
                case LOW_TIER -> 0x55FFFF;
            };

            context.drawTextWithShadow(tr, Text.literal(displayNick), textX, y + 6, nickColor);

            int rightEdge = x + entryWidth;

            if (deleteButton != null) {
                deleteButton.setX(rightEdge - 22);
                deleteButton.setY(y);
                deleteButton.render(context, mouseX, mouseY, delta);
            }

            if (notifyButton != null) {
                int nbX = rightEdge - 22 - 4 - 30;
                notifyButton.setX(nbX);
                notifyButton.setY(y);
                notifyButton.render(context, mouseX, mouseY, delta);
            }
        }

        private ItemStack getIconStack(PlayerData.StoredItem si) {
            try {
                Identifier id = Identifier.of(si.itemId);
                return new ItemStack(Registries.ITEM.get(id));
            } catch (Exception e) {
                return new ItemStack(Items.BARRIER);
            }
        }
    }
}
