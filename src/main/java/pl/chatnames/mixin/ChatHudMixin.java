package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.item.ItemStack;
import net.minecraft.network.message.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

import java.util.List;

/**
 * Modyfikuje wiadomości chat przed dodaniem: recolor + doklejanie ikon.
 */
@Mixin(ChatHud.class)
public class ChatHudMixin {

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;ILnet/minecraft/network/message/MessageIndicator;Z)V",
            at = @At("HEAD"), argsOnly = true, index = 1)
    private Text chatnames$modifyText(Text original) {
        if (!ConfigManager.isActiveOnCurrentServer()) return original;

        ChatHandler.Result r = ChatHandler.process(original);
        Text base = r.modifiedText != null ? r.modifiedText : original;

        // Dodaj placeholdery na ikony
        if (r.playerData != null && !r.playerData.items.isEmpty()) {
            List<ItemStack> icons = ChatIconRenderer.buildIcons(r.playerData);
            if (!icons.isEmpty()) {
                StringBuilder pad = new StringBuilder();
                // "  " szerokość ~6px, ikona ~9px, więc dodajemy proporcjonalnie
                int neededPixels = ChatIconRenderer.totalWidth(icons.size()) + 2;
                int spaces = (neededPixels / 4) + 1;
                for (int i = 0; i < spaces; i++) pad.append(' ');

                // Zapamiętaj że ta wiadomość ma ikony poprzez marker w stylu
                MutableText prefixed = Text.literal(pad.toString())
                        .append(base);
                // Dołącz meta info do IconOverlay
                IconOverlayStore.register(prefixed.getString(), icons);
                return prefixed;
            }
        }

        return base;
    }
}
