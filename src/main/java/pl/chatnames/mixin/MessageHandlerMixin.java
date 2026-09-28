package pl.chatnames.mixin;

import net.minecraft.client.network.message.MessageHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatFormatParser;
import pl.chatnames.chat.TpRequestHandler;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

@Mixin(MessageHandler.class)
public class MessageHandlerMixin {

    @Inject(
            method = "onGameMessage",
            at = @At("HEAD"),
            cancellable = true
    )
    private void chatnames$onGameMessage(Text message, boolean overlay, CallbackInfo ci) {
        /*
         * Sprawdzamy KAŻDĄ game message.
         *
         * Nie robimy tutaj:
         *
         * if (overlay) return;
         *
         * ponieważ serwer może wysłać informację TP jako overlay/actionbar.
         */
        TpRequestHandler.handle(message);

        /*
         * Overlay nie jest normalną wiadomością czatu,
         * więc po detekcji TP nie próbujemy go blokować
         * przez system BLOCKED.
         */
        if (overlay) {
            return;
        }

        ServerConfig sc = ConfigManager.getInstance().getCurrentServer();
        if (sc == null || !sc.enabled) {
            return;
        }

        String raw = message.getString();

        ChatFormatParser.ParseResult parsed =
                ChatFormatParser.parse(raw, sc.chatFormat);

        if (parsed == null || parsed.nick() == null) {
            return;
        }

        PlayerData pd = sc.players.get(parsed.nick());

        if (pd != null && pd.blocked) {
            ci.cancel();
        }
    }
}
