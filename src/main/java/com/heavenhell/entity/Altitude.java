package com.heavenhell.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Techo de vuelo: lo que vuela se queda donde se le puede pegar, por más que lo empujen. */
public final class Altitude {

    private Altitude() {
    }

    /**
     * @param ceiling bloques sobre el suelo (o sobre el objetivo, si está parado más arriba) que puede subir.
     */
    public static void cap(Mob mob, double ceiling) {
        if (mob.level().isClientSide) {
            return;
        }
        Vec3 motion = mob.getDeltaMovement();
        double floor = floorBelow(mob);
        LivingEntity target = mob.getTarget();
        if (target != null && target.onGround() && (Double.isNaN(floor) || target.getY() > floor)) {
            floor = target.getY();
        }
        double up = motion.y;
        if (Double.isNaN(floor)) {
            up = Math.min(up, 0.0D);              // sobre el vacío no sube más
        } else if (mob.getY() > floor + ceiling) {
            up = -Math.min(0.35D, 0.08D + (mob.getY() - floor - ceiling) * 0.05D);
        } else {
            up = Math.min(up, 0.3D);
        }
        if (up != motion.y) {
            mob.setDeltaMovement(motion.x, up, motion.z);
        }
    }

    private static double floorBelow(Mob mob) {
        BlockPos.MutableBlockPos pos = mob.blockPosition().mutable();
        for (int i = 0; i < 48 && pos.getY() >= mob.level().getMinBuildHeight(); i++) {
            if (!mob.level().getBlockState(pos).getCollisionShape(mob.level(), pos).isEmpty()) {
                return pos.getY() + 1.0D;
            }
            pos.move(0, -1, 0);
        }
        return Double.NaN;
    }
}
