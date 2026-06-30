package net.zic.guildengine.organization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.zic.guildengine.features.activity.OrganizationActivityLogEntry;
import net.zic.guildengine.features.chat.OrganizationChatMessage;
import net.zic.guildengine.features.mission.MissionStatus;
import net.zic.guildengine.features.mission.OrganizationMission;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.features.treasury.OrganizationTreasury;
import net.zic.guildengine.util.GuildEngineGuardrails;
import net.zic.guildengine.organization.preset.OrganizationPreset;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Organization {

    public static final String OWNER_ROLE_ID = "owner";
    public static final String MEMBER_ROLE_ID = "member";
    public static final int SAVED_CUSTOM_ROLE_PRIORITY = 25;
    private static final int FALLBACK_ACTIVITY_LOG_ENTRIES = 300;
    private static final int FALLBACK_RETAINED_MISSIONS = 128;

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<Organization> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id")
                            .forGetter(Organization::id),

                    Codec.STRING.fieldOf("name")
                            .forGetter(Organization::name),

                    UUID_CODEC.fieldOf("owner_id")
                            .forGetter(Organization::ownerId),

                    OrganizationMember.CODEC.listOf()
                            .optionalFieldOf("members", List.of())
                            .forGetter(Organization::membersForSaving),

                    UUID_CODEC.listOf()
                            .optionalFieldOf("pending_invites", List.of())
                            .forGetter(Organization::legacyInvitesForSaving),

                    OrganizationInvitation.CODEC.listOf()
                            .optionalFieldOf("invitations", List.of())
                            .forGetter(Organization::invitationsForSaving),

                    OrganizationRole.CODEC.listOf()
                            .optionalFieldOf("roles", List.of())
                            .forGetter(Organization::rolesForSaving),

                    OrganizationSettings.CODEC
                            .optionalFieldOf("settings", OrganizationSettings.defaultsForLoad())
                            .forGetter(Organization::settingsForSaving),

                    OrganizationMission.CODEC.listOf()
                            .optionalFieldOf("missions", List.of())
                            .forGetter(Organization::missionsForSaving),

                    OrganizationChatMessage.CODEC.listOf()
                            .optionalFieldOf("chat_messages", List.of())
                            .forGetter(Organization::chatMessagesForSaving),

                    OrganizationActivityLogEntry.CODEC.listOf()
                            .optionalFieldOf("activity_log", List.of())
                            .forGetter(Organization::activityLogForSaving),

                    OrganizationEmblem.CODEC
                            .optionalFieldOf("emblem", OrganizationEmblem.defaultEmblem())
                            .forGetter(Organization::emblemForSaving),

                    OrganizationTreasury.CODEC
                            .optionalFieldOf("treasury", OrganizationTreasury.empty())
                            .forGetter(Organization::treasuryForSaving),

                    Codec.STRING.optionalFieldOf("tier_id", "")
                            .forGetter(Organization::tierId)
            ).apply(instance, Organization::new));

    private final UUID id;
    private final UUID ownerId;

    private final Map<UUID, OrganizationMember> members;
    private final Map<UUID, OrganizationInvitation> invitations;
    private final Map<String, OrganizationRole> roles;
    private final Map<UUID, OrganizationMission> missions;
    private final Map<UUID, OrganizationChatMessage> chatMessages;
    private final Map<UUID, OrganizationActivityLogEntry> activityLog;
    private final OrganizationSettings settings;

    private String name;
    private String tierId;
    private OrganizationEmblem emblem;
    private final OrganizationTreasury treasury;

    private Organization(
            UUID id,
            String name,
            UUID ownerId,
            List<OrganizationMember> savedMembers,
            List<UUID> legacyPendingInvites,
            List<OrganizationInvitation> savedInvitations,
            List<OrganizationRole> savedRoles,
            OrganizationSettings savedSettings,
            List<OrganizationMission> savedMissions,
            List<OrganizationChatMessage> savedChatMessages,
            List<OrganizationActivityLogEntry> savedActivityLog,
            OrganizationEmblem savedEmblem,
            OrganizationTreasury savedTreasury,
            String savedTierId
    ) {
        this.id = id;
        this.name = name;
        this.ownerId = ownerId;

        this.members = new LinkedHashMap<>();
        this.invitations = new LinkedHashMap<>();
        this.roles = new LinkedHashMap<>();
        this.missions = new LinkedHashMap<>();
        this.chatMessages = new LinkedHashMap<>();
        this.activityLog = new LinkedHashMap<>();
        this.settings = savedSettings.copy();
        this.tierId = savedTierId;
        this.emblem = savedEmblem;
        this.treasury = savedTreasury.copy();

        for (OrganizationRole role : savedRoles) {
            roles.put(role.id(), role);
        }

        for (OrganizationMission mission : savedMissions) {

            if (mission.status() != MissionStatus.CANCELLED) {
                missions.put(mission.id(), mission);
            }
        }

        for (OrganizationChatMessage chatMessage : savedChatMessages) {
            chatMessages.put(chatMessage.id(), chatMessage);
        }

        for (OrganizationActivityLogEntry entry : savedActivityLog) {
            activityLog.put(entry.id(), entry);
        }
        trimActivityLog(activityRetentionLimit());
        trimRetainedMissions(missionRetentionLimit());

        ensureDefaultRoles();

        for (OrganizationMember member : savedMembers) {
            members.put(member.playerId(), member);
        }

        OrganizationMember savedOwner = members.get(ownerId);
        String ownerName = savedOwner == null ? "" : savedOwner.lastKnownName();

        members.put(
                ownerId,
                new OrganizationMember(ownerId, ownerName, OWNER_ROLE_ID)
        );

        for (OrganizationInvitation invitation : savedInvitations) {
            invitations.put(invitation.playerId(), invitation);
        }

        for (UUID legacyInvite : legacyPendingInvites) {
            invitations.putIfAbsent(
                    legacyInvite,
                    new OrganizationInvitation(legacyInvite, "")
            );
        }

        for (UUID memberId : members.keySet()) {
            invitations.remove(memberId);
        }
    }

    public static Organization create(
            String name,
            UUID ownerId,
            String ownerName,
            boolean defaultFriendlyFire,
            int defaultMemberLimit,
            String defaultLeaderTitle,
            String motto,
            OrganizationPreset preset
    ) {
        return create(
                name,
                ownerId,
                ownerName,
                defaultFriendlyFire,
                defaultMemberLimit,
                defaultLeaderTitle,
                motto,
                preset,
                OrganizationEmblem.defaultEmblem()
        );
    }

    public static Organization create(
            String name,
            UUID ownerId,
            String ownerName,
            boolean defaultFriendlyFire,
            int defaultMemberLimit,
            String defaultLeaderTitle,
            String motto,
            OrganizationPreset preset,
            OrganizationEmblem emblem
    ) {
        return new Organization(
                UUID.randomUUID(),
                name,
                ownerId,
                List.of(new OrganizationMember(ownerId, ownerName, OWNER_ROLE_ID)),
                List.of(),
                List.of(),
                preset.createRoles(),
                OrganizationSettings.create(defaultFriendlyFire, defaultMemberLimit, preset.leaderTitle(defaultLeaderTitle), motto),
                List.of(),
                List.of(),
                List.of(),
                emblem == null ? OrganizationEmblem.defaultEmblem() : emblem,
                OrganizationTreasury.empty(),
                ""
        );
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public UUID ownerId() {
        return ownerId;
    }

    public String tierId() {
        return tierId;
    }

    public boolean setTierId(String tierId) {
        if (this.tierId.equals(tierId)) {
            return false;
        }

        this.tierId = tierId;
        return true;
    }

    public boolean isOwner(UUID playerId) {
        return ownerId.equals(playerId);
    }

    public Collection<OrganizationMember> members() {
        return Collections.unmodifiableCollection(members.values());
    }

    public Collection<OrganizationInvitation> invitations() {
        return Collections.unmodifiableCollection(invitations.values());
    }

    public Collection<OrganizationRole> roles() {
        return Collections.unmodifiableCollection(roles.values());
    }

    public Collection<OrganizationMission> missions() {
        return Collections.unmodifiableCollection(missions.values());
    }

    public List<OrganizationChatMessage> chatMessages() {
        return List.copyOf(chatMessages.values());
    }

    public List<OrganizationChatMessage> pinnedChatMessages() {
        return chatMessages.values().stream()
                .filter(OrganizationChatMessage::pinned)
                .toList();
    }

    public List<OrganizationActivityLogEntry> activityLog() {
        return List.copyOf(activityLog.values());
    }

    public void addActivityLogEntry(OrganizationActivityLogEntry entry) {
        addActivityLogEntry(entry, activityRetentionLimit());
    }

    public void addActivityLogEntry(OrganizationActivityLogEntry entry, int retainedLimit) {
        activityLog.put(entry.id(), entry);
        trimActivityLog(retainedLimit);
    }

    public OrganizationChatMessage chatMessage(UUID messageId) {
        return chatMessages.get(messageId);
    }

    public void addChatMessage(OrganizationChatMessage message, int historyLimit) {
        chatMessages.put(message.id(), message);
        trimChatHistory(historyLimit);
    }

    public boolean setChatMessagePinned(UUID messageId, boolean pinned) {
        OrganizationChatMessage message = chatMessages.get(messageId);

        if (message == null || message.pinned() == pinned) {
            return false;
        }

        chatMessages.put(messageId, message.withPinned(pinned));
        return true;
    }

    public void clearChatMessages() {
        chatMessages.clear();
    }

    public OrganizationMission getMission(UUID missionId) {
        return missions.get(missionId);
    }

    public void addMission(OrganizationMission mission) {
        addMission(mission, missionRetentionLimit());
    }

    public void addMission(OrganizationMission mission, int retainedLimit) {
        missions.put(mission.id(), mission);
        trimRetainedMissions(retainedLimit);
    }

    public void trimMissions(int retainedLimit) {
        trimRetainedMissions(retainedLimit);
    }

    public boolean removeMission(UUID missionId) {
        return missions.remove(missionId) != null;
    }

    public OrganizationSettings settings() {
        return settings;
    }

    public OrganizationEmblem emblem() {
        return emblem;
    }

    public OrganizationTreasury treasury() {
        return treasury;
    }

    public boolean setEmblem(OrganizationEmblem emblem) {
        if (this.emblem.equals(emblem)) {
            return false;
        }

        this.emblem = emblem;
        return true;
    }

    public int memberCount() {
        return members.size();
    }

    public boolean containsMember(UUID playerId) {
        return members.containsKey(playerId);
    }

    public OrganizationMember getMember(UUID playerId) {
        return members.get(playerId);
    }

    public OrganizationRole getRole(String roleId) {
        return roles.get(roleId);
    }

    public OrganizationRole getMemberRole(UUID playerId) {
        OrganizationMember member = members.get(playerId);

        if (member == null) {
            return null;
        }

        return roles.getOrDefault(member.roleId(), roles.get(MEMBER_ROLE_ID));
    }

    public boolean hasPermission(
            UUID playerId,
            OrganizationPermission permission
    ) {
        if (isOwner(playerId)) {
            return true;
        }

        OrganizationRole role = getMemberRole(playerId);

        return role != null && role.hasPermission(permission);
    }

    public boolean hasPendingInvite(UUID playerId) {
        return invitations.containsKey(playerId);
    }

    public Set<UUID> pendingInvites() {
        return Collections.unmodifiableSet(
                new LinkedHashSet<>(invitations.keySet())
        );
    }

    public boolean addInvitation(UUID playerId) {
        return addInvitation(playerId, "");
    }

    public boolean addInvitation(UUID playerId, String playerName) {
        if (containsMember(playerId) || invitations.containsKey(playerId)) {
            return false;
        }

        invitations.put(
                playerId,
                new OrganizationInvitation(playerId, playerName)
        );

        return true;
    }

    public boolean removeInvitation(UUID playerId) {
        return invitations.remove(playerId) != null;
    }

    public boolean addMember(UUID playerId, String playerName) {
        if (containsMember(playerId)) {
            return false;
        }

        members.put(
                playerId,
                new OrganizationMember(playerId, playerName, MEMBER_ROLE_ID)
        );

        invitations.remove(playerId);

        return true;
    }

    public boolean removeMember(UUID playerId) {
        if (isOwner(playerId)) {
            return false;
        }

        return members.remove(playerId) != null;
    }

    public boolean setMemberRole(UUID playerId, String roleId) {
        if (isOwner(playerId) || !members.containsKey(playerId) || !roles.containsKey(roleId)) {
            return false;
        }

        OrganizationMember member = members.get(playerId);

        if (member.roleId().equals(roleId)) {
            return false;
        }

        members.put(
                playerId,
                new OrganizationMember(
                        member.playerId(),
                        member.lastKnownName(),
                        roleId
                )
        );

        return true;
    }

    public boolean setRolePermission(
            String roleId,
            OrganizationPermission permission,
            boolean enabled
    ) {
        if (OWNER_ROLE_ID.equals(roleId)) {
            return false;
        }

        OrganizationRole role = roles.get(roleId);

        if (role == null) {
            return false;
        }

        return role.setPermission(permission, enabled);
    }

    public boolean isCustomRole(String roleId) {
        return roleId != null
                && !OWNER_ROLE_ID.equals(roleId)
                && !MEMBER_ROLE_ID.equals(roleId);
    }

    public int customRoleCount() {
        return (int) roles.keySet().stream()
                .filter(this::isCustomRole)
                .count();
    }

    public boolean hasRoleNamed(String displayName) {
        return roles.values().stream()
                .anyMatch(role -> role.displayName().equalsIgnoreCase(displayName));
    }

    public OrganizationRole createCustomRole(String displayName) {
        String roleId = "custom_" + UUID.randomUUID().toString().replace("-", "");
        OrganizationRole role = OrganizationRole.create(
                roleId,
                displayName,
                SAVED_CUSTOM_ROLE_PRIORITY,
                List.of()
        );

        roles.put(roleId, role);
        return role;
    }

    public boolean renameRole(String roleId, String displayName) {
        if (OWNER_ROLE_ID.equals(roleId)) {
            return false;
        }

        OrganizationRole role = roles.get(roleId);
        return role != null && role.rename(displayName);
    }


    public boolean deleteCustomRole(String roleId) {
        if (!isCustomRole(roleId) || roles.remove(roleId) == null) {
            return false;
        }

        for (OrganizationMember member : List.copyOf(members.values())) {
            if (roleId.equals(member.roleId())) {
                members.put(
                        member.playerId(),
                        new OrganizationMember(
                                member.playerId(),
                                member.lastKnownName(),
                                MEMBER_ROLE_ID
                        )
                );
            }
        }

        return true;
    }

    public boolean updateKnownName(UUID playerId, String playerName) {
        OrganizationMember member = members.get(playerId);

        if (member == null || member.lastKnownName().equals(playerName)) {
            return false;
        }

        members.put(
                playerId,
                new OrganizationMember(
                        member.playerId(),
                        playerName,
                        member.roleId()
                )
        );

        return true;
    }

    public boolean updateInvitationKnownName(UUID playerId, String playerName) {
        OrganizationInvitation invitation = invitations.get(playerId);

        if (invitation == null || invitation.lastKnownName().equals(playerName)) {
            return false;
        }

        invitations.put(
                playerId,
                new OrganizationInvitation(playerId, playerName)
        );

        return true;
    }

    public void rename(String newName) {
        this.name = newName;
    }

    private void trimActivityLog(int retainedLimit) {
        int limit = Math.max(1, retainedLimit);
        var iterator = activityLog.keySet().iterator();
        while (activityLog.size() > limit && iterator.hasNext()) {
            iterator.next();
            iterator.remove();
        }
    }

    private void trimRetainedMissions(int retainedLimit) {
        int limit = Math.max(1, retainedLimit);
        var iterator = missions.entrySet().iterator();
        while (missions.size() > limit && iterator.hasNext()) {
            OrganizationMission mission = iterator.next().getValue();
            if (mission.status().isTerminal() && !mission.hasUnclaimedItemReward()) {
                iterator.remove();
            }
        }
    }

    private static int activityRetentionLimit() {
        try {
            return GuildEngineGuardrails.activityLogRetentionLimit();
        } catch (RuntimeException | ExceptionInInitializerError ignored) {
            return FALLBACK_ACTIVITY_LOG_ENTRIES;
        }
    }

    private static int missionRetentionLimit() {
        try {
            return GuildEngineGuardrails.missionRetentionLimit();
        } catch (RuntimeException | ExceptionInInitializerError ignored) {
            return FALLBACK_RETAINED_MISSIONS;
        }
    }

    private void trimChatHistory(int historyLimit) {
        int limit = Math.max(10, historyLimit);

        while (chatMessages.size() > limit) {
            UUID removableId = chatMessages.values().stream()
                    .filter(message -> !message.pinned())
                    .map(OrganizationChatMessage::id)
                    .findFirst()
                    .orElseGet(() -> chatMessages.keySet().stream().findFirst().orElse(null));

            if (removableId == null) {
                return;
            }

            chatMessages.remove(removableId);
        }
    }

    private void ensureDefaultRoles() {
        OrganizationRole savedOwner = roles.get(OWNER_ROLE_ID);

        roles.put(
                OWNER_ROLE_ID,
                savedOwner == null
                        ? OrganizationRole.ownerRole()
                        : OrganizationRole.ownerRole(savedOwner.displayName())
        );
        roles.putIfAbsent(MEMBER_ROLE_ID, OrganizationRole.memberRole());
    }

    private List<OrganizationMember> membersForSaving() {
        return List.copyOf(members.values());
    }

    private List<UUID> legacyInvitesForSaving() {
        return List.of();
    }

    private List<OrganizationInvitation> invitationsForSaving() {
        return List.copyOf(invitations.values());
    }

    private List<OrganizationRole> rolesForSaving() {
        return List.copyOf(roles.values());
    }

    private List<OrganizationMission> missionsForSaving() {
        return List.copyOf(missions.values());
    }

    private List<OrganizationChatMessage> chatMessagesForSaving() {
        return List.copyOf(chatMessages.values());
    }

    private List<OrganizationActivityLogEntry> activityLogForSaving() {
        return List.copyOf(activityLog.values());
    }

    private OrganizationSettings settingsForSaving() {
        return settings;
    }

    private OrganizationEmblem emblemForSaving() {
        return emblem;
    }

    private OrganizationTreasury treasuryForSaving() {
        return treasury;
    }
}