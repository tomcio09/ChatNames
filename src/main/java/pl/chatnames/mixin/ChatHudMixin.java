package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.IconOverlayStore;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    /**
     * Przechwytuje dodawanie wiadomości. NIE modyfikujemy tekstu -
     * zachowujemy oryginał żeby ClickEvent/HoverEvent serwera dalej działały
     * (np. klik = teleport, hover = statystyki gracza).
     * Ikony i procent miecza renderujemy jako overlay w ChatIconOverlay.
     */
    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void chatnames$onAddMessage(Text message, CallbackInfo ci) {
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        ChatHandler.Result r = ChatHandler.process(message);

        // Zablokowany gracz = anulujemy pokazanie wiadomości
        if (r.cancel) {
            ci.cancel();
            return;
        }

        // Zapisujemy metadane wiadomości (ikony + procent miecza) do overlay-a.
        // Kluczem jest zawartość tekstu wiadomości (bez kolorów).
        if (r.playerData != null && r.nick != null) {
            PlayerData pd = r.playerData;
            boolean hasIcons = !pd.items.isEmpty();
            boolean hasSwordDmg = pd.swordDamagePercent != null;

            if (hasIcons || hasSwordDmg) {
                String key = stripColors(message.getString());
                IconOverlayStore.register(key, pd);
            }
        }
    }

    private static String stripColors(String s) {
        if (s == null) return "";
        return s.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }
}
