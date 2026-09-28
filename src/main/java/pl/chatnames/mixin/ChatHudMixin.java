package pl.chatnames.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.chat.IconOverlayStore;
import pl.chatnames.chat.TextRecolorer;
import pl.chatnames.chat.TpRequestHandler;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

import java.util.List;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {

    /*
     * Przechwytujemy TP request również bezpośrednio w ChatHud.
     *
     * Jest to ważne, ponieważ wiadomość widoczna na czacie nie zawsze
     * musi przejść ścieżką MessageHandler.onGameMessage, której
     * używaliśmy wcześniej.
     */
    @Inject(
            method = "addMessage(Lnet/minecraft/text/Text;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void chatnames$onAddMessage(Text message, CallbackInfo ci) {
        TpRequestHandler.handle(message);

        ChatHandler.Result result = ChatHandler.handle(message);

        if (result != null && result.cancel()) {
            ci.cancel();
        }
    }

    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private Text chatnames$modifyMessage(Text message) {
        ChatHandler.Result result = ChatHandler.handle(message);

        if (result == null) {
            return message;
        }

        if (result.cancel()) {
            return message;
        }

        if (result.recolor() != null) {
            return TextRecolorer.recolor(
                    message,
                    result.nick(),
                    result.recolor()
            );
        }

        return message;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void chatnames$onRenderTail(
            DrawContext context,
            int currentTick,
            int mouseX,
            int mouseY,
            boolean focused,
            CallbackInfo ci
    ) {
        ChatHud hud = (ChatHud) (Object) this;
        ChatHudAccessor accessor = (ChatHudAccessor) hud;

        List<ChatHudLine.Visible> visibleMessages =
                accessor.getVisibleMessages();

        int scrolledLines = accessor.getScrolledLines();

        if (visibleMessages == null || visibleMessages.isEmpty()) {
            return;
        }

        MinecraftClient mc = MinecraftClient.getInstance();

        ServerConfig sc =
                ConfigManager.getInstance().getCurrentServer();

        if (sc == null) {
            return;
        }

        double chatScale = hud.getChatScale();

        int lineHeight = (int) (
                9.0
                        * (mc.options.getChatLineSpacing().getValue() + 1.0)
        );

        int chatBottom =
                mc.getWindow().getScaledHeight() - 40;

        int visibleLineCount =
                hud.getVisibleLineCount();

        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 50);

        float scale = (float) chatScale;

        context.getMatrices().scale(
                scale,
                scale,
                1.0f
        );

        int drawn = 0;

        for (
                int i = scrolledLines;
                i < scrolledLines + visibleLineCount
                        && i < visibleMessages.size();
                i++
        ) {
            ChatHudLine.Visible line =
                    visibleMessages.get(i);

            String lineStr =
                    chatnames$orderedTextToString(
                            line.content()
                    );

            String nick =
                    IconOverlayStore.getNickForLine(
                            lineStr,
                            sc.chatFormat
                    );

            if (nick != null) {
                PlayerData pd = sc.players.get(nick);

                if (pd != null) {
                    int y = (int) (
                            (chatBottom
                                    - (drawn + 1) * lineHeight)
                                    / scale
                    );

                    int startX =
                            (int) (4 / scale);

                    ChatIconRenderer.renderIcons(
                            context,
                            mc,
                            pd,
                            startX,
                            y
                    );
                }
            }

            drawn++;
        }

        context.getMatrices().pop();
    }

    @Unique
    private static String chatnames$orderedTextToString(
            OrderedText orderedText
    ) {
        if (orderedText == null) {
            return "";
        }

        StringBuilder sb =
                new StringBuilder();

        orderedText.accept(
                (index, style, codePoint) -> {
                    sb.appendCodePoint(codePoint);
                    return true;
                }
        );

        return sb.toString();
    }
}
