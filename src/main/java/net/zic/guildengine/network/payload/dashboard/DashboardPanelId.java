package net.zic.guildengine.network.payload.dashboard;

import java.util.Set;

public final class DashboardPanelId {

    public static final String DASHBOARD = "dashboard";
    public static final String MEMBERS = "members";
    public static final String RECRUIT = "recruit";
    public static final String INVITATIONS = "invitations";
    public static final String ROLES = "roles";
    public static final String EMBLEM = "emblem";
    public static final String CHAT = "chat";
    public static final String ACTIVITY = "activity";
    public static final String TREASURY = "treasury";
    public static final String MISSIONS = "missions";
    public static final String CREATE_MISSION = "create_mission";
    public static final String ALLIANCES = "alliances";
    public static final String TERRITORY = "territory";
    public static final String SETTINGS = "settings";

    private static final Set<String> KNOWN_PANELS = Set.of(
            DASHBOARD,
            MEMBERS,
            RECRUIT,
            INVITATIONS,
            ROLES,
            EMBLEM,
            CHAT,
            ACTIVITY,
            TREASURY,
            MISSIONS,
            CREATE_MISSION,
            ALLIANCES,
            TERRITORY,
            SETTINGS
    );

    private DashboardPanelId() {
    }

    public static String normalize(String panelId) {
        if (panelId == null || panelId.isBlank()) {
            return DASHBOARD;
        }

        return KNOWN_PANELS.contains(panelId) ? panelId : DASHBOARD;
    }

    public static boolean includesMembers(String panelId) {
        return MEMBERS.equals(panelId) || CREATE_MISSION.equals(panelId);
    }

    public static boolean includesInvitations(String panelId) {
        return DASHBOARD.equals(panelId) || INVITATIONS.equals(panelId);
    }

    public static boolean includesRecruitment(String panelId) {
        return RECRUIT.equals(panelId);
    }

    public static boolean includesRoles(String panelId) {
        return ROLES.equals(panelId) || CREATE_MISSION.equals(panelId);
    }

    public static boolean includesChat(String panelId) {
        return CHAT.equals(panelId);
    }

    public static boolean includesActivity(String panelId) {
        return ACTIVITY.equals(panelId);
    }

    public static boolean includesTreasury(String panelId) {
        return TREASURY.equals(panelId) || CREATE_MISSION.equals(panelId);
    }

    public static boolean includesMissions(String panelId) {
        return MISSIONS.equals(panelId) || CREATE_MISSION.equals(panelId);
    }

    public static boolean includesAlliances(String panelId) {
        return ALLIANCES.equals(panelId);
    }

    public static boolean includesTerritory(String panelId) {
        return TERRITORY.equals(panelId);
    }
}
