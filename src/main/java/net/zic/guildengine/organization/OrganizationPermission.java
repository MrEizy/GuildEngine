package net.zic.guildengine.organization;

import java.util.Arrays;

public enum OrganizationPermission {

    INVITE_MEMBERS("invite_members", "Invite Members", "permission.guildengine.invite_members"),
    REMOVE_MEMBERS("remove_members", "Remove Members", "permission.guildengine.remove_members"),
    MANAGE_ROLES("manage_roles", "Manage Roles", "permission.guildengine.manage_roles"),
    ASSIGN_MISSIONS("assign_missions", "Assign Missions", "permission.guildengine.assign_missions"),
    MANAGE_TREASURY("manage_treasury", "Manage Treasury", "permission.guildengine.manage_treasury"),
    CLAIM_TERRITORY("claim_territory", "Place Standards", "permission.guildengine.claim_territory"),
    MANAGE_ALLIANCES("manage_alliances", "Manage Alliances", "permission.guildengine.manage_alliances"),
    CHANGE_SETTINGS("change_settings", "Change Settings", "permission.guildengine.change_settings"),
    EDIT_EMBLEM("edit_emblem", "Edit Emblem", "permission.guildengine.edit_emblem"),
    VIEW_TREASURY("view_treasury", "View Treasury", "permission.guildengine.view_treasury"),
    DEPOSIT_TREASURY("deposit_treasury", "Deposit Treasury Items", "permission.guildengine.deposit_treasury"),
    WITHDRAW_TREASURY("withdraw_treasury", "Withdraw Treasury Items", "permission.guildengine.withdraw_treasury"),
    UPGRADE_ORGANIZATION("upgrade_organization", "Upgrade Organization", "permission.guildengine.upgrade_organization");

    private final String id;
    private final String displayName;
    private final String translationKey;

    private OrganizationPermission(String id, String displayName, String translationKey) {
        this.id = id;
        this.displayName = displayName;
        this.translationKey = translationKey;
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

    public static OrganizationPermission fromId(String id) {
        return Arrays.stream(values())
                .filter(permission -> permission.id.equals(id))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Unknown organization permission: " + id)
                );
    }
}
