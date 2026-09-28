package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.ServerConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ServersScreen extends Screen {

    private final Screen parent;

    public ServersScreen(Screen parent) {
        super(Text.literal("Serwery"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 30;

        List<Map.Entry<String, ServerConfig>> entries = new ArrayList<>(ConfigManager.getInstance().getServers().entrySet());

        for (Map.Entry<String, ServerConfig> entry : entries) {
            String key = entry.getKey();
            ServerConfig sc = entry.getValue();

            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(sc.ip + (sc.enabled ? " §a[ON]" : " §c[OFF]")),
                    b -> {
                        sc.enabled = !sc.enabled;
                        b.setMessage(Text.literal(sc.ip + (sc.enabled ? " §a[ON]" : " §c[OFF]")));
                        ConfigManager.getInstance().save();
                    }
            ).dimensions(centerX - 120, y, 180, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("Edytuj"), b ->
                    this.client.setScreen(new EditServerScreen(this, key))
            ).dimensions(centerX + 65, y, 50, 20).build());

            y += 24;
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Dodaj serwer"), b ->
                this.client.setScreen(new EditServerScreen(this, null))
        ).dimensions(centerX - 50, y + 10, 100, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b ->
                this.close()
        ).dimensions(centerX - 50, this.height - 28, 100, 20).build());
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
