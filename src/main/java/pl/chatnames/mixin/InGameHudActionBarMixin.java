package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ActionBarManager;
import pl.chatnames.chat.TpRequestHandler;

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
        if (message == null) {
            return;
        }

        /*
         * To jest drugi punkt detekcji.
         *
         * Jeżeli Anarchia wysyła prośbę bezpośrednio jako actionbar,
         * wykryjemy ją tutaj nawet wtedy, gdy nie przejdzie ścieżką
         * MessageHandler.onGameMessage.
         *
         * Handler posiada debounce, więc nie będzie 2x dźwięku.
         */
        boolean teleportRequest = TpRequestHandler.handle(message);

        String text = message.getString();

        /*
         * Naszego własnego actionbara nie możemy anulować.
         */
        boolean ourMessage =
                text.contains("wysłał wiadomość na chat")
                || text.contains("wysłał prośbę o teleportacje");

        if (ourMessage) {
            return;
        }

        /*
         * Jeżeli właśnie przyszła serwerowa informacja TP, handler
         * ustawił już nasz actionbar. Serwerowego nie potrzebujemy.
         */
        if (teleportRequest) {
            ci.cancel();
            return;
        }

        /*
         * Gdy nasz actionbar jest aktywny, inne serwerowe actionbary
         * są blokowane przez cały czas jego wyświetlania.
         */
        if (ActionBarManager.isOurActionbarActive()) {
            ci.cancel();
        }
    }
}
