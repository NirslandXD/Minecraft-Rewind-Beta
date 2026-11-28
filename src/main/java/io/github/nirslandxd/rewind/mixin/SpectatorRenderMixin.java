package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.class_555;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_555.class)
public abstract class SpectatorRenderMixin {
    @Shadow private Minecraft field_2349;

    @Inject(method = "method_1845(FI)V", at = @At("HEAD"), cancellable = true)
    private void rewind$hideHand(float delta, int eye, CallbackInfo ci) {
        if (LocalModes.mode(field_2349.player) == GameMode.SPECTATOR) ci.cancel();
    }
}
