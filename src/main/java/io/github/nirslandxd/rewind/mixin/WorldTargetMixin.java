package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldTargetMixin {
    @Redirect(method = "method_149(DDDD)Lnet/minecraft/entity/player/PlayerEntity;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;method_1347(DDD)D"))
    private double rewind$ignoreSpectator(PlayerEntity player, double x, double y, double z) {
        return LocalModes.mode(player) == GameMode.SPECTATOR ? Double.POSITIVE_INFINITY : player.method_1347(x, y, z);
    }

    @Inject(method = "method_149(DDDD)Lnet/minecraft/entity/player/PlayerEntity;", at = @At("RETURN"), cancellable = true)
    private void rewind$rejectSpectator(double x, double y, double z, double radius, CallbackInfoReturnable<PlayerEntity> cir) {
        if (LocalModes.mode(cir.getReturnValue()) == GameMode.SPECTATOR) cir.setReturnValue(null);
    }
}
