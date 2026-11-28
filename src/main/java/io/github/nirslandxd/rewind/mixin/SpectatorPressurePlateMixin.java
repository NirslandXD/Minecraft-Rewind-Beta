package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import java.util.List;
import net.minecraft.class_457;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(class_457.class)
public abstract class SpectatorPressurePlateMixin {
    @Redirect(method = "method_1512(Lnet/minecraft/world/World;III)V",
        at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
    private int rewind$countPlayersAndMobs(List<?> entities) {
        for (Object entity : entities) {
            if (LocalModes.mode((Entity) entity) != GameMode.SPECTATOR) return 1;
        }
        return 0;
    }
}
