package pl.chatnames.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.ServerConfig;

import java.util.List;

public class ServersScreen extends Screen {
    private final Screen parent;
    private ServerList list;

    public ServersScreen(Screen parent) {
        super(Text.translatable("chatnames.gui.servers"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.list = new ServerList(this.client, this.width, this.height - 64, 32, 28);
        this.addSelectableChild(this.list);
        rebuild();

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.add_server"),
                b -> this.client.setScreen(new EditServerScreen(this, null))
        ).dimensions(this.width / 2 - 154, this.height - 28, 150, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.back"),
                b -> this.close()
        ).dimensions(this.width / 2 + 4, this.height - 28, 150, 20).build());
    }

    public void rebuild() {
        this.list.clearEntries();
        for (ServerConfig sc : ConfigManager.servers.values()) {
            this.list.addServer(sc);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        this.list.render(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);
    }

    @Override
    public void close() {
        ConfigManager.save();
        this.client.setScreen(parent);
    }

    public class ServerList extends ElementListWidget<ServerList.Entry> {
        public ServerList(MinecraftClient client, int width, int height, int y, int itemHeight) {
            super(client, width, height, y, itemHeight);
        }

        public void addServer(ServerConfig sc) {
            this.addEntry(new Entry(sc));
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
            private final ServerConfig sc;
            private final ButtonWidget toggleButton;
            private final ButtonWidget editButton;
            private final ButtonWidget removeButton;

            public Entry(ServerConfig sc) {
                this.sc = sc;
                this.toggleButton = ButtonWidget.builder(
                        Text.translatable(sc.enabled ? "chatnames.gui.enabled" : "chatnames.gui.disabled"),
                        b -> {
                            sc.enabled = !sc.enabled;
                            b.setMessage(Text.translatable(sc.enabled ? "chatnames.gui.enabled" : "chatnames.gui.disabled"));
                            ConfigManager.save();
                        }
                ).dimensions(0, 0, 80, 20).build();

                this.editButton = ButtonWidget.builder(
                        Text.literal("Edytuj"),
                        b -> MinecraftClient.getInstance().setScreen(new EditServerScreen(ServersScreen.this, sc))
                ).dimensions(0, 0, 60, 20).build();

                this.removeButton = ButtonWidget.builder(
                        Text.translatable("chatnames.gui.remove"),
                        b -> {
                            if (!ConfigManager.DEFAULT_SERVER.equalsIgnoreCase(sc.ip)) {
                                ConfigManager.servers.remove(sc.ip.toLowerCase());
                                ConfigManager.save();
                                rebuild();
                            }
                        }
                ).dimensions(0, 0, 60, 20).build();
            }

            @Override
            public void render(DrawContext ctx, int index, int y, int x, int entryWidth, int entryHeight,
                               int mouseX, int mouseY, boolean hovered, float tickDelta) {
                MinecraftClient mc = MinecraftClient.getInstance();
                ctx.drawTextWithShadow(mc.textRenderer, Text.literal("§f" + sc.ip),
                        x + 4, y + entryHeight / 2 - 4, 0xFFFFFF);

                this.toggleButton.setX(x + entryWidth - 210);
                this.toggleButton.setY(y + 4);
                this.toggleButton.render(ctx, mouseX, mouseY, tickDelta);

                this.editButton.setX(x + entryWidth - 126);
                this.editButton.setY(y + 4);
                this.editButton.render(ctx, mouseX, mouseY, tickDelta);

                this.removeButton.setX(x + entryWidth - 62);
                this.removeButton.setY(y + 4);
                this.removeButton.active = !ConfigManager.DEFAULT_SERVER.equalsIgnoreCase(sc.ip);
                this.removeButton.render(ctx, mouseX, mouseY, tickDelta);
            }

            @Override
            public List<? extends net.minecraft.client.gui.Element> children() {
                return List.of(toggleButton, editButton, removeButton);
            }

            @Override
            public List<? extends net.minecraft.client.gui.Selectable> selectableChildren() {
                return List.of(toggleButton, editButton, removeButton);
            }
        }
    }
}
