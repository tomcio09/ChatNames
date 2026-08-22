package pl.chatnames.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.chatnames.chat.ChatIconRenderer;

import java.util.List;

/**
 * Renderuje ikony itemów w chacie (nad tekstem, w miejscu spacji dodanych w MessageHandlerMixin).
 * UWAGA: renderowanie zoptymalizowane - nakładamy ikony na początek każdej linii chatu.
 */
@Mixin(ChatHud.class)
public class ChatHudRenderMixin {
    // Render obsługiwany jest poprzez nadpisanie w renderze; robimy uproszczenie:
    // ikony renderowane w HUD callback (zobacz HudRenderer)
}
