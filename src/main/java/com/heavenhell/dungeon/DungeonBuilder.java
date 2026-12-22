package com.heavenhell.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Construye una mazmorra de grieta por código: vestíbulo, dos salas de oleadas y la cámara del jefe,
 * unidas por pasillos. Las dos salidas con rejas se abren cuando la sala queda limpia.
 * No usa faroles ni antorchas: el Heraldo los apaga (rompe) con su pulso.
 */
public final class DungeonBuilder {

    /** Altura a la que se camina. */
    public static final int FLOOR = 64;

    /** Sala: interior en coordenadas relativas al origen de la instancia. */
    public record Room(int halfWidth, int z0, int z1, int height) {
    }

    public static final Room HALL = new Room(6, 0, 14, 7);
    public static final Room FIRST = new Room(11, 20, 42, 9);
    public static final Room SECOND = new Room(11, 50, 72, 9);
    public static final Room ARENA = new Room(17, 80, 114, 14);

    public static final int FIRST_GATE_Z = 46;
    public static final int SECOND_GATE_Z = 76;

    private record Theme(BlockState floor, BlockState wall, BlockState wallAlt, BlockState pillar,
                         BlockState accent, BlockState light, BlockState ceiling) {
    }

    /** Morada oscura: la recorren los que sirven a la Luz. */
    private static Theme dark() {
        return new Theme(Blocks.DEEPSLATE_TILES.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.POLISHED_BASALT.defaultBlockState(),
                Blocks.RED_NETHER_BRICKS.defaultBlockState(),
                Blocks.CRYING_OBSIDIAN.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState());
    }

    /** Santuario celestial: lo recorren los que sirven a la Oscuridad. */
    private static Theme holy() {
        return new Theme(Blocks.SMOOTH_QUARTZ.defaultBlockState(),
                Blocks.QUARTZ_BRICKS.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState(),
                Blocks.QUARTZ_PILLAR.defaultBlockState(),
                Blocks.GOLD_BLOCK.defaultBlockState(),
                Blocks.SEA_LANTERN.defaultBlockState(),
                Blocks.SMOOTH_QUARTZ.defaultBlockState());
    }

    private DungeonBuilder() {
    }

    public static void build(ServerLevel level, BlockPos origin, boolean darkTheme) {
        Theme t = darkTheme ? dark() : holy();
        RandomSource random = RandomSource.create(origin.asLong());

        for (Room room : new Room[]{HALL, FIRST, SECOND, ARENA}) {
            shell(level, origin, t, random, room);
            decorate(level, origin, t, room);
        }
        corridor(level, origin, t, HALL.z1() + 1, FIRST.z0() - 1);
        corridor(level, origin, t, FIRST.z1() + 1, SECOND.z0() - 1);
        corridor(level, origin, t, SECOND.z1() + 1, ARENA.z0() - 1);
        gate(level, origin, FIRST_GATE_Z);
        gate(level, origin, SECOND_GATE_Z);
    }

    public static void openGate(ServerLevel level, BlockPos origin, int z) {
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 4; y++) {
                set(level, origin, x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void shell(ServerLevel level, BlockPos origin, Theme t, RandomSource random, Room r) {
        int hw = r.halfWidth() + 1;
        for (int x = -hw; x <= hw; x++) {
            for (int z = r.z0() - 1; z <= r.z1() + 1; z++) {
                set(level, origin, x, -1, z, t.floor());
                set(level, origin, x, r.height(), z, t.ceiling());
                if (Math.abs(x) == hw || z == r.z0() - 1 || z == r.z1() + 1) {
                    for (int y = 0; y < r.height(); y++) {
                        BlockState wall = random.nextInt(6) == 0 ? t.wallAlt() : t.wall();
                        // Una moldura de acento a media altura.
                        set(level, origin, x, y, z, y == r.height() / 2 ? t.accent() : wall);
                    }
                }
            }
        }
    }

    private static void decorate(ServerLevel level, BlockPos origin, Theme t, Room r) {
        int inner = r.halfWidth() - 2;
        int mid = (r.z0() + r.z1()) / 2;

        // Marco en el suelo con luces.
        for (int x = -inner; x <= inner; x++) {
            set(level, origin, x, -1, r.z0() + 2, x % 4 == 0 ? t.light() : t.accent());
            set(level, origin, x, -1, r.z1() - 2, x % 4 == 0 ? t.light() : t.accent());
        }
        for (int z = r.z0() + 2; z <= r.z1() - 2; z++) {
            BlockState b = (z - r.z0()) % 4 == 2 ? t.light() : t.accent();
            set(level, origin, -inner, -1, z, b);
            set(level, origin, inner, -1, z, b);
        }
        // Sigilo central: dos rombos.
        int radius = r == ARENA ? 9 : 4;
        for (int x = -radius; x <= radius; x++) {
            int dz = radius - Math.abs(x);
            set(level, origin, x, -1, mid + dz, t.accent());
            set(level, origin, x, -1, mid - dz, t.accent());
        }
        set(level, origin, 0, -1, mid, t.light());

        // Columnas a los costados, con un capitel de luz.
        int px = r.halfWidth() - 1;
        for (int z = r.z0() + 3; z <= r.z1() - 3; z += 6) {
            for (int side : new int[]{-px, px}) {
                for (int y = 0; y < r.height(); y++) {
                    set(level, origin, side, y, z, y == 3 || y == r.height() - 3 ? t.light() : t.pillar());
                }
            }
        }
        // Luces del techo.
        for (int x = -r.halfWidth() + 3; x <= r.halfWidth() - 3; x += 6) {
            for (int z = r.z0() + 3; z <= r.z1() - 3; z += 6) {
                set(level, origin, x, r.height(), z, t.light());
            }
        }
    }

    private static void corridor(ServerLevel level, BlockPos origin, Theme t, int z0, int z1) {
        for (int z = z0; z <= z1; z++) {
            for (int x = -3; x <= 3; x++) {
                set(level, origin, x, -1, z, x == 0 ? t.accent() : t.floor());
                set(level, origin, x, 5, z, t.ceiling());
                for (int y = 0; y <= 4; y++) {
                    set(level, origin, x, y, z, Math.abs(x) == 3 ? t.wall() : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static void gate(ServerLevel level, BlockPos origin, int z) {
        List<BlockPos> bars = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y <= 4; y++) {
                set(level, origin, x, y, z, Blocks.IRON_BARS.defaultBlockState());
                bars.add(origin.offset(x, FLOOR + y, z));
            }
        }
        // Las rejas calculan su forma cuando ya están todas puestas.
        for (BlockPos pos : bars) {
            level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), 2);
        }
    }

    private static void set(ServerLevel level, BlockPos origin, int x, int y, int z, BlockState state) {
        level.setBlock(origin.offset(x, FLOOR + y, z), state, 2);
    }
}
