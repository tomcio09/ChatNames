package pl.chatnames.mixin;

import net.minecraft.client.network.message.MessageHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;
import pl.chatnames.chat.ChatFormatParser;

/**
 * Blokuje wiadomości od zablokowanych graczy JESZCZE PRZED trafieniem do ChatHud.
 * NIE wysyła powiadomień (robi to ChatHudMixin/ChatHandler przy dodawaniu do chatu),
 * żeby uniknąć podwójnych powiadomień.
 */
@Mixin(MessageHandler.class)
public class MessageHandlerMixin {

    @Inject(method = "onGameMessage", at = @At("HEAD"), cancellable = true)
    private void chatnames$onGameMessage(Text message, boolean overlay, CallbackInfo ci) {
        if (overlay) return;
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        ServerConfig sc = ConfigManager.getCurrentServer();
        if (sc == null) return;

        ChatFormatParser.ParseResult pr = ChatFormatParser.parse(sc.chatFormat, message.getString());
        if (pr == null || pr.nick == null) return;

        PlayerData pd = sc.get(pr.nick);
        if (pd != null && pd.blocked) {
            // Cichutko blokujemy - powiadomienie (jeśli notify=true) wyśle ChatHandler
            // przy próbie dodania do chatu przez inne ścieżki. Tutaj tylko blokujemy.
            if (pd.notify) {
                ChatHandler.process(message); // wyśle notyfikację i tak zostanie cancel
            }
            ci.cancel();
        }
    }
}
