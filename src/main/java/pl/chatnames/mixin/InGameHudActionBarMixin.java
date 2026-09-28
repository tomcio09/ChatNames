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

    @Inject(
            method = "setOverlayMessage",
            at = @At("HEAD"),
            cancellable = true
    )
    private void chatnames$setOverlayMessage(
            Text message,
            boolean tinted,
            CallbackInfo ci
    ) {
        /*
         * To wywołanie pochodzi bezpośrednio z ActionBarManager.
         * Nigdy go nie blokujemy.
         */
        if (ActionBarManager.isSettingOurActionbar()) {
            return;
        }

        /*
         * Jeśli ChatNames aktualnie pokazuje własny actionbar,
         * blokujemy actionbary przychodzące z serwera.
         *
         * Dzięki temu serwer nie nadpisze naszego powiadomienia
         * przez kilka sekund.
         */
        if (ActionBarManager.isOurActionbarActive()) {
            ci.cancel();
        }
    }
}
