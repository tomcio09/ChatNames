package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

public class PlayerListScreen extends Screen {
    public enum Mode { BLOCKED, ITEMS }

    private final Screen parent;
    private final Mode mode;
    private PlayerListWidget list;
    private TextFieldWidget addPlayerField;
    private ButtonWidget addButton;

    public PlayerListScreen(Screen parent, Mode mode) {
        super(Text.translatable(mode == Mode.BLOCKED ? "chatnames.gui.blocked" : "chatnames.gui.items"));
        this.parent = parent;
        this.mode = mode;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;

        // Pole tekstowe do wpisywania nicku
        this.addPlayerField = new TextFieldWidget(this.textRenderer, cx - 110, 30, 140, 20, Text.literal(""));
        this.addPlayerField.setMaxLength(16);
        this.addPlayerField.setPlaceholder(Text.literal("Wpisz nick gracza..."));
        this.addSelectableChild(this.addPlayerField);

        // Przycisk "Dodaj"
        this.addButton = ButtonWidget.builder(Text.literal("Dodaj"), b -> {
            addPlayerFromField();
        }).dimensions(cx + 35, 30, 75, 20).build();
        this.addDrawableChild(this.addButton);

        // Lista (przesunięta lekko w dół, zaczyna się od y=56 zamiast y=32)
        this.list = new PlayerListWidget(this.client, this.width, this.height - 56 - 36, 56, 28);
        this.addSelectableChild(this.list);

        rebuildList();

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.back"),
                b -> this.close()
        ).dimensions(cx - 100, this.height - 28, 200, 20).build());
    }

    private void addPlayerFromField() {
        String nick = this.addPlayerField.getText().trim();
        if (nick.isEmpty()) return;

        // Walidacja nicku minecraft
        if (!nick.matches("[A-Za-z0-9_]{2,16}")) {
            this.addPlayerField.setText("");
            return;
        }

        ServerConfig sc = ConfigManager.getOrCreateCurrent();
        if (sc != null) {
            PlayerData pd = sc.getOrCreate(nick);
            if (mode == Mode.BLOCKED) {
                pd.blocked = true;
            } else {
                // Jeśli dodajemy w zakładce items, domyślnie włączamy powiadomienia
                pd.notify = true;
            }
            ConfigManager.save();
            rebuildList();
            this.addPlayerField.setText("");
        }
    }

    public void rebuildList() {
        this.list.clearEntries();
        ServerConfig sc = ConfigManager.getCurrentServer();
        if (sc == null) return;

        for (PlayerData pd : sc.players.values()) {
            if (mode == Mode.BLOCKED) {
                if (pd.blocked) this.list.addPlayer(pd, mode, this);
            } else {
                // Pokazujemy graczy którzy mają zapisane przedmioty LUB mają włączone notify
                if (!pd.items.isEmpty() || pd.notify) {
                    this.list.addPlayer(pd, mode, this);
                }
            }
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        this.list.render(ctx, mouseX, mouseY, delta);
        this.addPlayerField.render(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);
    }

    @Override
    public void close() {
        ConfigManager.save();
        this.client.setScreen(parent);
    }

    public Mode getMode() {
        return mode;
    }
}
