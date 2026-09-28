package pl.chatnames.sector;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

import java.util.List;

public class SectorHud {

    public static void register() {
        HudRenderCallback.EVENT.register((DrawContext context, RenderTickCounter tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;

            GlobalSettings gs = ConfigManager.getInstance().getSettings();
            if (!gs.sectorScanEnabled || !gs.sectorHudEnabled) return;
            if (gs.sectorWatchList.isEmpty()) return;

            SectorScanner.State state = ChatNamesClient.SECTOR_SCANNER.getStateSnapshot();

            List<String> online = state.onlinePlayers();
            if (online.isEmpty()) return;

            TextRenderer tr = mc.textRenderer;
            int screenWidth = mc.getWindow().getScaledWidth();

            int y = 4;
            for (String nick : online) {
                int textWidth = tr.getWidth(nick);
                int x = screenWidth - textWidth - 6;
                context.drawTextWithShadow(tr, Text.literal(nick), x, y, 0xFFFFFF);
                y += 12;
            }
        });
    }
}
