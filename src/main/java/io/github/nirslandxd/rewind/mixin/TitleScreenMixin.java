package io.github.nirslandxd.rewind.mixin;

import net.minecraft.client.gui.screen.TitleScreen;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
    @Unique private boolean rewind$reportedFrame;

    @Inject(method = "render(IIF)V", at = @At("RETURN"))
    private void rewind$reportFrame(int mouseX, int mouseY, float tickDelta, CallbackInfo callback) {
        if (Boolean.getBoolean("rewind.smoke") && !rewind$reportedFrame) {
            rewind$reportedFrame = true;
            GL11.glFinish();
            System.out.println("REWIND_TITLE_FRAME renderer=" + GL11.glGetString(GL11.GL_RENDERER));
        }
    }
}
