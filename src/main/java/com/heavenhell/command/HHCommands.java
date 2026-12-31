package com.heavenhell.command;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.faction.Faction;
import com.heavenhell.classes.ClassManager;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.progression.Progression;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
 *   /heavenhell xp <jugador> <cantidad>      da experiencia del Sistema (con bonificaciones)
 *   /heavenhell level <jugador> <nivel>      fija el nivel
 *   /heavenhell points <jugador> <cantidad>  da puntos de atributo
 *   /heavenhell respec <jugador>             devuelve los puntos gastados
 *   /heavenhell setclass <jugador> <clase>   fija la clase (debe ser de su facción)
 *   /heavenhell resetclass <jugador>         quita la clase para poder elegir otra
 *
 * Alias: /hh
 */
@Mod.EventBusSubscriber(modid = HeavenHellMod.MODID)
public final class HHCommands {

    private HHCommands() {
    }

    /** /hh visitor [nombre]: hace llegar a un Visitante (sin nombre, uno de tu bando). */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> visitorCommand() {
        var node = Commands.literal("visitor").executes(ctx -> {
            ServerPlayer target = ctx.getSource().getPlayerOrException();
            var faction = com.heavenhell.data.ModCapabilities.get(target).getFaction();
            return com.heavenhell.visit.VisitorManager.visit(target,
                    com.heavenhell.visit.VisitorManager.randomFor(target, faction)) ? 1 : 0;
        });
        for (com.heavenhell.visit.VisitorKind kind : com.heavenhell.visit.VisitorKind.values()) {
            node.then(Commands.literal(kind.id()).executes(ctx ->
                    com.heavenhell.visit.VisitorManager.visit(ctx.getSource().getPlayerOrException(), kind) ? 1 : 0));
        }
        return node;
    }

    /** /hh pueblos: dónde están. /hh pueblos <nombre>: lo levanta ya y te lleva. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> settlementCommand() {
        var node = Commands.literal("pueblos").executes(ctx -> {
            var data = com.heavenhell.settlement.SettlementData.get(ctx.getSource().getServer());
            for (var type : com.heavenhell.settlement.SettlementType.values()) {
                var pos = data.where(type);
                ctx.getSource().sendSuccess(() -> Component.literal(type.template + ": " + (pos == null ? "-"
                        : pos.getX() + ", " + pos.getZ() + (data.isBuilt(type) ? "" : " (todavía no)"))), false);
            }
            return 1;
        });
        for (var type : com.heavenhell.settlement.SettlementType.values()) {
            node.then(Commands.literal(type.template).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                var server = ctx.getSource().getServer();
                var data = com.heavenhell.settlement.SettlementData.get(server);
                if (data.anchor() == null) {
                    ctx.getSource().sendFailure(Component.literal("Primero tiene que abrirse la grieta."));
                    return 0;
                }
                var pos = data.isBuilt(type) ? data.where(type)
                        : com.heavenhell.settlement.SettlementManager.finish(server.overworld(), data, type);
                player.teleportTo(server.overworld(), pos.getX() + 0.5D, pos.getY() + 2.0D,
                        pos.getZ() + 0.5D + (type.capital ? 40 : 14), 180.0F, 5.0F);
                return 1;
            }));
        }
        return node;
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        LiteralCommandNode<CommandSourceStack> root = dispatcher.register(
                Commands.literal("heavenhell")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("awaken")
                                .executes(ctx -> awaken(ctx.getSource())))
                        .then(visitorCommand())
                        .then(settlementCommand())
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
                                                .executes(ctx -> setFaction(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), Faction.DARKNESS)))
                                        .then(Commands.literal("awakened")
                                                .executes(ctx -> setFaction(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), Faction.AWAKENED)))))
                        .then(Commands.literal("xp")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000))
                                                .executes(ctx -> addXp(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        IntegerArgumentType.getInteger(ctx, "amount"))))))
                        .then(Commands.literal("level")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 200))
                                                .executes(ctx -> setLevel(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        IntegerArgumentType.getInteger(ctx, "level"))))))
                        .then(Commands.literal("points")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 10000))
                                                .executes(ctx -> addPoints(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        IntegerArgumentType.getInteger(ctx, "amount"))))))
                        .then(Commands.literal("title")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("rank", IntegerArgumentType.integer(1, com.heavenhell.title.TitleLadder.MAX_RANK))
                                                .executes(ctx -> {
                                                    ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                                                    PlayerSystemData d = ModCapabilities.get(p);
                                                    int rank = IntegerArgumentType.getInteger(ctx, "rank");
                                                    if (d.getState() != PlayerSystemData.AwakeningState.CHOSEN) {
                                                        return 0;
                                                    }
                                                    d.setTitleRank(rank - 1);
                                                    com.heavenhell.title.TitleManager.grant(p, d, rank);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("mission")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.literal("clear")
                                                .executes(ctx -> {
                                                    com.heavenhell.mission.MissionManager.clear(EntityArgument.getPlayer(ctx, "player"));
                                                    return 1;
                                                }))
                                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                        com.heavenhell.mission.Missions.all().stream().map(com.heavenhell.mission.Mission::id), builder))
                                                .executes(ctx -> startMission(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id"))))))
                        .then(Commands.literal("respec")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> respec(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("setclass")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("class", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                        java.util.Arrays.stream(SystemClass.values())
                                                                .filter(c -> c != SystemClass.NONE).map(SystemClass::getId), builder))
                                                .executes(ctx -> setClass(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "class"))))))
                        .then(Commands.literal("hidden")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("kind", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                        com.heavenhell.quest.HiddenQuests.KINDS, builder))
                                                .executes(ctx -> com.heavenhell.quest.HiddenQuests.start(
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "kind")) ? 1 : 0))))
                        .then(Commands.literal("trial")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("number", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 4))
                                                .executes(ctx -> {
                                                    var target = EntityArgument.getPlayer(ctx, "player");
                                                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "number");
                                                    var data = com.heavenhell.data.ModCapabilities.get(target);
                                                    com.heavenhell.progression.Progression.setLevel(target,
                                                            com.heavenhell.trial.Trials.LEVELS[n - 1]);
                                                    data.setTrial(n - 1);
                                                    data.setStage(n);
                                                    com.heavenhell.awakening.AwakeningManager.sync(target);
                                                    com.heavenhell.trial.Trials.forget(target);
                                                    com.heavenhell.trial.Trials.offer(target);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("ruin")
                                .then(Commands.argument("kind", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                com.heavenhell.world.RuinFeature.KINDS, builder))
                                        .executes(ctx -> ruin(ctx.getSource(),
                                                com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "kind")))))
                        // TEMPORAL: para probar todo en creativo. Sacar antes de la versión final.
                        .then(Commands.literal("habilidades")
                                .executes(ctx -> learnAll(ctx.getSource(), ctx.getSource().getPlayerOrException())))
                        .then(Commands.literal("learnall")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> learnAll(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.literal("setsubclass")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("subclass", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                        java.util.Arrays.stream(com.heavenhell.classes.Subclass.values())
                                                                .map(com.heavenhell.classes.Subclass::getId), builder))
                                                .executes(ctx -> setSubclass(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "subclass"))))))
                        .then(Commands.literal("resetclass")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> resetClass(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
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
                target.getDisplayName(), phase, data.getState().name(), data.getFaction().getDisplayName(), data.getStage(),
                data.getLevel(), data.getXp(), data.getPoints(), data.getSystemClass().getDisplayName()), false);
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

    private static boolean requireChosen(CommandSourceStack source, ServerPlayer target) {
        if (ModCapabilities.get(target).getState() != PlayerSystemData.AwakeningState.CHOSEN) {
            source.sendFailure(Component.translatable("command.heavenhell.not_chosen", target.getDisplayName()));
            return false;
        }
        return true;
    }

    private static int startMission(CommandSourceStack source, ServerPlayer player, String id) {
        com.heavenhell.mission.Mission mission = com.heavenhell.mission.Missions.byId(id);
        PlayerSystemData data = ModCapabilities.get(player);
        if (mission == null || data.getState() != PlayerSystemData.AwakeningState.CHOSEN) {
            source.sendFailure(Component.literal("Misión desconocida o el jugador no eligió facción."));
            return 0;
        }
        com.heavenhell.mission.MissionManager.start(player, data, mission);
        source.sendSuccess(() -> Component.literal("Misión iniciada: " + id), true);
        return 1;
    }

    private static int addXp(CommandSourceStack source, ServerPlayer target, int amount) {
        if (!requireChosen(source, target)) {
            return 0;
        }
        Progression.addXp(target, amount);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.xp", amount, target.getDisplayName()), true);
        return 1;
    }

    private static int setLevel(CommandSourceStack source, ServerPlayer target, int level) {
        if (!requireChosen(source, target)) {
            return 0;
        }
        Progression.setLevel(target, level);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.level", target.getDisplayName(), ModCapabilities.get(target).getLevel()), true);
        return 1;
    }

    private static int addPoints(CommandSourceStack source, ServerPlayer target, int amount) {
        if (!requireChosen(source, target)) {
            return 0;
        }
        PlayerSystemData data = ModCapabilities.get(target);
        data.setPoints(data.getPoints() + amount);
        AwakeningManager.sync(target);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.points", amount, target.getDisplayName()), true);
        return 1;
    }

    private static int respec(CommandSourceStack source, ServerPlayer target) {
        if (!requireChosen(source, target)) {
            return 0;
        }
        Progression.respec(target);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.respec", target.getDisplayName()), true);
        return 1;
    }

    private static int setClass(CommandSourceStack source, ServerPlayer target, String id) {
        SystemClass chosen = SystemClass.byId(id);
        PlayerSystemData data = ModCapabilities.get(target);
        if (chosen == SystemClass.NONE) {
            source.sendFailure(Component.translatable("command.heavenhell.class.unknown", id));
            return 0;
        }
        if (!requireChosen(source, target)) {
            return 0;
        }
        if (chosen.getFaction() != data.getFaction()) {
            source.sendFailure(Component.translatable("command.heavenhell.class.wrong_faction", target.getDisplayName(), chosen.getDisplayName()));
            return 0;
        }
        if (!Skills.isImplemented(chosen)) {
            source.sendFailure(Component.translatable("command.heavenhell.class.not_ready", chosen.getDisplayName()));
            return 0;
        }
        ClassManager.apply(target, data, chosen);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.class.set", target.getDisplayName(), chosen.getDisplayName()), true);
        return 1;
    }

    private static int setSubclass(CommandSourceStack source, ServerPlayer target, String id) {
        com.heavenhell.classes.Subclass chosen = com.heavenhell.classes.Subclass.byId(id);
        PlayerSystemData data = ModCapabilities.get(target);
        if (!requireChosen(source, target)) {
            return 0;
        }
        if (chosen != com.heavenhell.classes.Subclass.NONE && chosen.getParent() != data.getSystemClass()) {
            source.sendFailure(Component.translatable("command.heavenhell.class.unknown", id));
            return 0;
        }
        data.setSubclass(com.heavenhell.classes.Subclass.NONE);
        data.clearEquipped();
        SkillManager.autoEquip(data);
        if (chosen != com.heavenhell.classes.Subclass.NONE) {
            ClassManager.applySubclass(target, data, chosen);
        } else {
            AwakeningManager.sync(target);
        }
        source.sendSuccess(() -> Component.translatable("command.heavenhell.class.set", target.getDisplayName(), chosen.getDisplayName()), true);
        return 1;
    }

    private static int resetClass(CommandSourceStack source, ServerPlayer target) {
        if (!requireChosen(source, target)) {
            return 0;
        }
        ClassManager.clear(target);
        source.sendSuccess(() -> Component.translatable("command.heavenhell.class.reset", target.getDisplayName()), true);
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

    private static int learnAll(CommandSourceStack source, ServerPlayer player) {
        var data = com.heavenhell.data.ModCapabilities.get(player);
        var before = com.heavenhell.skill.SkillManager.available(data);
        data.setLevel(Math.max(data.getLevel(), 30));       // si no, el nivel las sigue trabando
        data.setTitleRank(Math.max(data.getTitleRank(), com.heavenhell.form.FormManager.MIN_RANK));
        for (var skill : com.heavenhell.skill.Skills.availableList(data.getSystemClass(), data.getSubclass())) {
            data.getLearned().add(skill.getId());
        }
        com.heavenhell.skill.SkillManager.announceNew(player, before);
        com.heavenhell.awakening.AwakeningManager.sync(player);
        return 1;
    }

    private static int ruin(CommandSourceStack source, String kind) {
        var level = source.getLevel();
        var at = net.minecraft.core.BlockPos.containing(source.getPosition()).relative(net.minecraft.core.Direction.SOUTH, 9);
        com.heavenhell.world.RuinFeature.build(level, at, level.random, kind);
        return 1;
    }
}
