package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;

public class MainScreen extends Screen {
    private final Screen parent;
    private ButtonWidget sectorBtn;

    public MainScreen(Screen parent) {
        super(Text.translatable("chatnames.gui.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 4 + 24;

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.blocked"),
                b -> {
                    if (this.client != null) {
                        this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.BLOCKED));
                    }
                }
        ).dimensions(cx - 100, y, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.items"),
                b -> {
                    if (this.client != null) {
                        this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.ITEMS));
                    }
                }
        ).dimensions(cx - 100, y + 24, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.servers"),
                b -> {
                    if (this.client != null) {
                        this.client.setScreen(new ServersScreen(this));
                    }
                }
        ).dimensions(cx - 100, y + 48, 200, 20).build());

        // Sektor Scanning ON/OFF
        this.sectorBtn = ButtonWidget.builder(
                Text.literal(sectorLabel()),
                b -> {
                    ConfigManager.settings.sectorScanEnabled = !ConfigManager.settings.sectorScanEnabled;
                    b.setMessage(Text.literal(sectorLabel()));
                    ConfigManager.save();
                }
        ).dimensions(cx - 100, y + 72, 95, 20).build();
        this.addDrawableChild(this.sectorBtn);

        // Przycisk listy graczy sektor scan
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Lista"),
                b -> {
                    if (this.client != null) {
                        this.client.setScreen(new SectorListScreen(this));
                    }
                }
        ).dimensions(cx + 5, y + 72, 95, 20).build());

        // Przycisk TP Request settings
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Prośby o teleportację"),
                b -> {
                    if (this.client != null) {
                        this.client.setScreen(new TpRequestScreen(this));
                    }
                }
        ).dimensions(cx - 100, y + 96, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.back"),
                b -> this.close()
        ).dimensions(cx - 100, y + 144, 200, 20).build());
    }

    private String sectorLabel() {
        return "Sektor: " + (ConfigManager.settings.sectorScanEnabled ? "§aON" : "§cOFF");
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);

        String serverIp = ConfigManager.getCurrentServerIp();
        if (serverIp != null) {
            String status = ConfigManager.isActiveOnCurrentServer() ? "§a[Aktywny]" : "§c[Nieaktywny]";
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§7Serwer: §f" + serverIp + " " + status),
                    this.width / 2, 40, 0xFFFFFF);
        } else {
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§7Nie jesteś na serwerze"),
                    this.width / 2, 40, 0xFFFFFF);
        }
    }

    @Override
    public void close() {
        ConfigManager.save();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
