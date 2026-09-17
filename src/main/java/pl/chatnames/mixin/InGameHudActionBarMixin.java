package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ActionBarManager;

/**
 * Blokuje serwerowe actionbary przez X sekund, gdy wyświetlamy naszą wiadomość.
 */
@Mixin(InGameHud.class)
public class InGameHudActionBarMixin {

    @Inject(method = "setOverlayMessage(Lnet/minecraft/text/Text;Z)V", at = @At("HEAD"), cancellable = true)
    private void chatnames$blockServerActionbar(Text message, boolean tinted, CallbackInfo ci) {
        if (!ActionBarManager.isOurActionbarActive()) return;
        
        // Sprawdź czy to nie jest NASZ własny actionbar
        String text = message.getString();
        if (text.startsWith("Gracz ") && 
            (text.contains("wysłał wiadomość na chat") || text.contains("wysłał prośbę o teleportacje"))) {
            return; // Nasz - przepuszczamy
        }
        
        // Blokuj serwerowy
        ci.cancel();
    }
}
