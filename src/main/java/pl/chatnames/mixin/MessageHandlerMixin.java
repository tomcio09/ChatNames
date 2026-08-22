package pl.chatnames.mixin;

import net.minecraft.client.network.message.MessageHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;

/**
 * Anulowanie wiadomości chat od zablokowanych graczy.
 */
@Mixin(MessageHandler.class)
public class MessageHandlerMixin {

    @Inject(method = "onGameMessage", at = @At("HEAD"), cancellable = true)
    private void chatnames$onGameMessage(Text message, boolean overlay, CallbackInfo ci) {
        if (overlay) return;
        ChatHandler.Result r = ChatHandler.process(message);
        if (r.cancel) {
            ci.cancel();
        }
    }
}
