package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

public class PlayerListScreen extends Screen {
    public enum Mode { BLOCKED, ITEMS }

    private final Screen parent;
    private final Mode mode;
    private PlayerListWidget list;

    public PlayerListScreen(Screen parent, Mode mode) {
        super(Text.translatable(mode == Mode.BLOCKED ? "chatnames.gui.blocked" : "chatnames.gui.items"));
        this.parent = parent;
        this.mode = mode;
    }

    @Override
    protected void init() {
        this.list = new PlayerListWidget(this.client, this.width, this.height - 64, 32, 28);
        this.addSelectableChild(this.list);

        rebuildList();

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.back"),
                b -> this.close()
        ).dimensions(this.width / 2 - 100, this.height - 28, 200, 20).build());
    }

    public void rebuildList() {
        this.list.clearEntries();
        ServerConfig sc = ConfigManager.getCurrentServer();
        if (sc == null) return;

        for (PlayerData pd : sc.players.values()) {
            if (mode == Mode.BLOCKED) {
                if (pd.blocked) this.list.addPlayer(pd, mode, this);
            } else {
                if (!pd.items.isEmpty()) this.list.addPlayer(pd, mode, this);
            }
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

    public Mode getMode() {
        return mode;
    }
}
