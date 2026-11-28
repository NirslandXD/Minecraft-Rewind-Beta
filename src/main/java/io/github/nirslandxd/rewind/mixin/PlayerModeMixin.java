package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerModeMixin {
    @Inject(method = "damage(Lnet/minecraft/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
    private void rewind$damage(Entity source, int amount, CallbackInfoReturnable<Boolean> cir) {
        if (LocalModes.mode((PlayerEntity) (Object) this) != GameMode.SURVIVAL) cir.setReturnValue(false);
    }

    @Inject(method = "dropSelectedItem()V", at = @At("HEAD"), cancellable = true)
    private void rewind$drop(CallbackInfo ci) {
        if (LocalModes.mode((PlayerEntity) (Object) this) == GameMode.SPECTATOR) ci.cancel();
    }

    @Inject(method = "method_520(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void rewind$ignoreContact(Entity entity, CallbackInfo ci) {
        if (LocalModes.mode((PlayerEntity) (Object) this) == GameMode.SPECTATOR) ci.cancel();
    }
}
