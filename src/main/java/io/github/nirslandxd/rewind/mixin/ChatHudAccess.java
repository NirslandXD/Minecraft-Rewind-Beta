package io.github.nirslandxd.rewind.mixin;

import java.util.List;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(InGameHud.class)
public interface ChatHudAccess {
    @Accessor("messages")
    List<ChatHudLine> rewind$getMessages();
}
