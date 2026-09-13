package pl.chatnames.chat;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import pl.chatnames.config.PlayerData;
import pl.chatnames.mixin.ChatHudAccessor;

import java.util.List;

/**
 * Renderuje ikony itemów oraz procent miecza NAD wiadomościami chatu,
 * po prawej stronie linii (żeby nie kolidować z tekstem i click/hover eventami serwera).
 * Dodatkowo koloruje "tło" wiadomości poprzez półprzezroczystą warstwę.
 */
public class ChatIconOverlay {

    private static final int LINE_HEIGHT = 9;

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden) return;
            if (mc.inGameHud == null) return;
            if (mc.currentScreen != null && !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)) {
                return;
            }

            ChatHud chatHud = mc.inGameHud.getChatHud();
            if (chatHud == null) return;
            if (!(chatHud instanceof ChatHudAccessor accessor)) return;

            renderChatIcons(ctx, mc, chatHud, accessor);
        });
    }

    private static void renderChatIcons(DrawContext ctx, MinecraftClient mc, ChatHud chatHud, ChatHudAccessor accessor) {
        List<ChatHudLine.Visible> visibleMessages = accessor.getVisibleMessages();
        if (visibleMessages == null || visibleMessages.isEmpty()) return;

        int scrolledLines = accessor.getScrolledLines();
        double scale = mc.options.getChatScale().getValue();
        if (scale <= 0.0) return;

        int visibleLineCount = chatHud.getVisibleLineCount();
        int windowHeight = mc.getWindow().getScaledHeight();

        int chatBottom = windowHeight - 40;

        var matrices = ctx.getMatrices();
        matrices.push();
        matrices.scale((float) scale, (float) scale, 1.0F);

        int drawn = 0;
        for (int i = 0; i + scrolledLines < visibleMessages.size() && drawn < visibleLineCount; i++) {
            ChatHudLine.Visible line = visibleMessages.get(i + scrolledLines);
            if (line == null) {
                drawn++;
                continue;
            }

            String text = orderedTextToString(line.content());
            PlayerData pd = IconOverlayStore.get(text);
            if (pd == null) {
                drawn++;
                continue;
            }

            int y = (int) ((chatBottom - drawn * LINE_HEIGHT) / scale) - LINE_HEIGHT;

            int textWidth = mc.textRenderer.getWidth(line.content());
            int leftX = (int) (4 / scale);
            int startX = leftX + textWidth + 4;

            // Kolorowe podkreślenie linii - w kolorze zależnym od stanu gracza
            int barColor = 0x00000000;
            if (pd.notify) {
                barColor = 0x4000FF00; // zielony półprzezroczysty
            } else if (!pd.items.isEmpty()) {
                barColor = 0x40FFAA00; // złoty półprzezroczysty
            }
            if (barColor != 0) {
                ctx.fill(leftX - 2, y - 1, leftX + textWidth + 2, y + LINE_HEIGHT - 1, barColor);
            }

            // Procent miecza
            if (pd.swordDamagePercent != null) {
                String dmgText = "§7[§c" + pd.swordDamagePercent + "%§7]";
                ctx.drawTextWithShadow(mc.textRenderer, Text.literal(dmgText), startX, y + 1, 0xFFFFFF);
                startX += mc.textRenderer.getWidth(dmgText) + 4;
            }

            // Ikony
            List<ItemStack> icons = ChatIconRenderer.buildIcons(pd);
            if (!icons.isEmpty()) {
                ChatIconRenderer.renderIcons(ctx, icons, startX, y);
            }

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
