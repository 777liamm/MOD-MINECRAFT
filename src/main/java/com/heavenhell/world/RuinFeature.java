package com.heavenhell.world;

import com.heavenhell.HeavenHellMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Ruinas del mundo normal. Cuatro lugares distintos, cada uno con su cofre: la biblioteca hundida (grimorios y
 * escrituras), el túmulo del guerrero (vestigios), el círculo del altar (reliquias) y la torre caída (un poco de todo).
 */
public class RuinFeature extends Feature<NoneFeatureConfiguration> {

    public static final String[] KINDS = {"library", "barrow", "circle", "tower"};
    private static final int RADIUS = 6;

    public RuinFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!level.getFluidState(origin.below()).isEmpty()) {
            return false;
        }
        // Solo en terreno más o menos parejo: nada de ruinas colgando de un barranco.
        for (int dx = -RADIUS; dx <= RADIUS; dx += RADIUS) {
            for (int dz = -RADIUS; dz <= RADIUS; dz += RADIUS) {
                BlockPos corner = origin.offset(dx, 0, dz);
                if (level.getBlockState(corner.below(4)).isAir() || !level.getBlockState(corner.above(3)).getFluidState().isEmpty()) {
                    return false;
                }
            }
        }
        build(level, origin, context.random(), KINDS[context.random().nextInt(KINDS.length)]);
        return true;
    }

    /** Levanta una ruina con el centro del piso justo debajo de {@code origin}. */
    public static void build(WorldGenLevel level, BlockPos origin, RandomSource random, String kind) {
        BlockPos base = origin.below();
        floor(level, base, random, kind.equals("tower") ? 4 : RADIUS);
        switch (kind) {
            case "library" -> library(level, base, random);
            case "barrow" -> barrow(level, base, random);
            case "circle" -> circle(level, base, random);
            default -> tower(level, base, random);
        }
    }

    private static BlockState stone(RandomSource r) {
        int n = r.nextInt(10);
        return (n < 4 ? Blocks.STONE_BRICKS : n < 7 ? Blocks.MOSSY_STONE_BRICKS : n < 9 ? Blocks.CRACKED_STONE_BRICKS
                : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    /** Piso redondeado y carcomido, con cimientos, y el aire de arriba despejado. */
    private static void floor(WorldGenLevel level, BlockPos base, RandomSource r, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int d = x * x + z * z;
                if (d > radius * radius + 2) {
                    continue;
                }
                BlockPos p = base.offset(x, 0, z);
                for (int y = 1; y <= 9; y++) {
                    set(level, p.above(y), Blocks.AIR.defaultBlockState());
                }
                if (d < radius * radius - 6 || r.nextBoolean()) {
                    set(level, p, stone(r));
                }
                for (int y = 1; y <= 4 && !level.getBlockState(p.below(y)).isSolidRender(level, p.below(y)); y++) {
                    set(level, p.below(y), Blocks.COBBLESTONE.defaultBlockState());
                }
            }
        }
    }

    /** Columna rota de altura irregular. */
    private static void column(WorldGenLevel level, BlockPos at, int height, RandomSource r) {
        for (int y = 1; y <= height; y++) {
            set(level, at.above(y), stone(r));
        }
    }

    private static void chest(WorldGenLevel level, BlockPos pos, Direction facing, String table, RandomSource r) {
        set(level, pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
        RandomizableContainerBlockEntity.setLootTable(level, r, pos,
                new ResourceLocation(HeavenHellMod.MODID, "chests/ruin_" + table));
    }

    private static void library(WorldGenLevel level, BlockPos base, RandomSource r) {
        // tres paredes a medio caer, forradas de estantes
        for (int x = -5; x <= 5; x++) {
            int h = 3 + r.nextInt(3) - Math.abs(x) / 3;
            column(level, base.offset(x, 0, 5), h, r);
            if (Math.abs(x) < 5 && r.nextInt(4) != 0) {
                for (int y = 1; y < h; y++) {
                    set(level, base.offset(x, y, 4), (r.nextInt(6) == 0 ? Blocks.COBWEB : Blocks.BOOKSHELF).defaultBlockState());
                }
            }
        }
        for (int z = -2; z <= 4; z++) {
            column(level, base.offset(-5, 0, z), Math.max(1, 1 + (z + 2) / 2 + r.nextInt(2)), r);
            column(level, base.offset(5, 0, z), Math.max(1, (z + 2) / 2 + r.nextInt(3)), r);
        }
        set(level, base.offset(0, 1, 1), Blocks.LECTERN.defaultBlockState());
        set(level, base.offset(-2, 1, 0), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        set(level, base.offset(2, 1, 2), Blocks.BOOKSHELF.defaultBlockState());
        chest(level, base.offset(0, 1, 3), Direction.NORTH, "library", r);
    }

    private static void barrow(WorldGenLevel level, BlockPos base, RandomSource r) {
        // montículo con la tumba en el medio y las espadas clavadas (cadenas y vallas) alrededor
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
                set(level, base.offset(x, 1, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        }
        for (int x = -1; x <= 1; x++) {
            set(level, base.offset(x, 2, 0), Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        }
        column(level, base.offset(0, 0, 3), 4, r);
        set(level, base.offset(-1, 3, 3), Blocks.STONE_BRICK_WALL.defaultBlockState());
        set(level, base.offset(1, 3, 3), Blocks.STONE_BRICK_WALL.defaultBlockState());
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6.0D;
            BlockPos p = base.offset((int) Math.round(Math.cos(a) * 5), 0, (int) Math.round(Math.sin(a) * 5));
            set(level, p.above(1), Blocks.IRON_BARS.defaultBlockState());
            if (r.nextBoolean()) {
                set(level, p.above(2), Blocks.LIGHTNING_ROD.defaultBlockState());
            }
        }
        set(level, base.offset(-3, 1, 0), Blocks.ANVIL.defaultBlockState());
        set(level, base.offset(3, 1, 0), Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        chest(level, base.offset(0, 1, -2), Direction.NORTH, "barrow", r);
    }

    private static void circle(WorldGenLevel level, BlockPos base, RandomSource r) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0D;
            BlockPos p = base.offset((int) Math.round(Math.cos(a) * 5), 0, (int) Math.round(Math.sin(a) * 5));
            int h = 2 + r.nextInt(4);
            column(level, p, h, r);
            if (h >= 4) {
                set(level, p.above(h + 1), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                set(level, p.above(h + 2), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(level, base.offset(x, 0, z), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            }
        }
        set(level, base, Blocks.CRYING_OBSIDIAN.defaultBlockState());
        set(level, base.offset(0, 1, 1), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        chest(level, base.offset(0, 1, 0), Direction.NORTH, "circle", r);
    }

    private static void tower(WorldGenLevel level, BlockPos base, RandomSource r) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                int d = x * x + z * z;
                if (d < 11 || d > 20) {
                    continue;
                }
                if (z == -4 && Math.abs(x) <= 1) {
                    continue;       // la puerta
                }
                // más alta de un lado: se derrumbó hacia el otro
                int h = Math.max(1, 5 + x + r.nextInt(3));
                for (int y = 1; y <= h; y++) {
                    set(level, base.offset(x, y, z), y == 3 && (x == 0 || z == 0) ? Blocks.IRON_BARS.defaultBlockState() : stone(r));
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            BlockPos p = base.offset(-4 - r.nextInt(3), 1, r.nextInt(7) - 3);
            set(level, p, stone(r));
        }
        set(level, base.offset(2, 1, 0), Blocks.COBWEB.defaultBlockState());
        chest(level, base.offset(0, 1, 2), Direction.NORTH, "tower", r);
    }
}
