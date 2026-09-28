package pl.chatnames.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.chat.TextRecolorer;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

import java.util.List;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {

    @Unique
    private String chatnames$tempNick;

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void onAddMessage(Text message, CallbackInfo ci) {
        ChatHandler.Result result = ChatHandler.handle(message);
        if (result != null && result.cancel()) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), argsOnly = true)
    private Text modifyMessage(Text message) {
        chatnames$tempNick = null;
        ChatHandler.Result result = ChatHandler.handle(message);
        if (result == null) return message;
        if (result.cancel()) return message;

        if (result.nick() != null && result.playerData() != null) {
            chatnames$tempNick = result.nick();
        }

        if (result.recolor() != null) {
            return TextRecolorer.recolor(message, result.nick(), result.recolor());
        }

        return message;
    }

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("TAIL"))
    private void onAddMessageTail(Text message, CallbackInfo ci) {
        if (chatnames$tempNick == null) return;

        ChatHud hud = (ChatHud) (Object) this;
        ChatHudAccessor accessor = (ChatHudAccessor) hud;
        List<ChatHudLine.Visible> visibleMessages = accessor.getVisibleMessages();

        if (visibleMessages != null && !visibleMessages.isEmpty()) {
            // Ponieważ dodanie nowej wiadomości dzieli ją na linie i dodaje na początek listy (index 0 i kolejne dla linii)
            // musimy oznaczyć nowo dodane linie tym nickiem.
            // Sprawdzamy ostatnio dodaną linię (lub linie), zazwyczaj to index 0.
            ChatHudLine.Visible line = visibleMessages.get(0);
            if (line instanceof NickHolder holder) {
                holder.chatnames$setNick(chatnames$tempNick);
            }
        }
        chatnames$tempNick = null;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderTail(DrawContext context, int currentTick, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        ChatHud hud = (ChatHud) (Object) this;
        ChatHudAccessor accessor = (ChatHudAccessor) hud;

        List<ChatHudLine.Visible> visibleMessages = accessor.getVisibleMessages();
        int scrolledLines = accessor.getScrolledLines();
        if (visibleMessages == null || visibleMessages.isEmpty()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        ServerConfig sc = ConfigManager.getInstance().getCurrentServer();
        if (sc == null) return;

        double chatScale = hud.getChatScale();
        int lineHeight = (int) (9.0 * (mc.options.getChatLineSpacing().getValue() + 1.0));
        int chatBottom = mc.getWindow().getScaledHeight() - 40;
        int visibleLineCount = hud.getVisibleLineCount();

        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 50);

        float scale = (float) chatScale;
        context.getMatrices().scale(scale, scale, 1.0f);

        int drawn = 0;
        for (int i = scrolledLines; i < scrolledLines + visibleLineCount && i < visibleMessages.size(); i++) {
            ChatHudLine.Visible line = visibleMessages.get(i);
            
            if (line instanceof NickHolder holder) {
                String nick = holder.chatnames$getNick();
                if (nick != null) {
                    PlayerData pd = sc.players.get(nick);
                    if (pd != null) {
                        int y = (int) ((chatBottom - (drawn + 1) * lineHeight) / scale);
                        int startX = (int) (4 / scale);

                        ChatIconRenderer.renderIcons(context, mc, pd, startX, y);
                    }
                }
            }
            drawn++;
        }

        context.getMatrices().pop();
    }
}
