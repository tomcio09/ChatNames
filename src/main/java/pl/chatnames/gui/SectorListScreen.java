package pl.chatnames.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;

import java.util.List;

public class SectorListScreen extends Screen {
    private final Screen parent;
    private WatchList list;
    private TextFieldWidget addField;

    public SectorListScreen(Screen parent) {
        super(Text.literal("Sektor Scan – Lista graczy"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;

        this.addField = new TextFieldWidget(this.textRenderer, cx - 110, 30, 140, 20, Text.literal(""));
        this.addField.setMaxLength(16);
        this.addField.setPlaceholder(Text.literal("Wpisz nick gracza..."));
        this.addSelectableChild(this.addField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Dodaj"), b -> addFromField())
                .dimensions(cx + 35, 30, 75, 20).build());

        this.list = new WatchList(this.client, this.width, this.height - 56 - 36, 56, 24);
        this.addSelectableChild(this.list);

        rebuildList();

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.back"),
                b -> this.close()
        ).dimensions(cx - 100, this.height - 28, 200, 20).build());
    }

    private void addFromField() {
        String nick = this.addField.getText().trim();
        if (nick.isEmpty()) return;
        if (!nick.matches("[A-Za-z0-9_]{2,16}")) {
            this.addField.setText("");
            return;
        }

        // Sprawdź czy już nie ma (case-insensitive)
        boolean exists = false;
        for (String w : ConfigManager.settings.sectorWatchList) {
            if (w.equalsIgnoreCase(nick)) {
                exists = true;
                break;
            }
        }
        if (!exists) {
            ConfigManager.settings.sectorWatchList.add(nick);
            ConfigManager.save();
            if (ChatNamesClient.sectorScanner != null) {
                ChatNamesClient.sectorScanner.resetState();
            }
        }
        this.addField.setText("");
        rebuildList();
    }

    private void removeNick(String nick) {
        ConfigManager.settings.sectorWatchList.removeIf(s -> s.equalsIgnoreCase(nick));
        ConfigManager.save();
        if (ChatNamesClient.sectorScanner != null) {
            ChatNamesClient.sectorScanner.resetState();
        }
        rebuildList();
    }

    public void rebuildList() {
        this.list.clearEntries();
        for (String nick : ConfigManager.settings.sectorWatchList) {
            this.list.addPlayer(nick);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        this.list.render(ctx, mouseX, mouseY, delta);
        this.addField.render(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);
    }

    @Override
    public void close() {
        ConfigManager.save();
        this.client.setScreen(parent);
    }

    public class WatchList extends ElementListWidget<WatchList.Entry> {
        public WatchList(MinecraftClient client, int width, int height, int y, int itemHeight) {
            super(client, width, height, y, itemHeight);
        }

        public void addPlayer(String nick) {
            this.addEntry(new Entry(nick));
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
            private final String nick;
            private final ButtonWidget removeBtn;

            public Entry(String nick) {
                this.nick = nick;
                this.removeBtn = ButtonWidget.builder(
                        Text.translatable("chatnames.gui.remove"),
                        b -> removeNick(nick)
                ).dimensions(0, 0, 70, 20).build();
            }

            @Override
            public void render(DrawContext ctx, int index, int y, int x, int entryWidth, int entryHeight,
                               int mouseX, int mouseY, boolean hovered, float tickDelta) {
                MinecraftClient mc = MinecraftClient.getInstance();
                ctx.drawTextWithShadow(mc.textRenderer, Text.literal("§f" + nick),
                        x + 4, y + entryHeight / 2 - 4, 0xFFFFFF);

                this.removeBtn.setX(x + entryWidth - 74);
                this.removeBtn.setY(y + 2);
                this.removeBtn.render(ctx, mouseX, mouseY, tickDelta);
            }

            @Override
            public List<? extends net.minecraft.client.gui.Element> children() {
                return List.of(removeBtn);
            }

            @Override
            public List<? extends net.minecraft.client.gui.Selectable> selectableChildren() {
                return List.of(removeBtn);
            }
        }
    }
}
