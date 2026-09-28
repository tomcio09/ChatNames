package pl.chatnames.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MainScreen extends Screen {

    private final Screen parent;

    public MainScreen(Screen parent) {
        super(Text.literal("ChatNames"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 60;
        int bw = 200;
        int bh = 20;
        int gap = 24;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Zablokowani"), b ->
                this.client.setScreen(new PlayerListScreen(this, PlayerListScreen.Mode.BLOCKED))
        ).dimensions(centerX - bw / 2, startY, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Itemy"), b ->
                this.client.setScreen(new ItemsCategoryScreen(this))
        ).dimensions(centerX - bw / 2, startY + gap, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Sektor"), b ->
                this.client.setScreen(new SectorScreen(this))
        ).dimensions(centerX - bw / 2, startY + gap * 2, bw, bh).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Teleportacje"), b ->
                this.client.setScreen(new TpRequestScreen(this))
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
