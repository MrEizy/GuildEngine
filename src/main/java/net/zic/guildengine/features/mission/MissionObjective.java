package net.zic.guildengine.features.mission;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;


public final class MissionObjective {

    public static final Codec<MissionObjective> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    MissionObjectiveType.CODEC.optionalFieldOf("type", MissionObjectiveType.FREEFORM)
                            .forGetter(MissionObjective::type),
                    Codec.STRING.optionalFieldOf("target_id", "")
                            .forGetter(MissionObjective::targetId),
                    Codec.INT.optionalFieldOf("required_amount", 0)
                            .forGetter(MissionObjective::requiredAmount),
                    Codec.INT.optionalFieldOf("progress", 0)
                            .forGetter(MissionObjective::progress),
                    Codec.STRING.optionalFieldOf("location_dimension", "")
                            .forGetter(MissionObjective::locationDimensionId),
                    Codec.INT.optionalFieldOf("location_x", 0)
                            .forGetter(MissionObjective::locationX),
                    Codec.INT.optionalFieldOf("location_y", 0)
                            .forGetter(MissionObjective::locationY),
                    Codec.INT.optionalFieldOf("location_z", 0)
                            .forGetter(MissionObjective::locationZ),
                    Codec.INT.optionalFieldOf("location_radius", 8)
                            .forGetter(MissionObjective::locationRadius)
            ).apply(instance, MissionObjective::new));

    private final MissionObjectiveType type;
    private final String targetId;
    private final int requiredAmount;
    private final String locationDimensionId;
    private final int locationX;
    private final int locationY;
    private final int locationZ;
    private final int locationRadius;

    private int progress;

    private MissionObjective(
            MissionObjectiveType type,
            String targetId,
            int requiredAmount,
            int progress,
            String locationDimensionId,
            int locationX,
            int locationY,
            int locationZ,
            int locationRadius
    ) {
        this.type = type;
        this.targetId = targetId;
        this.requiredAmount = Math.max(0, requiredAmount);
        this.progress = Math.max(0, Math.min(progress, this.requiredAmount));
        this.locationDimensionId = locationDimensionId;
        this.locationX = locationX;
        this.locationY = locationY;
        this.locationZ = locationZ;
        this.locationRadius = Math.max(1, locationRadius);
    }

    public static MissionObjective freeform() {
        return new MissionObjective(MissionObjectiveType.FREEFORM, "", 0, 0, "", 0, 0, 0, 8);
    }

    public static MissionObjective killEntity(String entityId, int amount) {
        return new MissionObjective(MissionObjectiveType.KILL_ENTITY, entityId, amount, 0, "", 0, 0, 0, 8);
    }

    public static MissionObjective gatherItem(String itemId, int amount) {
        return new MissionObjective(MissionObjectiveType.GATHER_ITEM, itemId, amount, 0, "", 0, 0, 0, 8);
    }

    public static MissionObjective deliverItem(String itemId, int amount) {
        return new MissionObjective(MissionObjectiveType.DELIVER_ITEM, itemId, amount, 0, "", 0, 0, 0, 8);
    }

    public static MissionObjective visitLocation(String dimensionId, BlockPos position, int radius) {
        return new MissionObjective(
                MissionObjectiveType.VISIT_LOCATION,
                "",
                1,
                0,
                dimensionId,
                position.getX(),
                position.getY(),
                position.getZ(),
                radius
        );
    }

    public MissionObjective freshCopy() {
        return new MissionObjective(
                type, targetId, requiredAmount, 0, locationDimensionId,
                locationX, locationY, locationZ, locationRadius
        );
    }

    public MissionObjectiveType type() {
        return type;
    }

    public String targetId() {
        return targetId;
    }

    public int requiredAmount() {
        return requiredAmount;
    }

    public int progress() {
        return progress;
    }

    public String locationDimensionId() {
        return locationDimensionId;
    }

    public int locationX() {
        return locationX;
    }

    public int locationY() {
        return locationY;
    }

    public int locationZ() {
        return locationZ;
    }

    public int locationRadius() {
        return locationRadius;
    }

    public BlockPos location() {
        return new BlockPos(locationX, locationY, locationZ);
    }

    public boolean requiresAutomaticProgress() {
        return type.tracksProgress();
    }

    public boolean isComplete() {
        return type == MissionObjectiveType.FREEFORM || progress >= requiredAmount;
    }

    public boolean addProgress(int amount) {
        if (amount <= 0 || !requiresAutomaticProgress() || isComplete()) {
            return false;
        }

        return setProgress(progress + amount);
    }

    public boolean setProgress(int newProgress) {
        if (!requiresAutomaticProgress()) {
            return false;
        }

        int clamped = Math.max(0, Math.min(requiredAmount, newProgress));
        if (clamped == progress) {
            return false;
        }

        progress = clamped;
        return true;
    }
}
