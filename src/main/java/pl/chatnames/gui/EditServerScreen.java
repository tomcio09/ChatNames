package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.ServerConfig;

public class EditServerScreen extends Screen {
    private final Screen parent;
    private final ServerConfig editing; // null = tworzenie nowego
    private TextFieldWidget ipField;
    private TextFieldWidget formatField;

    public EditServerScreen(Screen parent, ServerConfig editing) {
        super(Text.literal(editing == null ? "Dodaj serwer" : "Edytuj serwer"));
        this.parent = parent;
        this.editing = editing;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = 60;

        this.ipField = new TextFieldWidget(this.textRenderer, cx - 150, y + 12, 300, 20, Text.literal(""));
        this.ipField.setMaxLength(100);
        if (editing != null) this.ipField.setText(editing.ip);
        this.addSelectableChild(this.ipField);

        this.formatField = new TextFieldWidget(this.textRenderer, cx - 150, y + 60, 300, 20, Text.literal(""));
        this.formatField.setMaxLength(200);
        this.formatField.setText(editing != null ? editing.chatFormat : "{prefix} {nick} » {wiadomość}");
        this.addSelectableChild(this.formatField);

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.save"),
                b -> save()
        ).dimensions(cx - 154, this.height - 28, 150, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("chatnames.gui.cancel"),
                b -> this.close()
        ).dimensions(cx + 4, this.height - 28, 150, 20).build());

        this.setInitialFocus(this.ipField);
    }

    private void save() {
        String ip = this.ipField.getText().trim().toLowerCase();
        String format = this.formatField.getText().trim();
        if (ip.isEmpty() || format.isEmpty()) return;

        if (editing != null) {
            // Zmiana IP - trzeba przemapować
            if (!editing.ip.equalsIgnoreCase(ip)) {
                ConfigManager.servers.remove(editing.ip.toLowerCase());
                editing.ip = ip;
                ConfigManager.servers.put(ip, editing);
            }
            editing.chatFormat = format;
        } else {
            ServerConfig sc = new ServerConfig(ip);
            sc.chatFormat = format;
            sc.enabled = false;
            ConfigManager.servers.put(ip, sc);
        }
        ConfigManager.save();
        this.close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);

        int cx = this.width / 2;
        int y = 60;
        ctx.drawTextWithShadow(this.textRenderer, Text.translatable("chatnames.gui.server_ip"), cx - 150, y, 0xAAAAAA);
        this.ipField.render(ctx, mouseX, mouseY, delta);

        ctx.drawTextWithShadow(this.textRenderer, Text.translatable("chatnames.gui.chat_format"), cx - 150, y + 48, 0xAAAAAA);
        this.formatField.render(ctx, mouseX, mouseY, delta);

        ctx.drawTextWithShadow(this.textRenderer,
                Text.literal("§7Format: użyj {prefix} {nick} {wiadomość}"),
                cx - 150, y + 88, 0xAAAAAA);
        ctx.drawTextWithShadow(this.textRenderer,
                Text.literal("§7Separator (np. ») między {nick} a {wiadomość}"),
                cx - 150, y + 100, 0xAAAAAA);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
