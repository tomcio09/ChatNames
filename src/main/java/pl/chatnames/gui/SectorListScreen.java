package pl.chatnames.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

import java.util.ArrayList;
import java.util.List;

public class SectorListScreen extends Screen {

    private final Screen parent;
    private TextFieldWidget nickField;
    private int scrollOffset = 0;
    private String currentFilter = "";
    private final List<ButtonWidget> removeButtons = new ArrayList<>();

    public SectorListScreen(Screen parent) {
        super(Text.literal("Sektor - WatchList"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        nickField = new TextFieldWidget(this.textRenderer, centerX - 100, 20, 160, 20, Text.literal("Nick"));
        nickField.setMaxLength(16);
        nickField.setText(currentFilter);
        nickField.setChangedListener(f -> {
            currentFilter = f;
            scrollOffset = 0;
        });
        this.addDrawableChild(nickField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Dodaj"), b -> {
            String nick = nickField.getText().trim();
            if (!nick.isEmpty()) {
                GlobalSettings gs = ConfigManager.getInstance().getSettings();
                if (gs.sectorWatchList.stream().noneMatch(n -> n.equalsIgnoreCase(nick))) {
                    gs.sectorWatchList.add(nick);
                    ConfigManager.getInstance().save();
                    nickField.setText("");
                    currentFilter = "";
                }
            }
        }).dimensions(centerX + 65, 20, 40, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b ->
                this.close()
        ).dimensions(centerX - 50, this.height - 28, 100, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 6, 0xFFFFFF);

        for (ButtonWidget rb : removeButtons) {
            this.remove(rb);
        }
        removeButtons.clear();

        GlobalSettings gs = ConfigManager.getInstance().getSettings();
        List<String> filtered = new ArrayList<>();
        for (String n : gs.sectorWatchList) {
            if (currentFilter.isEmpty() || n.toLowerCase().contains(currentFilter.toLowerCase())) {
                filtered.add(n);
            }
        }

        int startY = 48;
        int maxVisible = (this.height - 90) / 24;
        int centerX = this.width / 2;

        for (int i = scrollOffset; i < Math.min(filtered.size(), scrollOffset + maxVisible); i++) {
            String nick = filtered.get(i);
            int y = startY + (i - scrollOffset) * 24;
            context.drawTextWithShadow(this.textRenderer, Text.literal(nick), centerX - 80, y + 5, 0xFFFFFF);

            ButtonWidget removeBtn = ButtonWidget.builder(Text.literal("§cX"), btn -> {
                gs.sectorWatchList.remove(nick);
                ConfigManager.getInstance().save();
            }).dimensions(centerX + 60, y, 20, 20).build();
            removeBtn.render(context, mouseX, mouseY, delta);
            this.addDrawableChild(removeBtn);
            removeButtons.add(removeBtn);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        GlobalSettings gs = ConfigManager.getInstance().getSettings();
        int maxVisible = (this.height - 90) / 24;
        long total = gs.sectorWatchList.stream()
                .filter(n -> currentFilter.isEmpty() || n.toLowerCase().contains(currentFilter.toLowerCase()))
                .count();

        if (verticalAmount < 0 && scrollOffset < total - maxVisible) scrollOffset++;
        if (verticalAmount > 0 && scrollOffset > 0) scrollOffset--;
        return true;
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
