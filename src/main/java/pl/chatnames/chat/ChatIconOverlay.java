package pl.chatnames.chat;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import pl.chatnames.mixin.ChatHudAccessor;
import pl.chatnames.mixin.IconOverlayStore;

import java.util.List;

/**
 * Renderuje ikony itemów na początku linii chatu.
 */
public class ChatIconOverlay {

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden) return;
            if (mc.inGameHud == null) return;

            ChatHud chatHud = mc.inGameHud.getChatHud();
            if (chatHud == null) return;

            renderChatIcons(ctx, mc, chatHud);
        });
    }

    private static void renderChatIcons(DrawContext ctx, MinecraftClient mc, ChatHud chatHud) {
        if (!(chatHud instanceof ChatHudAccessor accessor)) return;

        List<ChatHudLine.Visible> visibleMessages = accessor.getVisibleMessages();
        if (visibleMessages == null || visibleMessages.isEmpty()) return;

        int scrolledLines = accessor.getScrolledLines();
        double scale = mc.options.getChatScale().getValue();
        int lineHeight = 9;

        int windowHeight = mc.getWindow().getScaledHeight();
        int chatX = 4;
        int baseY = windowHeight - 40;

        var matrices = ctx.getMatrices();
        matrices.push();
        matrices.scale((float) scale, (float) scale, 1.0F);

        int drawn = 0;
        int visibleCount = chatHud.getVisibleLineCount();

        for (int i = 0; i + scrolledLines < visibleMessages.size() && drawn < visibleCount; i++) {
            ChatHudLine.Visible line = visibleMessages.get(i + scrolledLines);
            if (line == null) continue;

            String text = orderedTextToString(line.content());
            List<ItemStack> icons = IconOverlayStore.get(text);
            if (icons == null || icons.isEmpty()) {
                drawn++;
                continue;
            }

            int y = (int) ((baseY - drawn * lineHeight) / scale);
            int x = (int) (chatX / scale);

            ChatIconRenderer.renderIcons(ctx, icons, x, y);
            drawn++;
        }

        matrices.pop();
    }

    private static String orderedTextToString(OrderedText orderedText) {
        if (orderedText == null) return "";
        StringBuilder sb = new StringBuilder();
        orderedText.accept((index, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });
        return sb.toString();
    }
}
