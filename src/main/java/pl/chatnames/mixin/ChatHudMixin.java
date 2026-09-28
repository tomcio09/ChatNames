package pl.chatnames.mixin;

import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.gui.hud.ChatHud;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.TextRecolorer;
import pl.chatnames.chat.TpRequestHandler;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {

    @Inject(
            method = "addMessage(Lnet/minecraft/text/Text;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void chatnames$onAddMessage(Text message, CallbackInfo ci) {
        /*
         * TP request sprawdzamy również tutaj, ponieważ na Anarchia.gg
         * pojawia się jako zwykła wiadomość na chacie.
         *
         * TpRequestHandler ma zabezpieczenie przed podwójnym wykryciem.
         */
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
    private Text chatnames$recolorMessage(Text message) {
        ChatHandler.Result result = ChatHandler.handle(message);

        if (result == null || result.cancel() || result.recolor() == null) {
            return message;
        }

        return TextRecolorer.recolor(
                message,
                result.nick(),
                result.recolor()
        );
    }
}
