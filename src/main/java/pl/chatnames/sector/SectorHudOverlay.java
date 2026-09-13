package pl.chatnames.sector;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;

import java.util.LinkedHashMap;

/**
 * HUD w prawym górnym rogu - wyświetla listę graczy w sektorze.
 */
public class SectorHudOverlay {

    private static final int LINE_HEIGHT = 10;

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden) return;
            if (!ConfigManager.global.sectorScanEnabled) return;
            if (ChatNamesClient.sectorScanner == null) return;

            LinkedHashMap<String, SectorScanner.EntryState> list = ChatNamesClient.sectorScanner.getDisplayList();
            if (list.isEmpty()) return;

            int width = mc.getWindow().getScaledWidth();
            int y = 4;
            for (var e : list.entrySet()) {
                SectorScanner.EntryState state = e.getValue();
                MutableText text;
                if (state.type == SectorScanner.EntryType.PRESENT) {
                    text = Text.literal("+ ").formatted(Formatting.GREEN)
                            .append(Text.literal(state.nick).formatted(Formatting.GRAY));
                } else {
                    text = Text.literal("- ").formatted(Formatting.RED)
                            .append(Text.literal(state.nick).formatted(Formatting.GRAY));
                }
                int textWidth = mc.textRenderer.getWidth(text);
                int x = width - textWidth - 4;
                ctx.drawTextWithShadow(mc.textRenderer, text, x, y, 0xFFFFFF);
                y += LINE_HEIGHT;
            }
        });
    }
}
