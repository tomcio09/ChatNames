package pl.chatnames.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.chat.IconOverlayStore;
import pl.chatnames.chat.TextRecolorer;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;

import java.util.List;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void chatnames$onAddMessage(Text message, CallbackInfo ci) {
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        ChatHandler.Result r = ChatHandler.process(message);

        if (r.cancel) {
            ci.cancel();
            return;
        }

        if (r.playerData != null && r.nick != null) {
            PlayerData pd = r.playerData;
            boolean hasPremium = !pd.items.isEmpty();
            boolean hasLowTier = !pd.lowTierItems.isEmpty();
            boolean hasSwordDmg = pd.swordDamagePercent != null || pd.diamondSwordDamagePercent != null;

            if (hasPremium || hasLowTier || hasSwordDmg) {
                String key = stripColors(message.getString());
                IconOverlayStore.register(key, pd);
            }
        }
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), argsOnly = true)
    private Text chatnames$modifyMessage(Text message) {
        if (!ConfigManager.isActiveOnCurrentServer()) return message;

        ChatHandler.Result r = ChatHandler.process(message);
        if (r.recolor != null) {
            Text modified = TextRecolorer.recolorMessagePart(message, r.recolor);
            if (r.playerData != null) {
                PlayerData pd = r.playerData;
                boolean hasAny = !pd.items.isEmpty() || !pd.lowTierItems.isEmpty()
                        || pd.swordDamagePercent != null || pd.diamondSwordDamagePercent != null;
                if (hasAny) {
                    IconOverlayStore.register(stripColors(modified.getString()), pd);
                }
            }
            return modified;
        }
        return message;
    }

    /**
     * Renderujemy ikony PO LEWEJ od tekstu chatu, zsynchronizowane ze scrollem.
     * Wstrzykujemy się w metodę drawMessage/render żeby dostać właściwą pozycję Y każdej linii.
     */
    @Inject(
        method = "render(Lnet/minecraft/client/gui/DrawContext;IIIZ)V",
        at = @At("TAIL")
    )
    private void chatnames$renderIcons(DrawContext ctx, int currentTick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        try {
            renderIconsInternal(ctx);
        } catch (Throwable ignored) {}
    }

    private void renderIconsInternal(DrawContext ctx) {
        ChatHud self = (ChatHud) (Object) this;
        if (!(self instanceof ChatHudAccessor accessor)) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        List<ChatHudLine.Visible> visibleMessages = accessor.getVisibleMessages();
        if (visibleMessages == null || visibleMessages.isEmpty()) return;

        int scrolledLines = accessor.getScrolledLines();
        double scale = mc.options.getChatScale().getValue();
        if (scale <= 0.0) return;

        int visibleLineCount = self.getVisibleLineCount();
        int windowHeight = mc.getWindow().getScaledHeight();
        int chatBottom = windowHeight - 40;
        int lineHeight = 9;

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

            // Pozycja Y linii (w skali chatu)
            int y = (int) ((chatBottom - drawn * lineHeight) / scale) - lineHeight;

            // Szerokość tekstu tej linii
            int textWidth = mc.textRenderer.getWidth(line.content());
            // Pozycja X = zaraz po tekście
            int startX = (int) (4 / scale) + textWidth + 4;

            // Procent miecza netherite
            if (pd.swordDamagePercent != null) {
                String dmgText = "§7[§c" + pd.swordDamagePercent + "%§7]";
                ctx.drawTextWithShadow(mc.textRenderer, Text.literal(dmgText), startX, y + 1, 0xFFFFFF);
                startX += mc.textRenderer.getWidth(dmgText) + 4;
            }
            // Procent miecza diamentowego
            if (pd.diamondSwordDamagePercent != null && pd.swordDamagePercent == null) {
                String dmgText = "§7[§b" + pd.diamondSwordDamagePercent + "%§7]";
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

    private static String stripColors(String s) {
        if (s == null) return "";
        return s.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }
}
