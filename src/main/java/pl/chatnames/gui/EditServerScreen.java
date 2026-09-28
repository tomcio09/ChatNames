package pl.chatnames.gui;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.ServerConfig;

public class EditServerScreen extends Screen {

    private final Screen parent;
    private final String editingKey;
    private TextFieldWidget ipField;
    private TextFieldWidget formatField;

    public EditServerScreen(Screen parent, String editingKey) {
        super(Text.literal(editingKey == null ? "Dodaj serwer" : "Edytuj serwer"));
        this.parent = parent;
        this.editingKey = editingKey;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 40;

        ipField = new TextFieldWidget(this.textRenderer, centerX - 100, startY, 200, 20, Text.literal("IP"));
        ipField.setMaxLength(64);
        formatField = new TextFieldWidget(this.textRenderer, centerX - 100, startY + 30, 200, 20, Text.literal("Format"));
        formatField.setMaxLength(128);

        if (editingKey != null) {
            ServerConfig sc = ConfigManager.getInstance().getServers().get(editingKey);
            if (sc != null) {
                ipField.setText(sc.ip);
                formatField.setText(sc.chatFormat);
            }
        } else {
            formatField.setText("{prefix} {nick} » {wiadomość}");
        }

        this.addDrawableChild(ipField);
        this.addDrawableChild(formatField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz"), b -> {
            String ip = ipField.getText().trim().toLowerCase();
            String format = formatField.getText().trim();
            if (!ip.isEmpty()) {
                if (editingKey != null && !editingKey.equals(ip)) {
                    ConfigManager.getInstance().getServers().remove(editingKey);
                }
                ServerConfig sc = ConfigManager.getInstance().getServers().computeIfAbsent(ip, k -> new ServerConfig());
                sc.ip = ip;
                sc.chatFormat = format.isEmpty() ? "{prefix} {nick} » {wiadomość}" : format;
                ConfigManager.getInstance().save();
                this.client.setScreen(parent);
            }
        }).dimensions(centerX - 50, startY + 65, 100, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b ->
                this.close()
        ).dimensions(centerX - 50, startY + 90, 100, 20).build());
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
