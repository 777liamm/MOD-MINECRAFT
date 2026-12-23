package com.heavenhell.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Levanta una mazmorra de grieta. Primero "excava" el espacio hueco uniendo cavernas, rotondas y pasadizos;
 * después envuelve ese hueco con suelo, muros y techo, y por último pone columnas, escalones, braseros,
 * cadenas, rejas y sellos. Así las salas pueden tener cualquier forma.
 */
public final class DungeonBuilder {

    /** Altura del mundo que corresponde a la entrada. */
    public static final int FLOOR = 80;
    /** Fondo del abismo: por debajo de esto no hay nada. */
    private static final int ABYSS = -26;

    private record Theme(BlockState floor, BlockState floorAlt, BlockState wall, BlockState wallAlt, BlockState wallWorn,
                         BlockState pillar, BlockState accent, BlockState light, BlockState ceiling,
                         BlockState step, BlockState seal, BlockState sealLit, BlockState bridge) {
    }

    /** Morada oscura: la recorren los que sirven a la Luz. */
    private static Theme dark() {
        return new Theme(Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState(), Blocks.POLISHED_BASALT.defaultBlockState(),
                Blocks.RED_NETHER_BRICKS.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState(),
                Blocks.DEEPSLATE.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState(),
                Blocks.OBSIDIAN.defaultBlockState(), Blocks.SHROOMLIGHT.defaultBlockState(),
                Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
    }

    /** Santuario celestial: lo recorren los que sirven a la Oscuridad. */
    private static Theme holy() {
        return new Theme(Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.POLISHED_DIORITE.defaultBlockState(),
                Blocks.QUARTZ_BRICKS.defaultBlockState(), Blocks.CALCITE.defaultBlockState(),
                Blocks.DIORITE.defaultBlockState(), Blocks.QUARTZ_PILLAR.defaultBlockState(),
                Blocks.GOLD_BLOCK.defaultBlockState(), Blocks.SEA_LANTERN.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState(), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(),
                Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.OCHRE_FROGLIGHT.defaultBlockState(),
                Blocks.QUARTZ_BRICKS.defaultBlockState());
    }

    private final ServerLevel level;
    private final BlockPos origin;
    private final boolean mirror;
    private final Theme theme;
    private final RandomSource random;
    /** Celdas huecas. */
    private final Map<BlockPos, Boolean> air = new HashMap<>();

    private DungeonBuilder(ServerLevel level, BlockPos origin, boolean darkTheme, boolean mirror) {
        this.level = level;
        this.origin = origin;
        this.mirror = mirror;
        this.theme = darkTheme ? dark() : holy();
        this.random = RandomSource.create(origin.asLong() ^ (mirror ? 77L : 13L));
    }

    public static void build(ServerLevel level, BlockPos origin, boolean darkTheme, boolean mirror) {
        DungeonBuilder b = new DungeonBuilder(level, origin, darkTheme, mirror);
        b.carve();
        b.shell();
        b.decorate();
        b.gates();
    }

    // ------------------------------------------------------------------ excavación

    private void carve() {
        // Antesala.
        dome(0, 0, 0, 7, 7);
        // Escalera que baja torciendo.
        passage(3.0D, 6, new int[][]{{0, 0, 6}, {0, 0, 10}, {7, -3, 17}, {8, -4, 22}, {0, -6, 30}});
        // Caverna del abismo.
        cavern(0, 45, 14, 16, ABYSS, 6);
        // Salida del puente.
        passage(3.0D, 6, new int[][]{{0, -6, 59}, {0, -6, 67}});
        // Rotonda central.
        dome(0, -6, 80, 16, 13);
        // Ala oeste: pasadizo torcido y cripta en cruz.
        passage(2.6D, 5, new int[][]{{-14, -6, 80}, {-24, -6, 79}, {-30, -6, 89}, {-36, -6, 90}});
        box(-54, -34, -6, 8, 86, 94);
        box(-48, -40, -6, 10, 80, 100);
        dome(-44, -6, 90, 7, 11);
        // Ala este: galería de trampas y capilla hexagonal.
        passage(2.6D, 5, new int[][]{{14, -6, 80}, {24, -6, 80}, {24, -6, 68}, {40, -6, 68}, {40, -6, 80}, {43, -6, 85}});
        dome(44, -6, 89, 9, 9);
        // Procesión que sube.
        passage(4.5D, 8, new int[][]{{0, -6, 93}, {0, -6, 98}, {0, 0, 114}});
        // Cámara del jefe.
        dome(0, 0, 133, DungeonLayout.ARENA_RADIUS, 18);
    }

    private void open(int x, int y, int z) {
        air.put(new BlockPos(x, y, z), Boolean.TRUE);
    }

    /** Sala redonda de borde irregular con techo abovedado. */
    private void dome(int cx, int floor, int cz, int radius, int height) {
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                double wobble = Math.sin(Math.atan2(z, x) * 8.0D) * 0.45D;
                double d = Math.sqrt(x * x + z * z) / (radius + wobble);
                if (d > 1.0D) {
                    continue;
                }
                int h = (int) Math.round(height * (0.55D + 0.45D * Math.sqrt(1.0D - d * d)));
                for (int y = 0; y < h; y++) {
                    open(cx + x, floor + y, cz + z);
                }
            }
        }
    }

    private void box(int x0, int x1, int floor, int height, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = 0; y < height; y++) {
                    open(x, floor + y, z);
                }
            }
        }
    }

    /** Caverna sin suelo: paredes rugosas y el vacío abajo. */
    private void cavern(int cx, int cz, int rx, int rz, int bottom, int top) {
        for (int x = -rx - 2; x <= rx + 2; x++) {
            for (int z = -rz; z <= rz; z++) {
                for (int y = bottom; y <= top; y++) {
                    double rough = Math.sin(x * 0.7D + y * 0.45D) * 0.07D + Math.cos(z * 0.6D - y * 0.3D) * 0.07D;
                    double cap = y > top - 4 ? Math.pow((y - (top - 4)) / 6.0D, 2.0D) : 0.0D;
                    double d = (x * x) / (double) (rx * rx) + (z * z) / (double) (rz * rz) + rough + cap;
                    if (d <= 1.0D) {
                        open(cx + x, y, cz + z);
                    }
                }
            }
        }
    }

    /** Pasadizo abovedado a lo largo de una línea quebrada; si cambia de altura, baja o sube en rampa. */
    private void passage(double radius, int height, int[][] points) {
        for (int i = 0; i < points.length - 1; i++) {
            int[] a = points[i];
            int[] b = points[i + 1];
            double len = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[2] - a[2]));
            int steps = Math.max(1, (int) Math.ceil(len * 2.0D));
            for (int s = 0; s <= steps; s++) {
                double t = s / (double) steps;
                double px = a[0] + (b[0] - a[0]) * t;
                double pz = a[2] + (b[2] - a[2]) * t;
                int floor = (int) Math.floor(a[1] + (b[1] - a[1]) * t);
                int r = (int) Math.ceil(radius);
                for (int x = -r; x <= r; x++) {
                    for (int z = -r; z <= r; z++) {
                        double d = Math.sqrt(x * x + z * z) / radius;
                        if (d > 1.0D) {
                            continue;
                        }
                        int h = d > 0.75D ? height - 1 : height;
                        for (int y = 0; y < h; y++) {
                            open((int) Math.round(px) + x, floor + y, (int) Math.round(pz) + z);
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ envoltura

    private void shell() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        for (BlockPos cell : air.keySet()) {
            for (Direction dir : Direction.values()) {
                BlockPos n = cell.relative(dir);
                if (air.containsKey(n) || n.getY() <= ABYSS) {
                    continue;
                }
                // El suelo manda sobre el muro cuando un bloque toca ambos.
                if (dir == Direction.DOWN) {
                    blocks.put(n, floorAt(n));
                } else if (!blocks.containsKey(n)) {
                    blocks.put(n, dir == Direction.UP ? theme.ceiling() : wallAt(n));
                }
            }
        }
        blocks.forEach((p, state) -> set(p.getX(), p.getY(), p.getZ(), state));
    }

    private BlockState floorAt(BlockPos p) {
        return random.nextInt(7) == 0 ? theme.floorAlt() : theme.floor();
    }

    private BlockState wallAt(BlockPos p) {
        // Nervaduras verticales y una cornisa, con piedra gastada salpicada.
        if (Math.floorMod(p.getX() + p.getZ(), 9) == 0) {
            return theme.pillar();
        }
        if (Math.floorMod(p.getY(), 7) == 3) {
            return random.nextInt(9) == 0 ? theme.light() : theme.accent();
        }
        int roll = random.nextInt(10);
        return roll < 2 ? theme.wallAlt() : roll == 2 ? theme.wallWorn() : theme.wall();
    }

    // ------------------------------------------------------------------ detalles

    private void decorate() {
        steps();
        bridge();

        // Antesala: cuatro braseros.
        for (int[] c : new int[][]{{-4, -3}, {4, -3}, {-4, 3}, {4, 3}}) {
            brazier(c[0], 0, c[1]);
        }
        floorRing(0, 0, 0, 4, theme.accent());

        // Rotonda: estrado central, anillos en el suelo, columnas (algunas rotas) y cadenas.
        floorRing(0, -6, 80, 13, theme.accent());
        floorRing(0, -6, 80, 6, theme.accent());
        dais(0, -6, 80, 3);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8.0D + i * Math.PI / 4.0D;
            int x = (int) Math.round(Math.cos(a) * 11.0D);
            int z = 80 + (int) Math.round(Math.sin(a) * 11.0D);
            pillar(x, -6, z, i % 3 == 0 ? 3 : 12);
            chain((int) Math.round(Math.cos(a + 0.4D) * 6.0D), -6, 80 + (int) Math.round(Math.sin(a + 0.4D) * 6.0D), 4);
        }

        // Cripta: tumbas en fila y el sello al fondo.
        for (int x = -49; x <= -39; x += 5) {
            tomb(x, -6, 83);
            tomb(x, -6, 96);
        }
        floorRing(-44, -6, 90, 5, theme.accent());

        // Capilla del este: columnas y el cofre del que se anima a cruzar.
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0D;
            pillar(44 + (int) Math.round(Math.cos(a) * 6.0D), -6, 89 + (int) Math.round(Math.sin(a) * 6.0D), 9);
        }
        chest(DungeonLayout.EAST_CHEST);

        // Runas de las trampas.
        for (DungeonLayout.Trap trap : DungeonLayout.traps()) {
            set(trap.x(), trap.y() - 1, trap.z(), theme.light());
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                set(trap.x() + d[0], trap.y() - 1, trap.z() + d[1], theme.accent());
            }
        }

        // Cámara del jefe: gran sigilo, anillo exterior de columnas, braseros y cadenas colgando.
        floorRing(0, 0, 133, 17, theme.accent());
        floorRing(0, 0, 133, 10, theme.light());
        floorRing(0, 0, 133, 9, theme.accent());
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0D + Math.PI / 6.0D;
            for (int r = 2; r < 9; r++) {
                set((int) Math.round(Math.cos(a) * r), -1, 133 + (int) Math.round(Math.sin(a) * r), theme.accent());
            }
        }
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5.0D + Math.PI / 10.0D;
            int x = (int) Math.round(Math.cos(a) * 15.5D);
            int z = 133 + (int) Math.round(Math.sin(a) * 15.5D);
            pillar(x, 0, z, i % 2 == 0 ? 16 : 4);
            if (i % 2 == 1) {
                brazier(x, 4, z);
            }
            chain((int) Math.round(Math.cos(a) * 9.0D), 0, 133 + (int) Math.round(Math.sin(a) * 9.0D), 6);
        }

        seal(DungeonLayout.WEST_SEAL, false);
        seal(DungeonLayout.EAST_SEAL, false);
    }

    /** Medio escalón (losa) donde el suelo de una rampa cambia de altura, para subir sin saltar. */
    private void steps() {
        List<BlockPos> slabs = new ArrayList<>();
        for (BlockPos cell : air.keySet()) {
            // Solo en la escalera de entrada y en la procesión.
            boolean stairs = (cell.getZ() >= 7 && cell.getZ() <= 30 && cell.getY() > -7 && cell.getY() <= 0)
                    || (cell.getZ() >= 97 && cell.getZ() <= 115 && cell.getX() >= -5 && cell.getX() <= 5);
            if (!stairs || air.containsKey(cell.below()) || !air.containsKey(cell.above(2))) {
                continue;
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos side = cell.relative(dir);
                // Al lado hay piso un bloque más arriba.
                if (!air.containsKey(side) && air.containsKey(side.above())) {
                    slabs.add(cell);
                    break;
                }
            }
        }
        for (BlockPos p : slabs) {
            set(p.getX(), p.getY(), p.getZ(), theme.step());
        }
    }

    /** Puente en zigzag con dos descansos sobre el abismo. */
    private void bridge() {
        int[][] points = {{0, 28}, {0, 32}, {-6, 39}, {5, 49}, {0, 57}, {0, 61}};
        for (int i = 0; i < points.length - 1; i++) {
            int[] a = points[i];
            int[] b = points[i + 1];
            int steps = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1])) * 3;
            for (int s = 0; s <= steps; s++) {
                double px = a[0] + (b[0] - a[0]) * s / (double) steps;
                double pz = a[1] + (b[1] - a[1]) * s / (double) steps;
                for (int x = -1; x <= 1; x++) {
                    set((int) Math.round(px) + x, -7, (int) Math.round(pz), x == 0 ? theme.floor() : theme.bridge());
                }
                set((int) Math.round(px), -7, (int) Math.round(pz) + 1, theme.floor());
            }
        }
        for (int[] rest : new int[][]{{-6, 39}, {5, 49}}) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    if (x * x + z * z <= 11) {
                        set(rest[0] + x, -7, rest[1] + z, theme.floor());
                    }
                }
            }
            set(rest[0], -7, rest[1], theme.light());
            for (int y = -8; y > -20; y--) {
                set(rest[0], y, rest[1], theme.pillar());
            }
        }
        brazier(-8, -6, 39);
        brazier(7, -6, 49);
        // Columnas colosales que salen del abismo.
        for (int[] c : new int[][]{{-10, 36}, {10, 40}, {-9, 53}, {8, 55}}) {
            for (int y = ABYSS + 1; y <= 2 - Math.floorMod(c[0] + c[1], 7); y++) {
                set(c[0], y, c[1], theme.pillar());
                set(c[0] + 1, y, c[1], theme.pillar());
            }
            set(c[0], 3 - Math.floorMod(c[0] + c[1], 7), c[1], theme.light());
        }
    }

    private void floorRing(int cx, int floor, int cz, int radius, BlockState state) {
        for (int i = 0; i < radius * 9; i++) {
            double a = i * Math.PI * 2.0D / (radius * 9);
            set(cx + (int) Math.round(Math.cos(a) * radius), floor - 1, cz + (int) Math.round(Math.sin(a) * radius), state);
        }
    }

    private void dais(int cx, int floor, int cz, int radius) {
        for (int x = -radius - 1; x <= radius + 1; x++) {
            for (int z = -radius - 1; z <= radius + 1; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= radius) {
                    set(cx + x, floor, cz + z, theme.wall());
                } else if (d <= radius + 1.3D) {
                    set(cx + x, floor, cz + z, theme.step());
                }
            }
        }
        set(cx, floor, cz, theme.light());
    }

    private void pillar(int x, int floor, int z, int height) {
        for (int y = 0; y < height; y++) {
            set(x, floor + y, z, theme.pillar());
        }
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            set(x + d[0], floor, z + d[1], theme.wall());
        }
        if (height > 6) {
            set(x, floor + 3, z, theme.light());
        }
    }

    private void brazier(int x, int floor, int z) {
        set(x, floor, z, theme.wall());
        set(x, floor + 1, z, theme.light());
        set(x, floor + 2, z, theme.step());
    }

    /** Cadena colgada del techo, desde lo alto de la sala. */
    private void chain(int x, int floor, int z, int length) {
        BlockPos p = new BlockPos(x, floor, z);
        while (air.containsKey(p.above())) {
            p = p.above();
        }
        for (int i = 0; i < length; i++) {
            set(x, p.getY() - i, z, Blocks.CHAIN.defaultBlockState());
        }
    }

    private void tomb(int x, int floor, int z) {
        for (int i = -1; i <= 1; i++) {
            set(x, floor, z + i, theme.step());
            set(x - 1, floor, z + i, theme.wallWorn());
        }
    }

    private void chest(DungeonLayout.Pos pos) {
        set(pos.x(), pos.y(), pos.z(), Blocks.CHEST.defaultBlockState());
        BlockEntity be = level.getBlockEntity(world(pos.x(), pos.y(), pos.z()));
        if (be instanceof ChestBlockEntity chest) {
            chest.setItem(11, new ItemStack(Items.GOLDEN_APPLE, 1 + random.nextInt(2)));
            chest.setItem(13, new ItemStack(Items.AMETHYST_SHARD, 4 + random.nextInt(6)));
            chest.setItem(15, new ItemStack(com.heavenhell.registry.ModItems.ABYSS_FEATHER.get(), 1 + random.nextInt(2)));
        }
    }

    private void seal(DungeonLayout.Pos pos, boolean lit) {
        set(pos.x(), pos.y() - 1, pos.z(), lit ? theme.sealLit() : theme.seal());
        set(pos.x(), pos.y(), pos.z(), lit ? theme.sealLit() : theme.seal());
        set(pos.x(), pos.y() + 1, pos.z(), lit ? Blocks.END_ROD.defaultBlockState() : Blocks.AIR.defaultBlockState());
    }

    public static void lightSeal(ServerLevel level, BlockPos origin, boolean darkTheme, boolean mirror, DungeonLayout.Pos pos) {
        new DungeonBuilder(level, origin, darkTheme, mirror).seal(pos, true);
    }

    // ------------------------------------------------------------------ rejas

    /** Las tres puertas: las dos alas (oeste y este) y la procesión (norte). */
    public enum Gate {
        WEST, EAST, NORTH
    }

    private void gates() {
        for (Gate gate : Gate.values()) {
            List<BlockPos> bars = new ArrayList<>();
            forGate(gate, (x, y, z) -> {
                if (air.containsKey(new BlockPos(x, y, z))) {
                    set(x, y, z, Blocks.IRON_BARS.defaultBlockState());
                    bars.add(world(x, y, z));
                }
            });
            // Las rejas calculan su forma cuando ya están todas puestas.
            for (BlockPos pos : bars) {
                level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), 2);
            }
        }
    }

    private interface Cell {
        void at(int x, int y, int z);
    }

    private static void forGate(Gate gate, Cell cell) {
        for (int a = -5; a <= 5; a++) {
            for (int y = -6; y <= 2; y++) {
                switch (gate) {
                    case WEST -> cell.at(-18, y, 80 + a);
                    case EAST -> cell.at(18, y, 80 + a);
                    case NORTH -> cell.at(a, y, 96);
                }
            }
        }
    }

    public static void openGate(ServerLevel level, BlockPos origin, boolean mirror, Gate gate) {
        forGate(gate, (x, y, z) -> {
            BlockPos p = origin.offset(mirror ? -x : x, FLOOR + y, z);
            if (level.getBlockState(p).is(Blocks.IRON_BARS)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            }
        });
    }

    // ------------------------------------------------------------------ utilidades

    private BlockPos world(int x, int y, int z) {
        return origin.offset(mirror ? -x : x, FLOOR + y, z);
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(world(x, y, z), state, 2);
    }
}
