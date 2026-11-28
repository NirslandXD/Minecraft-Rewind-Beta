package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobModeMixin {
    @Shadow protected Entity target;

    @Inject(method = "method_910()V", at = @At("HEAD"))
    private void rewind$forgetSpectator(CallbackInfo ci) {
        if (LocalModes.mode(target) == GameMode.SPECTATOR) ((MobEntity) (Object) this).setTarget(null);
    }
}
