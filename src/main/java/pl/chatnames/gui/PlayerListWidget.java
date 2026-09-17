package pl.chatnames.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;

import java.util.List;

public class PlayerListWidget extends ElementListWidget<PlayerListWidget.Entry> {

    public PlayerListWidget(MinecraftClient client, int width, int height, int y, int itemHeight) {
        super(client, width, height, y, itemHeight);
    }

    public void addPlayer(PlayerData pd, PlayerListScreen.Mode mode, PlayerListScreen parent) {
        this.addEntry(new Entry(pd, mode, parent));
    }

    public void clearEntries() {
        this.children().clear();
    }

    @Override
    public int getRowWidth() {
        return Math.min(this.width - 20, 500);
    }

    @Override
    protected int getScrollbarX() {
        return this.width - 6;
    }

    public class Entry extends ElementListWidget.Entry<Entry> {
        private final PlayerData pd;
        private final ButtonWidget blockButton;
        private final ButtonWidget notifyButton;
        private final PlayerListScreen parent;
        private final PlayerListScreen.Mode mode;
        private final List<ItemStack> icons;

        public Entry(PlayerData pd, PlayerListScreen.Mode mode, PlayerListScreen parent) {
            this.pd = pd;
            this.mode = mode;
            this.parent = parent;
            this.icons = ChatIconRenderer.buildIcons(pd);

            this.blockButton = ButtonWidget.builder(
                    Text.translatable(pd.blocked ? "chatnames.gui.unblock" : "chatnames.gui.block"),
                    b -> {
                        pd.blocked = !pd.blocked;
                        ConfigManager.save();
                        parent.rebuildList();
                    }
            ).dimensions(0, 0, 70, 20).build();

            this.notifyButton = ButtonWidget.builder(
                    Text.translatable(pd.notify ? "chatnames.gui.notify_on" : "chatnames.gui.notify_off"),
                    b -> {
                        pd.notify = !pd.notify;
                        b.setMessage(Text.translatable(pd.notify ? "chatnames.gui.notify_on" : "chatnames.gui.notify_off"));
                        ConfigManager.save();
                    }
            ).dimensions(0, 0, 110, 20).build();
        }

        @Override
        public void render(DrawContext ctx, int index, int y, int x, int entryWidth, int entryHeight,
                           int mouseX, int mouseY, boolean hovered, float tickDelta) {
            MinecraftClient mc = MinecraftClient.getInstance();

            int textX = x + 4;
            if ((mode == PlayerListScreen.Mode.ITEMS || mode == PlayerListScreen.Mode.LOW_TIER) && !icons.isEmpty()) {
                ChatIconRenderer.renderIcons(ctx, icons, x + 4, y + entryHeight / 2 - 4);
                textX = x + 4 + ChatIconRenderer.totalWidth(icons.size()) + 4;
            }

            String nickText = pd.nick != null ? pd.nick : "?";
            if (pd.swordDamagePercent != null) {
                nickText += " §7[§c" + pd.swordDamagePercent + "%§7]";
            }
            if (pd.diamondSwordDamagePercent != null && pd.swordDamagePercent == null) {
                nickText += " §7[§b" + pd.diamondSwordDamagePercent + "%§7]";
            }
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal(nickText),
                    textX, y + entryHeight / 2 - 4, 0xFFFFFF);

            this.notifyButton.setX(x + entryWidth - 190);
            this.notifyButton.setY(y + 4);
            this.notifyButton.render(ctx, mouseX, mouseY, tickDelta);

            this.blockButton.setX(x + entryWidth - 76);
            this.blockButton.setY(y + 4);
            this.blockButton.setMessage(Text.translatable(pd.blocked ? "chatnames.gui.unblock" : "chatnames.gui.block"));
            this.blockButton.render(ctx, mouseX, mouseY, tickDelta);
        }

        @Override
        public List<? extends net.minecraft.client.gui.Element> children() {
            return List.of(blockButton, notifyButton);
        }

        @Override
        public List<? extends net.minecraft.client.gui.Selectable> selectableChildren() {
            return List.of(blockButton, notifyButton);
        }
    }
}
