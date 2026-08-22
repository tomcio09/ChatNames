package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.chat.IconOverlayStore;
import pl.chatnames.config.ConfigManager;

import java.util.List;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), cancellable = true)
    private void chatnames$onAddMessage(Text message, CallbackInfo ci) {
        if (!ConfigManager.isActiveOnCurrentServer()) return;

        ChatHandler.Result r = ChatHandler.process(message);

        // ZABORTUJ DODAWANIE WIADOMOŚCI JEŚLI GRACZ JEST ZABLOKOWANY
        if (r.cancel) {
            ci.cancel();
            return;
        }

        // Dodawanie ikonek do chatu
        if (r.playerData != null && !r.playerData.items.isEmpty()) {
            List<ItemStack> icons = ChatIconRenderer.buildIcons(r.playerData);
            if (!icons.isEmpty()) {
                StringBuilder pad = new StringBuilder();
                int neededPixels = ChatIconRenderer.totalWidth(icons.size()) + 2;
                int spaces = (neededPixels / 4) + 1;
                for (int i = 0; i < spaces; i++) pad.append(' ');

                Text base = r.modifiedText != null ? r.modifiedText : message;
                MutableText prefixed = Text.literal(pad.toString()).append(base);
                IconOverlayStore.register(prefixed.getString(), icons);
            }
        }
    }
}
