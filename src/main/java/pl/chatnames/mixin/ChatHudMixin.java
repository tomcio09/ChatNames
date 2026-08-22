package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.item.ItemStack;
import net.minecraft.network.message.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.chatnames.chat.ChatHandler;
import pl.chatnames.chat.ChatIconRenderer;
import pl.chatnames.config.ConfigManager;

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
                int neededPixels = ChatIconRenderer.totalWidth(icons.size()) + 2;
                int spaces = (neededPixels / 4) + 1;
                for (int i = 0; i < spaces; i++) pad.append(' ');

                MutableText prefixed = Text.literal(pad.toString()).append(base);
                IconOverlayStore.register(prefixed.getString(), icons);
                return prefixed;
            }
        }

        return base;
    }
}
