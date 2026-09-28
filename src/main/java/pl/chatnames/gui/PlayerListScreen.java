package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

import java.util.*;

public class PlayerListScreen extends Screen {

    public enum Mode {
        BLOCKED, ITEMS, LOW_TIER
    }

    private final Screen parent;
    private final Mode mode;
    private TextFieldWidget nickField;
    private PlayerListWidget listWidget;
    private String currentFilter = "";

    public PlayerListScreen(Screen parent, Mode mode) {
        super(Text.literal(switch (mode) {
            case BLOCKED -> "Zablokowani";
            case ITEMS -> "Netherite";
            case LOW_TIER -> "Diamond";
        }));
        this.parent = parent;
        this.mode = mode;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        nickField = new TextFieldWidget(this.textRenderer, centerX - 100, 20, 160, 20, Text.literal("Nick"));
        nickField.setMaxLength(16);
        nickField.setChangedListener(filter -> {
            currentFilter = filter;
            refreshList();
        });
        this.addDrawableChild(nickField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Dodaj"), b -> {
            String nick = nickField.getText().trim();
            if (!nick.isEmpty() && nick.length() >= 2 && nick.length() <= 16) {
                PlayerData pd = ConfigManager.getInstance().getOrCreatePlayer(nick);
                
                switch (mode) {
                    case BLOCKED -> pd.blocked = true;
                    case ITEMS -> {
                        if (pd.items.isEmpty()) {
                            pd.items.add(new PlayerData.StoredItem("minecraft:netherite_sword", 0, -1));
                        }
                    }
                    case LOW_TIER -> {
                        if (pd.lowTierItems.isEmpty()) {
                            pd.lowTierItems.add(new PlayerData.StoredItem("minecraft:diamond_sword", 0, -1));
                        }
                    }
                }
                
                pd.addedTimestamp = System.currentTimeMillis();
                ConfigManager.getInstance().save();
                nickField.setText("");
                currentFilter = "";
                refreshList();
            }
        }).dimensions(centerX + 65, 20, 40, 20).build());

        listWidget = new PlayerListWidget(this.client, this.width, this.height - 80, 48, this.height - 32, 24, this);
        this.addDrawableChild(listWidget);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b ->
                this.close()
        ).dimensions(centerX - 50, this.height - 28, 100, 20).build());

        refreshList();
    }

    public void refreshList() {
        if (listWidget == null) return;
        listWidget.clearEntries();

        ServerConfig sc = ConfigManager.getInstance().getCurrentServer();
        if (sc == null) return;

        List<Map.Entry<String, PlayerData>> entries = new ArrayList<>();

        for (Map.Entry<String, PlayerData> e : sc.players.entrySet()) {
            PlayerData pd = e.getValue();
            String nick = e.getKey();

            boolean matchesMode = switch (mode) {
                case BLOCKED -> pd.blocked;
                case ITEMS -> !pd.items.isEmpty();
                case LOW_TIER -> !pd.items.isEmpty() ? false : !pd.lowTierItems.isEmpty();
            };

            if (!matchesMode) continue;

            if (mode != Mode.BLOCKED && pd.blocked) continue;

            if (!currentFilter.isEmpty() && !nick.toLowerCase().contains(currentFilter.toLowerCase())) continue;

            entries.add(e);
        }

        if (mode == Mode.ITEMS || mode == Mode.LOW_TIER) {
            entries.sort((a, b) -> {
                boolean aNotify = a.getValue().notify;
                boolean bNotify = b.getValue().notify;
                if (aNotify != bNotify) return aNotify ? -1 : 1;
                return Long.compare(b.getValue().addedTimestamp, a.getValue().addedTimestamp);
            });
        } else {
            entries.sort((a, b) -> Long.compare(b.getValue().addedTimestamp, a.getValue().addedTimestamp));
        }

        for (Map.Entry<String, PlayerData> e : entries) {
            listWidget.addPlayerEntry(e.getKey(), e.getValue(), mode);
        }
    }

    public Mode getMode() {
        return mode;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 6, 0xFFFFFF);
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
