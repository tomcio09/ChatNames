package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.IconOverlayStore;
import pl.chatnames.chat.TextRecolorer;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    /**
     * Przechwytuje dodawanie wiadomości do chatu.
     * - Blokuje wiadomości od zablokowanych graczy.
     * - Modyfikuje ARGUMENT (Text message) aby zmienić kolor wiadomości,
     *   zachowując oryginalną strukturę drzewa Text (ClickEvent/HoverEvent działają).
     * - Rejestruje metadane do renderowania ikon/procentu miecza.
     */
    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void chatnames$onAddMessage(Text message, CallbackInfo ci) {
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        ChatHandler.Result r = ChatHandler.process(message);

        if (r.cancel) {
            ci.cancel();
            return;
        }

        // Rejestracja ikon (klucz to plaintext oryginalnego tekstu)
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

    /**
     * Modyfikuje argument 'message' PRZED wykonaniem addMessage.
     * Zmienia kolor tekstu wiadomości po separatorze, zachowując ClickEvent/HoverEvent.
     */
    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), argsOnly = true)
    private Text chatnames$modifyMessage(Text message) {
        if (!ConfigManager.isActiveOnCurrentServer()) return message;

        ChatHandler.Result r = ChatHandler.process(message);
        if (r.recolor != null) {
            Text modified = TextRecolorer.recolorMessagePart(message, r.recolor);
            // Rejestrujemy też pod zmodyfikowanym kluczem (dla overlay)
            if (r.playerData != null && (!r.playerData.items.isEmpty() || r.playerData.swordDamagePercent != null)) {
                IconOverlayStore.register(stripColors(modified.getString()), r.playerData);
            }
            return modified;
        }
        return message;
    }

    private static String stripColors(String s) {
        if (s == null) return "";
        return s.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }
}
