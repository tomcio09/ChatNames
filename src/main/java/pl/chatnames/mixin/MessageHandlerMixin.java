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

    @Inject(method = "onGameMessage", at = @At("HEAD"), cancellable = true)
    private void chatnames$onGameMessage(Text message, boolean overlay, CallbackInfo ci) {
        if (overlay) return;

        // TP request - zawsze aktywne
        TpRequestHandler.handle(message);

        // Blokowanie zablokowanych graczy
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        ServerConfig sc = ConfigManager.getCurrentServer();
        if (sc == null) return;

        ChatFormatParser.ParseResult pr = ChatFormatParser.parse(sc.chatFormat, message.getString());
        if (pr == null || pr.nick == null) return;

        PlayerData pd = sc.get(pr.nick);
        if (pd != null && pd.blocked) {
            ci.cancel();
        }
    }
}
