package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;

public class MainScreen extends Screen {
    private final Screen parent;
    private ButtonWidget sectorBtn;
    private ButtonWidget sectorSoundBtn;
    private ButtonWidget premiumSoundBtn;
    private ButtonWidget lowTierSoundBtn;

    public MainScreen(Screen parent) {
        super(Text.translatable("chatnames.gui.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 4 - 4;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Zablokowani"),
                b -> this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.BLOCKED))
        ).dimensions(cx - 100, y, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Itemy (Premium)"),
                b -> this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.ITEMS))
        ).dimensions(cx - 100, y + 24, 95, 20).build());

        this.premiumSoundBtn = ButtonWidget.builder(
                Text.literal(premiumSoundLabel()),
                b -> {
                    ConfigManager.settings.premiumItemsSoundEnabled = !ConfigManager.settings.premiumItemsSoundEnabled;
                    b.setMessage(Text.literal(premiumSoundLabel()));
                    ConfigManager.save();
                }
        ).dimensions(cx + 5, y + 24, 95, 20).build();
        this.addDrawableChild(this.premiumSoundBtn);

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Itemy (Low-tier)"),
                b -> this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.LOW_TIER))
        ).dimensions(cx - 100, y + 48, 95, 20).build());

        this.lowTierSoundBtn = ButtonWidget.builder(
                Text.literal(lowTierSoundLabel()),
                b -> {
                    ConfigManager.settings.lowTierItemsSoundEnabled = !ConfigManager.settings.lowTierItemsSoundEnabled;
                    b.setMessage(Text.literal(lowTierSoundLabel()));
                    ConfigManager.save();
                }
        ).dimensions(cx + 5, y + 48, 95, 20).build();
        this.addDrawableChild(this.lowTierSoundBtn);

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Serwery"),
                b -> this.client.setScreen(new ServersScreen(this))
        ).dimensions(cx - 100, y + 72, 200, 20).build());

        this.sectorBtn = ButtonWidget.builder(
                Text.literal(sectorLabel()),
                b -> {
                    ConfigManager.settings.sectorScanEnabled = !ConfigManager.settings.sectorScanEnabled;
                    b.setMessage(Text.literal(sectorLabel()));
                    ConfigManager.save();
                }
        ).dimensions(cx - 100, y + 96, 62, 20).build();
        this.addDrawableChild(this.sectorBtn);

        this.sectorSoundBtn = ButtonWidget.builder(
                Text.literal(sectorSoundLabel()),
                b -> {
                    ConfigManager.settings.sectorScanSound = !ConfigManager.settings.sectorScanSound;
                    b.setMessage(Text.literal(sectorSoundLabel()));
                    ConfigManager.save();
                }
        ).dimensions(cx - 34, y + 96, 62, 20).build();
        this.addDrawableChild(this.sectorSoundBtn);

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Lista"),
                b -> this.client.setScreen(new SectorListScreen(this))
        ).dimensions(cx + 32, y + 96, 68, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Prośby o teleportację"),
                b -> this.client.setScreen(new TpRequestScreen(this))
        ).dimensions(cx - 100, y + 120, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Wróć"),
                b -> this.close()
        ).dimensions(cx - 100, y + 156, 200, 20).build());
    }

    private String sectorLabel() {
        return "Sektor: " + (ConfigManager.settings.sectorScanEnabled ? "§aON" : "§cOFF");
    }

    private String sectorSoundLabel() {
        return "Dźwięk: " + (ConfigManager.settings.sectorScanSound ? "§aON" : "§cOFF");
    }

    private String premiumSoundLabel() {
        return "Dźw: " + (ConfigManager.settings.premiumItemsSoundEnabled ? "§aON" : "§cOFF");
    }

    private String lowTierSoundLabel() {
        return "Dźw: " + (ConfigManager.settings.lowTierItemsSoundEnabled ? "§aON" : "§cOFF");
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
