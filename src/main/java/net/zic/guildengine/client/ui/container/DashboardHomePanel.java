package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.DashboardTab;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.FeatureCard;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;


public final class DashboardHomePanel extends UiSurface {

    private static final int CARD_WIDTH = 191;
    private static final int CARD_START_Y = 124;
    private static final int CARD_GAP_X = 13;
    private static final int CARD_GAP_Y = 61;

    public DashboardHomePanel(
            UIFrame frame,
            OrganizationDashboardPayload payload,
            Consumer<DashboardTab> openTab
    ) {
        super(
                frame,
                8,
                84,
                GuildEngineTheme.DASHBOARD_WIDTH - 16,
                258,
                GuildEngineTheme.PANEL,
                GuildEngineTheme.BORDER
        );

        addChild(new OrganizationHeroPanel(frame, payload, openTab));

        List<CardDefinition> cards = payload.hasOrganization()
                ? affiliatedCards(payload)
                : unaffiliatedCards(payload);

        addCards(frame, openTab, cards);
    }

    private List<CardDefinition> unaffiliatedCards(OrganizationDashboardPayload payload) {
        List<CardDefinition> cards = new ArrayList<>();
        cards.add(new CardDefinition(
                Component.translatable("gui.guildengine.card.create", payload.singularName()),
                Component.translatable("gui.guildengine.card.raise_banner"),
                DashboardTab.CREATE
        ));
        cards.add(new CardDefinition(
                Component.translatable("gui.guildengine.card.discover"),
                Component.translatable("gui.guildengine.card.join_open", payload.singularName()),
                DashboardTab.RECRUIT
        ));
        cards.add(invitationCard(payload));
        return cards;
    }

    private List<CardDefinition> affiliatedCards(OrganizationDashboardPayload payload) {
        List<CardDefinition> cards = new ArrayList<>();
        cards.add(new CardDefinition(
                Component.translatable("gui.guildengine.card.members"),
                Component.translatable("gui.guildengine.card.manage_roster"),
                DashboardTab.MEMBERS
        ));

        if (payload.viewerHasPermission(OrganizationPermission.INVITE_MEMBERS)) {
            cards.add(new CardDefinition(
                    Component.translatable("gui.guildengine.card.recruit"),
                    Component.translatable("gui.guildengine.card.invite_members"),
                    DashboardTab.RECRUIT
            ));
        }

        cards.add(invitationCard(payload));
        cards.add(new CardDefinition(
                Component.translatable("gui.guildengine.card.roles"),
                Component.translatable("gui.guildengine.card.permissions"),
                DashboardTab.ROLES
        ));
        if (payload.viewerHasPermission(OrganizationPermission.UPGRADE_ORGANIZATION)) {
            cards.add(new CardDefinition(
                    Component.translatable("gui.guildengine.card.tiers"),
                    Component.translatable("gui.guildengine.card.progression"),
                    DashboardTab.TIERS
            ));
        }

        if (payload.featureEnabled(OrganizationDashboardPayload.FEATURE_EMBLEMS)) {
            cards.add(new CardDefinition(
                    Component.translatable("gui.guildengine.card.emblems"),
                    Component.translatable("gui.guildengine.card.edit_banner"),
                    DashboardTab.EMBLEM
            ));
        }
        return cards;
    }

    private CardDefinition invitationCard(OrganizationDashboardPayload payload) {
        Component subtitle = payload.receivedInvitations().isEmpty()
                ? Component.translatable("gui.guildengine.card.no_incoming_offers")
                : Component.translatable(
                        "gui.guildengine.card.awaiting_reply",
                        payload.receivedInvitations().size()
                );

        return new CardDefinition(
                Component.translatable("gui.guildengine.card.invitations"),
                subtitle,
                DashboardTab.INVITATIONS
        );
    }

    private void addCards(
            UIFrame frame,
            Consumer<DashboardTab> openTab,
            List<CardDefinition> cards
    ) {
        int lastRowCount = cards.size() % 3;
        int lastRowStart = cards.size() - (lastRowCount == 0 ? 3 : lastRowCount);

        for (int index = 0; index < cards.size(); index++) {
            int row = index / 3;
            int column = index % 3;
            int rowCount = 3;

            if (index >= lastRowStart && lastRowCount > 0) {
                rowCount = lastRowCount;
                column = index - lastRowStart;
            }

            int rowWidth = rowCount * CARD_WIDTH + (rowCount - 1) * CARD_GAP_X;
            int xOffset = (getWidth() - rowWidth) / 2;

            CardDefinition card = cards.get(index);
            addChild(new FeatureCard(
                    frame,
                    xOffset + column * (CARD_WIDTH + CARD_GAP_X),
                    CARD_START_Y + row * CARD_GAP_Y,
                    CARD_WIDTH,
                    card.title(),
                    card.subtitle(),
                    true,
                    true,
                    () -> openTab.accept(card.tab())
            ));
        }
    }

    private record CardDefinition(Component title, Component subtitle, DashboardTab tab) {
    }
}
