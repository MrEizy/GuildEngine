package net.zic.guildengine.config;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class Config {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLE_TRUE_CLAIMING;

    public static final ModConfigSpec.ConfigValue<String> ORGANIZATION_SINGULAR;
    public static final ModConfigSpec.ConfigValue<String> ORGANIZATION_PLURAL;
    public static final ModConfigSpec.ConfigValue<String> LEADER_TITLE;

    public static final ModConfigSpec.BooleanValue ENABLE_CHAT;
    public static final ModConfigSpec.IntValue CHAT_HISTORY_LIMIT;
    public static final ModConfigSpec.BooleanValue ENABLE_TREASURY;
    public static final ModConfigSpec.BooleanValue ENABLE_MISSIONS;
    public static final ModConfigSpec.BooleanValue ENABLE_TERRITORY;
    public static final ModConfigSpec.BooleanValue ENABLE_ALLIANCES;
    public static final ModConfigSpec.BooleanValue ENABLE_EMBLEMS;

    public static final ModConfigSpec.IntValue MAX_ORGANIZATIONS;
    public static final ModConfigSpec.IntValue MAX_MEMBERS;
    public static final ModConfigSpec.IntValue MAX_CUSTOM_ROLES;
    public static final ModConfigSpec.IntValue MAX_PENDING_INVITATIONS_PER_ORGANIZATION;
    public static final ModConfigSpec.IntValue MAX_ACTIVITY_LOG_ENTRIES;
    public static final ModConfigSpec.BooleanValue DEFAULT_FRIENDLY_FIRE;

    public static final ModConfigSpec.ConfigValue<List<? extends String>> ORGANIZATION_TIER_IDS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ORGANIZATION_TIER_DISPLAY_NAMES;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_MAXIMUM_MEMBERS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_TREASURY_SLOTS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_TREASURY_STACK_LIMITS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_MAXIMUM_ACTIVE_MISSIONS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_MAXIMUM_STANDARDS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_MAXIMUM_CUSTOM_ROLES;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_REQUIRED_MEMBERS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ORGANIZATION_TIER_UPGRADE_ITEM_IDS;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> ORGANIZATION_TIER_UPGRADE_ITEM_COUNTS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ORGANIZATION_TIER_DEFINITIONS;

    public static final ModConfigSpec.IntValue MAX_MISSION_OBJECTIVE_AMOUNT;
    public static final ModConfigSpec.IntValue MAX_MISSION_DEADLINE_MINUTES;
    public static final ModConfigSpec.IntValue MISSION_VISIT_RADIUS;
    public static final ModConfigSpec.IntValue MAX_ACTIVE_MISSIONS_PER_ORGANIZATION;
    public static final ModConfigSpec.IntValue MAX_ACTIVE_MISSIONS_PER_MEMBER;
    public static final ModConfigSpec.IntValue MAX_RETAINED_MISSIONS_PER_ORGANIZATION;
    public static final ModConfigSpec.IntValue MAX_MISSIONS_SENT_TO_DASHBOARD;
    public static final ModConfigSpec.BooleanValue ALLOW_AUTOMATIC_MISSION_COMPLETION;
    public static final ModConfigSpec.BooleanValue ALLOW_ITEM_MISSION_REWARDS;

    public static final ModConfigSpec.IntValue TREASURY_BASE_SLOTS;
    public static final ModConfigSpec.IntValue TREASURY_MAX_SLOTS;
    public static final ModConfigSpec.IntValue TREASURY_MAX_STACK_LIMIT;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TREASURY_CATEGORY_IDS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TREASURY_CATEGORY_DISPLAY_NAMES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> TREASURY_CATEGORY_TAGS;
    public static final ModConfigSpec.BooleanValue TREASURY_ALLOW_MEMBER_VIEWING;
    public static final ModConfigSpec.BooleanValue TREASURY_ALLOW_MEMBER_DEPOSITS;

    public static final ModConfigSpec.IntValue MAX_FLAGS_PER_ORGANIZATION;
    public static final ModConfigSpec.IntValue FLAG_TIER_ONE_RADIUS_CHUNKS;
    public static final ModConfigSpec.IntValue FLAG_TIER_TWO_RADIUS_CHUNKS;
    public static final ModConfigSpec.IntValue FLAG_TIER_THREE_RADIUS_CHUNKS;
    public static final ModConfigSpec.IntValue FLAG_TIER_FOUR_RADIUS_CHUNKS;
    public static final ModConfigSpec.BooleanValue PROTECT_FLAGS_FROM_OUTSIDERS;
    public static final ModConfigSpec.BooleanValue ALLOW_OVERLAPPING_INFLUENCE;
    public static final ModConfigSpec.BooleanValue ALLOW_TAGGED_STANDARD_BLOCKS;
    public static final ModConfigSpec.BooleanValue SHOW_TERRITORY_ENTRY_MESSAGES;
    public static final ModConfigSpec.IntValue TERRITORY_QUERY_MAX_RADIUS_CHUNKS;
    public static final ModConfigSpec.IntValue TERRITORY_MAP_MAX_RADIUS_CHUNKS;
    public static final ModConfigSpec.IntValue TERRITORY_MAP_MAX_CHUNKS_PER_REQUEST;
    public static final ModConfigSpec.IntValue TERRITORY_MAP_SAMPLES_PER_CHUNK;

    public static final ModConfigSpec.IntValue DASHBOARD_REFRESH_COOLDOWN_MS;
    public static final ModConfigSpec.IntValue TERRITORY_MAP_REFRESH_COOLDOWN_MS;
    public static final ModConfigSpec.IntValue MAX_ACTIVITY_LOG_SENT_TO_DASHBOARD;

    public static final ModConfigSpec.BooleanValue ENABLE_PROFILING;
    public static final ModConfigSpec.IntValue PROFILING_THRESHOLD_MS;
    public static final ModConfigSpec.BooleanValue ENABLE_DEBUG_COMMANDS;
    public static final ModConfigSpec.IntValue DEBUG_COMMAND_PERMISSION_LEVEL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("terminology");

        ORGANIZATION_SINGULAR = builder
                .comment("Singular displayed name for an organization, such as Guild, Sect or Party.")
                .translation("config.guildengine.server.organizationSingular")
                .define("organizationSingular", "Guild");

        ORGANIZATION_PLURAL = builder
                .comment("Plural displayed name for organizations, such as Guilds, Sects or Parties.")
                .translation("config.guildengine.server.organizationPlural")
                .define("organizationPlural", "Guilds");

        LEADER_TITLE = builder
                .comment("Displayed title for the owner or leader of an organization.")
                .translation("config.guildengine.server.leaderTitle")
                .define("leaderTitle", "Guild Master");

        builder.pop();

        builder.push("features");

        ENABLE_CHAT = builder
                .comment("Enable private organization chat.")
                .translation("config.guildengine.server.chat")
                .define("chat", true);

        CHAT_HISTORY_LIMIT = builder
                .comment("Number of recent organization chat messages saved and replayed when members open chat.")
                .translation("config.guildengine.server.chatHistoryLimit")
                .defineInRange("chatHistoryLimit", 30, 10, 200);

        ENABLE_TREASURY = builder
                .comment("Enable the organization treasury system.")
                .translation("config.guildengine.server.treasury")
                .define("treasury", true);

        ENABLE_MISSIONS = builder
                .comment("Enable missions assigned within organizations.")
                .translation("config.guildengine.server.missions")
                .define("missions", true);

        ENABLE_TERRITORY = builder
                .comment("Enable organization influence projected through placed standards.")
                .translation("config.guildengine.server.territory")
                .define("territory", true);

        ENABLE_TRUE_CLAIMING = builder
                .comment(
                        "Should true claiming be on or off.",
                        "True Claiming is so no one but your organization can break/open/place in your territory."
                )
                .translation("config.guildengine.server.enableTrueClaiming")
                .define("trueClaiming", false);

        ENABLE_ALLIANCES = builder
                .comment("Enable relations and alliances between organizations.")
                .translation("config.guildengine.server.alliances")
                .define("alliances", true);

        ENABLE_EMBLEMS = builder
                .comment("Enable organization emblem customization.")
                .translation("config.guildengine.server.emblems")
                .define("emblems", true);

        builder.pop();

        builder.push("rules");

        MAX_ORGANIZATIONS = builder
                .comment("Hard server upper limit for organizations saved in one world.")
                .translation("config.guildengine.server.maxOrganizations")
                .defineInRange("maxOrganizations", 128, 1, 10000);

        MAX_MEMBERS = builder
                .comment("Hard server upper limit for members in one organization. Set this at or above all organization tier allowances.")
                .translation("config.guildengine.server.maxMembers")
                .defineInRange("maxMembers", 64, 2, 1000);

        MAX_CUSTOM_ROLES = builder
                .comment("Hard server upper limit for custom roles. Active organization tiers can grant allowances below this limit.")
                .translation("config.guildengine.server.maxCustomRoles")
                .defineInRange("maxCustomRoles", 6, 0, 64);

        MAX_PENDING_INVITATIONS_PER_ORGANIZATION = builder
                .comment("Maximum pending invitations one organization may keep at once.")
                .translation("config.guildengine.server.maxPendingInvitationsPerOrganization")
                .defineInRange("maxPendingInvitationsPerOrganization", 64, 0, 1000);

        MAX_ACTIVITY_LOG_ENTRIES = builder
                .comment("Maximum activity log entries retained per organization.")
                .translation("config.guildengine.server.maxActivityLogEntries")
                .defineInRange("maxActivityLogEntries", 300, 25, 5000);

        DEFAULT_FRIENDLY_FIRE = builder
                .comment("Default friendly fire setting for newly created organizations.")
                .translation("config.guildengine.server.defaultFriendlyFire")
                .define("defaultFriendlyFire", false);

        builder.pop();

        builder.push("organizationTiers");

        ORGANIZATION_TIER_IDS = builder
                .comment(
                        "Ordered tier ids. Add or remove entries here, then keep each other organizationTiers list in the same order.",
                        "Each id should be unique; duplicate ids after the first are ignored. The first tier is assigned to organizations without saved tier data."
                )
                .translation("config.guildengine.server.organizationTierIds")
                .defineList("ids", List.of(
                        "founding",
                        "established",
                        "renowned",
                        "legendary"
                ), Config::isValidTierId);

        ORGANIZATION_TIER_DISPLAY_NAMES = builder
                .comment("Display name for each tier id, in the same order as organizationTiers.ids.")
                .translation("config.guildengine.server.organizationTierDisplayNames")
                .defineList("displayNames", List.of(
                        "Founding Guild",
                        "Established Guild",
                        "Renowned Guild",
                        "Legendary Guild"
                ), Config::isValidTierDisplayName);

        ORGANIZATION_TIER_MAXIMUM_MEMBERS = builder
                .comment("Member allowance granted by each tier, capped by rules.maxMembers.")
                .translation("config.guildengine.server.organizationTierMaximumMembers")
                .defineList("maximumMembers", List.of(20, 32, 48, 64), value -> isIntegerWithin(value, 2, 1000));

        ORGANIZATION_TIER_TREASURY_SLOTS = builder
                .comment("Treasury slot allowance granted by each tier, capped by treasury.maxSlots.")
                .translation("config.guildengine.server.organizationTierTreasurySlots")
                .defineList("treasurySlots", List.of(54, 81, 108, 144), value -> isIntegerWithin(value, 9, 540));

        ORGANIZATION_TIER_TREASURY_STACK_LIMITS = builder
                .comment("Maximum item count allowed in one treasury stack for each tier, capped by treasury.maxStackLimit.")
                .translation("config.guildengine.server.organizationTierTreasuryStackLimits")
                .defineList("treasuryStackLimits", List.of(64, 80, 96, 99), value -> isIntegerWithin(value, 1, 99));

        ORGANIZATION_TIER_MAXIMUM_ACTIVE_MISSIONS = builder
                .comment("Active mission allowance granted by each tier, capped by missions.maximumActiveMissionsPerOrganization.")
                .translation("config.guildengine.server.organizationTierMaximumActiveMissions")
                .defineList("maximumActiveMissions", List.of(32, 40, 52, 64), value -> isIntegerWithin(value, 1, 64));

        ORGANIZATION_TIER_MAXIMUM_STANDARDS = builder
                .comment("Standard allowance granted by each tier, capped by territory.maximumFlagsPerOrganization.")
                .translation("config.guildengine.server.organizationTierMaximumStandards")
                .defineList("maximumStandards", List.of(3, 4, 6, 8), value -> isIntegerWithin(value, 0, 128));

        ORGANIZATION_TIER_MAXIMUM_CUSTOM_ROLES = builder
                .comment("Intermediate custom role allowance granted by each tier, capped by rules.maxCustomRoles.")
                .translation("config.guildengine.server.organizationTierMaximumCustomRoles")
                .defineList("maximumCustomRoles", List.of(3, 4, 5, 6), value -> isIntegerWithin(value, 0, 64));

        ORGANIZATION_TIER_REQUIRED_MEMBERS = builder
                .comment("Member count required to advance into each tier. The first entry is usually 0.")
                .translation("config.guildengine.server.organizationTierRequiredMembers")
                .defineList("requiredMembers", List.of(0, 5, 12, 24), value -> isIntegerWithin(value, 0, 1000));

        ORGANIZATION_TIER_UPGRADE_ITEM_IDS = builder
                .comment("Optional item id required to advance into each tier. Leave an entry blank for a free upgrade.")
                .translation("config.guildengine.server.organizationTierUpgradeItemIds")
                .defineList("upgradeItemIds", List.of("", "", "", ""), Config::isValidUpgradeItemId);

        ORGANIZATION_TIER_UPGRADE_ITEM_COUNTS = builder
                .comment("Item count required to advance into each tier. Use 0 when the matching upgradeItemIds entry is blank.")
                .translation("config.guildengine.server.organizationTierUpgradeItemCounts")
                .defineList("upgradeItemCounts", List.of(0, 0, 0, 0), value -> isIntegerWithin(value, 0, 100000));

        ORGANIZATION_TIER_DEFINITIONS = builder
                .comment(
                        "Deprecated fallback for old Guild Engine configs. Leave empty unless you need to temporarily recover an older pipe-delimited tier ladder.",
                        "New servers should edit the separate organizationTiers lists above instead.",
                        "Legacy format: id|displayName|maxMembers|treasurySlots|maxActiveMissions|maxStandards|maxCustomRoles|requiredMembers|upgradeItemId|upgradeItemCount"
                )
                .translation("config.guildengine.server.organizationTierLegacyDefinitions")
                .defineList("definitions", List.of(), Config::isValidOrganizationTierDefinition);

        builder.pop();

        builder.push("missions");

        MAX_MISSION_OBJECTIVE_AMOUNT = builder
                .comment("Maximum target count for automatically tracked kill or gather objectives.")
                .translation("config.guildengine.server.maximumObjectiveAmount")
                .defineInRange("maximumObjectiveAmount", 999, 1, 100000);

        MAX_MISSION_DEADLINE_MINUTES = builder
                .comment("Maximum optional mission deadline in real-world minutes. 0 on a mission means no deadline.")
                .translation("config.guildengine.server.maximumDeadlineMinutes")
                .defineInRange("maximumDeadlineMinutes", 10080, 1, 525600);

        MISSION_VISIT_RADIUS = builder
                .comment("Radius in blocks used by newly created Visit Location missions.")
                .translation("config.guildengine.server.visitLocationRadius")
                .defineInRange("visitLocationRadius", 8, 1, 128);

        MAX_ACTIVE_MISSIONS_PER_ORGANIZATION = builder
                .comment("Hard server upper limit for non-terminal missions in one organization. Active tiers can grant allowances below this limit.")
                .translation("config.guildengine.server.maximumActiveMissionsPerOrganization")
                .defineInRange("maximumActiveMissionsPerOrganization", 64, 1, 64);

        MAX_ACTIVE_MISSIONS_PER_MEMBER = builder
                .comment("Maximum number of non-terminal assigned missions one member may hold at once.")
                .translation("config.guildengine.server.maximumActiveMissionsPerMember")
                .defineInRange("maximumActiveMissionsPerMember", 8, 1, 64);

        MAX_RETAINED_MISSIONS_PER_ORGANIZATION = builder
                .comment("Maximum missions retained per organization. Terminal missions are trimmed first; active missions are preserved.")
                .translation("config.guildengine.server.maxRetainedMissionsPerOrganization")
                .defineInRange("maxRetainedMissionsPerOrganization", 128, 16, 2000);

        MAX_MISSIONS_SENT_TO_DASHBOARD = builder
                .comment("Maximum missions sent in one dashboard payload.")
                .translation("config.guildengine.server.maxMissionsSentToDashboard")
                .defineInRange("maxMissionsSentToDashboard", 64, 8, 512);

        ALLOW_AUTOMATIC_MISSION_COMPLETION = builder
                .comment("Allow creators to mark verified tracked objectives as completed automatically.")
                .translation("config.guildengine.server.allowAutomaticCompletion")
                .define("allowAutomaticCompletion", true);

        ALLOW_ITEM_MISSION_REWARDS = builder
                .comment(
                        "Allow missions to reserve a real item reward from the treasury or creator inventory.",
                        "Reserved items remain in protected mission escrow until claimed or returned."
                )
                .translation("config.guildengine.server.allowItemRewards")
                .define("allowItemRewards", true);

        builder.pop();

        builder.push("treasury");

        TREASURY_BASE_SLOTS = builder
                .comment(
                        "Legacy baseline retained for compatibility with existing server configuration files.",
                        "Organization tier definitions determine usable capacity up to treasury.maxSlots."
                )
                .translation("config.guildengine.server.treasuryBaseSlots")
                .defineInRange("baseSlots", 54, 9, 540);

        TREASURY_MAX_SLOTS = builder
                .comment("Hard server upper limit for organization treasury capacity.")
                .translation("config.guildengine.server.treasuryMaxSlots")
                .defineInRange("maxSlots", 216, 9, 540);

        TREASURY_MAX_STACK_LIMIT = builder
                .comment("Hard server upper limit for item count in one treasury slot. Non-stackable items remain limited to one per slot.")
                .translation("config.guildengine.server.treasuryMaxStackLimit")
                .defineInRange("maxStackLimit", 99, 1, 99);

        TREASURY_CATEGORY_IDS = builder
                .comment(
                        "Ordered treasury category ids used by the dashboard filter.",
                        "Add or remove entries here, then keep treasury.categoryDisplayNames and treasury.categoryTags in the same order.",
                        "The ids all and other are reserved by the dashboard."
                )
                .translation("config.guildengine.server.treasuryCategoryIds")
                .defineList("categoryIds", List.of(
                        "herbs_plants",
                        "currency",
                        "weapons_tools",
                        "materials",
                        "food"
                ), Config::isValidTreasuryCategoryId);

        TREASURY_CATEGORY_DISPLAY_NAMES = builder
                .comment("Display name for each treasury category id, in the same order as treasury.categoryIds.")
                .translation("config.guildengine.server.treasuryCategoryDisplayNames")
                .defineList("categoryDisplayNames", List.of(
                        "Herbs/Plants",
                        "Currency",
                        "Weapons/Tools",
                        "Materials",
                        "Food"
                ), Config::isValidTreasuryCategoryDisplayName);

        TREASURY_CATEGORY_TAGS = builder
                .comment(
                        "Comma-separated item tag ids used to match each treasury category.",
                        "Use item tags without a leading #, such as minecraft:flowers or c:ingots.",
                        "Empty or unknown tags are ignored, so modpacks can add tags from optional dependencies."
                )
                .translation("config.guildengine.server.treasuryCategoryTags")
                .defineList("categoryTags", List.of(
                        "minecraft:flowers,minecraft:saplings,minecraft:leaves,minecraft:crops",
                        "c:coins,c:gems,forge:coins,forge:gems",
                        "minecraft:swords,minecraft:axes,minecraft:pickaxes,minecraft:shovels,minecraft:hoes,minecraft:tools,minecraft:arrows",
                        "c:ingots,c:nuggets,c:dusts,c:gems,c:raw_materials,forge:ingots,forge:nuggets,forge:dusts,forge:gems,forge:raw_materials",
                        "minecraft:meat,minecraft:fishes"
                ), Config::isValidTreasuryCategoryTags);

        TREASURY_ALLOW_MEMBER_VIEWING = builder
                .comment("Allow all organization members to view treasury contents.")
                .translation("config.guildengine.server.treasuryAllowMemberViewing")
                .define("allowMemberViewing", true);

        TREASURY_ALLOW_MEMBER_DEPOSITS = builder
                .comment("Allow all organization members to contribute items. Withdrawals still require an explicit role permission.")
                .translation("config.guildengine.server.treasuryAllowMemberDeposits")
                .define("allowMemberDeposits", true);

        builder.pop();

        builder.push("territory");

        MAX_FLAGS_PER_ORGANIZATION = builder
                .comment("Hard server upper limit for standards. Active organization tiers can grant allowances below this limit.")
                .translation("config.guildengine.server.maximumFlagsPerOrganization")
                .defineInRange("maximumFlagsPerOrganization", 8, 0, 128);

        FLAG_TIER_ONE_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks for a Tier I standard. 0 means only the standard's chunk.")
                .translation("config.guildengine.server.tierOneRadiusChunks")
                .defineInRange("tierOneRadiusChunks", 0, 0, 32);

        FLAG_TIER_TWO_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks reserved for Tier II upgrades.")
                .translation("config.guildengine.server.tierTwoRadiusChunks")
                .defineInRange("tierTwoRadiusChunks", 1, 0, 32);

        FLAG_TIER_THREE_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks reserved for Tier III upgrades.")
                .translation("config.guildengine.server.tierThreeRadiusChunks")
                .defineInRange("tierThreeRadiusChunks", 2, 0, 32);

        FLAG_TIER_FOUR_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks reserved for Tier IV upgrades.")
                .translation("config.guildengine.server.tierFourRadiusChunks")
                .defineInRange("tierFourRadiusChunks", 3, 0, 32);

        PROTECT_FLAGS_FROM_OUTSIDERS = builder
                .comment("Prevent players without standard-management permission in the owning organization from breaking standard blocks.")
                .translation("config.guildengine.server.protectFlagsFromOutsiders")
                .define("protectFlagsFromOutsiders", true);

        ALLOW_OVERLAPPING_INFLUENCE = builder
                .comment("Allow the influence ranges of standards belonging to different organizations to overlap.")
                .translation("config.guildengine.server.allowOverlappingInfluence")
                .define("allowOverlappingInfluence", true);

        ALLOW_TAGGED_STANDARD_BLOCKS = builder
                .comment(
                        "Allow blocks in the guildengine:organization_standards block tag to establish standards.",
                        "The built-in Guild Engine standard remains the only one that renders an emblem."
                )
                .translation("config.guildengine.server.allowTaggedStandardBlocks")
                .define("allowTaggedStandardBlocks", true);

        SHOW_TERRITORY_ENTRY_MESSAGES = builder
                .comment("Show an action-bar notice when players cross into allied or foreign projected influence.")
                .translation("config.guildengine.server.showTerritoryEntryMessages")
                .define("showTerritoryEntryMessages", true);

        TERRITORY_QUERY_MAX_RADIUS_CHUNKS = builder
                .comment("Hard upper limit for territory influence radius used by query indexes, even if tier radii are configured higher.")
                .translation("config.guildengine.server.territoryQueryMaxRadiusChunks")
                .defineInRange("queryMaxRadiusChunks", 16, 0, 64);

        TERRITORY_MAP_MAX_RADIUS_CHUNKS = builder
                .comment("Maximum territory atlas radius accepted from dashboard map requests.")
                .translation("config.guildengine.server.territoryMapMaxRadiusChunks")
                .defineInRange("mapMaxRadiusChunks", 32, 3, 32);

        TERRITORY_MAP_MAX_CHUNKS_PER_REQUEST = builder
                .comment("Maximum chunks sampled for one territory atlas payload. The requested radius is reduced when needed.")
                .translation("config.guildengine.server.territoryMapMaxChunksPerRequest")
                .defineInRange("mapMaxChunksPerRequest", 4225, 49, 4225);

        TERRITORY_MAP_SAMPLES_PER_CHUNK = builder
                .comment("Maximum terrain samples per chunk used for territory atlas terrain shading.")
                .translation("config.guildengine.server.territoryMapSamplesPerChunk")
                .defineInRange("mapSamplesPerChunk", 16, 1, 16);

        builder.pop();

        builder.push("dashboard");

        DASHBOARD_REFRESH_COOLDOWN_MS = builder
                .comment("Minimum milliseconds between dashboard refresh requests accepted from one player. 0 disables this throttle.")
                .translation("config.guildengine.server.dashboardRefreshCooldownMillis")
                .defineInRange("refreshCooldownMillis", 150, 0, 10000);

        TERRITORY_MAP_REFRESH_COOLDOWN_MS = builder
                .comment("Minimum milliseconds between territory map refresh requests accepted from one player. 0 disables this throttle.")
                .translation("config.guildengine.server.territoryMapRefreshCooldownMillis")
                .defineInRange("territoryMapRefreshCooldownMillis", 300, 0, 10000);

        MAX_ACTIVITY_LOG_SENT_TO_DASHBOARD = builder
                .comment("Maximum activity entries sent in one dashboard payload.")
                .translation("config.guildengine.server.maxActivityLogSentToDashboard")
                .defineInRange("maxActivityLogSentToDashboard", 200, 10, 1000);

        builder.pop();

        builder.push("debug");

        ENABLE_PROFILING = builder
                .comment("Enable lightweight Guild Engine hotspot timing logs. Keep this disabled for normal play.")
                .translation("config.guildengine.server.enableProfiling")
                .define("enableProfiling", false);

        PROFILING_THRESHOLD_MS = builder
                .comment("Only log profiled operations that take at least this many milliseconds.")
                .translation("config.guildengine.server.profilingThresholdMillis")
                .defineInRange("profilingThresholdMillis", 25, 0, 10000);

        ENABLE_DEBUG_COMMANDS = builder
                .comment("Enable Guild Engine debug and stress-test commands. Leave disabled on normal servers.")
                .translation("config.guildengine.server.enableDebugCommands")
                .define("enableDebugCommands", false);

        DEBUG_COMMAND_PERMISSION_LEVEL = builder
                .comment("Required operator permission level for Guild Engine debug commands when they are enabled.")
                .translation("config.guildengine.server.debugCommandPermissionLevel")
                .defineInRange("debugCommandPermissionLevel", 2, 0, 4);

        builder.pop();

        SPEC = builder.build();
    }

    private static boolean isValidTierId(Object value) {
        return value instanceof String entry && entry.strip().matches("[a-z0-9_-]{1,32}");
    }

    private static boolean isValidTierDisplayName(Object value) {
        return value instanceof String entry && !entry.isBlank() && entry.strip().length() <= 48;
    }

    private static boolean isValidUpgradeItemId(Object value) {
        return value instanceof String entry && entry.strip().length() <= 128;
    }

    private static boolean isValidTreasuryCategoryId(Object value) {
        return value instanceof String entry
                && entry.strip().matches("[a-z0-9_-]{1,32}")
                && !"all".equals(entry.strip())
                && !"other".equals(entry.strip());
    }

    private static boolean isValidTreasuryCategoryDisplayName(Object value) {
        return value instanceof String entry && !entry.isBlank() && entry.strip().length() <= 32;
    }

    private static boolean isValidTreasuryCategoryTags(Object value) {
        if (!(value instanceof String entry) || entry.length() > 512) {
            return false;
        }

        if (entry.isBlank()) {
            return true;
        }

        for (String rawTag : entry.split(",")) {
            String tag = rawTag.strip();
            if (tag.startsWith("#")) {
                tag = tag.substring(1).strip();
            }
            if (tag.isEmpty()) {
                continue;
            }
            try {
                Identifier.parse(tag);
            } catch (RuntimeException exception) {
                return false;
            }
        }

        return true;
    }

    private static boolean isIntegerWithin(Object value, int minimum, int maximum) {
        return value instanceof Integer integer && within(integer, minimum, maximum);
    }

    private static boolean isValidOrganizationTierDefinition(Object value) {
        if (!(value instanceof String entry)) {
            return false;
        }

        String[] parts = entry.split("\\|", -1);
        if (parts.length != 10
                || !parts[0].strip().matches("[a-z0-9_-]{1,32}")
                || parts[1].isBlank()
                || parts[1].strip().length() > 48) {
            return false;
        }

        try {
            int upgradeItemCount = Integer.parseInt(parts[9].strip());
            String upgradeItemId = parts[8].strip();
            boolean freeUpgrade = upgradeItemId.isEmpty() && upgradeItemCount == 0;
            boolean itemCost = !upgradeItemId.isEmpty() && upgradeItemCount > 0;

            return within(Integer.parseInt(parts[2].strip()), 2, 1000)
                    && within(Integer.parseInt(parts[3].strip()), 9, 540)
                    && within(Integer.parseInt(parts[4].strip()), 1, 64)
                    && within(Integer.parseInt(parts[5].strip()), 0, 128)
                    && within(Integer.parseInt(parts[6].strip()), 0, 64)
                    && within(Integer.parseInt(parts[7].strip()), 0, 1000)
                    && upgradeItemId.length() <= 128
                    && within(upgradeItemCount, 0, 100000)
                    && (freeUpgrade || itemCost);
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private static boolean within(int value, int minimum, int maximum) {
        return value >= minimum && value <= maximum;
    }

    private Config() {
    }
}
