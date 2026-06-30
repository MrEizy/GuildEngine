package net.zic.guildengine.common.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.zic.guildengine.common.block.ModBlockEntities;
import net.zic.guildengine.emblem.OrganizationEmblem;
import net.zic.guildengine.organization.OrganizationManager;
import net.zic.guildengine.api.territory.TerritoryApi;
import net.zic.guildengine.territory.TerritoryManager;
import net.zic.guildengine.territory.TerritoryAnchor;
import net.zic.guildengine.territory.TerritoryTier;

import java.util.UUID;


public final class OrganizationFlagBlockEntity extends BlockEntity {

    private UUID anchorId;
    private UUID organizationId;
    private String displayName = TerritoryAnchor.DEFAULT_DISPLAY_NAME;
    private int tierLevel = 1;
    private OrganizationEmblem emblem = OrganizationEmblem.defaultEmblem();

    public OrganizationFlagBlockEntity(BlockPos position, BlockState state) {
        super(ModBlockEntities.ORGANIZATION_FLAG.get(), position, state);
    }

    public UUID anchorId() {
        return anchorId;
    }

    public UUID organizationId() {
        return organizationId;
    }

    public int tierLevel() {
        return tierLevel;
    }

    public String displayName() {
        return displayName;
    }

    public OrganizationEmblem emblem() {
        return emblem;
    }


    public void bind(TerritoryAnchor anchor) {
        bind(anchor, emblem);
    }

    public void bind(TerritoryAnchor anchor, OrganizationEmblem emblem) {
        this.anchorId = anchor.id();
        this.organizationId = anchor.organizationId();
        this.displayName = anchor.displayName();
        this.tierLevel = anchor.tierLevel();
        this.emblem = emblem == null ? OrganizationEmblem.defaultEmblem() : emblem;

        setChanged();
        syncToTrackingClients();
    }

    private void syncToTrackingClients() {
        if (level instanceof ServerLevel serverLevel) {
            BlockState state = getBlockState();
            serverLevel.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    public static void tick(
            Level level,
            BlockPos position,
            BlockState state,
            OrganizationFlagBlockEntity blockEntity
    ) {
        if (!(level instanceof ServerLevel serverLevel)
                || blockEntity.anchorId == null
                || blockEntity.organizationId == null
                || serverLevel.getGameTime() % 40L != 0L) {
            return;
        }

        OrganizationManager.get(serverLevel.getServer())
                .findOrganizationById(blockEntity.organizationId)
                .map(organization -> organization.emblem())
                .filter(updatedEmblem -> !updatedEmblem.equals(blockEntity.emblem))
                .ifPresent(updatedEmblem -> TerritoryManager.get(serverLevel.getServer())
                        .findAnchor(blockEntity.anchorId)
                        .ifPresent(anchor -> blockEntity.bind(anchor, updatedEmblem)));
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);

        String savedAnchorId = input.getStringOr("anchor_id", "");
        String savedOrganizationId = input.getStringOr("organization_id", "");

        this.anchorId = savedAnchorId.isBlank() ? null : UUID.fromString(savedAnchorId);
        this.organizationId = savedOrganizationId.isBlank() ? null : UUID.fromString(savedOrganizationId);
        this.displayName = input.getStringOr("display_name", TerritoryAnchor.DEFAULT_DISPLAY_NAME);
        this.tierLevel = input.getIntOr("tier", 1);
        this.emblem = OrganizationEmblem.fromWire(input.getStringOr("emblem", ""))
                .orElse(OrganizationEmblem.defaultEmblem());
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);

        if (anchorId != null) {
            output.putString("anchor_id", anchorId.toString());
        }

        if (organizationId != null) {
            output.putString("organization_id", organizationId.toString());
        }

        output.putString("display_name", displayName);
        output.putInt("tier", tierLevel);
        output.putString("emblem", emblem.toWire());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos position, BlockState state) {
        super.preRemoveSideEffects(position, state);

        if (anchorId != null && level instanceof ServerLevel serverLevel) {
            TerritoryApi.removeAnchor(serverLevel.getServer(), anchorId);
        }
    }
}
