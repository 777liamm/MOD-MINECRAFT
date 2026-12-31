package com.heavenhell.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Dónde puede brotar una puerta: siempre apoyada en suelo firme, nunca en el aire. */
final class GatePlacement {

    private static final double[] DISTANCES = {6.0D, 5.0D, 7.0D, 4.0D, 8.0D};

    private GatePlacement() {
    }

    @Nullable
    static Vec3 find(Player player) {
        Level level = player.level();
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        Vec3 side = new Vec3(-look.z, 0.0D, look.x);
        for (double distance : DISTANCES) {
            Vec3 at = player.position().add(look.scale(distance));
            Integer y = floor(level, at, player.getBlockY());
            if (y == null) {
                continue;
            }
            // Los dos pilares también tienen que apoyar, casi a la misma altura.
            Integer left = floor(level, at.add(side.scale(3.0D)), y);
            Integer right = floor(level, at.add(side.scale(-3.0D)), y);
            if (left != null && right != null && Math.abs(left - y) <= 1 && Math.abs(right - y) <= 1) {
                return new Vec3(at.x, y, at.z);
            }
        }
        return null;
    }

    /** Altura del primer piso con lugar libre encima, cerca de {@code from}. */
    @Nullable
    private static Integer floor(Level level, Vec3 at, int from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = from + 3; y >= from - 6; y--) {
            pos.set(at.x, y - 1.0D, at.z);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && clear(level, pos.above()) && clear(level, pos.above(2)) && clear(level, pos.above(3))) {
                return y;
            }
        }
        return null;
    }

    private static boolean clear(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
