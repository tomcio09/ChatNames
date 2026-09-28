package pl.chatnames.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

public class ItemsCategoryScreen extends Screen {

    private final Screen parent;

    public ItemsCategoryScreen(Screen parent) {
        super(Text.literal("Itemy"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 60;
        int bw = 200;
        int bh = 20;
        int gap = 24;

        GlobalSettings gs = ConfigManager.getInstance().getSettings();

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Netherite"), b ->
                this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.ITEMS))
        ).dimensions(centerX - bw / 2, startY, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Diamond"), b ->
                this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.LOW_TIER))
        ).dimensions(centerX - bw / 2, startY + gap, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Dźwięk Netherite: " + (gs.premiumItemsSoundEnabled ? "ON" : "OFF")),
                b -> {
                    gs.premiumItemsSoundEnabled = !gs.premiumItemsSoundEnabled;
                    b.setMessage(Text.literal("Dźwięk Netherite: " + (gs.premiumItemsSoundEnabled ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY + gap * 2 + 10, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Dźwięk Diamond: " + (gs.lowTierItemsSoundEnabled ? "ON" : "OFF")),
                b -> {
                    gs.lowTierItemsSoundEnabled = !gs.lowTierItemsSoundEnabled;
                    b.setMessage(Text.literal("Dźwięk Diamond: " + (gs.lowTierItemsSoundEnabled ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY + gap * 3 + 10, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Skanowanie: " + (gs.playerScanEnabled ? "ON" : "OFF")),
                b -> {
                    gs.playerScanEnabled = !gs.playerScanEnabled;
                    b.setMessage(Text.literal("Skanowanie: " + (gs.playerScanEnabled ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY + gap * 4 + 10, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b ->
                this.close()
        ).dimensions(centerX - bw / 2, startY + gap * 5 + 20, bw, bh).build());
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
