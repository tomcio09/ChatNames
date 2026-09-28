package pl.chatnames.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

public class TpRequestScreen extends Screen {

    private final Screen parent;

    public TpRequestScreen(Screen parent) {
        super(Text.literal("Teleportacje"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 30;
        int bw = 200;
        int bh = 20;
        int gap = 24;

        GlobalSettings gs = ConfigManager.getInstance().getSettings();

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Dźwięk: " + (gs.tpRequestSound ? "ON" : "OFF")),
                b -> {
                    gs.tpRequestSound = !gs.tpRequestSound;
                    b.setMessage(Text.literal("Dźwięk: " + (gs.tpRequestSound ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Actionbar: " + (gs.tpRequestActionbar ? "ON" : "OFF")),
                b -> {
                    gs.tpRequestActionbar = !gs.tpRequestActionbar;
                    b.setMessage(Text.literal("Actionbar: " + (gs.tpRequestActionbar ? "ON" : "OFF")));
                    ConfigManager.getInstance().save();
                }
        ).dimensions(centerX - bw / 2, startY + gap, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b ->
                this.close()
        ).dimensions(centerX - bw / 2, startY + gap * 2 + 10, bw, bh).build());
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
