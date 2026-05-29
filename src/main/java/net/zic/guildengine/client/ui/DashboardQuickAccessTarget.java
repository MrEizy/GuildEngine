package net.zic.guildengine.client.ui;

public enum DashboardQuickAccessTarget {
    DASHBOARD("dashboard", DashboardTab.DASHBOARD),
    MEMBERS("members", DashboardTab.MEMBERS),
    RECRUIT("recruit", DashboardTab.RECRUIT),
    INVITATIONS("invitations", DashboardTab.INVITATIONS),
    ROLES("roles", DashboardTab.ROLES),
    EMBLEM("emblem", DashboardTab.EMBLEM),
    CHAT("chat", DashboardTab.CHAT),
    TREASURY("treasury", DashboardTab.TREASURY),
    MISSIONS("missions", DashboardTab.MISSIONS),
    ALLIANCES("alliances", DashboardTab.ALLIANCES),
    TERRITORY("territory", DashboardTab.TERRITORY),
    SETTINGS("settings", DashboardTab.SETTINGS);

    private final String id;
    private final DashboardTab tab;

    private DashboardQuickAccessTarget(String id, DashboardTab tab) {
        this.id = id;
        this.tab = tab;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "gui.guildengine.quick_access." + id;
    }

    public DashboardQuickAccessTarget previous() {
        DashboardQuickAccessTarget[] targets = values();
        return targets[(ordinal() + targets.length - 1) % targets.length];
    }

    public DashboardQuickAccessTarget next() {
        DashboardQuickAccessTarget[] targets = values();
        return targets[(ordinal() + 1) % targets.length];
    }

    public static DashboardTab tabFor(String id) {
        if (id != null) {
            for (DashboardQuickAccessTarget target : values()) {
                if (target.id.equals(id)) {
                    return target.tab;
                }
            }
        }

        return DashboardTab.DASHBOARD;
    }
}
