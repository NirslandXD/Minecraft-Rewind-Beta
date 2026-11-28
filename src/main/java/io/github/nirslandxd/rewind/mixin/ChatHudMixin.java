package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.RewindChatScreen;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
public abstract class ChatHudMixin {
    @Shadow private Minecraft minecraft;

    @Redirect(method = "render(FZII)V", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
    private int rewind$hideDuplicateChat(List<?> lines) {
        return minecraft.currentScreen instanceof RewindChatScreen ? 0 : lines.size();
    }

    @ModifyConstant(method = "addChatMessage(Ljava/lang/String;)V", constant = @Constant(intValue = 50))
    private int rewind$keepHistory(int previousLimit) {
        return 500;
    }
}
