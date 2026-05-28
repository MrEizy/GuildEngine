package net.zic.guildengine.common.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;
import net.zic.guildengine.Config;
import net.zic.guildengine.common.block.ModBlockEntities;
import net.zic.guildengine.common.item.ModItems;
import net.zic.guildengine.network.payload.OpenTerritoryFlagDashboardPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.territory.TerritoryManager;


public final class OrganizationFlagBlock extends Block implements EntityBlock {

    public static final MapCodec<OrganizationFlagBlock> CODEC =
            simpleCodec(OrganizationFlagBlock::new);

    public OrganizationFlagBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<OrganizationFlagBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);

        if (!(context.getLevel() instanceof ServerLevel serverLevel)
                || !(context.getPlayer() instanceof ServerPlayer player)) {
            return state;
        }

        TerritoryManager.PlacementStatus status =
                TerritoryManager.get(serverLevel.getServer()).checkPlacement(
                        player,
                        serverLevel,
                        context.getClickedPos()
                );

        if (status != TerritoryManager.PlacementStatus.SUCCESS) {
            notifyPlacementFailure(player, status);
            return null;
        }

        return state;
    }

    @Override
    public void setPlacedBy(
            Level level,
            BlockPos position,
            BlockState state,
            LivingEntity placer,
            ItemStack stack
    ) {
        super.setPlacedBy(level, position, state, placer, stack);

        if (!(level instanceof ServerLevel serverLevel)
                || !(placer instanceof ServerPlayer player)
                || !(serverLevel.getBlockEntity(position) instanceof OrganizationFlagBlockEntity blockEntity)) {
            return;
        }

        TerritoryManager.PlacementStatus status =
                TerritoryManager.get(serverLevel.getServer()).establishAnchor(
                        player,
                        serverLevel,
                        position,
                        blockEntity
                );

        if (status != TerritoryManager.PlacementStatus.SUCCESS) {
            serverLevel.removeBlock(position, false);

            if (!player.isCreative()) {
                player.addItem(new ItemStack(ModItems.ORGANIZATION_FLAG.get()));
            }

            notifyPlacementFailure(player, status);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos position,
            Player player,
            BlockHitResult hitResult
    ) {
        if (!(level instanceof ServerLevel serverLevel)
                || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        TerritoryManager.get(serverLevel.getServer())
                .findAnchorAt(serverLevel, position)
                .ifPresent(anchor -> PacketDistributor.sendToPlayer(
                        serverPlayer,
                        new OpenTerritoryFlagDashboardPayload(
                                anchor.id().toString(),
                                OrganizationDashboardPayload.openFor(serverPlayer)
                        )
                ));

        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return new OrganizationFlagBlockEntity(position, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> type
    ) {
        return createTickerHelper(
                type,
                ModBlockEntities.ORGANIZATION_FLAG.get(),
                OrganizationFlagBlockEntity::tick
        );
    }

    @SuppressWarnings("unchecked")
    private static <E extends BlockEntity, A extends BlockEntity> BlockEntityTicker<A> createTickerHelper(
            BlockEntityType<A> type,
            BlockEntityType<E> checkedType,
            BlockEntityTicker<? super E> ticker
    ) {
        return checkedType == type ? (BlockEntityTicker<A>) ticker : null;
    }

    private static void notifyPlacementFailure(
            ServerPlayer player,
            TerritoryManager.PlacementStatus status
    ) {
        String noun = Config.ORGANIZATION_SINGULAR.get();

        Component message = switch (status) {
            case FEATURE_DISABLED -> Component.translatable("message.guildengine.territory.disabled");
            case NOT_IN_ORGANIZATION -> Component.translatable("message.guildengine.territory.place_members_only", noun);
            case NO_PERMISSION -> Component.translatable("message.guildengine.territory.no_place_permission");
            case FLAG_LIMIT_REACHED -> Component.translatable("message.guildengine.territory.flag_limit", noun);
            case OVERLAPS_FOREIGN_TERRITORY -> Component.translatable("message.guildengine.territory.place_overlap", noun);
            case SUCCESS -> null;
        };

        if (message != null) {
            player.sendSystemMessage(message);
        }
    }
}
