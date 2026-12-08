package com.heavenhell.command;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.faction.Faction;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Comandos de administración y pruebas (requieren permiso de operador, nivel 2).
 *
 *   /heavenhell awaken                       inicia la secuencia sin usar la llave
 *   /heavenhell reset_world                  devuelve el mundo al estado previo al despertar
 *   /heavenhell status [jugador]             muestra el estado del sistema de un jugador
 *   /heavenhell open <jugador>               abre la elección a un jugador
 *   /heavenhell reset <jugador>              reinicia el sistema de un jugador
 *   /heavenhell setfaction <jugador> <light|darkness>
 *   /heavenhell give_key [jugador]           entrega una Llave del Despertar
 *
 * Alias: /hh
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class HHCommands {

    private HHCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        LiteralCommandNode<CommandSourceStack> root = dispatcher.register(
                Commands.literal("heavenhell")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("awaken")
                                .executes(ctx -> awaken(ctx.getSource())))
                        .then(Commands.literal("reset_world")
                                .executes(ctx -> resetWorld(ctx.getSource())))
                        .then(Commands.literal("status")
                                .executes(ctx -> status(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> status(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("open")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> open(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("setfaction")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.literal("light")
                                                .executes(ctx -> setFaction(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), Faction.LIGHT)))
                                        .then(Commands.literal("darkness")
                                                .executes(ctx -> setFaction(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), Faction.DARKNESS)))))
                        .then(Commands.literal("give_key")
                                .executes(ctx -> giveKey(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> giveKey(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
        );

        dispatcher.register(Commands.literal("hh")
                .requires(source -> source.hasPermission(2))
                .redirect(root));
    }

    private static int awaken(CommandSourceStack source) {
        boolean started = AwakeningManager.tryStartSequence(source.getServer());
        if (started) {
            source.sendSuccess(() -> Component.translatable("command.heavenhell.awaken.started"), true);
            return 1;
        }
        source.sendFailure(Component.translatable("command.heavenhell.awaken.already"));
        return 0;
    }

    private static int resetWorld(CommandSourceStack source) {
        AwakeningManager.adminResetWorld(source.getServer());
        source.sendSuccess(() -> Component.translatable("command.heavenhell.reset_world"), true);
        return 1;
    }

    private static int status(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException {
        PlayerSystemData data = ModCapabilities.get(target);
        Component phase = Component.literal(AwakeningManager.getPhase(source.getServer()).name());
        source.sendSuccess(() -> Component.translatable("command.heavenhell.status",
                target.getDisplayName(), phase, data.getState().name(), data.getFaction().getDisplayName(), data.getStage()), false);
        return 1;
    }

    private static int open(CommandSourceStack source, ServerPlayer target) {
        if (AwakeningManager.adminOpenChoice(target)) {
            source.sendSuccess(() -> Component.translatable("command.heavenhell.open", target.getDisplayName()), true);
            return 1;
        }
        source.sendFailure(Component.translatable("command.heavenhell.open.chosen", target.getDisplayName()));
        return 0;
    }

    private static int reset(CommandSourceStack source, ServerPlayer target) {
        AwakeningManager.adminResetPlayer(target);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.reset", target.getDisplayName()), true);
        return 1;
    }

    private static int setFaction(CommandSourceStack source, ServerPlayer target, Faction faction) {
        AwakeningManager.adminSetFaction(target, faction);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.setfaction", target.getDisplayName(), faction.getDisplayName()), true);
        return 1;
    }

    private static int giveKey(CommandSourceStack source, ServerPlayer target) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(com.heavenhell.registry.ModItems.AWAKENING_KEY.get());
        if (!target.getInventory().add(stack)) {
            target.drop(stack, false);
        }
        source.sendSuccess(() -> Component.translatable("command.heavenhell.give_key", target.getDisplayName()), true);
        return 1;
    }
}
