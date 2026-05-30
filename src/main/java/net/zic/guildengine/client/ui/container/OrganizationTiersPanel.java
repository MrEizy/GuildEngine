package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload.TierView;
import net.zic.guildengine.organization.OrganizationPermission;

public final class OrganizationTiersPanel extends UiSurface {

    public OrganizationTiersPanel(UIFrame frame, OrganizationDashboardPayload payload) {
        super(
                frame,
                8,
                84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                258,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER
        );

        addChild(new UiText(
                frame, 18, 16, 220, 18,
                Component.translatable("gui.guildengine.tiers.title"),
                GuildEngineTheme.GOLD, 1.4f
        ));

        if (!payload.hasOrganization()) {
            addChild(new UiText(
                    frame, 18, 51, 430, 14,
                    Component.translatable("gui.guildengine.tiers.no_organization", payload.singularName()),
                    GuildEngineTheme.TEXT_MUTED, 0.9f
            ));
            return;
        }

        addChild(new UiText(
                frame, 18, 40, 460, 12,
                Component.translatable("gui.guildengine.tiers.description", payload.organizationTierCount()),
                GuildEngineTheme.TEXT_MUTED, 0.8f
        ));

        addTierCard(frame, 18, payload.organizationTier(), true);
        addNextTierCard(frame, payload);
    }

    private void addTierCard(UIFrame frame, int x, TierView tier, boolean current) {
        UiSurface card = new UiSurface(
                frame, x, 62, 292, 178,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        card.addChild(new UiText(
                frame, 12, 10, 150, 11,
                Component.translatable(current
                        ? "gui.guildengine.tiers.current"
                        : "gui.guildengine.tiers.next"),
                GuildEngineTheme.GOLD_MUTED, 0.76f
        ));
        card.addChild(new UiText(
                frame, 12, 29, 265, 17,
                Component.literal(tier.displayName()),
                GuildEngineTheme.TEXT_PRIMARY, 1.15f
        ));
        card.addChild(new UiText(
                frame, 226, 12, 48, 10,
                Component.translatable("gui.guildengine.tiers.level", tier.level()),
                GuildEngineTheme.JADE, 0.72f
        ).rightAligned());

        addBenefit(card, frame, 54, "gui.guildengine.tiers.members", tier.maximumMembers());
        addBenefit(card, frame, 74, "gui.guildengine.tiers.treasury", tier.treasurySlots());
        addBenefit(card, frame, 94, "gui.guildengine.tiers.treasury_stack", tier.treasuryStackLimit());
        addBenefit(card, frame, 114, "gui.guildengine.tiers.missions", tier.maximumActiveMissions());
        addBenefit(card, frame, 134, "gui.guildengine.tiers.standards", tier.maximumStandards());
        addBenefit(card, frame, 154, "gui.guildengine.tiers.roles", tier.maximumCustomRoles());
        addChild(card);
    }

    private void addNextTierCard(UIFrame frame, OrganizationDashboardPayload payload) {
        if (!payload.hasNextOrganizationTier()) {
            UiSurface card = new UiSurface(
                    frame, 324, 62, 292, 178,
                    GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
            );
            card.addChild(new UiText(
                    frame, 12, 10, 150, 11,
                    Component.translatable("gui.guildengine.tiers.next"),
                    GuildEngineTheme.GOLD_MUTED, 0.76f
            ));
            card.addChild(new UiText(
                    frame, 12, 49, 265, 14,
                    Component.translatable("gui.guildengine.tiers.maximum"),
                    GuildEngineTheme.JADE, 0.95f
            ));
            addChild(card);
            return;
        }

        TierView tier = payload.nextOrganizationTier();
        UiSurface card = new UiSurface(
                frame, 324, 62, 292, 178,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );
        card.addChild(new UiText(
                frame, 12, 10, 150, 11,
                Component.translatable("gui.guildengine.tiers.next"),
                GuildEngineTheme.GOLD_MUTED, 0.76f
        ));
        card.addChild(new UiText(
                frame, 12, 28, 190, 17,
                Component.literal(tier.displayName()),
                GuildEngineTheme.TEXT_PRIMARY, 1.08f
        ));
        card.addChild(new UiText(
                frame, 231, 12, 43, 10,
                Component.translatable("gui.guildengine.tiers.level", tier.level()),
                GuildEngineTheme.JADE, 0.72f
        ).rightAligned());
        card.addChild(new UiText(
                frame, 12, 55, 264, 11,
                tier.requiredMembers() == 0
                        ? Component.translatable("gui.guildengine.tiers.requirement.none")
                        : Component.translatable("gui.guildengine.tiers.requirement.members", tier.requiredMembers()),
                GuildEngineTheme.TEXT_MUTED, 0.74f
        ));
        card.addChild(new UiText(
                frame, 12, 71, 264, 11,
                tier.hasUpgradeItemCost()
                        ? Component.translatable("gui.guildengine.tiers.cost.item", tier.upgradeItemCount(), tier.upgradeItemId())
                        : Component.translatable("gui.guildengine.tiers.cost.free"),
                GuildEngineTheme.TEXT_MUTED, 0.74f
        ));
        card.addChild(new UiText(
                frame, 12, 97, 264, 11,
                Component.translatable(
                        "gui.guildengine.tiers.benefits.primary",
                        tier.maximumMembers(),
                        tier.treasurySlots(),
                        tier.treasuryStackLimit()
                ),
                GuildEngineTheme.TEXT_MUTED, 0.7f
        ));
        card.addChild(new UiText(
                frame, 12, 113, 264, 11,
                Component.translatable(
                        "gui.guildengine.tiers.benefits.secondary",
                        tier.maximumActiveMissions(),
                        tier.maximumStandards(),
                        tier.maximumCustomRoles()
                ),
                GuildEngineTheme.TEXT_MUTED, 0.7f
        ));

        UiButton upgrade = new UiButton(
                frame, 166, 140, 110, 25,
                Component.translatable("gui.guildengine.tiers.upgrade"),
                () -> ClientPacketDistributor.sendToServer(DashboardActionPayload.upgradeOrganizationTier())
        );
        upgrade.setDisabled(!payload.viewerHasPermission(OrganizationPermission.UPGRADE_ORGANIZATION)
                || payload.memberCount() < tier.requiredMembers());
        card.addChild(upgrade);
        addChild(card);
    }

    private void addBenefit(UiSurface card, UIFrame frame, int y, String translationKey, int value) {
        card.addChild(new UiText(
                frame, 12, y, 174, 11,
                Component.translatable(translationKey),
                GuildEngineTheme.TEXT_MUTED, 0.74f
        ));
        card.addChild(new UiText(
                frame, 207, y, 67, 11,
                Component.literal(Integer.toString(value)),
                GuildEngineTheme.JADE, 0.8f
        ).rightAligned());
    }
}
