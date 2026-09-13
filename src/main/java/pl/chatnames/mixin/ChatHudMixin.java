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

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void chatnames$onAddMessage(Text message, CallbackInfo ci) {
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        ChatHandler.Result r = ChatHandler.process(message);

        if (r.cancel) {
            ci.cancel();
            return;
        }

        // Rejestrujemy PlayerData ZAWSZE jeśli gracz jest znany (dla kolorowania i ikon)
        if (r.playerData != null && r.nick != null) {
            PlayerData pd = r.playerData;
            // Rejestrujemy jeśli ma cokolwiek: itemy, notify, dmg%
            if (!pd.items.isEmpty() || pd.notify || pd.swordDamagePercent != null) {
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
