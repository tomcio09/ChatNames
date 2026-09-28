package pl.chatnames.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

public class SectorScreen extends Screen {

    private final Screen parent;

    public SectorScreen(Screen parent) {
        super(Text.literal("Sektor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 50;
        int bw = 200;
        int bh = 20;
        int gap = 24;

        GlobalSettings gs = ConfigManager.getInstance().getSettings();

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Lista"), b ->
                this.client.setScreen(new SectorListScreen(this))
        ).dimensions(centerX - bw / 2, startY, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Dźwięk: " + (gs.sectorScanSound ? "ON" : "OFF")),
                b -> {
                    gs.sectorScanSound = !gs.sectorScanSound;
                    b.setMessage(Text.literal("Dźwięk: " + (gs.sectorScanSound ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY + gap, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("HUD: " + (gs.sectorHudEnabled ? "ON" : "OFF")),
                b -> {
                    gs.sectorHudEnabled = !gs.sectorHudEnabled;
                    b.setMessage(Text.literal("HUD: " + (gs.sectorHudEnabled ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY + gap * 2, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Skanowanie: " + (gs.sectorScanEnabled ? "ON" : "OFF")),
                b -> {
                    gs.sectorScanEnabled = !gs.sectorScanEnabled;
                    b.setMessage(Text.literal("Skanowanie: " + (gs.sectorScanEnabled ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY + gap * 3, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b ->
                this.close()
        ).dimensions(centerX - bw / 2, startY + gap * 4 + 10, bw, bh).build());
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
