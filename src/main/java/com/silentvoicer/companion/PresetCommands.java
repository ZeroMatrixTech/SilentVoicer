package com.silentvoicer.companion;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.function.BiConsumer;

import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.arguments.LongArgumentType.longArg;
import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;
import static com.mojang.brigadier.arguments.StringArgumentType.string;
import static com.mojang.brigadier.arguments.StringArgumentType.word;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** Only administrators can change shared phrases. None of these commands send player chat. */
public final class PresetCommands {
    private static final Logger LOGGER = LoggerFactory.getLogger(PresetCommands.class);

    private PresetCommands() {}

    public static void register(PresetStore store, BiConsumer<MinecraftServer, PresetBook> publish) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            var root = literal("svpreset").requires(Commands.hasPermission(Commands.LEVEL_ADMINS));
            root.then(literal("list").executes(ctx -> list(ctx.getSource(), store)));
            var add = argument("name", string()).then(argument("text", greedyString())
                    .executes(ctx -> edit(ctx, "add", publish, (revision, id) ->
                            store.add(revision, new PresetBook.Entry(id, value(ctx, "wheel"),
                                    value(ctx, "name"), value(ctx, "text"))))));
            root.then(literal("add").then(argument("revision", longArg(0))
                    .then(argument("wheel", word()).then(argument("id", word()).then(add)))));
            root.then(literal("delete").then(argument("revision", longArg(0))
                    .then(argument("id", word()).executes(ctx -> edit(ctx, "delete", publish, store::delete)))));
            root.then(literal("rename").then(argument("revision", longArg(0))
                    .then(argument("id", word()).then(argument("name", string())
                            .executes(ctx -> edit(ctx, "rename", publish, (revision, id) ->
                                    store.rename(revision, id, value(ctx, "name"))))))));
            root.then(literal("move").then(argument("revision", longArg(0))
                    .then(argument("id", word()).then(argument("position", integer(1, PresetBook.MAX_ENTRIES))
                            .executes(ctx -> edit(ctx, "move", publish, (revision, id) ->
                                    store.move(revision, id, ctx.getArgument("position", Integer.class))))))));
            dispatcher.register(root);
        });
    }

    private static int list(CommandSourceStack source, PresetStore store) {
        PresetBook book = store.current();
        source.sendSuccess(() -> Component.literal("Shared presets, revision " + book.revision()
                + (store.readOnly() ? " (read only, check server log and restart after review)" : "")), false);
        int position = 0;
        for (PresetBook.Entry entry : book.entries()) {
            String line = ++position + ". [" + entry.wheel() + "] " + entry.id()
                    + " / " + entry.name() + " / " + entry.text();
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    private static String value(CommandContext<CommandSourceStack> context, String key) {
        return context.getArgument(key, String.class);
    }

    @FunctionalInterface
    private interface Edit {
        PresetBook apply(long revision, String id) throws IOException;
    }

    private static int edit(CommandContext<CommandSourceStack> context, String operation,
                            BiConsumer<MinecraftServer, PresetBook> publish, Edit edit) {
        CommandSourceStack source = context.getSource();
        String id = value(context, "id");
        PresetBook book;
        try {
            book = edit.apply(context.getArgument("revision", Long.class), id);
        } catch (IllegalArgumentException ex) {
            source.sendFailure(Component.literal(ex.getMessage()));
            return 0;
        } catch (IOException ex) {
            LOGGER.error("Cannot save shared presets.", ex);
            source.sendFailure(Component.literal("Cannot save shared presets. Check the server log. "
                    + "If the file changed on disk, review it and restart."));
            return 0;
        }
        publish.accept(source.getServer(), book);
        source.sendSuccess(() -> Component.literal("Shared preset " + operation + " " + id
                + " saved, revision " + book.revision()), true);
        return 1;
    }
}
