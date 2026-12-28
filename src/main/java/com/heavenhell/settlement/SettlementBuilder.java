package com.heavenhell.settlement;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.entity.mob.VisitorEntity;
import com.heavenhell.faction.Faction;
import com.heavenhell.visit.VisitorSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Levanta un asentamiento: nivela el terreno, coloca la plantilla, pone cimientos e instala a su gente. */
public final class SettlementBuilder {

    private SettlementBuilder() {
    }

    public static Optional<StructureTemplate> template(ServerLevel level, SettlementType type) {
        return level.getStructureManager().get(new ResourceLocation(HeavenHellMod.MODID, type.template));
    }

    /** Altura del piso: la mediana del terreno bajo la planta, nunca por debajo del mar. */
    public static int groundLevel(ServerLevel level, int cx, int cz, Vec3i size) {
        int rx = size.getX() / 2;
        int rz = size.getZ() / 2;
        int[] heights = new int[81];
        int n = 0;
        for (int i = -4; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                int x = cx + i * rx / 4;
                int z = cz + j * rz / 4;
                heights[n++] = level.getChunk(x >> 4, z >> 4)
                        .getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);
            }
        }
        Arrays.sort(heights);
        int y = heights[n / 2];
        return Math.max(level.getSeaLevel(), Math.min(y, level.getMaxBuildHeight() - size.getY() - 8));
    }

    /** Construye con el piso en {@code center.getY()}. Devuelve false si falta la plantilla. */
    public static boolean build(ServerLevel level, SettlementType type, BlockPos center) {
        Optional<StructureTemplate> found = template(level, type);
        if (found.isEmpty()) {
            return false;
        }
        StructureTemplate template = found.get();
        Vec3i size = template.getSize();
        BlockPos origin = center.offset(type.x0, 0, type.z0);
        clear(level, center, origin, size);
        template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, 2);
        foundations(level, type, origin, size);

        int epoch = VisitorSavedData.get(level.getServer()).epoch();
        AABB area = new AABB(origin, origin.offset(size)).inflate(2.0D);
        for (VisitorEntity resident : level.getEntitiesOfClass(VisitorEntity.class, area)) {
            if (resident.kind().isResident()) {
                resident.settle(resident.blockPosition(), epoch);
                VisitorSavedData.get(level.getServer()).setHome(resident.kind(), resident.blockPosition());
            }
        }
        return true;
    }

    /** Despeja una planta redondeada por encima del piso: árboles, lomas y agua. */
    private static void clear(ServerLevel level, BlockPos center, BlockPos origin, Vec3i size) {
        double rx = size.getX() / 2.0D + 2.0D;
        double rz = size.getZ() / 2.0D + 2.0D;
        double mx = origin.getX() + size.getX() / 2.0D;
        double mz = origin.getZ() + size.getZ() / 2.0D;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = (int) (mx - rx); x <= mx + rx; x++) {
            for (int z = (int) (mz - rz); z <= mz + rz; z++) {
                double dx = (x - mx) / rx;
                double dz = (z - mz) / rz;
                if (dx * dx + dz * dz > 1.15D) {
                    continue;
                }
                int top = Math.max(center.getY() + size.getY(),
                        level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15) + 1);
                for (int y = center.getY() + 1; y <= top; y++) {
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, air, 2 | 16);
                    }
                }
            }
        }
    }

    /** Rellena por debajo de cada bloque del piso hasta tocar terreno firme. */
    private static void foundations(ServerLevel level, SettlementType type, BlockPos origin, Vec3i size) {
        BlockState fill = type.faction == Faction.LIGHT
                ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<BlockPos> floor = new ArrayList<>();
        for (int x = 0; x < size.getX(); x++) {
            for (int z = 0; z < size.getZ(); z++) {
                if (!level.getBlockState(pos.setWithOffset(origin, x, 0, z)).isAir()) {
                    floor.add(pos.immutable());
                }
            }
        }
        for (BlockPos top : floor) {
            for (int down = 1; down <= 40 && top.getY() - down > level.getMinBuildHeight(); down++) {
                pos.setWithOffset(top, 0, -down, 0);
                BlockState there = level.getBlockState(pos);
                if (there.isSolidRender(level, pos) && !there.is(BlockTags.LOGS)) {
                    break;
                }
                level.setBlock(pos, fill, 2);
            }
        }
    }
}
