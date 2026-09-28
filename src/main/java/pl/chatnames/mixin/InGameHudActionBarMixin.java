package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ActionBarManager;

@Mixin(InGameHud.class)
public class InGameHudActionBarMixin {

    @Inject(method = "setOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void onSetOverlayMessage(Text message, boolean tinted, CallbackInfo ci) {
        if (ActionBarManager.isOurActionbarActive()) {
            String msg = message.getString();
            if (msg.startsWith("Gracz ") && (msg.contains("wysłał wiadomość na chat") || msg.contains("wysłał prośbę o teleportacje"))) {
                return;
            }
            ci.cancel();
        }
    }
}
