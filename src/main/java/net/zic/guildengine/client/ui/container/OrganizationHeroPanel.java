package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.EmblemDisplay;
import net.zic.guildengine.client.ui.element.StatCard;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.network.payload.DashboardActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.util.function.Consumer;

public final class OrganizationHeroPanel extends UiSurface {

    public OrganizationHeroPanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Consumer<DashboardTab> openTab
    ) {
        super(
                frame, 9, 9, 616, 106,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER
        );

        if (payload.hasOrganization()) {
            boolean tokensEnabled = payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS);
            addChild(new EmblemDisplay(frame, 18, tokensEnabled ? 10 : 22, 62, payload.emblem()));

            if (tokensEnabled) {
                addChild(new UiButton(
                        frame,
                        18,
                        78,
                        62,
                        18,
                        Component.translatable("gui.guildengine.hero.issue_token"),
                        () -> ClientPacketDistributor.sendToServer(DashboardActionPayload.issueOrganizationToken())
                ));
            }

            buildAffiliatedContent(frame, payload);
            return;
        }

        addChild(new UiSurface(
                frame, 18, 22, 62, 62,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER
        ));
        buildUnaffiliatedContent(frame, payload);
    }

    private void buildAffiliatedContent(UIFrame frame, OrganizationDashboardPayload payload) {
        addChild(new UiText(
                frame, 96, 24, 270, 18,
                Component.literal(payload.organizationName()),
                GuildEngineTheme.GOLD, 1.55f
        ));

        Component motto = payload.motto().isBlank()
                ? Component.translatable("gui.guildengine.hero.default_motto")
                : Component.literal(payload.motto());
        addChild(new UiText(
                frame, 96, 50, 275, 14,
                motto, GuildEngineTheme.TEXT_MUTED, 0.9f
        ));

        addChild(new UiText(
                frame, 96, 72, 275, 12,
                Component.translatable(
                        "gui.guildengine.hero.tier_standing",
                        payload.singularName(),
                        payload.organizationTier().displayName()
                ),
                GuildEngineTheme.TEXT_MUTED, 0.78f
        ));

        addChild(new StatCard(
                frame, 394, 14, 96,
                Component.translatable("gui.guildengine.hero.members"),
                Component.translatable("gui.guildengine.value.fraction", payload.memberCount(), payload.maximumMembers()),
                GuildEngineTheme.JADE
        ));
        addChild(new StatCard(
                frame, 500, 14, 96,
                Component.translatable("gui.guildengine.hero.position"),
                Component.translatable(payload.viewerIsOwner()
                        ? "gui.guildengine.hero.position.founder"
                        : "gui.guildengine.hero.position.member"),
                GuildEngineTheme.GOLD
        ));
        addChild(new StatCard(
                frame, 394, 57, 96,
                Component.translatable("gui.guildengine.hero.friendly_fire"),
                Component.translatable(payload.friendlyFire()
                        ? "gui.guildengine.state.enabled"
                        : "gui.guildengine.state.disabled"),
                payload.friendlyFire() ? GuildEngineTheme.DANGER : GuildEngineTheme.JADE
        ));
        addChild(new StatCard(
                frame, 500, 57, 96,
                Component.translatable("gui.guildengine.hero.role"),
                payload.viewerIsOwner()
                        ? OrganizationRoleText.component(payload.leaderTitle(), "gui.guildengine.role.owner")
                        : viewerRoleDisplayName(payload),
                GuildEngineTheme.GOLD_MUTED
        ));
    }

    private static Component viewerRoleDisplayName(OrganizationDashboardPayload payload) {
        return payload.roles().stream()
                .filter(role -> role.roleId().equals(payload.viewerRoleId()))
                .map(OrganizationDashboardPayload.RoleView::displayComponent)
                .findFirst()
                .orElse(Component.translatable("gui.guildengine.role.member"));
    }

    private void buildUnaffiliatedContent(UIFrame frame, OrganizationDashboardPayload payload) {
        addChild(new UiText(
                frame, 96, 26, 295, 18,
                Component.translatable("gui.guildengine.hero.no_affiliation", payload.singularName()),
                GuildEngineTheme.TEXT_PRIMARY, 1.35f
        ));
        addChild(new UiText(
                frame, 96, 54, 300, 14,
                Component.translatable("gui.guildengine.hero.accept_invitation"),
                GuildEngineTheme.TEXT_MUTED, 0.9f
        ));
        addChild(new StatCard(
                frame, 420, 33, 168,
                Component.translatable("gui.guildengine.hero.pending_invites"),
                Component.literal(Integer.toString(payload.receivedInvitations().size())),
                payload.receivedInvitations().isEmpty()
                        ? GuildEngineTheme.TEXT_MUTED
                        : GuildEngineTheme.GOLD
        ));
    }
}
