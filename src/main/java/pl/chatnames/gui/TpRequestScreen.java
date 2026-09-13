package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;

public class TpRequestScreen extends Screen {
    private final Screen parent;
    private ButtonWidget soundBtn;
    private ButtonWidget actionbarBtn;

    public TpRequestScreen(Screen parent) {
        super(Text.literal("Prośby o teleportację"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 4 + 24;

        this.soundBtn = ButtonWidget.builder(
                Text.literal(soundLabel()),
                b -> {
                    ConfigManager.settings.tpRequestSound = !ConfigManager.settings.tpRequestSound;
                    b.setMessage(Text.literal(soundLabel()));
                    ConfigManager.save();
                }
        ).dimensions(cx - 100, y, 200, 20).build();
        this.addDrawableChild(this.soundBtn);

        this.actionbarBtn = ButtonWidget.builder(
                Text.literal(actionbarLabel()),
                b -> {
                    ConfigManager.settings.tpRequestActionbar = !ConfigManager.settings.tpRequestActionbar;
                    b.setMessage(Text.literal(actionbarLabel()));
                    ConfigManager.save();
                }
        ).dimensions(cx - 100, y + 24, 200, 20).build();
        this.addDrawableChild(this.actionbarBtn);

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.back"),
                b -> this.close()
        ).dimensions(cx - 100, y + 72, 200, 20).build());
    }

    private String soundLabel() {
        return "Dźwięk: " + (ConfigManager.settings.tpRequestSound ? "§aON" : "§cOFF");
    }

    private String actionbarLabel() {
        return "Actionbar: " + (ConfigManager.settings.tpRequestActionbar ? "§aON" : "§cOFF");
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);
    }

    @Override
    public void close() {
        ConfigManager.save();
        this.client.setScreen(parent);
    }
}
