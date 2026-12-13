package com.phobiamod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class Commands {
    private Commands() {}

    public static void register(CommandDispatcher<ServerCommandSource> d, CommandRegistryAccess access,
                                CommandManager.RegistrationEnvironment env) {
        // /что <название>  (и /what <название>)
        for (String lit : new String[]{"что", "what"}) {
            d.register(CommandManager.literal(lit)
                    .executes(ctx -> {
                        ctx.getSource().sendFeedback(() -> Text.literal("§7Напишите: /что <название фобии или болезни>"), false);
                        return 1;
                    })
                    .then(CommandManager.argument("name", StringArgumentType.greedyString())
                            .suggests((c, b) -> CommandSource.suggestMatching(Conditions.names(), b))
                            .executes(Commands::explain)));
        }

        // Админские команды для проверки: /phobia ...
        d.register(CommandManager.literal("phobia")
                .requires(s -> s.hasPermissionLevel(2))
                .then(CommandManager.literal("roll").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    Engine.roll(p, PhobiaData.get(p));
                    return 1;
                }))
                .then(CommandManager.literal("add")
                        .then(CommandManager.argument("id", StringArgumentType.word())
                                .suggests((c, b) -> CommandSource.suggestMatching(Conditions.ids(), b))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    Condition c = Conditions.BY_ID.get(StringArgumentType.getString(ctx, "id"));
                                    if (c == null) {
                                        ctx.getSource().sendFeedback(() -> Text.literal("§cНет такого id"), false);
                                        return 0;
                                    }
                                    Engine.give(p, PhobiaData.get(p), c);
                                    return 1;
                                })))
                .then(CommandManager.literal("clear").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    PhobiaData.get(p).active.clear();
                    Engine.sync(p);
                    ctx.getSource().sendFeedback(() -> Text.literal("§aВы здоровы."), false);
                    return 1;
                }))
                .then(CommandManager.literal("time")
                        .then(CommandManager.argument("seconds", IntegerArgumentType.integer(1, 3600))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    PhobiaData.get(p).ticksLeft = IntegerArgumentType.getInteger(ctx, "seconds") * 20;
                                    Engine.sync(p);
                                    return 1;
                                })))
                .then(CommandManager.literal("list").executes(ctx -> {
                    List<String> l = new ArrayList<>();
                    for (Condition c : Conditions.ALL) l.add(c.id);
                    ctx.getSource().sendFeedback(() -> Text.literal("§7" + String.join(", ", l)), false);
                    return 1;
                })));
    }

    private static int explain(CommandContext<ServerCommandSource> ctx) throws CommandSyntaxException {
        String q = StringArgumentType.getString(ctx, "name");
        final Condition c = Conditions.find(q);
        if (c == null) {
            ctx.getSource().sendFeedback(() -> Text.literal("§7Не знаю такой фобии или болезни: " + q), false);
            return 0;
        }
        String kind = c.kind == Condition.Kind.PHOBIA ? "фобия" : "болезнь";
        ctx.getSource().sendFeedback(() -> Text.literal("§d" + c.name + " §7(" + kind + "): §f" + c.description), false);
        return 1;
    }
}
