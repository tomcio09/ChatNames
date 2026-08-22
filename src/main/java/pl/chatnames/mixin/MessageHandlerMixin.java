package pl.chatnames.mixin;

import net.minecraft.client.network.message.MessageHandler;
import net.minecraft.network.message.MessageType;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;

/**
 * Anulowanie i modyfikacja wiadomości chat (server-sent).
 */
@Mixin(MessageHandler.class)
public class MessageHandlerMixin {

    @Inject(method = "onProfilelessMessage", at = @At("HEAD"), cancellable = true)
    private void chatnames$onProfileless(MessageType.Parameters params, Text content, CallbackInfo ci) {
        ChatHandler.Result r = ChatHandler.process(content);
        if (r.cancel) {
            ci.cancel();
        }
    }

    @Inject(method = "onGameMessage", at = @At("HEAD"), cancellable = true)
    private void chatnames$onGame(Text message, boolean overlay, CallbackInfo ci) {
        if (overlay) return;
        ChatHandler.Result r = ChatHandler.process(message);
        if (r.cancel) {
            ci.cancel();
        }
    }
}
