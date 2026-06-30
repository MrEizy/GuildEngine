package net.zic.guildengine.features.mission;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.activity.OrganizationActivityCategory;
import net.zic.guildengine.features.activity.OrganizationActivityLogger;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.features.treasury.TreasuryManager;
import net.zic.guildengine.util.GuildEngineGuardrails;

import java.util.Optional;
import java.util.UUID;

public final class MissionManager {

    public static final int MIN_TITLE_LENGTH = 3;
    public static final int MAX_TITLE_LENGTH = 48;
    public static final int MAX_DESCRIPTION_LENGTH = 160;
    public static final int MAX_REWARD_LENGTH = 64;
    public static final int MAX_OBJECTIVE_TARGET_LENGTH = 128;

    public static final String REWARD_SOURCE_NONE = "none";
    public static final String REWARD_SOURCE_TREASURY = "treasury";
    public static final String REWARD_SOURCE_INVENTORY = "inventory";

    private final MinecraftServer server;
    private final GuildEngineSavedData data;
    private final MissionRewardService rewardService;
    private final MissionExpirationService expirationService;
    private final MissionObjectiveService objectiveService;

    private MissionManager(MinecraftServer server) {
        this.server = server;
        this.data = GuildEngineSavedData.get(server);
        this.rewardService = new MissionRewardService(TreasuryManager.get(server));
        this.expirationService = new MissionExpirationService(data, rewardService);
        this.objectiveService = new MissionObjectiveService(data, expirationService, rewardService);
    }

    public static MissionManager get(MinecraftServer server) {
        return new MissionManager(server);
    }

    public CreateStatus createMission(
            UUID senderId,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText
    ) {
        return createDirectMission(senderId, assignedMemberId, requestedTitle, requestedDescription, requestedRewardText);
    }

    public CreateStatus createDirectMission(
            UUID senderId,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText
    ) {
        Optional<Organization> result = editableOrganization(senderId);
        if (result.isEmpty()) {
            return creationPrecheckStatus(senderId);
        }
        return createDirect(result.get(), null, senderId, assignedMemberId, requestedTitle, requestedDescription,
                requestedRewardText, MissionObjective.freeform(), 0L, false,
                REWARD_SOURCE_NONE, -1, 0);
    }

    public CreateStatus createDirectMission(
            ServerPlayer sender,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        Optional<Organization> result = editableOrganization(sender.getUUID());
        if (result.isEmpty()) {
            return creationPrecheckStatus(sender.getUUID());
        }

        MissionObjectiveService.ObjectiveValidation objective = objectiveService.validate(
                sender, objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion
        );
        if (objective.status() != CreateStatus.SUCCESS) {
            return objective.status();
        }

        return createDirect(result.get(), sender, sender.getUUID(), assignedMemberId, requestedTitle,
                requestedDescription, requestedRewardText, objective.objective(), objective.deadlineDurationMillis(),
                objective.automaticCompletion(), itemRewardSource, itemRewardSlot, itemRewardAmount);
    }

    public CreateStatus createDirectMission(
            ServerPlayer sender,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        return createDirectMission(sender, assignedMemberId, requestedTitle, requestedDescription, requestedRewardText,
                objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                REWARD_SOURCE_NONE, -1, 0);
    }

    private CreateStatus createDirect(
            Organization organization,
            ServerPlayer rewardProvider,
            UUID senderId,
            UUID assignedMemberId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        if (!organization.containsMember(assignedMemberId)) {
            return CreateStatus.TARGET_NOT_IN_ORGANIZATION;
        }
        if (!MissionAccess.canAssignTo(organization, senderId, assignedMemberId)) {
            return CreateStatus.CANNOT_ASSIGN_TO_TARGET;
        }

        CreateStatus limitStatus = MissionLimitService.creationLimitStatus(expirationService, organization, assignedMemberId);
        if (limitStatus != CreateStatus.SUCCESS) {
            return limitStatus;
        }

        MissionTextValidator.MissionText text = MissionTextValidator.validate(requestedTitle, requestedDescription, requestedRewardText);
        if (text.status() != CreateStatus.SUCCESS) {
            return text.status();
        }

        MissionRewardService.RewardReservation reservation = rewardService.reserveItemReward(
                rewardProvider, organization, itemRewardSource, itemRewardSlot, itemRewardAmount
        );
        if (reservation.status() != CreateStatus.SUCCESS) {
            return reservation.status();
        }

        OrganizationMission mission = OrganizationMission.createDirect(
                text.title(), text.description(), text.rewardText(), assignedMemberId, senderId, objective,
                deadlineDurationMillis, automaticCompletion, reservation.stack()
        );
        organization.addMission(mission, GuildEngineGuardrails.missionRetentionLimit());
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.MISSIONS,
                "mission_created_direct",
                senderId,
                "",
                text.title(),
                OrganizationActivityLogger.memberName(organization, assignedMemberId, "")
        );
        data.markChanged();
        return CreateStatus.SUCCESS;
    }

    public CreateStatus createOpenMission(
            UUID senderId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText
    ) {
        Optional<Organization> result = editableOrganization(senderId);
        if (result.isEmpty()) {
            return creationPrecheckStatus(senderId);
        }
        return createOpen(result.get(), null, senderId, requestedTitle, requestedDescription, requestedRewardText,
                MissionObjective.freeform(), 0L, false, REWARD_SOURCE_NONE, -1, 0, "");
    }

    public CreateStatus createOpenMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        return createOpenMission(sender, requestedTitle, requestedDescription, requestedRewardText,
                objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                itemRewardSource, itemRewardSlot, itemRewardAmount, "");
    }

    public CreateStatus createOpenMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount,
            String targetRoleId
    ) {
        Optional<Organization> result = editableOrganization(sender.getUUID());
        if (result.isEmpty()) {
            return creationPrecheckStatus(sender.getUUID());
        }

        MissionObjectiveService.ObjectiveValidation objective = objectiveService.validate(
                sender, objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion
        );
        if (objective.status() != CreateStatus.SUCCESS) {
            return objective.status();
        }

        return createOpen(result.get(), sender, sender.getUUID(), requestedTitle, requestedDescription,
                requestedRewardText, objective.objective(), objective.deadlineDurationMillis(), objective.automaticCompletion(),
                itemRewardSource, itemRewardSlot, itemRewardAmount, targetRoleId);
    }

    public CreateStatus createOpenMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        return createOpenMission(sender, requestedTitle, requestedDescription, requestedRewardText,
                objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                REWARD_SOURCE_NONE, -1, 0, "");
    }

    public CreateStatus createCompetitiveMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        return createCompetitiveMission(sender, requestedTitle, requestedDescription, requestedRewardText,
                objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                itemRewardSource, itemRewardSlot, itemRewardAmount, "");
    }

    public CreateStatus createCompetitiveMission(
            ServerPlayer sender,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            String objectiveTypeId,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount,
            String targetRoleId
    ) {
        Optional<Organization> result = editableOrganization(sender.getUUID());
        if (result.isEmpty()) {
            return creationPrecheckStatus(sender.getUUID());
        }

        MissionObjectiveService.ObjectiveValidation objective = objectiveService.validate(
                sender, objectiveTypeId, objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion
        );
        if (objective.status() != CreateStatus.SUCCESS) {
            return objective.status();
        }

        return createCompetitive(result.get(), sender, sender.getUUID(), requestedTitle, requestedDescription,
                requestedRewardText, objective.objective(), objective.deadlineDurationMillis(), objective.automaticCompletion(),
                itemRewardSource, itemRewardSlot, itemRewardAmount, targetRoleId);
    }

    private CreateStatus createOpen(
            Organization organization,
            ServerPlayer rewardProvider,
            UUID senderId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount,
            String targetRoleId
    ) {
        String roleTarget = normalizeTargetRoleId(targetRoleId);
        if (!MissionAccess.canAssignToRole(organization, senderId, roleTarget)) {
            return CreateStatus.CANNOT_ASSIGN_TO_ROLE;
        }

        CreateStatus limitStatus = MissionLimitService.creationLimitStatus(expirationService, organization, null);
        if (limitStatus != CreateStatus.SUCCESS) {
            return limitStatus;
        }

        MissionTextValidator.MissionText text = MissionTextValidator.validate(requestedTitle, requestedDescription, requestedRewardText);
        if (text.status() != CreateStatus.SUCCESS) {
            return text.status();
        }

        MissionRewardService.RewardReservation reservation = rewardService.reserveItemReward(
                rewardProvider, organization, itemRewardSource, itemRewardSlot, itemRewardAmount
        );
        if (reservation.status() != CreateStatus.SUCCESS) {
            return reservation.status();
        }

        OrganizationMission mission = OrganizationMission.createOpen(
                text.title(), text.description(), text.rewardText(), senderId, objective, deadlineDurationMillis,
                automaticCompletion, reservation.stack(), roleTarget
        );
        organization.addMission(mission, GuildEngineGuardrails.missionRetentionLimit());
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.MISSIONS,
                "mission_posted_open",
                senderId,
                "",
                text.title(),
                roleTarget.isBlank() ? "" : OrganizationActivityLogger.roleName(organization, roleTarget)
        );
        data.markChanged();
        return CreateStatus.SUCCESS;
    }

    private CreateStatus createCompetitive(
            Organization organization,
            ServerPlayer rewardProvider,
            UUID senderId,
            String requestedTitle,
            String requestedDescription,
            String requestedRewardText,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount,
            String targetRoleId
    ) {
        String roleTarget = normalizeTargetRoleId(targetRoleId);
        if (!MissionAccess.canAssignToRole(organization, senderId, roleTarget)) {
            return CreateStatus.CANNOT_ASSIGN_TO_ROLE;
        }

        CreateStatus limitStatus = MissionLimitService.creationLimitStatus(expirationService, organization, null);
        if (limitStatus != CreateStatus.SUCCESS) {
            return limitStatus;
        }

        MissionTextValidator.MissionText text = MissionTextValidator.validate(requestedTitle, requestedDescription, requestedRewardText);
        if (text.status() != CreateStatus.SUCCESS) {
            return text.status();
        }

        MissionRewardService.RewardReservation reservation = rewardService.reserveItemReward(
                rewardProvider, organization, itemRewardSource, itemRewardSlot, itemRewardAmount
        );
        if (reservation.status() != CreateStatus.SUCCESS) {
            return reservation.status();
        }

        OrganizationMission mission = OrganizationMission.createCompetitive(
                text.title(), text.description(), text.rewardText(), senderId, objective, deadlineDurationMillis,
                automaticCompletion, reservation.stack(), roleTarget
        );
        organization.addMission(mission, GuildEngineGuardrails.missionRetentionLimit());
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.MISSIONS,
                "mission_posted_competitive",
                senderId,
                "",
                text.title(),
                roleTarget.isBlank() ? "" : OrganizationActivityLogger.roleName(organization, roleTarget)
        );
        data.markChanged();
        return CreateStatus.SUCCESS;
    }

    public TransitionStatus acceptAssignedMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) {
            return TransitionStatus.MISSION_NOT_FOUND;
        }
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(senderId)) {
            return TransitionStatus.NO_PERMISSION;
        }
        if (!mission.acceptDirect(senderId, System.currentTimeMillis())) {
            return TransitionStatus.INVALID_STATE;
        }
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus claimOpenMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) {
            return TransitionStatus.MISSION_NOT_FOUND;
        }
        MissionContext value = context.get();
        if (value.mission().expireIfNeeded(System.currentTimeMillis())) {
            rewardService.refundExpiredRewardIfPossible(value.organization(), value.mission());
            data.markChanged();
            return TransitionStatus.INVALID_STATE;
        }
        if (!MissionAccess.canClaimOpenMission(value.organization(), senderId, value.mission())) {
            return value.mission().isOpenForClaim() || value.mission().canJoinCompetition(senderId)
                    ? TransitionStatus.NO_PERMISSION
                    : TransitionStatus.INVALID_STATE;
        }
        expirationService.expireOrganizationMissions(value.organization());
        if (MissionLimitService.activeAssignedMissionsFor(value.organization(), senderId) >= Config.MAX_ACTIVE_MISSIONS_PER_MEMBER.get()) {
            return TransitionStatus.MEMBER_MISSION_LIMIT;
        }
        if (!value.mission().claim(senderId, System.currentTimeMillis())) {
            return TransitionStatus.INVALID_STATE;
        }
        OrganizationActivityLogger.record(
                value.organization(),
                OrganizationActivityCategory.MISSIONS,
                "mission_claimed",
                senderId,
                "",
                value.mission().title(),
                ""
        );
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus abandonOpenMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(senderId)) return TransitionStatus.NO_PERMISSION;
        MissionObjective objective = mission.objectiveFor(senderId);
        if (objective.type() == MissionObjectiveType.DELIVER_ITEM && objective.progress() > 0) {
            return TransitionStatus.INVALID_STATE;
        }
        if (!mission.abandonClaim(senderId)) return TransitionStatus.INVALID_STATE;
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus markReadyForReview(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(senderId)) return TransitionStatus.NO_PERMISSION;
        if (mission.expireIfNeeded(System.currentTimeMillis())) {
            rewardService.refundExpiredRewardIfPossible(context.get().organization(), mission);
            data.markChanged();
            return TransitionStatus.INVALID_STATE;
        }
        if (mission.status() == MissionStatus.ASSIGNED && !mission.objectiveComplete(senderId)) {
            return TransitionStatus.OBJECTIVE_INCOMPLETE;
        }
        if (!mission.markReadyForReview(senderId)) return TransitionStatus.INVALID_STATE;
        OrganizationActivityLogger.record(
                context.get().organization(),
                OrganizationActivityCategory.MISSIONS,
                "mission_submitted",
                senderId,
                "",
                mission.title(),
                ""
        );
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public TransitionStatus approveCompletion(UUID senderId, UUID missionId) {
        return reviewMission(senderId, missionId, ReviewAction.APPROVE, null);
    }

    public TransitionStatus approveCompletion(ServerPlayer reviewer, UUID missionId) {
        return reviewMission(reviewer.getUUID(), missionId, ReviewAction.APPROVE, reviewer);
    }

    public TransitionStatus returnToMember(UUID senderId, UUID missionId) {
        return reviewMission(senderId, missionId, ReviewAction.RETURN, null);
    }

    public CancellationResult cancelMission(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return CancellationResult.withStatus(TransitionStatus.MISSION_NOT_FOUND);
        MissionContext value = context.get();
        if (!MissionAccess.canCancel(value.organization(), senderId, value.mission())) {
            return CancellationResult.withStatus(TransitionStatus.NO_PERMISSION);
        }
        if (value.mission().status().isTerminal()) {
            return CancellationResult.withStatus(TransitionStatus.INVALID_STATE);
        }
        if (!rewardService.returnPendingRewardToTreasury(value.organization(), value.mission())) {
            return CancellationResult.withStatus(TransitionStatus.REWARD_REFUND_NO_SPACE);
        }
        UUID assigneeId = value.mission().assignedMemberId();
        String missionTitle = value.mission().title();
        if (!value.organization().removeMission(missionId)) {
            return CancellationResult.withStatus(TransitionStatus.MISSION_NOT_FOUND);
        }
        OrganizationActivityLogger.record(
                value.organization(),
                OrganizationActivityCategory.MISSIONS,
                "mission_cancelled",
                senderId,
                "",
                missionTitle,
                ""
        );
        data.markChanged();
        return new CancellationResult(TransitionStatus.SUCCESS, assigneeId, missionTitle);
    }

    public TransitionStatus reclaimExpiredReward(UUID senderId, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        Organization organization = context.get().organization();
        OrganizationMission mission = context.get().mission();
        if (!organization.hasPermission(senderId, OrganizationPermission.ASSIGN_MISSIONS)) {
            return TransitionStatus.NO_PERMISSION;
        }
        if (mission.status() != MissionStatus.EXPIRED || !mission.hasUnclaimedItemReward()) {
            return TransitionStatus.REWARD_NOT_AVAILABLE;
        }
        if (!rewardService.returnPendingRewardToTreasury(organization, mission)) {
            return TransitionStatus.REWARD_REFUND_NO_SPACE;
        }
        organization.removeMission(mission.id());
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public RewardClaimStatus claimItemReward(ServerPlayer player, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(player.getUUID(), missionId);
        if (context.isEmpty()) return RewardClaimStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(player.getUUID())) return RewardClaimStatus.NO_PERMISSION;
        if (mission.status() != MissionStatus.COMPLETED || !mission.hasUnclaimedItemReward()) {
            return RewardClaimStatus.INVALID_STATE;
        }
        MissionRewardService.RewardDelivery delivery = rewardService.deliverPendingReward(player, mission);
        if (delivery.moved() <= 0) {
            return RewardClaimStatus.INVENTORY_FULL;
        }
        data.markChanged();
        return delivery.remaining() > 0 ? RewardClaimStatus.PARTIAL_SUCCESS : RewardClaimStatus.SUCCESS;
    }

    private TransitionStatus reviewMission(UUID senderId, UUID missionId, ReviewAction action, ServerPlayer reviewer) {
        Optional<MissionContext> context = findMissionForMember(senderId, missionId);
        if (context.isEmpty()) return TransitionStatus.MISSION_NOT_FOUND;
        MissionContext value = context.get();
        if (!MissionAccess.canReview(value.organization(), senderId, value.mission())) return TransitionStatus.NO_PERMISSION;
        boolean changed = switch (action) {
            case APPROVE -> value.mission().complete();
            case RETURN -> value.mission().returnToAssigned();
        };
        if (!changed) return TransitionStatus.INVALID_STATE;

        OrganizationActivityLogger.record(
                value.organization(),
                OrganizationActivityCategory.MISSIONS,
                action == ReviewAction.APPROVE ? "mission_approved" : "mission_returned",
                senderId,
                "",
                value.mission().title(),
                ""
        );

        if (action == ReviewAction.APPROVE && value.mission().hasUnclaimedItemReward()) {
            ServerPlayer assignee = server.getPlayerList().getPlayer(value.mission().assignedMemberId());
            if (assignee != null) {
                rewardService.notifyRewardDelivery(assignee, rewardService.deliverPendingReward(assignee, value.mission()));
            }
        }
        data.markChanged();
        return TransitionStatus.SUCCESS;
    }

    public boolean expireOrganizationMissions(Organization organization) {
        return expirationService.expireOrganizationMissions(organization);
    }

    public boolean expireOrganizationMissionsOncePerSweep(Organization organization) {
        return expirationService.expireOrganizationMissionsOncePerSweep(organization);
    }

    public boolean recordEntityKill(ServerPlayer player, EntityType<?> entityType) {
        return objectiveService.recordEntityKill(player, entityType);
    }

    public boolean updateTrackedObjectives(ServerPlayer player) {
        return objectiveService.updateTrackedObjectives(player);
    }

    public DeliveryStatus deliverItems(ServerPlayer player, UUID missionId) {
        return objectiveService.deliverItems(player, missionId);
    }

    private Optional<Organization> editableOrganization(UUID senderId) {
        if (!Config.ENABLE_MISSIONS.get()) return Optional.empty();
        return data.findByMember(senderId).filter(organization -> organization.hasPermission(senderId, OrganizationPermission.ASSIGN_MISSIONS));
    }

    private CreateStatus creationPrecheckStatus(UUID senderId) {
        if (!Config.ENABLE_MISSIONS.get()) return CreateStatus.FEATURE_DISABLED;
        Optional<Organization> organization = data.findByMember(senderId);
        if (organization.isEmpty()) return CreateStatus.NOT_IN_ORGANIZATION;
        return organization.get().hasPermission(senderId, OrganizationPermission.ASSIGN_MISSIONS)
                ? CreateStatus.SUCCESS : CreateStatus.NO_PERMISSION;
    }

    private Optional<MissionContext> findMissionForMember(UUID memberId, UUID missionId) {
        return data.findByMember(memberId).map(organization -> {
            OrganizationMission mission = organization.getMission(missionId);
            return mission == null ? null : new MissionContext(organization, mission);
        });
    }

    private static String normalizeTargetRoleId(String targetRoleId) {
        return targetRoleId == null ? "" : targetRoleId.strip();
    }

    public static boolean canAssignTo(Organization organization, UUID senderId, UUID targetId) {
        return MissionAccess.canAssignTo(organization, senderId, targetId);
    }

    public static boolean canAssignToRole(Organization organization, UUID senderId, String targetRoleId) {
        return MissionAccess.canAssignToRole(organization, senderId, targetRoleId);
    }

    public static boolean canClaimOpenMission(Organization organization, UUID viewerId, OrganizationMission mission) {
        return MissionAccess.canClaimOpenMission(organization, viewerId, mission);
    }

    public static boolean canReview(Organization organization, UUID viewerId, OrganizationMission mission) {
        return MissionAccess.canReview(organization, viewerId, mission);
    }

    public static boolean canCancel(Organization organization, UUID viewerId, OrganizationMission mission) {
        return MissionAccess.canCancel(organization, viewerId, mission);
    }

    public static boolean canReclaimExpiredReward(Organization organization, UUID viewerId, OrganizationMission mission) {
        return MissionAccess.canReclaimExpiredReward(organization, viewerId, mission);
    }

    private enum ReviewAction { APPROVE, RETURN }

    private record MissionContext(Organization organization, OrganizationMission mission) { }

    public record CancellationResult(TransitionStatus status, UUID assignedMemberId, String missionTitle) {
        private static CancellationResult withStatus(TransitionStatus status) {
            return new CancellationResult(status, null, "");
        }
    }

    public enum CreateStatus {
        SUCCESS, FEATURE_DISABLED, NOT_IN_ORGANIZATION, NO_PERMISSION,
        TARGET_NOT_IN_ORGANIZATION, CANNOT_ASSIGN_TO_TARGET, CANNOT_ASSIGN_TO_ROLE,
        INVALID_TITLE, INVALID_DESCRIPTION, INVALID_REWARD,
        INVALID_OBJECTIVE, INVALID_OBJECTIVE_TARGET, INVALID_OBJECTIVE_AMOUNT, INVALID_DEADLINE,
        AUTOMATIC_COMPLETION_DISABLED, INVALID_AUTOMATIC_COMPLETION,
        ITEM_REWARDS_DISABLED, INVALID_REWARD_SOURCE, INVALID_ITEM_REWARD_AMOUNT,
        REWARD_STACK_UNAVAILABLE, NO_REWARD_PERMISSION,
        ORGANIZATION_MISSION_LIMIT, MEMBER_MISSION_LIMIT
    }

    public enum TransitionStatus {
        SUCCESS, MISSION_NOT_FOUND, NO_PERMISSION, INVALID_STATE, OBJECTIVE_INCOMPLETE,
        MEMBER_MISSION_LIMIT, REWARD_NOT_AVAILABLE, REWARD_REFUND_NO_SPACE
    }

    public enum DeliveryStatus {
        SUCCESS, MISSION_NOT_FOUND, NO_PERMISSION, INVALID_STATE, INSUFFICIENT_ITEMS
    }

    public enum RewardClaimStatus {
        SUCCESS, PARTIAL_SUCCESS, MISSION_NOT_FOUND, NO_PERMISSION, INVALID_STATE, INVENTORY_FULL
    }
}
