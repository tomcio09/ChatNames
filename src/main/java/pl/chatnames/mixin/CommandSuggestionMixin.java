package pl.chatnames.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.CommandSuggestionsS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.ChatNamesClient;

/**
 * Przechwytuje odpowiedzi serwera z auto-completions komend.
 * Używane przez SectorScanner do wykrywania graczy w sektorze.
 */
@Mixin(ClientPlayNetworkHandler.class)
public class CommandSuggestionMixin {

    @Inject(method = "onCommandSuggestions", at = @At("HEAD"))
    private void chatnames$onCommandSuggestions(CommandSuggestionsS2CPacket packet, CallbackInfo ci) {
        try {
            if (ChatNamesClient.sectorScanner != null) {
                ChatNamesClient.sectorScanner.onSuggestionsReceived(
                        packet.id(),
                        packet.getSuggestions()
                );
            }
        } catch (Throwable ignored) {}
    }
}
