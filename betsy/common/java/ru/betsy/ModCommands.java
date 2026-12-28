package ru.betsy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ModCommands {
    private ModCommands() {}

    private static BetsyEntity nearest(ServerPlayer p) {
        BetsyEntity best = null;
        for (BetsyEntity e : p.serverLevel().getEntitiesOfClass(BetsyEntity.class, p.getBoundingBox().inflate(48.0D))) {
            if (e.isAlive() && (best == null || e.distanceToSqr(p) < best.distanceToSqr(p))) best = e;
        }
        return best;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("betsy").requires(s -> s.hasPermission(2))
                .then(Commands.literal("stage").then(Commands.argument("n", IntegerArgumentType.integer(0, 3)).executes(c -> {
                    int n = IntegerArgumentType.getInteger(c, "n");
                    Director.setStage(c.getSource().getPlayerOrException(), n);
                    c.getSource().sendSuccess(() -> Component.translatable("commands.betsy.stage", n), false);
                    return 1;
                })))
                .then(Commands.literal("spawn").then(Commands.argument("n", IntegerArgumentType.integer(1, 3)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (Director.spawn(p, IntegerArgumentType.getInteger(c, "n"))) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                })))
                .then(Commands.literal("tree").executes(c -> {
                    if (Director.spawnInTree(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("hang").executes(c -> {
                    if (Director.spawnHanging(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("peek").executes(c -> {
                    if (Director.spawnPeek(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("ceiling").executes(c -> {
                    if (Director.spawnOnCeiling(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("bed").executes(c -> {
                    if (Director.bedside(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("door").executes(c -> {
                    if (Director.spawnAtDoor(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("toys").executes(c -> {
                    if (Director.spawnWinders(c.getSource().getPlayerOrException(), 3)) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("keeper").executes(c -> {
                    if (Director.spawnKeeper(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("knock").executes(c -> {
                    if (Director.knock(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("music").executes(c -> {
                    if (Director.musicBox(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("trace").executes(c -> {
                    if (Traces.leave(c.getSource().getPlayerOrException())) return 1;
                    c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                    return 0;
                }))
                .then(Commands.literal("memory").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    c.getSource().sendSuccess(() -> Component.translatable("commands.betsy.memory", Memory.get(p, Memory.MASK), Memory.get(p, Memory.QUIET),
                            Memory.get(p, Memory.LURE), Memory.get(p, Memory.HIGH), Memory.get(p, Memory.SHELTER)), false);
                    return 1;
                }))
                .then(Commands.literal("break").then(Commands.argument("part", IntegerArgumentType.integer(1, 3)).executes(c -> {
                    BetsyEntity e = nearest(c.getSource().getPlayerOrException());
                    if (e != null) e.breakPart(c.getSource().getLevel(), IntegerArgumentType.getInteger(c, "part") - 1);
                    return e == null ? 0 : 1;
                })))
                .then(Commands.literal("wreck").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (nearest(p) == null) Director.spawn(p, 3);
                    BetsyEntity e = nearest(p);
                    if (e == null) {
                        c.getSource().sendFailure(Component.translatable("commands.betsy.no_place"));
                        return 0;
                    }
                    e.tearOpen(c.getSource().getLevel());
                    return 1;
                }))
                .then(Commands.literal("repair").executes(c -> {
                    BetsyEntity e = nearest(c.getSource().getPlayerOrException());
                    if (e != null) e.repair();
                    return e == null ? 0 : 1;
                }))
                .then(Commands.literal("forget").executes(c -> {
                    Memory.forget(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.translatable("commands.betsy.forget"), false);
                    return 1;
                }))
                .then(Commands.literal("scare").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Platform.sendScare(p, p.getRandom().nextInt(8));
                    return 1;
                })));
    }
}
