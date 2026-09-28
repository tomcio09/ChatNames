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
            String cleanMsg = msg.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
            
            if (cleanMsg.toLowerCase().contains("gracz") && 
                (cleanMsg.toLowerCase().contains("wysłał wiadomość") || 
                 cleanMsg.toLowerCase().contains("wyslal") && 
                 (cleanMsg.toLowerCase().contains("prosbe") || cleanMsg.toLowerCase().contains("prośbę")))) {
                return;
            }
            ci.cancel();
        }
    }
}
