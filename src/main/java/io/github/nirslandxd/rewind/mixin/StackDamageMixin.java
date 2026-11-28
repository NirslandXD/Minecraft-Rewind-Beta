package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public abstract class StackDamageMixin {
    @Inject(method = "damage(ILnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void rewind$durability(int amount, Entity entity, CallbackInfo ci) {
        if (LocalModes.mode(entity) != GameMode.SURVIVAL) ci.cancel();
    }
}
