package net.zic.guildengine.features.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class OrganizationMission {

    private static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<OrganizationMission> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    UUID_CODEC.fieldOf("id").forGetter(OrganizationMission::id),
                    Codec.STRING.fieldOf("title").forGetter(OrganizationMission::title),
                    Codec.STRING.optionalFieldOf("description", "").forGetter(OrganizationMission::description),
                    Codec.STRING.optionalFieldOf("reward_text", "").forGetter(OrganizationMission::rewardText),
                    MissionAssignmentMode.CODEC.optionalFieldOf("assignment_mode", MissionAssignmentMode.DIRECT)
                            .forGetter(OrganizationMission::assignmentMode),
                    UUID_CODEC.optionalFieldOf("assigned_member_id")
                            .forGetter(mission -> Optional.ofNullable(mission.assignedMemberId())),
                    UUID_CODEC.fieldOf("assigned_by_id").forGetter(OrganizationMission::assignedById),
                    MissionStatus.CODEC.optionalFieldOf("status", MissionStatus.ASSIGNED)
                            .forGetter(OrganizationMission::status),
                    Codec.LONG.optionalFieldOf("created_at", 0L).forGetter(OrganizationMission::createdAt),
                    Codec.LONG.optionalFieldOf("completed_at", 0L).forGetter(OrganizationMission::completedAt),
                    MissionObjective.CODEC.optionalFieldOf("objective", MissionObjective.freeform())
                            .forGetter(OrganizationMission::objective),
                    Codec.LONG.optionalFieldOf("expires_at", 0L).forGetter(OrganizationMission::expiresAt),
                    Codec.BOOL.optionalFieldOf("automatic_completion", false)
                            .forGetter(OrganizationMission::automaticCompletion),
                    ItemStack.CODEC.optionalFieldOf("item_reward", ItemStack.EMPTY)
                            .forGetter(OrganizationMission::itemRewardForSaving),
                    Codec.INT.optionalFieldOf("unclaimed_item_reward_count", -1)
                            .forGetter(OrganizationMission::unclaimedRewardForSaving),
                    MissionRuntimeState.CODEC.optionalFieldOf("runtime", MissionRuntimeState.EMPTY)
                            .forGetter(OrganizationMission::runtimeForSaving)
            ).apply(instance, OrganizationMission::new));

    private final UUID id;
    private final String title;
    private final String description;
    private final String rewardText;
    private final MissionAssignmentMode assignmentMode;
    private final String targetRoleId;
    private final UUID assignedById;
    private final long createdAt;
    private final MissionObjective objective;
    private final long deadlineDurationMillis;
    private final boolean automaticCompletion;
    private final ItemStack itemReward;
    private final Map<UUID, MissionParticipant> participants;

    private UUID assignedMemberId;
    private MissionStatus status;
    private long completedAt;
    private long expiresAt;
    private int unclaimedItemRewardCount;

    private OrganizationMission(
            UUID id,
            String title,
            String description,
            String rewardText,
            MissionAssignmentMode assignmentMode,
            Optional<UUID> assignedMemberId,
            UUID assignedById,
            MissionStatus status,
            long createdAt,
            long completedAt,
            MissionObjective objective,
            long expiresAt,
            boolean automaticCompletion,
            ItemStack itemReward,
            int savedUnclaimedItemRewardCount,
            MissionRuntimeState runtime
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.rewardText = rewardText;
        this.assignmentMode = assignmentMode;
        this.targetRoleId = runtime.targetRoleId();
        this.assignedMemberId = assignedMemberId.orElse(null);
        this.assignedById = assignedById;
        this.status = status;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
        this.objective = objective;
        this.expiresAt = Math.max(0L, expiresAt);
        this.deadlineDurationMillis = runtime.deadlineDurationMillis();
        this.automaticCompletion = automaticCompletion && objective.type().supportsAutomaticCompletion();
        this.itemReward = itemReward.copy();
        this.participants = new LinkedHashMap<>();
        if (assignmentMode == MissionAssignmentMode.COMPETITIVE) {
            for (MissionParticipant participant : runtime.participants()) {
                participants.putIfAbsent(participant.memberId(), participant);
            }
        }
        this.unclaimedItemRewardCount = this.itemReward.isEmpty()
                ? 0
                : Math.max(0, Math.min(
                        savedUnclaimedItemRewardCount < 0 ? this.itemReward.getCount() : savedUnclaimedItemRewardCount,
                        this.itemReward.getCount()
                ));

        if (assignmentMode == MissionAssignmentMode.OPEN
                && this.assignedMemberId == null
                && !this.status.isTerminal()) {
            this.status = MissionStatus.OPEN;
        }
        if (assignmentMode == MissionAssignmentMode.COMPETITIVE && !this.status.isTerminal()) {
            if (this.assignedMemberId == null) {
                this.status = participants.isEmpty() ? MissionStatus.OPEN : MissionStatus.ASSIGNED;
            }
        }
    }

    public static OrganizationMission createDirect(
            String title,
            String description,
            String rewardText,
            UUID assignedMemberId,
            UUID assignedById
    ) {
        return createDirect(title, description, rewardText, assignedMemberId, assignedById,
                MissionObjective.freeform(), 0L, false, ItemStack.EMPTY);
    }

    public static OrganizationMission createDirect(
            String title,
            String description,
            String rewardText,
            UUID assignedMemberId,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis
    ) {
        return createDirect(title, description, rewardText, assignedMemberId, assignedById,
                objective, deadlineDurationMillis, false, ItemStack.EMPTY);
    }

    public static OrganizationMission createDirect(
            String title,
            String description,
            String rewardText,
            UUID assignedMemberId,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion
    ) {
        return createDirect(title, description, rewardText, assignedMemberId, assignedById,
                objective, deadlineDurationMillis, automaticCompletion, ItemStack.EMPTY);
    }

    public static OrganizationMission createDirect(
            String title,
            String description,
            String rewardText,
            UUID assignedMemberId,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            ItemStack itemReward
    ) {
        return new OrganizationMission(
                UUID.randomUUID(), title, description, rewardText,
                MissionAssignmentMode.DIRECT, Optional.of(assignedMemberId), assignedById,
                MissionStatus.PENDING_ACCEPTANCE, System.currentTimeMillis(), 0L, objective, 0L,
                automaticCompletion, itemReward, itemReward.getCount(),
                new MissionRuntimeState(deadlineDurationMillis, List.of())
        );
    }

    public static OrganizationMission create(
            String title,
            String description,
            String rewardText,
            UUID assignedMemberId,
            UUID assignedById
    ) {
        return createDirect(title, description, rewardText, assignedMemberId, assignedById);
    }

    public static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById
    ) {
        return createOpen(title, description, rewardText, assignedById,
                MissionObjective.freeform(), 0L, false, ItemStack.EMPTY);
    }

    public static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis
    ) {
        return createOpen(title, description, rewardText, assignedById, objective, deadlineDurationMillis, false, ItemStack.EMPTY);
    }

    public static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion
    ) {
        return createOpen(title, description, rewardText, assignedById, objective, deadlineDurationMillis,
                automaticCompletion, ItemStack.EMPTY);
    }

    public static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            ItemStack itemReward
    ) {
        return createOpen(title, description, rewardText, assignedById, objective, deadlineDurationMillis,
                automaticCompletion, itemReward, "");
    }

    public static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            ItemStack itemReward,
            String targetRoleId
    ) {
        return createOpen(title, description, rewardText, assignedById, objective, deadlineDurationMillis,
                automaticCompletion, itemReward, MissionAssignmentMode.OPEN, targetRoleId);
    }

    public static OrganizationMission createCompetitive(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            ItemStack itemReward
    ) {
        return createCompetitive(title, description, rewardText, assignedById, objective, deadlineDurationMillis,
                automaticCompletion, itemReward, "");
    }

    public static OrganizationMission createCompetitive(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            ItemStack itemReward,
            String targetRoleId
    ) {
        return createOpen(title, description, rewardText, assignedById, objective, deadlineDurationMillis,
                automaticCompletion, itemReward, MissionAssignmentMode.COMPETITIVE, targetRoleId);
    }

    private static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            ItemStack itemReward,
            MissionAssignmentMode assignmentMode,
            String targetRoleId
    ) {
        return new OrganizationMission(
                UUID.randomUUID(), title, description, rewardText,
                assignmentMode, Optional.empty(), assignedById,
                MissionStatus.OPEN, System.currentTimeMillis(), 0L, objective, 0L,
                automaticCompletion, itemReward, itemReward.getCount(),
                new MissionRuntimeState(deadlineDurationMillis, List.of(), targetRoleId)
        );
    }

    public UUID id() { return id; }
    public String title() { return title; }
    public String description() { return description; }
    public String rewardText() { return rewardText; }
    public MissionAssignmentMode assignmentMode() { return assignmentMode; }
    public String targetRoleId() { return targetRoleId; }
    public boolean hasTargetRole() { return !targetRoleId.isBlank(); }
    public UUID assignedMemberId() { return assignedMemberId; }
    public UUID assignedById() { return assignedById; }
    public MissionStatus status() { return status; }
    public long createdAt() { return createdAt; }
    public long completedAt() { return completedAt; }
    public MissionObjective objective() { return objective; }
    public long expiresAt() { return expiresAt; }
    public long deadlineDurationMillis() { return deadlineDurationMillis; }
    public boolean automaticCompletion() { return automaticCompletion; }

    public boolean isCompetitive() { return assignmentMode == MissionAssignmentMode.COMPETITIVE; }
    public int participantCount() { return participants.size(); }

    public MissionObjective objectiveFor(UUID memberId) {
        if (!isCompetitive()) {
            return objective;
        }
        MissionParticipant participant = participants.get(memberId);
        if (participant != null) {
            return participant.objective();
        }
        if (assignedMemberId != null) {
            MissionParticipant winner = participants.get(assignedMemberId);
            if (winner != null) {
                return winner.objective();
            }
        }
        return objective;
    }

    public boolean hasItemReward() { return !itemReward.isEmpty(); }
    public boolean hasUnclaimedItemReward() { return hasItemReward() && unclaimedItemRewardCount > 0; }
    public int itemRewardCount() { return itemReward.getCount(); }
    public int unclaimedItemRewardCount() { return unclaimedItemRewardCount; }

    public ItemStack itemReward() {
        return itemReward.copy();
    }

    public ItemStack unclaimedItemReward() {
        if (!hasUnclaimedItemReward()) {
            return ItemStack.EMPTY;
        }
        ItemStack outstanding = itemReward.copy();
        outstanding.setCount(unclaimedItemRewardCount);
        return outstanding;
    }

    public boolean reduceUnclaimedItemReward(int deliveredCount) {
        if (deliveredCount <= 0 || unclaimedItemRewardCount <= 0) {
            return false;
        }
        unclaimedItemRewardCount = Math.max(0, unclaimedItemRewardCount - deliveredCount);
        return true;
    }

    public boolean clearUnclaimedItemReward() {
        if (unclaimedItemRewardCount <= 0) {
            return false;
        }
        unclaimedItemRewardCount = 0;
        return true;
    }

    private ItemStack itemRewardForSaving() { return itemReward.copy(); }
    private int unclaimedRewardForSaving() { return unclaimedItemRewardCount; }
    private MissionRuntimeState runtimeForSaving() {
        return new MissionRuntimeState(deadlineDurationMillis, List.copyOf(participants.values()), targetRoleId);
    }

    public boolean hasDeadline() {
        return expiresAt > 0L || deadlineDurationMillis > 0L;
    }

    public boolean hasActiveDeadline() {
        return expiresAt > 0L;
    }

    public boolean deadlineAwaitingAcceptance() {
        return deadlineDurationMillis > 0L && expiresAt <= 0L && !status.isTerminal();
    }

    public long remainingMillis(long now) {
        return hasActiveDeadline() ? Math.max(0L, expiresAt - now) : deadlineDurationMillis;
    }

    public boolean isExpired(long now) {
        return hasActiveDeadline() && now >= expiresAt;
    }

    private void activateDeadline(long now) {
        if (deadlineDurationMillis > 0L && expiresAt <= 0L) {
            expiresAt = now + deadlineDurationMillis;
        }
    }

    public boolean expireIfNeeded(long now) {
        if (status.isTerminal() || !isExpired(now)) {
            return false;
        }
        status = MissionStatus.EXPIRED;
        completedAt = now;
        return true;
    }

    public boolean objectiveComplete() {
        return objectiveFor(assignedMemberId).isComplete();
    }

    public boolean objectiveComplete(UUID memberId) {
        return objectiveFor(memberId).isComplete();
    }

    public boolean isOpenForClaim() {
        return assignmentMode == MissionAssignmentMode.OPEN
                && status == MissionStatus.OPEN
                && assignedMemberId == null;
    }

    public boolean canJoinCompetition(UUID playerId) {
        return isCompetitive()
                && assignedMemberId == null
                && (status == MissionStatus.OPEN || status == MissionStatus.ASSIGNED)
                && !participants.containsKey(playerId);
    }

    public boolean canAcceptDirect(UUID playerId) {
        return assignmentMode == MissionAssignmentMode.DIRECT
                && status == MissionStatus.PENDING_ACCEPTANCE
                && isAssignedTo(playerId);
    }

    public boolean isAssignedTo(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        if (!isCompetitive()) {
            return assignedMemberId != null && assignedMemberId.equals(playerId);
        }
        if (assignedMemberId != null) {
            return assignedMemberId.equals(playerId);
        }
        return participants.containsKey(playerId);
    }

    public boolean acceptDirect(UUID playerId, long now) {
        if (!canAcceptDirect(playerId)) {
            return false;
        }
        status = MissionStatus.ASSIGNED;
        activateDeadline(now);
        return true;
    }

    public boolean claim(UUID playerId, long now) {
        if (isOpenForClaim()) {
            assignedMemberId = playerId;
            status = MissionStatus.ASSIGNED;
            activateDeadline(now);
            return true;
        }
        if (!canJoinCompetition(playerId)) {
            return false;
        }
        participants.put(playerId, MissionParticipant.create(playerId, objective));
        status = MissionStatus.ASSIGNED;
        activateDeadline(now);
        return true;
    }

    public boolean abandonClaim(UUID playerId) {
        if (assignmentMode == MissionAssignmentMode.OPEN
                && status == MissionStatus.ASSIGNED
                && isAssignedTo(playerId)) {
            assignedMemberId = null;
            status = MissionStatus.OPEN;
            return true;
        }
        if (!isCompetitive() || assignedMemberId != null || status != MissionStatus.ASSIGNED) {
            return false;
        }
        if (participants.remove(playerId) == null) {
            return false;
        }
        if (participants.isEmpty()) {
            status = MissionStatus.OPEN;
        }
        return true;
    }

    public boolean markReadyForReview(UUID playerId) {
        if (status != MissionStatus.ASSIGNED || !isAssignedTo(playerId) || !objectiveComplete(playerId)) {
            return false;
        }
        if (isCompetitive()) {
            assignedMemberId = playerId;
        }
        status = MissionStatus.READY_FOR_REVIEW;
        return true;
    }

    public boolean returnToAssigned() {
        if (status != MissionStatus.READY_FOR_REVIEW || assignedMemberId == null) {
            return false;
        }
        if (isCompetitive()) {
            assignedMemberId = null;
            status = participants.isEmpty() ? MissionStatus.OPEN : MissionStatus.ASSIGNED;
            return true;
        }
        status = MissionStatus.ASSIGNED;
        return true;
    }

    public boolean complete() {
        if (status != MissionStatus.READY_FOR_REVIEW) {
            return false;
        }
        status = MissionStatus.COMPLETED;
        completedAt = System.currentTimeMillis();
        return true;
    }

    public boolean completeAutomatically(UUID playerId) {
        if (!automaticCompletion || status != MissionStatus.ASSIGNED || !isAssignedTo(playerId) || !objectiveComplete(playerId)) {
            return false;
        }
        if (isCompetitive()) {
            assignedMemberId = playerId;
        }
        status = MissionStatus.COMPLETED;
        completedAt = System.currentTimeMillis();
        return true;
    }

    public boolean cancel() {
        if (status.isTerminal()) {
            return false;
        }
        status = MissionStatus.CANCELLED;
        completedAt = System.currentTimeMillis();
        return true;
    }
}
