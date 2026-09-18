package net.zic.guildengine.features.mission;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.features.territory.TerritoryManager;
import net.zic.guildengine.util.PlayerInventorySlots;

import java.util.Optional;
import java.util.UUID;

public final class MissionObjectiveService {

    private final GuildEngineSavedData data;
    private final MissionExpirationService expirationService;
    private final MissionRewardService rewardService;

    public MissionObjectiveService(
            GuildEngineSavedData data,
            MissionExpirationService expirationService,
            MissionRewardService rewardService
    ) {
        this.data = data;
        this.expirationService = expirationService;
        this.rewardService = rewardService;
    }

    public boolean recordEntityKill(ServerPlayer player, EntityType<?> entityType) {
        Optional<Organization> result = data.findByMember(player.getUUID());
        if (result.isEmpty() || !Config.ENABLE_MISSIONS.get()) return false;

        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entityType).toString();
        boolean changed = expirationService.expireOrganizationMissions(result.get());
        for (OrganizationMission mission : result.get().missions()) {
            MissionObjective objective = mission.objectiveFor(player.getUUID());
            if (mission.status() == MissionStatus.ASSIGNED
                    && mission.isAssignedTo(player.getUUID())
                    && objective.type() == MissionObjectiveType.KILL_ENTITY
                    && objective.targetId().equals(entityId)) {
                boolean progressed = objective.addProgress(1);
                changed |= progressed;
                if (progressed) {
                    changed |= completeIfAutomatic(player, mission);
                }
            }
        }
        if (changed) data.markChanged();
        return changed;
    }

    public boolean updateTrackedObjectives(ServerPlayer player) {
        Optional<Organization> result = data.findByMember(player.getUUID());
        if (result.isEmpty() || !Config.ENABLE_MISSIONS.get()) return false;
        Organization organization = result.get();
        boolean changed = expirationService.expireOrganizationMissionsOncePerSweep(organization);

        for (OrganizationMission mission : organization.missions()) {
            if (mission.status() != MissionStatus.ASSIGNED || !mission.isAssignedTo(player.getUUID())) {
                continue;
            }
            MissionObjective objective = mission.objectiveFor(player.getUUID());
            boolean wasComplete = objective.isComplete();
            boolean progressed = false;
            if (objective.type() == MissionObjectiveType.GATHER_ITEM) {
                progressed = updateGatherProgress(player, objective);
            } else if (objective.type() == MissionObjectiveType.VISIT_LOCATION) {
                progressed = updateLocationProgress(player, objective);
            }
            changed |= progressed;
            if (progressed) {
                boolean completedAutomatically = completeIfAutomatic(player, mission);
                changed |= completedAutomatically;
                if (!completedAutomatically && !wasComplete && objective.isComplete()) {
                    player.sendSystemMessage(Component.translatable(
                            "message.guildengine.mission.objective_ready", mission.title()
                    ));
                }
            }
        }
        if (changed) data.markChanged();
        return changed;
    }

    public MissionManager.DeliveryStatus deliverItems(ServerPlayer player, UUID missionId) {
        Optional<MissionContext> context = findMissionForMember(player.getUUID(), missionId);
        if (context.isEmpty()) return MissionManager.DeliveryStatus.MISSION_NOT_FOUND;
        OrganizationMission mission = context.get().mission();
        if (!mission.isAssignedTo(player.getUUID())) return MissionManager.DeliveryStatus.NO_PERMISSION;
        if (mission.expireIfNeeded(System.currentTimeMillis())) {
            rewardService.refundExpiredRewardIfPossible(context.get().organization(), mission);
            data.markChanged();
            return MissionManager.DeliveryStatus.INVALID_STATE;
        }
        MissionObjective objective = mission.objectiveFor(player.getUUID());
        if (mission.status() != MissionStatus.ASSIGNED
                || objective.type() != MissionObjectiveType.DELIVER_ITEM
                || mission.objectiveComplete(player.getUUID())) {
            return MissionManager.DeliveryStatus.INVALID_STATE;
        }

        Identifier itemId = tryParseIdentifier(objective.targetId());
        if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
            return MissionManager.DeliveryStatus.INVALID_STATE;
        }
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        int remaining = objective.requiredAmount() - objective.progress();
        if (countInventoryItems(player, item) < remaining) {
            return MissionManager.DeliveryStatus.INSUFFICIENT_ITEMS;
        }

        removeInventoryItems(player, item, remaining);
        objective.addProgress(remaining);
        completeIfAutomatic(player, mission);
        data.markChanged();
        return MissionManager.DeliveryStatus.SUCCESS;
    }

    public ObjectiveValidation validate(
            ServerPlayer sender,
            String objectiveTypeId,
            String objectiveTargetId,
            int requestedAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        MissionObjectiveType type;
        try {
            type = MissionObjectiveType.fromId(objectiveTypeId);
        } catch (IllegalArgumentException exception) {
            return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_OBJECTIVE);
        }

        if (automaticCompletion && !Config.ALLOW_AUTOMATIC_MISSION_COMPLETION.get()) {
            return ObjectiveValidation.invalid(MissionManager.CreateStatus.AUTOMATIC_COMPLETION_DISABLED);
        }
        if (automaticCompletion && !type.supportsAutomaticCompletion()) {
            return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_AUTOMATIC_COMPLETION);
        }

        if (deadlineMinutes < 0 || deadlineMinutes > Config.MAX_MISSION_DEADLINE_MINUTES.get()) {
            return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_DEADLINE);
        }
        long deadlineDurationMillis = deadlineMinutes == 0 ? 0L : deadlineMinutes * 60_000L;

        if (type == MissionObjectiveType.FREEFORM) {
            return new ObjectiveValidation(MissionManager.CreateStatus.SUCCESS, MissionObjective.freeform(), deadlineDurationMillis, false);
        }
        if (type == MissionObjectiveType.VISIT_LOCATION) {
            return new ObjectiveValidation(
                    MissionManager.CreateStatus.SUCCESS,
                    MissionObjective.visitLocation(
                            TerritoryManager.dimensionId(sender.level()), sender.blockPosition(), Config.MISSION_VISIT_RADIUS.get()
                    ),
                    deadlineDurationMillis,
                    automaticCompletion
            );
        }
        if (requestedAmount < 1 || requestedAmount > Config.MAX_MISSION_OBJECTIVE_AMOUNT.get()) {
            return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_OBJECTIVE_AMOUNT);
        }

        String targetId = objectiveTargetId.strip();
        if (targetId.isEmpty() || targetId.length() > MissionManager.MAX_OBJECTIVE_TARGET_LENGTH) {
            return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_OBJECTIVE_TARGET);
        }
        Identifier id = tryParseIdentifier(targetId);
        if (id == null) return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_OBJECTIVE_TARGET);

        if (type == MissionObjectiveType.KILL_ENTITY) {
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_OBJECTIVE_TARGET);
            }
            return new ObjectiveValidation(
                    MissionManager.CreateStatus.SUCCESS,
                    MissionObjective.killEntity(id.toString(), requestedAmount),
                    deadlineDurationMillis,
                    automaticCompletion
            );
        }
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            return ObjectiveValidation.invalid(MissionManager.CreateStatus.INVALID_OBJECTIVE_TARGET);
        }
        MissionObjective objective = type == MissionObjectiveType.DELIVER_ITEM
                ? MissionObjective.deliverItem(id.toString(), requestedAmount)
                : MissionObjective.gatherItem(id.toString(), requestedAmount);
        return new ObjectiveValidation(MissionManager.CreateStatus.SUCCESS, objective, deadlineDurationMillis, automaticCompletion);
    }

    private boolean updateGatherProgress(ServerPlayer player, MissionObjective objective) {
        Identifier itemId = tryParseIdentifier(objective.targetId());
        if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) return false;
        Item item = BuiltInRegistries.ITEM.getValue(itemId);
        return objective.setProgress(countInventoryItems(player, item));
    }

    private static int countInventoryItems(ServerPlayer player, Item item) {
        int count = 0;
        for (int slot = 0; slot < PlayerInventorySlots.MAIN_INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static void removeInventoryItems(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        for (int slot = 0; slot < PlayerInventorySlots.MAIN_INVENTORY_SIZE; slot++) {
            if (remaining <= 0) {
                break;
            }
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(item)) {
                continue;
            }
            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            remaining -= removed;
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }

    private boolean updateLocationProgress(ServerPlayer player, MissionObjective objective) {
        if (!TerritoryManager.dimensionId(player.level()).equals(objective.locationDimensionId())) {
            return false;
        }
        long dx = player.blockPosition().getX() - objective.locationX();
        long dz = player.blockPosition().getZ() - objective.locationZ();
        long radius = objective.locationRadius();

        return dx * dx + dz * dz <= radius * radius && objective.setProgress(1);
    }

    private boolean completeIfAutomatic(ServerPlayer player, OrganizationMission mission) {
        if (!mission.completeAutomatically(player.getUUID())) {
            return false;
        }
        player.sendSystemMessage(Component.translatable(
                "message.guildengine.mission.automatically_completed", mission.title()
        ));
        if (mission.hasUnclaimedItemReward()) {
            rewardService.notifyRewardDelivery(player, rewardService.deliverPendingReward(player, mission));
        }
        return true;
    }

    private Optional<MissionContext> findMissionForMember(UUID memberId, UUID missionId) {
        return data.findByMember(memberId).map(organization -> {
            OrganizationMission mission = organization.getMission(missionId);
            return mission == null ? null : new MissionContext(organization, mission);
        });
    }

    public static Identifier tryParseIdentifier(String value) {
        try {
            return Identifier.parse(value);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private record MissionContext(Organization organization, OrganizationMission mission) { }

    public record ObjectiveValidation(
            MissionManager.CreateStatus status,
            MissionObjective objective,
            long deadlineDurationMillis,
            boolean automaticCompletion
    ) {
        public static ObjectiveValidation invalid(MissionManager.CreateStatus status) {
            return new ObjectiveValidation(status, MissionObjective.freeform(), 0L, false);
        }
    }
}
