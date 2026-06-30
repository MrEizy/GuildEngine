package net.zic.guildengine.content.item.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.zic.guildengine.features.emblem.OrganizationEmblem;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationMember;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.util.UUID;
import java.util.function.Consumer;

public final class OrganizationTokenItem extends Item {

    private static final String ROOT = "guildengine_token";
    private static final String ORGANIZATION_ID = "organization_id";
    private static final String ORGANIZATION_NAME = "organization_name";
    private static final String MEMBER_ID = "member_id";
    private static final String MEMBER_NAME = "member_name";
    private static final String MEMBER_ROLE = "member_role";
    private static final String EMBLEM = "emblem";

    public OrganizationTokenItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack createFor(Organization organization, UUID memberId, String memberName) {
        ItemStack stack = new ItemStack(net.zic.guildengine.content.item.ModItems.ORGANIZATION_TOKEN.get());
        OrganizationMember member = organization.getMember(memberId);
        OrganizationRole role = organization.getMemberRole(memberId);
        String roleName = role == null ? "" : role.displayName();
        CompoundTag token = new CompoundTag();
        token.putString(ORGANIZATION_ID, organization.id().toString());
        token.putString(ORGANIZATION_NAME, organization.name());
        token.putString(MEMBER_ID, memberId.toString());
        token.putString(MEMBER_NAME, member == null || member.lastKnownName().isBlank() ? memberName : member.lastKnownName());
        token.putString(MEMBER_ROLE, roleName);
        token.putString(EMBLEM, organization.emblem().toWire());
        CompoundTag root = new CompoundTag();
        root.put(ROOT, token);
        CustomData.set(DataComponents.CUSTOM_DATA, stack, root);
        return stack;
    }

    public static boolean isBoundToken(ItemStack stack) {
        return data(stack) != null;
    }

    public static boolean isBoundTo(ItemStack stack, UUID memberId) {
        CompoundTag token = data(stack);
        return token != null && token.getStringOr(MEMBER_ID, "").equals(memberId.toString());
    }

    public static boolean isBoundToOrganization(ItemStack stack, UUID organizationId) {
        CompoundTag token = data(stack);
        return token != null && token.getStringOr(ORGANIZATION_ID, "").equals(organizationId.toString());
    }

    public static int refreshExistingTokens(ServerPlayer player, Organization organization) {
        int refreshed = 0;
        ItemStack replacement = createFor(organization, player.getUUID(), player.getName().getString());

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack carried = player.getInventory().getItem(slot);

            if (carried.getItem() instanceof OrganizationTokenItem
                    && isBoundTo(carried, player.getUUID())
                    && isBoundToOrganization(carried, organization.id())) {
                player.getInventory().setItem(slot, replacement.copy());
                refreshed++;
            }
        }

        return refreshed;
    }

    public static OrganizationEmblem emblem(ItemStack stack) {
        CompoundTag token = data(stack);

        if (token == null) {
            return OrganizationEmblem.defaultEmblem();
        }

        return OrganizationEmblem.fromWire(token.getStringOr(EMBLEM, ""))
                .orElse(OrganizationEmblem.defaultEmblem());
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            Item.TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flag
    ) {
        CompoundTag token = data(stack);

        if (token == null) {
            tooltip.accept(Component.translatable("tooltip.guildengine.organization_token.unbound")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }

        tooltip.accept(Component.translatable(
                "tooltip.guildengine.organization_token.organization",
                token.getStringOr(ORGANIZATION_NAME, "")
        ).withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable(
                "tooltip.guildengine.organization_token.rank",
                OrganizationRoleText.component(
                        token.getStringOr(MEMBER_ROLE, ""),
                        "gui.guildengine.role.member"
                )
        ).withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.translatable(
                "tooltip.guildengine.organization_token.bound_to",
                token.getStringOr(MEMBER_NAME, "")
        ).withStyle(ChatFormatting.GRAY));
    }

    private static CompoundTag data(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);

        if (data.isEmpty() || !data.contains(ROOT)) {
            return null;
        }

        CompoundTag root = data.copyTag();
        return root.getCompoundOrEmpty(ROOT);
    }
}
