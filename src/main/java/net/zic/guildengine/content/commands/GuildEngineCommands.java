package net.zic.guildengine.content.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.content.commands.debug.GuildEngineDebugDataGenerator;
import net.zic.guildengine.util.GuildEngineProfiler;

import java.util.Locale;

public final class GuildEngineCommands {

    private GuildEngineCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        LiteralArgumentBuilder<CommandSourceStack> debugRoot = Commands.literal("debug")
                .executes(context -> debug(context.getSource(), source -> {
                    sendHelp(source);
                    return 1;
                }));

        debugRoot.then(Commands.literal("stats")
                .executes(context -> debug(context.getSource(), source -> {
                    var stats = generator(source).stats();
                    send(source, "Guild Engine stats: " + stats.summary());
                    return Math.max(1, stats.organizations());
                })));

        debugRoot.then(Commands.literal("clear")
                .executes(context -> debug(context.getSource(), source -> {
                    var report = generator(source).clearDebugOrganizations();
                    send(source, "Cleared debug data: " + report.summary());
                    return Math.max(1, report.organizationsRemoved);
                })));

        debugRoot.then(Commands.literal("invite_me")
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 250))
                        .executes(context -> debug(context.getSource(), source -> {
                            ServerPlayer player = source.getPlayerOrException();
                            var report = generator(source).invitePlayerToDebugOrganizations(
                                    player,
                                    IntegerArgumentType.getInteger(context, "count")
                            );
                            send(source, "Generated debug invitations for you: " + report.summary());
                            return Math.max(1, report.invitationsCreated);
                        }))));

        debugRoot.then(Commands.literal("join_first")
                .executes(context -> debug(context.getSource(), source -> {
                    ServerPlayer player = source.getPlayerOrException();
                    var report = generator(source).joinFirstDebugOrganization(player);
                    send(source, "Joined first debug organization: " + report.summary());
                    return Math.max(1, report.membersCreated + report.rolesCreated);
                })));

        debugRoot.then(Commands.literal("claim_debug_org")
                .executes(context -> debug(context.getSource(), source -> {
                    ServerPlayer player = source.getPlayerOrException();
                    var report = generator(source).claimDebugOrganization(player);
                    send(source, "Claimed debug organization access: " + report.summary());
                    return Math.max(1, report.organizationsCreated + report.membersCreated + report.rolesCreated);
                })));

        LiteralArgumentBuilder<CommandSourceStack> populate = Commands.literal("populate");

        populate.then(Commands.literal("all")
                .then(Commands.argument("organizations", IntegerArgumentType.integer(1, 500))
                        .then(Commands.argument("membersPerOrganization", IntegerArgumentType.integer(1, 200))
                                .executes(context -> debug(context.getSource(), source -> {
                                    ServerPlayer player = source.getPlayerOrException();
                                    var report = generator(source).populateAll(
                                            player,
                                            IntegerArgumentType.getInteger(context, "organizations"),
                                            IntegerArgumentType.getInteger(context, "membersPerOrganization")
                                    );
                                    send(source, "Generated debug loadout: " + report.summary());
                                    return Math.max(1, report.organizationsCreated);
                                })))));

        populate.then(Commands.literal("orgs")
                .then(Commands.argument("organizations", IntegerArgumentType.integer(1, 500))
                        .then(Commands.argument("membersPerOrganization", IntegerArgumentType.integer(1, 200))
                                .executes(context -> debug(context.getSource(), source -> {
                                    var report = generator(source).populateOrganizations(
                                            IntegerArgumentType.getInteger(context, "organizations"),
                                            IntegerArgumentType.getInteger(context, "membersPerOrganization")
                                    );
                                    send(source, "Generated debug organizations: " + report.summary());
                                    return Math.max(1, report.organizationsCreated);
                                })))));

        populate.then(Commands.literal("player_org")
                .executes(context -> debug(context.getSource(), source -> {
                    ServerPlayer player = source.getPlayerOrException();
                    var report = generator(source).populatePlayerOrganization(player);
                    send(source, "Generated player debug organization loadout: " + report.summary());
                    return Math.max(1, report.organizationsCreated + report.membersCreated + report.rolesCreated);
                })));

        populate.then(Commands.literal("players")
                .then(Commands.argument("membersPerOrganization", IntegerArgumentType.integer(1, 200))
                        .executes(context -> debug(context.getSource(), source -> {
                            var report = generator(source).populatePlayers(
                                    IntegerArgumentType.getInteger(context, "membersPerOrganization")
                            );
                            send(source, "Generated debug players: " + report.summary());
                            return Math.max(1, report.membersCreated);
                        }))));

        populate.then(Commands.literal("alliances")
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 1000))
                        .executes(context -> debug(context.getSource(), source -> {
                            var report = generator(source).populateAlliances(IntegerArgumentType.getInteger(context, "count"));
                            send(source, "Generated debug alliances: " + report.summary());
                            return Math.max(1, report.alliancesCreated);
                        }))));

        populate.then(Commands.literal("alliance_requests")
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 1000))
                        .executes(context -> debug(context.getSource(), source -> {
                            var report = generator(source).populateAllianceRequests(IntegerArgumentType.getInteger(context, "count"));
                            send(source, "Generated debug alliance requests: " + report.summary());
                            return Math.max(1, report.allianceRequestsCreated);
                        }))));

        populate.then(Commands.literal("chats")
                .then(Commands.argument("messagesPerOrganization", IntegerArgumentType.integer(1, 500))
                        .executes(context -> debug(context.getSource(), source -> {
                            var report = generator(source).populateChats(IntegerArgumentType.getInteger(context, "messagesPerOrganization"));
                            send(source, "Generated debug chat history: " + report.summary());
                            return Math.max(1, report.chatMessagesCreated);
                        }))));

        populate.then(Commands.literal("treasury")
                .then(Commands.argument("slotsPerOrganization", IntegerArgumentType.integer(1, 256))
                        .executes(context -> debug(context.getSource(), source -> {
                            var report = generator(source).populateTreasuries(IntegerArgumentType.getInteger(context, "slotsPerOrganization"));
                            send(source, "Generated debug treasury contents: " + report.summary());
                            return Math.max(1, report.treasuryStacksCreated);
                        }))));

        populate.then(Commands.literal("missions")
                .then(Commands.argument("missionsPerOrganization", IntegerArgumentType.integer(1, 500))
                        .executes(context -> debug(context.getSource(), source -> {
                            var report = generator(source).populateMissions(IntegerArgumentType.getInteger(context, "missionsPerOrganization"));
                            send(source, "Generated debug missions: " + report.summary());
                            return Math.max(1, report.missionsCreated);
                        }))));

        populate.then(Commands.literal("territory")
                .then(Commands.argument("anchorsPerOrganization", IntegerArgumentType.integer(1, 128))
                        .executes(context -> debug(context.getSource(), source -> {
                            ServerPlayer player = source.getPlayerOrException();
                            var report = generator(source).populateTerritory(
                                    player,
                                    IntegerArgumentType.getInteger(context, "anchorsPerOrganization"),
                                    5
                            );
                            send(source, "Generated debug territory: " + report.summary());
                            return Math.max(1, report.territoryAnchorsCreated);
                        }))
                        .then(Commands.argument("spacingChunks", IntegerArgumentType.integer(2, 64))
                                .executes(context -> debug(context.getSource(), source -> {
                                    ServerPlayer player = source.getPlayerOrException();
                                    var report = generator(source).populateTerritory(
                                            player,
                                            IntegerArgumentType.getInteger(context, "anchorsPerOrganization"),
                                            IntegerArgumentType.getInteger(context, "spacingChunks")
                                    );
                                    send(source, "Generated debug territory: " + report.summary());
                                    return Math.max(1, report.territoryAnchorsCreated);
                                })))));

        populate.then(Commands.literal("territory_for_my_org")
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 128))
                        .executes(context -> debug(context.getSource(), source -> {
                            ServerPlayer player = source.getPlayerOrException();
                            var report = generator(source).populateTerritoryForPlayerOrganization(
                                    player,
                                    IntegerArgumentType.getInteger(context, "count"),
                                    5
                            );
                            send(source, "Generated territory for your organization: " + report.summary());
                            return Math.max(1, report.territoryAnchorsCreated);
                        }))
                        .then(Commands.argument("spacingChunks", IntegerArgumentType.integer(2, 64))
                                .executes(context -> debug(context.getSource(), source -> {
                                    ServerPlayer player = source.getPlayerOrException();
                                    var report = generator(source).populateTerritoryForPlayerOrganization(
                                            player,
                                            IntegerArgumentType.getInteger(context, "count"),
                                            IntegerArgumentType.getInteger(context, "spacingChunks")
                                    );
                                    send(source, "Generated territory for your organization: " + report.summary());
                                    return Math.max(1, report.territoryAnchorsCreated);
                                })))));

        debugRoot.then(populate);

        debugRoot.then(Commands.literal("profile")
                .then(Commands.literal("dump")
                        .executes(context -> debug(context.getSource(), source -> {
                            var snapshots = GuildEngineProfiler.snapshots();
                            if (snapshots.isEmpty()) {
                                send(source, "Profiler has no captured samples. Enable profiling and use dashboard/territory systems first.");
                                return 1;
                            }

                            send(source, "Guild Engine profiler samples:");
                            for (GuildEngineProfiler.Snapshot snapshot : snapshots) {
                                send(source, " - " + snapshot.name()
                                        + ": calls=" + snapshot.calls()
                                        + ", avg=" + millis(snapshot.averageNanos()) + "ms"
                                        + ", max=" + millis(snapshot.maxNanos()) + "ms"
                                        + ", total=" + millis(snapshot.totalNanos()) + "ms");
                            }
                            return snapshots.size();
                        })))
                .then(Commands.literal("clear")
                        .executes(context -> debug(context.getSource(), source -> {
                            GuildEngineProfiler.clear();
                            send(source, "Cleared Guild Engine profiler samples.");
                            return 1;
                        }))));

        dispatcher.register(Commands.literal("guildengine").then(debugRoot));
    }

    private static int debug(CommandSourceStack source, DebugCommand command) throws CommandSyntaxException {
        if (!debugEnabled()) {
            source.sendFailure(Component.literal(
                    "Guild Engine debug commands are disabled. Enable debug.enableDebugCommands in this world's server config, then reload/restart."
            ));
            return 0;
        }

        return command.run(source);
    }

    private static boolean debugEnabled() {
        try {
            return Config.ENABLE_DEBUG_COMMANDS.get();
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    private static GuildEngineDebugDataGenerator generator(CommandSourceStack source) {
        return new GuildEngineDebugDataGenerator(source.getServer());
    }

    private static void sendHelp(CommandSourceStack source) {
        send(source, "Guild Engine debug commands:");
        send(source, " - /guildengine debug stats");
        send(source, " - /guildengine debug populate all <orgs> <membersPerOrg>");
        send(source, " - /guildengine debug populate orgs <orgs> <membersPerOrg>");
        send(source, " - /guildengine debug populate player_org");
        send(source, " - /guildengine debug populate players <membersPerOrg>");
        send(source, " - /guildengine debug populate alliances <count>");
        send(source, " - /guildengine debug populate alliance_requests <count>");
        send(source, " - /guildengine debug populate chats <messagesPerOrg>");
        send(source, " - /guildengine debug populate treasury <slotsPerOrg>");
        send(source, " - /guildengine debug populate missions <missionsPerOrg>");
        send(source, " - /guildengine debug populate territory <anchorsPerOrg> [spacingChunks]");
        send(source, " - /guildengine debug populate territory_for_my_org <count> [spacingChunks]");
        send(source, " - /guildengine debug invite_me <count>");
        send(source, " - /guildengine debug join_first");
        send(source, " - /guildengine debug claim_debug_org");
        send(source, " - /guildengine debug profile dump");
        send(source, " - /guildengine debug profile clear");
        send(source, " - /guildengine debug clear");
    }

    private static void send(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
    }

    private static String millis(long nanos) {
        return String.format(Locale.ROOT, "%.3f", nanos / 1_000_000.0D);
    }

    @FunctionalInterface
    private interface DebugCommand {
        int run(CommandSourceStack source) throws CommandSyntaxException;
    }
}
