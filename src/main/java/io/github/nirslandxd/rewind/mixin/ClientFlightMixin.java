package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.FlightControls;
import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalModes;
import net.minecraft.class_41;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientFlightMixin extends PlayerEntity implements FlightControls {
    @Shadow public class_41 field_161;
    @Shadow protected Minecraft minecraft;
    @Unique private boolean rewind$flying;
    @Unique private boolean rewind$jumpHeld;
    @Unique private int rewind$jumpWindow;
    @Unique private double rewind$speed = 0.25;
    @Unique private LivingEntity rewind$target;
    @Unique private boolean rewind$oldThirdPerson;

    protected ClientFlightMixin(World world) {
        super(world);
    }

    @Inject(method = "method_910()V", at = @At("RETURN"))
    private void rewind$input(CallbackInfo ci) {
        GameMode mode = LocalModes.mode(world);
        if (mode == GameMode.SURVIVAL && !rewind$flying && rewind$target == null) return;
        boolean spectator = mode == GameMode.SPECTATOR;
        field_1642 = spectator;
        boolean jump = field_161.field_2535;
        if (rewind$jumpWindow > 0) rewind$jumpWindow--;
        if (jump && !rewind$jumpHeld && mode == GameMode.CREATIVE) {
            if (rewind$jumpWindow > 0) {
                rewind$flying = !rewind$flying;
                velocityY = 0;
                rewind$jumpWindow = 0;
            } else {
                rewind$jumpWindow = 7;
            }
        }
        rewind$jumpHeld = jump;
        if (mode != GameMode.CREATIVE) {
            rewind$flying = false;
            rewind$jumpWindow = 0;
        }
        if (rewind$target != null && (!spectator || field_161.field_2536
            || !rewind$target.isAlive() || rewind$target.world != world)) {
            rewind$spectate(null);
        }
        if (spectator || rewind$flying) jumping = false;
    }

    @Inject(method = "move(DDD)V", at = @At("HEAD"), cancellable = true)
    private void rewind$fly(double dx, double dy, double dz, CallbackInfo ci) {
        boolean spectator = LocalModes.mode(world) == GameMode.SPECTATOR;
        if (!spectator && !(rewind$flying && LocalModes.mode(world) == GameMode.CREATIVE)) return;
        field_1642 = spectator;
        field_1636 = 0;
        fire = 0;
        if (rewind$target != null) {
            method_1340(rewind$target.x, rewind$target.y, rewind$target.z);
        } else {
            double strafe = field_161.field_2532;
            double forward = field_161.field_2533;
            if (field_161.field_2536) {
                strafe /= 0.3;
                forward /= 0.3;
            }
            double speed = (spectator ? rewind$speed : 0.25) / Math.max(1, Math.hypot(strafe, forward));
            double angle = Math.toRadians(yaw);
            double up = (field_161.field_2535 ? 1 : 0) - (field_161.field_2536 ? 1 : 0);
            super.move((strafe * Math.cos(angle) - forward * Math.sin(angle)) * speed,
                up * speed, (forward * Math.cos(angle) + strafe * Math.sin(angle)) * speed);
        }
        velocityX = velocityY = velocityZ = 0;
        ci.cancel();
    }

    @Inject(method = "method_1372(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void rewind$pushOut(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (LocalModes.mode(world) == GameMode.SPECTATOR) cir.setReturnValue(false);
    }

    @Override
    public void rewind$changeSpeed(int direction) {
        rewind$speed = Math.max(0.05, Math.min(1.0, rewind$speed + 0.05 * direction));
    }

    @Override
    public void rewind$spectate(LivingEntity target) {
        if (target == null) {
            if (rewind$target != null) {
                minecraft.field_2807 = (ClientPlayerEntity) (Object) this;
                minecraft.options.thirdPerson = rewind$oldThirdPerson;
            }
        } else {
            if (rewind$target == null) rewind$oldThirdPerson = minecraft.options.thirdPerson;
            minecraft.field_2807 = target;
            minecraft.options.thirdPerson = false;
        }
        rewind$target = target;
    }
}
