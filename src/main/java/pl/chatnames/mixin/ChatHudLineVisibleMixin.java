package org.spongepowered.asm.mixin; // dummy package to prevent warning, real compile uses mixin package

package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.ChatHudLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ChatHudLine.Visible.class)
public class ChatHudLineVisibleMixin implements NickHolder {

    @Unique
    private String chatnames$nick;

    @Override
    public String chatnames$getNick() {
        return chatnames$nick;
    }

    @Override
    public void chatnames$setNick(String nick) {
        this.chatnames$nick = nick;
    }
}
