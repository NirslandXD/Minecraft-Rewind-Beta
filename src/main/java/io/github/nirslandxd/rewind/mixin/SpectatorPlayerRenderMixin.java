package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class SpectatorPlayerRenderMixin {
    @Inject(method = "render(Lnet/minecraft/entity/player/PlayerEntity;DDDFF)V", at = @At("HEAD"), cancellable = true)
    private void rewind$hidePlayer(PlayerEntity player, double x, double y, double z,
        float yaw, float delta, CallbackInfo ci) {
        if (LocalModes.mode(player) == GameMode.SPECTATOR) ci.cancel();
    }
}
