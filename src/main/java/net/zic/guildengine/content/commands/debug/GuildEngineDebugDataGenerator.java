package net.zic.guildengine.content.commands.debug;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.features.activity.OrganizationActivityCategory;
import net.zic.guildengine.features.activity.OrganizationActivityLogger;
import net.zic.guildengine.features.alliance.OrganizationAlliance;
import net.zic.guildengine.features.alliance.AllianceRequest;
import net.zic.guildengine.features.chat.OrganizationChatMessage;
import net.zic.guildengine.features.mission.MissionObjective;
import net.zic.guildengine.features.mission.OrganizationMission;
import net.zic.guildengine.features.territory.TerritoryAnchor;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.features.territory.TerritoryTier;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.RecruitmentMode;
import net.zic.guildengine.organization.preset.OrganizationPreset;
import net.zic.guildengine.organization.tier.OrganizationTierCatalog;
import net.zic.guildengine.util.GuildEngineGuardrails;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class GuildEngineDebugDataGenerator {

    private static final String DEBUG_ORGANIZATION_PREFIX = "Debug Guild ";
    private static final String DEBUG_NAME_NAMESPACE = "guildengine-debug";
    private static final String[] MOTTO_PARTS = {
            "Latency is the enemy.",
            "Cache the stable, query the wild.",
            "Every frame has a price.",
            "Standards raised, benchmarks slain.",
            "No dashboard trebuchets.",
            "Tiny payloads, giant banners."
    };
    private static final String[] CHAT_LINES = {
            "Quartermaster says the treasury is weirdly shiny today.",
            "Can someone check the western standard before the next patrol?",
            "Mission board is busy today.",
            "Goblin sighted near the harbor payloads.",
            "Alliance envoy arrived with snacks and spreadsheets.",
            "Reminder: do not rebuild the kingdom, it is over.",
            "Territory map needs expansion tbh.",
            "My laptop can barely run this mod lol.",
            "Someone renamed all the chickens again.",
            "The treasury ate my cobblestone and returned emeralds :)."
    };
    private static final Item[] TREASURY_ITEMS = {
            Items.DIAMOND,
            Items.EMERALD,
            Items.IRON_INGOT,
            Items.GOLD_INGOT,
            Items.COPPER_INGOT,
            Items.REDSTONE,
            Items.LAPIS_LAZULI,
            Items.COAL,
            Items.BREAD,
            Items.ARROW,
            Items.OAK_LOG,
            Items.COBBLESTONE
    };

    private final GuildEngineSavedData data;
    private final long runSeed;

    public GuildEngineDebugDataGenerator(MinecraftServer server) {
        this.data = GuildEngineSavedData.get(server);
        this.runSeed = System.currentTimeMillis();
    }

    public PopulationReport populateAll(ServerPlayer anchorPlayer, int organizationCount, int membersPerOrganization) {
        PopulationReport report = new PopulationReport();
        report.merge(populateOrganizations(organizationCount, membersPerOrganization));
        report.merge(populateAlliances(Math.max(0, organizationCount - 1)));
        report.merge(populateAllianceRequests(Math.max(0, organizationCount / 2)));
        report.merge(populateChats(25));
        report.merge(populateTreasuries(24));
        report.merge(populateMissions(12));
        if (anchorPlayer != null) {
            report.merge(populateTerritory(anchorPlayer, 2, 5));
        }
        return report;
    }

    public PopulationReport populateOrganizations(int organizationCount, int membersPerOrganization) {
        PopulationReport report = new PopulationReport();
        int normalizedOrganizationCount = Math.max(0, organizationCount);
        int normalizedMembersPerOrganization = Math.max(1, membersPerOrganization);
        String runId = Long.toString(runSeed, 36).toUpperCase(Locale.ROOT);
        OrganizationPreset[] presets = OrganizationPreset.values();

        for (int organizationIndex = 0; organizationIndex < normalizedOrganizationCount; organizationIndex++) {
            String name = uniqueOrganizationName(runId, organizationIndex + 1);
            UUID ownerId = debugUuid(runId, organizationIndex, 0, "owner");
            String ownerName = fakePlayerName(organizationIndex + 1, 1);
            OrganizationPreset preset = presets[Math.floorMod(organizationIndex, presets.length)];
            Organization organization = Organization.create(
                    name,
                    ownerId,
                    ownerName,
                    Config.DEFAULT_FRIENDLY_FIRE.get(),
                    Math.max(normalizedMembersPerOrganization, Config.MAX_MEMBERS.get()),
                    Config.LEADER_TITLE.get(),
                    MOTTO_PARTS[Math.floorMod(organizationIndex, MOTTO_PARTS.length)],
                    preset
            );
            var tiers = OrganizationTierCatalog.tiers();
            if (!tiers.isEmpty()) {
                organization.setTierId(tiers.get(Math.floorMod(organizationIndex, tiers.size())).id());
            }
            organization.settings().setRecruitmentMode(organizationIndex % 3 == 0
                    ? RecruitmentMode.OPEN
                    : RecruitmentMode.INVITE_ONLY);

            List<String> nonOwnerRoleIds = organization.roles().stream()
                    .map(OrganizationRole::id)
                    .filter(id -> !Organization.OWNER_ROLE_ID.equals(id))
                    .toList();
            for (int memberIndex = 1; memberIndex < normalizedMembersPerOrganization; memberIndex++) {
                UUID memberId = debugUuid(runId, organizationIndex, memberIndex, "member");
                organization.addMember(memberId, fakePlayerName(organizationIndex + 1, memberIndex + 1));
                if (!nonOwnerRoleIds.isEmpty() && memberIndex % 3 == 0) {
                    organization.setMemberRole(
                            memberId,
                            nonOwnerRoleIds.get(Math.floorMod(memberIndex, nonOwnerRoleIds.size()))
                    );
                }
                report.membersCreated++;
            }

            for (int invitationIndex = 0; invitationIndex < Math.min(3, normalizedMembersPerOrganization); invitationIndex++) {
                UUID inviteeId = debugUuid(runId, organizationIndex, invitationIndex, "invite");
                if (organization.addInvitation(inviteeId, "DebugInvite-" + (organizationIndex + 1) + "-" + (invitationIndex + 1))) {
                    report.invitationsCreated++;
                }
            }

            OrganizationActivityLogger.record(
                    organization,
                    OrganizationActivityCategory.SYSTEM,
                    "organization_created",
                    ownerId,
                    ownerName,
                    organization.name(),
                    "debug-generated"
            );
            data.addOrganization(organization);
            report.organizationsCreated++;
            report.membersCreated++;
        }

        data.markOrganizationLookupChanged();
        return report;
    }


    public PopulationReport populatePlayers(int addedMembersPerOrganization) {
        PopulationReport report = new PopulationReport();
        int count = Math.max(0, addedMembersPerOrganization);
        if (count == 0) {
            return report;
        }
        String runId = Long.toString(runSeed, 36).toUpperCase(Locale.ROOT);
        List<Organization> organizations = debugOrganizations();
        for (int organizationIndex = 0; organizationIndex < organizations.size(); organizationIndex++) {
            Organization organization = organizations.get(organizationIndex);
            int existingMemberCount = organization.memberCount();
            List<String> nonOwnerRoleIds = organization.roles().stream()
                    .map(OrganizationRole::id)
                    .filter(id -> !Organization.OWNER_ROLE_ID.equals(id))
                    .toList();
            for (int memberIndex = 0; memberIndex < count; memberIndex++) {
                int visibleMemberIndex = existingMemberCount + memberIndex + 1;
                UUID memberId = debugUuid(runId, organizationIndex, visibleMemberIndex, "extra_member");
                if (!organization.addMember(memberId, fakePlayerName(organizationIndex + 1, visibleMemberIndex))) {
                    continue;
                }
                if (!nonOwnerRoleIds.isEmpty() && visibleMemberIndex % 3 == 0) {
                    organization.setMemberRole(
                            memberId,
                            nonOwnerRoleIds.get(Math.floorMod(visibleMemberIndex, nonOwnerRoleIds.size()))
                    );
                }
                report.membersCreated++;
            }
        }
        data.markOrganizationLookupChanged();
        return report;
    }

    public PopulationReport populateAlliances(int allianceCount) {
        PopulationReport report = new PopulationReport();
        List<Organization> organizations = debugOrganizations();
        if (organizations.size() < 2 || allianceCount <= 0) {
            return report;
        }

        int target = Math.max(0, allianceCount);
        int cursor = 0;
        for (int first = 0; first < organizations.size() && report.alliancesCreated < target; first++) {
            for (int offset = 1; offset < organizations.size() && report.alliancesCreated < target; offset++) {
                int second = Math.floorMod(first + offset + cursor, organizations.size());
                if (first == second) {
                    continue;
                }
                Organization left = organizations.get(first);
                Organization right = organizations.get(second);
                if (data.findAllianceBetween(left.id(), right.id()).isPresent()) {
                    continue;
                }
                data.addAlliance(OrganizationAlliance.create(left.id(), right.id()));
                OrganizationActivityLogger.record(
                        left,
                        OrganizationActivityCategory.ALLIANCES,
                        "alliance_formed",
                        left.ownerId(),
                        ownerName(left),
                        right.name(),
                        "debug-generated"
                );
                OrganizationActivityLogger.record(
                        right,
                        OrganizationActivityCategory.ALLIANCES,
                        "alliance_formed",
                        right.ownerId(),
                        ownerName(right),
                        left.name(),
                        "debug-generated"
                );
                report.alliancesCreated++;
            }
            cursor++;
        }
        data.markChanged();
        return report;
    }


    public PopulationReport populateAllianceRequests(int requestCount) {
        PopulationReport report = new PopulationReport();
        List<Organization> organizations = debugOrganizations();
        if (organizations.size() < 2 || requestCount <= 0) {
            return report;
        }

        int target = Math.max(0, requestCount);
        for (int first = organizations.size() - 1; first >= 0 && report.allianceRequestsCreated < target; first--) {
            for (int second = 0; second < organizations.size() && report.allianceRequestsCreated < target; second++) {
                if (first == second) {
                    continue;
                }
                Organization sender = organizations.get(first);
                Organization targetOrganization = organizations.get(second);
                if (data.findAllianceBetween(sender.id(), targetOrganization.id()).isPresent()
                        || data.findAllianceRequestBetween(sender.id(), targetOrganization.id()).isPresent()) {
                    continue;
                }
                data.addAllianceRequest(AllianceRequest.create(sender.id(), targetOrganization.id()));
                OrganizationActivityLogger.record(
                        sender,
                        OrganizationActivityCategory.ALLIANCES,
                        "alliance_proposed",
                        sender.ownerId(),
                        ownerName(sender),
                        targetOrganization.name(),
                        "debug-generated"
                );
                OrganizationActivityLogger.record(
                        targetOrganization,
                        OrganizationActivityCategory.ALLIANCES,
                        "alliance_received",
                        sender.ownerId(),
                        ownerName(sender),
                        sender.name(),
                        "debug-generated"
                );
                report.allianceRequestsCreated++;
            }
        }
        data.markChanged();
        return report;
    }

    public PopulationReport populateChats(int messagesPerOrganization) {
        PopulationReport report = new PopulationReport();
        int count = Math.max(0, messagesPerOrganization);
        if (count == 0) {
            return report;
        }
        int historyLimit = Math.max(Config.CHAT_HISTORY_LIMIT.get(), count);
        for (Organization organization : debugOrganizations()) {
            List<OrganizationMember> members = List.copyOf(organization.members());
            if (members.isEmpty()) {
                continue;
            }
            for (int messageIndex = 0; messageIndex < count; messageIndex++) {
                OrganizationMember sender = members.get(Math.floorMod(messageIndex, members.size()));
                String line = CHAT_LINES[Math.floorMod(messageIndex + organization.name().hashCode(), CHAT_LINES.length)];
                organization.addChatMessage(new OrganizationChatMessage(
                        UUID.randomUUID(),
                        sender.playerId(),
                        safeName(sender),
                        sender.roleId(),
                        line,
                        System.currentTimeMillis() - ((long) (count - messageIndex) * 45_000L),
                        messageIndex % 17 == 0
                ), historyLimit);
                report.chatMessagesCreated++;
            }
        }
        data.markChanged();
        return report;
    }

    public PopulationReport populateTreasuries(int slotsPerOrganization) {
        PopulationReport report = new PopulationReport();
        int slotCount = Math.max(0, slotsPerOrganization);
        if (slotCount == 0) {
            return report;
        }
        int configuredCapacity = Math.max(1, Config.TREASURY_MAX_SLOTS.get());
        for (Organization organization : debugOrganizations()) {
            int tierCapacity = Math.max(1, OrganizationTierCatalog.current(organization).treasurySlots());
            int visibleCapacity = Math.max(1, Math.min(tierCapacity, configuredCapacity));
            int capacity = Math.max(1, Math.min(slotCount, visibleCapacity));
            int stackLimit = Math.max(1, Config.TREASURY_MAX_STACK_LIMIT.get());
            for (int slotIndex = 0; slotIndex < slotCount; slotIndex++) {
                Item item = TREASURY_ITEMS[Math.floorMod(slotIndex + organization.name().hashCode(), TREASURY_ITEMS.length)];
                int count = 1 + Math.floorMod(slotIndex * 7 + organization.name().length(), 64);
                ItemStack remaining = organization.treasury().insert(new ItemStack(item, count), capacity, stackLimit);
                if (remaining.getCount() < count) {
                    report.treasuryStacksCreated++;
                }
            }
            OrganizationActivityLogger.record(
                    organization,
                    OrganizationActivityCategory.TREASURY,
                    "treasury_deposited",
                    organization.ownerId(),
                    ownerName(organization),
                    "debug supplies",
                    Integer.toString(slotCount)
            );
        }
        data.markChanged();
        return report;
    }

    public PopulationReport populateMissions(int missionsPerOrganization) {
        PopulationReport report = new PopulationReport();
        int count = Math.max(0, missionsPerOrganization);
        if (count == 0) {
            return report;
        }
        int retentionLimit = Math.max(GuildEngineGuardrails.missionRetentionLimit(), count);
        for (Organization organization : debugOrganizations()) {
            List<OrganizationMember> members = List.copyOf(organization.members());
            if (members.isEmpty()) {
                continue;
            }
            for (int missionIndex = 0; missionIndex < count; missionIndex++) {
                OrganizationMember assignee = members.get(Math.floorMod(missionIndex + 1, members.size()));
                OrganizationMission mission = createMission(organization, assignee, missionIndex);
                organization.addMission(mission, retentionLimit);
                report.missionsCreated++;
            }
            OrganizationActivityLogger.record(
                    organization,
                    OrganizationActivityCategory.MISSIONS,
                    "mission_posted_open",
                    organization.ownerId(),
                    ownerName(organization),
                    "debug missions",
                    Integer.toString(count)
            );
        }
        data.markChanged();
        return report;
    }

    public PopulationReport populateTerritory(ServerPlayer anchorPlayer, int anchorsPerOrganization, int spacingChunks) {
        PopulationReport report = new PopulationReport();
        int count = Math.max(0, anchorsPerOrganization);
        if (count == 0 || anchorPlayer == null) {
            return report;
        }
        List<Organization> organizations = debugOrganizations();
        if (organizations.isEmpty()) {
            return report;
        }
        String dimensionId = TerritoryManager.dimensionId(anchorPlayer.level());
        BlockPos base = anchorPlayer.blockPosition();
        int spacingBlocks = Math.max(2, spacingChunks) << 4;
        int rowWidth = Math.max(1, (int) Math.ceil(Math.sqrt(organizations.size())));

        for (int organizationIndex = 0; organizationIndex < organizations.size(); organizationIndex++) {
            Organization organization = organizations.get(organizationIndex);
            int gridX = organizationIndex % rowWidth;
            int gridZ = organizationIndex / rowWidth;
            for (int anchorIndex = 0; anchorIndex < count; anchorIndex++) {
                int x = base.getX() + (gridX * spacingBlocks * Math.max(1, count)) + (anchorIndex * spacingBlocks);
                int z = base.getZ() + (gridZ * spacingBlocks * Math.max(1, count));
                TerritoryAnchor anchor = TerritoryAnchor.create(
                        organization.id(),
                        dimensionId,
                        new BlockPos(x, base.getY(), z),
                        organization.ownerId()
                );
                if (anchorIndex % 4 == 1) {
                    anchor = anchor.withTier(TerritoryTier.TIER_II);
                } else if (anchorIndex % 4 == 2) {
                    anchor = anchor.withTier(TerritoryTier.TIER_III);
                } else if (anchorIndex % 4 == 3) {
                    anchor = anchor.withTier(TerritoryTier.TIER_IV);
                }
                anchor = anchor.withDisplayName("Debug Standard " + (organizationIndex + 1) + "." + (anchorIndex + 1));
                data.addTerritoryAnchor(anchor);
                OrganizationActivityLogger.record(
                        organization,
                        OrganizationActivityCategory.TERRITORY,
                        "standard_placed",
                        organization.ownerId(),
                        ownerName(organization),
                        anchor.displayName(),
                        anchor.dimensionId() + " " + anchor.x() + ", " + anchor.y() + ", " + anchor.z()
                );
                report.territoryAnchorsCreated++;
            }
        }
        data.markChanged();
        return report;
    }

    public PopulationReport clearDebugOrganizations() {
        PopulationReport report = new PopulationReport();
        List<Organization> toRemove = debugOrganizations();
        for (Organization organization : toRemove) {
            report.organizationsRemoved++;
            report.membersRemoved += organization.memberCount();
            data.removeOrganization(organization.id());
        }
        data.markOrganizationLookupChanged();
        return report;
    }

    public DebugStats stats() {
        int totalMembers = 0;
        int totalMissions = 0;
        int totalChatMessages = 0;
        int totalActivityEntries = 0;
        int totalTreasurySlots = 0;
        int fakeOrganizations = 0;

        for (Organization organization : data.organizations()) {
            totalMembers += organization.memberCount();
            totalMissions += organization.missions().size();
            totalChatMessages += organization.chatMessages().size();
            totalActivityEntries += organization.activityLog().size();
            totalTreasurySlots += organization.treasury()
                    .occupiedSlotCount(Math.max(1, Config.TREASURY_MAX_SLOTS.get()));
            if (isDebugOrganization(organization)) {
                fakeOrganizations++;
            }
        }

        return new DebugStats(
                data.organizationCount(),
                fakeOrganizations,
                totalMembers,
                data.alliances().size(),
                data.allianceRequests().size(),
                data.territoryAnchorCount(),
                totalMissions,
                totalChatMessages,
                totalActivityEntries,
                totalTreasurySlots
        );
    }

    public List<Organization> debugOrganizations() {
        return data.organizations().stream()
                .filter(GuildEngineDebugDataGenerator::isDebugOrganization)
                .sorted(Comparator.comparing(Organization::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public static boolean isDebugOrganization(Organization organization) {
        return organization != null && organization.name().startsWith(DEBUG_ORGANIZATION_PREFIX);
    }

    private OrganizationMission createMission(Organization organization, OrganizationMember assignee, int missionIndex) {
        String title = switch (missionIndex % 5) {
            case 0 -> "Debug Patrol " + (missionIndex + 1);
            case 1 -> "Debug Gathering Run " + (missionIndex + 1);
            case 2 -> "Debug Delivery " + (missionIndex + 1);
            case 3 -> "Debug Hunt " + (missionIndex + 1);
            default -> "Debug Survey " + (missionIndex + 1);
        };
        MissionObjective objective = switch (missionIndex % 5) {
            case 1 -> MissionObjective.gatherItem("minecraft:iron_ingot", 16 + missionIndex);
            case 2 -> MissionObjective.deliverItem("minecraft:emerald", 4 + (missionIndex % 12));
            case 3 -> MissionObjective.killEntity("minecraft:zombie", 3 + (missionIndex % 8));
            case 4 -> MissionObjective.visitLocation("minecraft:overworld", new BlockPos(missionIndex * 8, 64, missionIndex * -8), 12);
            default -> MissionObjective.freeform();
        };
        long deadline = missionIndex % 4 == 0 ? 60L * 60L * 1000L : 0L;
        ItemStack reward = missionIndex % 3 == 0 ? new ItemStack(Items.EMERALD, 2 + (missionIndex % 8)) : ItemStack.EMPTY;

        OrganizationMission mission;
        if (missionIndex % 4 == 0) {
            mission = OrganizationMission.createOpen(
                    title,
                    "Generated open-board mission for dashboard load testing.",
                    reward.isEmpty() ? "Reputation Promotion" : "Emerald Rank",
                    organization.ownerId(),
                    objective,
                    deadline,
                    false,
                    reward
            );
        } else if (missionIndex % 4 == 1) {
            mission = OrganizationMission.createCompetitive(
                    title,
                    "Generated competitive mission for dashboard load testing.",
                    "First claimant wins",
                    organization.ownerId(),
                    objective,
                    deadline,
                    false,
                    reward
            );
            mission.claim(assignee.playerId(), System.currentTimeMillis());
        } else {
            mission = OrganizationMission.createDirect(
                    title,
                    "Generated direct mission for dashboard load testing.",
                    reward.isEmpty() ? "Clear Reward" : "Treasury Item",
                    assignee.playerId(),
                    organization.ownerId(),
                    objective,
                    deadline,
                    false,
                    reward
            );
            if (missionIndex % 6 == 2) {
                mission.acceptDirect(assignee.playerId(), System.currentTimeMillis());
            } else if (missionIndex % 6 == 3) {
                mission.acceptDirect(assignee.playerId(), System.currentTimeMillis());
                mission.objectiveFor(assignee.playerId()).setProgress(objective.requiredAmount());
                mission.markReadyForReview(assignee.playerId());
            } else if (missionIndex % 6 == 4) {
                mission.cancel();
            } else if (missionIndex % 6 == 5) {
                mission.acceptDirect(assignee.playerId(), System.currentTimeMillis());
                mission.objectiveFor(assignee.playerId()).setProgress(objective.requiredAmount());
                mission.markReadyForReview(assignee.playerId());
                mission.complete();
            }
        }
        return mission;
    }

    private String uniqueOrganizationName(String runId, int visibleIndex) {
        String base = DEBUG_ORGANIZATION_PREFIX + runId + "-" + String.format(Locale.ROOT, "%03d", visibleIndex);
        if (!data.hasOrganizationNamed(base)) {
            return base;
        }
        for (int suffix = 2; suffix < 10_000; suffix++) {
            String candidate = base + "-" + suffix;
            if (!data.hasOrganizationNamed(candidate)) {
                return candidate;
            }
        }
        return base + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static UUID debugUuid(String runId, int organizationIndex, int memberIndex, String kind) {
        String raw = DEBUG_NAME_NAMESPACE + ":" + runId + ":" + kind + ":" + organizationIndex + ":" + memberIndex;
        return UUID.nameUUIDFromBytes(raw.getBytes(StandardCharsets.UTF_8));
    }

    private static String fakePlayerName(int organizationIndex, int memberIndex) {
        return "DebugPlayer-" + organizationIndex + "-" + memberIndex;
    }

    private static String ownerName(Organization organization) {
        OrganizationMember owner = organization.getMember(organization.ownerId());
        return owner == null ? "" : safeName(owner);
    }

    private static String safeName(OrganizationMember member) {
        return member == null || member.lastKnownName().isBlank()
                ? "Debug Player"
                : member.lastKnownName();
    }

    public static final class PopulationReport {
        public int organizationsCreated;
        public int organizationsRemoved;
        public int membersCreated;
        public int membersRemoved;
        public int invitationsCreated;
        public int alliancesCreated;
        public int allianceRequestsCreated;
        public int chatMessagesCreated;
        public int treasuryStacksCreated;
        public int missionsCreated;
        public int territoryAnchorsCreated;

        public void merge(PopulationReport other) {
            if (other == null) {
                return;
            }
            organizationsCreated += other.organizationsCreated;
            organizationsRemoved += other.organizationsRemoved;
            membersCreated += other.membersCreated;
            membersRemoved += other.membersRemoved;
            invitationsCreated += other.invitationsCreated;
            alliancesCreated += other.alliancesCreated;
            allianceRequestsCreated += other.allianceRequestsCreated;
            chatMessagesCreated += other.chatMessagesCreated;
            treasuryStacksCreated += other.treasuryStacksCreated;
            missionsCreated += other.missionsCreated;
            territoryAnchorsCreated += other.territoryAnchorsCreated;
        }

        public String summary() {
            List<String> parts = new ArrayList<>();
            addPart(parts, organizationsCreated, "orgs");
            addPart(parts, organizationsRemoved, "orgs removed");
            addPart(parts, membersCreated, "members");
            addPart(parts, membersRemoved, "members removed");
            addPart(parts, invitationsCreated, "invites");
            addPart(parts, alliancesCreated, "alliances");
            addPart(parts, allianceRequestsCreated, "alliance requests");
            addPart(parts, chatMessagesCreated, "chat messages");
            addPart(parts, treasuryStacksCreated, "treasury stacks");
            addPart(parts, missionsCreated, "missions");
            addPart(parts, territoryAnchorsCreated, "standards");
            return parts.isEmpty() ? "nothing changed" : String.join(", ", parts);
        }

        private static void addPart(List<String> parts, int value, String label) {
            if (value > 0) {
                parts.add(value + " " + label);
            }
        }
    }

    public record DebugStats(
            int organizations,
            int fakeOrganizations,
            int members,
            int alliances,
            int allianceRequests,
            int territoryAnchors,
            int missions,
            int chatMessages,
            int activityEntries,
            int occupiedTreasurySlots
    ) {
        public String summary() {
            return organizations + " orgs (" + fakeOrganizations + " debug), "
                    + members + " members, "
                    + alliances + " alliances, "
                    + allianceRequests + " alliance requests, "
                    + territoryAnchors + " standards, "
                    + missions + " missions, "
                    + chatMessages + " chat messages, "
                    + activityEntries + " activity entries, "
                    + occupiedTreasurySlots + " treasury slots";
        }
    }
}
