package net.zic.guildengine;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.ConfigValue<String> ORGANIZATION_SINGULAR;
    public static final ModConfigSpec.ConfigValue<String> ORGANIZATION_PLURAL;
    public static final ModConfigSpec.ConfigValue<String> LEADER_TITLE;

    public static final ModConfigSpec.BooleanValue ENABLE_CHAT;
    public static final ModConfigSpec.BooleanValue ENABLE_TREASURY;
    public static final ModConfigSpec.BooleanValue ENABLE_MISSIONS;
    public static final ModConfigSpec.BooleanValue ENABLE_TERRITORY;
    public static final ModConfigSpec.BooleanValue ENABLE_ALLIANCES;
    public static final ModConfigSpec.BooleanValue ENABLE_EMBLEMS;

    public static final ModConfigSpec.IntValue MAX_MEMBERS;
    public static final ModConfigSpec.IntValue MAX_CUSTOM_ROLES;
    public static final ModConfigSpec.BooleanValue DEFAULT_FRIENDLY_FIRE;
    public static final ModConfigSpec.IntValue MAX_MISSION_OBJECTIVE_AMOUNT;
    public static final ModConfigSpec.IntValue MAX_MISSION_DEADLINE_MINUTES;
    public static final ModConfigSpec.IntValue MISSION_VISIT_RADIUS;
    public static final ModConfigSpec.IntValue MAX_ACTIVE_MISSIONS_PER_ORGANIZATION;
    public static final ModConfigSpec.IntValue MAX_ACTIVE_MISSIONS_PER_MEMBER;
    public static final ModConfigSpec.BooleanValue ALLOW_AUTOMATIC_MISSION_COMPLETION;
    public static final ModConfigSpec.BooleanValue ALLOW_ITEM_MISSION_REWARDS;

    public static final ModConfigSpec.IntValue TREASURY_BASE_SLOTS;
    public static final ModConfigSpec.IntValue TREASURY_MAX_SLOTS;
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

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("terminology");

        ORGANIZATION_SINGULAR = builder
                .comment("Singular displayed name for an organization, such as Guild, Sect or Party.")
                .define("organizationSingular", "Guild");

        ORGANIZATION_PLURAL = builder
                .comment("Plural displayed name for organizations, such as Guilds, Sects or Parties.")
                .define("organizationPlural", "Guilds");

        LEADER_TITLE = builder
                .comment("Displayed title for the owner or leader of an organization.")
                .define("leaderTitle", "Guild Master");

        builder.pop();

        builder.push("features");

        ENABLE_CHAT = builder
                .comment("Enable private organization chat.")
                .define("chat", true);

        ENABLE_TREASURY = builder
                .comment("Enable the organization treasury system.")
                .define("treasury", true);

        ENABLE_MISSIONS = builder
                .comment("Enable missions assigned within organizations.")
                .define("missions", true);

        ENABLE_TERRITORY = builder
                .comment("Enable organization influence projected through placed standards.")
                .define("territory", true);

        ENABLE_ALLIANCES = builder
                .comment("Enable relations and alliances between organizations.")
                .define("alliances", true);

        ENABLE_EMBLEMS = builder
                .comment("Enable organization emblem customization.")
                .define("emblems", true);

        builder.pop();

        builder.push("rules");

        MAX_MEMBERS = builder
                .comment("Maximum number of members allowed in one organization.")
                .defineInRange("maxMembers", 20, 2, 1000);

        MAX_CUSTOM_ROLES = builder
                .comment("Maximum number of custom roles that an organization may create.")
                .defineInRange("maxCustomRoles", 3, 0, 64);

        DEFAULT_FRIENDLY_FIRE = builder
                .comment("Default friendly fire setting for newly created organizations.")
                .define("defaultFriendlyFire", false);

        builder.pop();

        builder.push("missions");

        MAX_MISSION_OBJECTIVE_AMOUNT = builder
                .comment("Maximum target count for automatically tracked kill or gather objectives.")
                .defineInRange("maximumObjectiveAmount", 999, 1, 100000);

        MAX_MISSION_DEADLINE_MINUTES = builder
                .comment("Maximum optional mission deadline in real-world minutes. 0 on a mission means no deadline.")
                .defineInRange("maximumDeadlineMinutes", 10080, 1, 525600);

        MISSION_VISIT_RADIUS = builder
                .comment("Radius in blocks used by newly created Visit Location missions.")
                .defineInRange("visitLocationRadius", 8, 1, 128);

        MAX_ACTIVE_MISSIONS_PER_ORGANIZATION = builder
                .comment("Maximum number of non-terminal missions one organization may have at once.")
                .defineInRange("maximumActiveMissionsPerOrganization", 32, 1, 64);

        MAX_ACTIVE_MISSIONS_PER_MEMBER = builder
                .comment("Maximum number of non-terminal assigned missions one member may hold at once.")
                .defineInRange("maximumActiveMissionsPerMember", 8, 1, 64);

        ALLOW_AUTOMATIC_MISSION_COMPLETION = builder
                .comment("Allow creators to mark verified tracked objectives as completed automatically.")
                .define("allowAutomaticCompletion", true);

        ALLOW_ITEM_MISSION_REWARDS = builder
                .comment(
                        "Allow missions to reserve a real item reward from the treasury or creator inventory.",
                        "Reserved items remain in protected mission escrow until claimed or returned."
                )
                .define("allowItemRewards", true);

        builder.pop();

        builder.push("treasury");

        TREASURY_BASE_SLOTS = builder
                .comment(
                        "Usable treasury slot count before organization tiers are implemented.",
                        "Future organization tiers may grant up to treasuryMaxSlots."
                )
                .defineInRange("baseSlots", 54, 9, 540);

        TREASURY_MAX_SLOTS = builder
                .comment("Hard server upper limit for organization treasury capacity.")
                .defineInRange("maxSlots", 216, 9, 540);

        TREASURY_ALLOW_MEMBER_VIEWING = builder
                .comment("Allow all organization members to view treasury contents unless role rules are made stricter later.")
                .define("allowMemberViewing", true);

        TREASURY_ALLOW_MEMBER_DEPOSITS = builder
                .comment("Allow all organization members to contribute items. Withdrawals still require an explicit role permission.")
                .define("allowMemberDeposits", true);

        builder.pop();

        builder.push("territory");

        MAX_FLAGS_PER_ORGANIZATION = builder
                .comment("Maximum number of physical standards one organization may establish.")
                .defineInRange("maximumFlagsPerOrganization", 3, 0, 128);

        FLAG_TIER_ONE_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks for a Tier I standard. 0 means only the standard's chunk.")
                .defineInRange("tierOneRadiusChunks", 0, 0, 32);

        FLAG_TIER_TWO_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks reserved for future Tier II upgrades.")
                .defineInRange("tierTwoRadiusChunks", 1, 0, 32);

        FLAG_TIER_THREE_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks reserved for future Tier III upgrades.")
                .defineInRange("tierThreeRadiusChunks", 2, 0, 32);

        FLAG_TIER_FOUR_RADIUS_CHUNKS = builder
                .comment("Influence radius in chunks reserved for future Tier IV upgrades.")
                .defineInRange("tierFourRadiusChunks", 3, 0, 32);

        PROTECT_FLAGS_FROM_OUTSIDERS = builder
                .comment("Prevent players without standard-management permission in the owning organization from breaking standard blocks.")
                .define("protectFlagsFromOutsiders", true);

        ALLOW_OVERLAPPING_INFLUENCE = builder
                .comment(
                        "Allow the influence ranges of standards belonging to different organizations to overlap.",
                        "Recommended when standards are used as integration markers rather than land claims."
                )
                .define("allowOverlappingInfluence", true);

        ALLOW_TAGGED_STANDARD_BLOCKS = builder
                .comment(
                        "Allow blocks in the guildengine:organization_standards block tag to establish standards.",
                        "The built-in Guild Engine standard remains the only one that renders an emblem."
                )
                .define("allowTaggedStandardBlocks", true);

        SHOW_TERRITORY_ENTRY_MESSAGES = builder
                .comment("Show an action-bar notice when players cross into allied or foreign projected influence.")
                .define("showTerritoryEntryMessages", true);

        builder.pop();

        SPEC = builder.build();
    }

    private Config() {
    }
}
