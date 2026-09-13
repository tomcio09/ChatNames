package pl.chatnames.sector;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Renderuje HUD w prawym górnym rogu z listą graczy w sektorze.
 */
public class SectorHud {

    private static final int LINE_HEIGHT = 10;
    private static final int MARGIN = 4;

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            if (!ConfigManager.settings.sectorScanEnabled) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden) return;
            if (ChatNamesClient.sectorScanner == null) return;

            renderHud(ctx, mc);
        });
    }

    private static void renderHud(DrawContext ctx, MinecraftClient mc) {
        SectorScanner scanner = ChatNamesClient.sectorScanner;

        // Zbieramy pozycje: gracze aktualnie w sektorze + niedawno wyszli (z minusem)
        Map<String, Formatting> lines = new LinkedHashMap<>();

        for (String nick : scanner.getCurrentPlayers()) {
            if (scanner.getRecentlyJoined().containsKey(nick)) {
                lines.put(nick, Formatting.GREEN);
            } else {
                lines.put(nick, Formatting.GRAY);
            }
        }

        for (String nick : scanner.getRecentlyLeft().keySet()) {
            // Wyszli - nie ma ich już w currentPlayers, dodajemy z minusem
            if (!lines.containsKey(nick)) {
                lines.put(nick, Formatting.RED);
            }
        }

        if (lines.isEmpty()) return;

        int windowWidth = mc.getWindow().getScaledHeight() > 0 ? mc.getWindow().getScaledWidth() : 0;
        int y = MARGIN;

        // Nagłówek
        Text header = Text.literal("Sektor:").formatted(Formatting.WHITE, Formatting.BOLD);
        int headerWidth = mc.textRenderer.getWidth(header);
        ctx.drawTextWithShadow(mc.textRenderer, header, windowWidth - headerWidth - MARGIN, y, 0xFFFFFF);
        y += LINE_HEIGHT + 2;

        for (Map.Entry<String, Formatting> e : lines.entrySet()) {
            String nick = e.getKey();
            Formatting color = e.getValue();

            String sign;
            Formatting signColor;
            if (color == Formatting.RED) {
                sign = "-";
                signColor = Formatting.RED;
            } else if (color == Formatting.GREEN) {
                sign = "+";
                signColor = Formatting.GREEN;
            } else {
                sign = "•";
                signColor = Formatting.DARK_GRAY;
            }

            Text line = Text.literal(sign + " ").formatted(signColor)
                    .append(Text.literal(nick).formatted(Formatting.GRAY));
            int lineWidth = mc.textRenderer.getWidth(line);
            ctx.drawTextWithShadow(mc.textRenderer, line, windowWidth - lineWidth - MARGIN, y, 0xFFFFFF);
            y += LINE_HEIGHT;
        }
    }
}
