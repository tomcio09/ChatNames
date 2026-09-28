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
    private void onGameMessage(Text message, boolean overlay, CallbackInfo ci) {
        if (overlay) return;

        TpRequestHandler.handle(message);

        ServerConfig sc = ConfigManager.getInstance().getCurrentServer();
        if (sc == null) return;

        String raw = message.getString();
        ChatFormatParser.ParseResult parsed = ChatFormatParser.parse(raw, sc.chatFormat);
        if (parsed != null && parsed.nick() != null) {
            PlayerData pd = sc.players.get(parsed.nick());
            if (pd != null && pd.blocked) {
                ci.cancel();
            }
        }
    }
}
