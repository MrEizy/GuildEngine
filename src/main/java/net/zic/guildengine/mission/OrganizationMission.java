package net.zic.guildengine.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import java.util.UUID;

public final class OrganizationMission {

    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);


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
                            .forGetter(OrganizationMission::unclaimedRewardForSaving)
            ).apply(instance, OrganizationMission::new));

    private final UUID id;
    private final String title;
    private final String description;
    private final String rewardText;
    private final MissionAssignmentMode assignmentMode;
    private final UUID assignedById;
    private final long createdAt;
    private final MissionObjective objective;
    private final long expiresAt;
    private final boolean automaticCompletion;
    private final ItemStack itemReward;

    private UUID assignedMemberId;
    private MissionStatus status;
    private long completedAt;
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
            int savedUnclaimedItemRewardCount
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.rewardText = rewardText;
        this.assignmentMode = assignmentMode;
        this.assignedMemberId = assignedMemberId.orElse(null);
        this.assignedById = assignedById;
        this.status = status;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
        this.objective = objective;
        this.expiresAt = expiresAt;
        this.automaticCompletion = automaticCompletion && objective.type().supportsAutomaticCompletion();
        this.itemReward = itemReward.copy();
        this.unclaimedItemRewardCount = this.itemReward.isEmpty()
                ? 0
                : Math.max(0, Math.min(
                        savedUnclaimedItemRewardCount < 0 ? this.itemReward.getCount() : savedUnclaimedItemRewardCount,
                        this.itemReward.getCount()
                ));

        if (this.assignmentMode == MissionAssignmentMode.OPEN
                && this.assignedMemberId == null
                && !this.status.isTerminal()) {
            this.status = MissionStatus.OPEN;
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
            long expiresAt
    ) {
        return createDirect(title, description, rewardText, assignedMemberId, assignedById,
                objective, expiresAt, false, ItemStack.EMPTY);
    }

    public static OrganizationMission createDirect(
            String title,
            String description,
            String rewardText,
            UUID assignedMemberId,
            UUID assignedById,
            MissionObjective objective,
            long expiresAt,
            boolean automaticCompletion
    ) {
        return createDirect(title, description, rewardText, assignedMemberId, assignedById,
                objective, expiresAt, automaticCompletion, ItemStack.EMPTY);
    }

    public static OrganizationMission createDirect(
            String title,
            String description,
            String rewardText,
            UUID assignedMemberId,
            UUID assignedById,
            MissionObjective objective,
            long expiresAt,
            boolean automaticCompletion,
            ItemStack itemReward
    ) {
        return new OrganizationMission(
                UUID.randomUUID(), title, description, rewardText,
                MissionAssignmentMode.DIRECT, Optional.of(assignedMemberId), assignedById,
                MissionStatus.ASSIGNED, System.currentTimeMillis(), 0L, objective, expiresAt,
                automaticCompletion, itemReward, itemReward.getCount()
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
            long expiresAt
    ) {
        return createOpen(title, description, rewardText, assignedById, objective, expiresAt, false, ItemStack.EMPTY);
    }

    public static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long expiresAt,
            boolean automaticCompletion
    ) {
        return createOpen(title, description, rewardText, assignedById, objective, expiresAt,
                automaticCompletion, ItemStack.EMPTY);
    }

    public static OrganizationMission createOpen(
            String title,
            String description,
            String rewardText,
            UUID assignedById,
            MissionObjective objective,
            long expiresAt,
            boolean automaticCompletion,
            ItemStack itemReward
    ) {
        return new OrganizationMission(
                UUID.randomUUID(), title, description, rewardText,
                MissionAssignmentMode.OPEN, Optional.empty(), assignedById,
                MissionStatus.OPEN, System.currentTimeMillis(), 0L, objective, expiresAt,
                automaticCompletion, itemReward, itemReward.getCount()
        );
    }

    public UUID id() { return id; }
    public String title() { return title; }
    public String description() { return description; }
    public String rewardText() { return rewardText; }
    public MissionAssignmentMode assignmentMode() { return assignmentMode; }
    public UUID assignedMemberId() { return assignedMemberId; }
    public UUID assignedById() { return assignedById; }
    public MissionStatus status() { return status; }
    public long createdAt() { return createdAt; }
    public long completedAt() { return completedAt; }
    public MissionObjective objective() { return objective; }
    public long expiresAt() { return expiresAt; }
    public boolean automaticCompletion() { return automaticCompletion; }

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

    public boolean hasDeadline() {
        return expiresAt > 0L;
    }

    public long remainingMillis(long now) {
        return hasDeadline() ? Math.max(0L, expiresAt - now) : 0L;
    }

    public boolean isExpired(long now) {
        return hasDeadline() && now >= expiresAt;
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
        return objective.isComplete();
    }

    public boolean isOpenForClaim() {
        return assignmentMode == MissionAssignmentMode.OPEN
                && status == MissionStatus.OPEN
                && assignedMemberId == null;
    }

    public boolean isAssignedTo(UUID playerId) {
        return assignedMemberId != null && assignedMemberId.equals(playerId);
    }

    public boolean claim(UUID playerId) {
        if (!isOpenForClaim()) {
            return false;
        }
        assignedMemberId = playerId;
        status = MissionStatus.ASSIGNED;
        return true;
    }

    public boolean abandonClaim(UUID playerId) {
        if (assignmentMode != MissionAssignmentMode.OPEN
                || status != MissionStatus.ASSIGNED
                || !isAssignedTo(playerId)) {
            return false;
        }
        assignedMemberId = null;
        status = MissionStatus.OPEN;
        return true;
    }

    public boolean markReadyForReview() {
        if (status != MissionStatus.ASSIGNED || assignedMemberId == null || !objectiveComplete()) {
            return false;
        }
        status = MissionStatus.READY_FOR_REVIEW;
        return true;
    }

    public boolean returnToAssigned() {
        if (status != MissionStatus.READY_FOR_REVIEW || assignedMemberId == null) {
            return false;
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

    public boolean completeAutomatically() {
        if (!automaticCompletion || status != MissionStatus.ASSIGNED || assignedMemberId == null || !objectiveComplete()) {
            return false;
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
