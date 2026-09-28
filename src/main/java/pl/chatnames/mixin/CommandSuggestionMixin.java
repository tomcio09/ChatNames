package pl.chatnames.mixin;

import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.CommandSuggestionsS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.ChatNamesClient;

import java.util.ArrayList;
import java.util.List;

@Mixin(ClientPlayNetworkHandler.class)
public class CommandSuggestionMixin {

    @Inject(method = "onCommandSuggestions", at = @At("HEAD"))
    private void onCommandSuggestions(CommandSuggestionsS2CPacket packet, CallbackInfo ci) {
        List<String> names = new ArrayList<>();
        packet.getSuggestions().getList().forEach(s -> names.add(s.getText()));
        ChatNamesClient.SECTOR_SCANNER.onSuggestionsReceived(packet.id(), names);
    }
}
