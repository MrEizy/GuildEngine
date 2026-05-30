package net.zic.guildengine.organization;

import java.util.Arrays;

public enum OrganizationPermission {

    INVITE_MEMBERS("invite_members", "Invite Members", "permission.guildengine.invite_members", 120),
    REMOVE_MEMBERS("remove_members", "Remove Members", "permission.guildengine.remove_members", 400),
    MANAGE_ROLES("manage_roles", "Manage Roles", "permission.guildengine.manage_roles", 1000),
    ASSIGN_MISSIONS("assign_missions", "Assign Missions", "permission.guildengine.assign_missions", 220),
    MANAGE_TREASURY("manage_treasury", "Manage Treasury", "permission.guildengine.manage_treasury", 520),
    CLAIM_TERRITORY("claim_territory", "Place Standards", "permission.guildengine.claim_territory", 180),
    MANAGE_ALLIANCES("manage_alliances", "Manage Alliances", "permission.guildengine.manage_alliances", 620),
    CHANGE_SETTINGS("change_settings", "Change Settings", "permission.guildengine.change_settings", 900),
    EDIT_EMBLEM("edit_emblem", "Edit Emblem", "permission.guildengine.edit_emblem", 100),
    MANAGE_CHAT("manage_chat", "Manage Chat", "permission.guildengine.manage_chat", 160),
    VIEW_ACTIVITY_LOG("view_activity_log", "View Activity Log", "permission.guildengine.view_activity_log", 820),
    VIEW_TREASURY("view_treasury", "View Treasury", "permission.guildengine.view_treasury", 10),
    DEPOSIT_TREASURY("deposit_treasury", "Deposit Treasury Items", "permission.guildengine.deposit_treasury", 25),
    WITHDRAW_TREASURY("withdraw_treasury", "Withdraw Treasury Items", "permission.guildengine.withdraw_treasury", 80),
    UPGRADE_ORGANIZATION("upgrade_organization", "Upgrade Organization", "permission.guildengine.upgrade_organization", 700);

    private final String id;
    private final String displayName;
    private final String translationKey;
    private final int hierarchyWeight;

    private OrganizationPermission(String id, String displayName, String translationKey, int hierarchyWeight) {
        this.id = id;
        this.displayName = displayName;
        this.translationKey = translationKey;
        this.hierarchyWeight = hierarchyWeight;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String translationKey() {
        return translationKey;
    }

    public int hierarchyWeight() {
        return hierarchyWeight;
    }

    public static OrganizationPermission fromId(String id) {
        return Arrays.stream(values())
                .filter(permission -> permission.id.equals(id))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Unknown organization permission: " + id)
                );
    }
}
