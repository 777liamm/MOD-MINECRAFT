package com.heavenhell.block;

import com.heavenhell.client.ClientForge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** La Forja del Sistema. Al usarla se abre una ventana del Sistema para subir de rango el equipo. */
public class SystemForgeBlock extends Block {

    /** Última forja usada por cada jugador; el servidor comprueba que siga cerca antes de aceptar un pedido. */
    private static final Map<UUID, BlockPos> USERS = new HashMap<>();

    public SystemForgeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientForge::open);
        } else if (player instanceof ServerPlayer serverPlayer) {
            USERS.put(serverPlayer.getUUID(), pos.immutable());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** ¿Tiene el jugador una forja a su alcance? */
    public static boolean isNear(ServerPlayer player) {
        BlockPos pos = USERS.get(player.getUUID());
        return pos != null && player.level().getBlockState(pos).getBlock() instanceof SystemForgeBlock
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    public static void forget(ServerPlayer player) {
        USERS.remove(player.getUUID());
    }
}
