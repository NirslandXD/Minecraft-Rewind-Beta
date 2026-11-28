package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.client.InteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InteractionManager.class)
public abstract class InteractionModeMixin {
    @Inject(method = "method_1712(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;Lnet/minecraft/item/ItemStack;)Z",
        at = @At("HEAD"), cancellable = true)
    private void rewind$use(PlayerEntity player, World world, ItemStack held, CallbackInfoReturnable<Boolean> cir) {
        if (LocalModes.mode(player) == GameMode.CREATIVE) {
            int count = held.count;
            int damage = held.getDamage();
            ItemStack result = held.method_698(world, player);
            boolean changed = result != held || held.count != count || held.getDamage() != damage;
            held.count = count;
            held.setDamage(damage);
            cir.setReturnValue(changed);
        }
    }

    @Redirect(method = "method_1713(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;Lnet/minecraft/item/ItemStack;IIII)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;method_701(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;IIII)Z"))
    private boolean rewind$place(ItemStack held, PlayerEntity player, World world, int x, int y, int z, int side) {
        if (LocalModes.mode(player) != GameMode.CREATIVE) return held.method_701(player, world, x, y, z, side);
        int count = held.count;
        int damage = held.getDamage();
        try {
            return held.method_701(player, world, x, y, z, side);
        } finally {
            held.count = count;
            held.setDamage(damage);
        }
    }
}
