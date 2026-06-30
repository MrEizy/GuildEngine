package net.zic.guildengine.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;
import net.zic.guildengine.features.mission.MissionManager;
import net.zic.guildengine.features.mission.MissionObjectiveType;

public record MissionActionPayload(
        String action,
        String missionId,
        String targetMemberId,
        String targetRoleId,
        String title,
        String description,
        String rewardText,
        String objectiveTypeId,
        String objectiveTargetId,
        int objectiveAmount,
        int deadlineMinutes,
        boolean automaticCompletion,
        String itemRewardSource,
        int itemRewardSlot,
        int itemRewardAmount
) implements CustomPacketPayload {

    public static final String CREATE = "create";
    public static final String CREATE_OPEN = "create_open";
    public static final String CREATE_COMPETITIVE = "create_competitive";
    public static final String ACCEPT_ASSIGNED = "accept_assigned";
    public static final String CLAIM_OPEN = "claim_open";
    public static final String ABANDON_OPEN = "abandon_open";
    public static final String MARK_READY = "mark_ready";
    public static final String DELIVER_ITEMS = "deliver_items";
    public static final String CLAIM_REWARD = "claim_reward";
    public static final String RECLAIM_EXPIRED_REWARD = "reclaim_expired_reward";
    public static final String APPROVE = "approve";
    public static final String RETURN_TO_MEMBER = "return_to_member";
    public static final String CANCEL = "cancel";

    public static final Type<MissionActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(GuildEngine.MODID, "mission_action"));

    public static final StreamCodec<ByteBuf, MissionActionPayload> STREAM_CODEC =
            StreamCodec.ofMember(MissionActionPayload::encode, MissionActionPayload::decode);

    private void encode(ByteBuf buffer) {
        ByteBufCodecs.STRING_UTF8.encode(buffer, action);
        ByteBufCodecs.STRING_UTF8.encode(buffer, missionId);
        ByteBufCodecs.STRING_UTF8.encode(buffer, targetMemberId);
        ByteBufCodecs.STRING_UTF8.encode(buffer, targetRoleId);
        ByteBufCodecs.STRING_UTF8.encode(buffer, title);
        ByteBufCodecs.STRING_UTF8.encode(buffer, description);
        ByteBufCodecs.STRING_UTF8.encode(buffer, rewardText);
        ByteBufCodecs.STRING_UTF8.encode(buffer, objectiveTypeId);
        ByteBufCodecs.STRING_UTF8.encode(buffer, objectiveTargetId);
        ByteBufCodecs.VAR_INT.encode(buffer, objectiveAmount);
        ByteBufCodecs.VAR_INT.encode(buffer, deadlineMinutes);
        ByteBufCodecs.BOOL.encode(buffer, automaticCompletion);
        ByteBufCodecs.STRING_UTF8.encode(buffer, itemRewardSource);
        ByteBufCodecs.VAR_INT.encode(buffer, itemRewardSlot);
        ByteBufCodecs.VAR_INT.encode(buffer, itemRewardAmount);
    }

    private static MissionActionPayload decode(ByteBuf buffer) {
        return new MissionActionPayload(
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer)
        );
    }

    public static MissionActionPayload createDirect(
            String targetMemberId,
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        return new MissionActionPayload(
                CREATE, "", targetMemberId, "", title, description, rewardText,
                objectiveType.id(), objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                itemRewardSource, itemRewardSlot, itemRewardAmount
        );
    }

    public static MissionActionPayload createOpen(
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        return createOpen(title, description, rewardText, objectiveType, objectiveTargetId, objectiveAmount,
                deadlineMinutes, automaticCompletion, itemRewardSource, itemRewardSlot, itemRewardAmount, "");
    }

    public static MissionActionPayload createOpen(
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount,
            String targetRoleId
    ) {
        return new MissionActionPayload(
                CREATE_OPEN, "", "", targetRoleId, title, description, rewardText,
                objectiveType.id(), objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                itemRewardSource, itemRewardSlot, itemRewardAmount
        );
    }

    public static MissionActionPayload createCompetitive(
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount
    ) {
        return createCompetitive(title, description, rewardText, objectiveType, objectiveTargetId, objectiveAmount,
                deadlineMinutes, automaticCompletion, itemRewardSource, itemRewardSlot, itemRewardAmount, "");
    }

    public static MissionActionPayload createCompetitive(
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion,
            String itemRewardSource,
            int itemRewardSlot,
            int itemRewardAmount,
            String targetRoleId
    ) {
        return new MissionActionPayload(
                CREATE_COMPETITIVE, "", "", targetRoleId, title, description, rewardText,
                objectiveType.id(), objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion,
                itemRewardSource, itemRewardSlot, itemRewardAmount
        );
    }

    public static MissionActionPayload createDirect(
            String targetMemberId,
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        return createDirect(targetMemberId, title, description, rewardText, objectiveType, objectiveTargetId,
                objectiveAmount, deadlineMinutes, automaticCompletion, MissionManager.REWARD_SOURCE_NONE, -1, 0);
    }

    public static MissionActionPayload createOpen(
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes,
            boolean automaticCompletion
    ) {
        return createOpen(title, description, rewardText, objectiveType, objectiveTargetId,
                objectiveAmount, deadlineMinutes, automaticCompletion, MissionManager.REWARD_SOURCE_NONE, -1, 0);
    }

    public static MissionActionPayload createDirect(
            String targetMemberId,
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes
    ) {
        return createDirect(targetMemberId, title, description, rewardText, objectiveType,
                objectiveTargetId, objectiveAmount, deadlineMinutes, false);
    }

    public static MissionActionPayload createOpen(
            String title,
            String description,
            String rewardText,
            MissionObjectiveType objectiveType,
            String objectiveTargetId,
            int objectiveAmount,
            int deadlineMinutes
    ) {
        return createOpen(title, description, rewardText, objectiveType,
                objectiveTargetId, objectiveAmount, deadlineMinutes, false);
    }

    public static MissionActionPayload create(String targetMemberId, String title, String description, String rewardText) {
        return createDirect(targetMemberId, title, description, rewardText, MissionObjectiveType.FREEFORM, "", 0, 0, false);
    }

    public static MissionActionPayload createDirect(String targetMemberId, String title, String description, String rewardText) {
        return createDirect(targetMemberId, title, description, rewardText, MissionObjectiveType.FREEFORM, "", 0, 0, false);
    }

    public static MissionActionPayload createOpen(String title, String description, String rewardText) {
        return createOpen(title, description, rewardText, MissionObjectiveType.FREEFORM, "", 0, 0, false);
    }

    public static MissionActionPayload acceptAssigned(String missionId) { return action(ACCEPT_ASSIGNED, missionId); }
    public static MissionActionPayload claimOpen(String missionId) { return action(CLAIM_OPEN, missionId); }
    public static MissionActionPayload abandonOpen(String missionId) { return action(ABANDON_OPEN, missionId); }
    public static MissionActionPayload markReady(String missionId) { return action(MARK_READY, missionId); }
    public static MissionActionPayload deliverItems(String missionId) { return action(DELIVER_ITEMS, missionId); }
    public static MissionActionPayload claimReward(String missionId) { return action(CLAIM_REWARD, missionId); }
    public static MissionActionPayload reclaimExpiredReward(String missionId) { return action(RECLAIM_EXPIRED_REWARD, missionId); }
    public static MissionActionPayload approve(String missionId) { return action(APPROVE, missionId); }
    public static MissionActionPayload returnToMember(String missionId) { return action(RETURN_TO_MEMBER, missionId); }
    public static MissionActionPayload cancel(String missionId) { return action(CANCEL, missionId); }

    private static MissionActionPayload action(String action, String missionId) {
        return new MissionActionPayload(
                action, missionId, "", "", "", "", "",
                MissionObjectiveType.FREEFORM.id(), "", 0, 0, false,
                MissionManager.REWARD_SOURCE_NONE, -1, 0
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
