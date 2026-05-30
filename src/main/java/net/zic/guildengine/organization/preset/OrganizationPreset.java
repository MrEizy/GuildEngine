package net.zic.guildengine.organization.preset;

import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;
import net.zic.guildengine.organization.OrganizationRole;
import net.zic.guildengine.organization.OrganizationRoleText;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;

public enum OrganizationPreset {

    BLANK(
            "blank",
            "gui.guildengine.preset.blank.name",
            "gui.guildengine.preset.blank.description",
            "",
            "gui.guildengine.role.member",
            List.of()
    ),
    SECT(
            "sect",
            "gui.guildengine.preset.sect.name",
            "gui.guildengine.preset.sect.description",
            "gui.guildengine.preset.sect.role.leader",
            "gui.guildengine.preset.sect.role.member",
            List.of(
                    role("inner_disciple", "gui.guildengine.preset.sect.role.inner_disciple", OrganizationPermission.CLAIM_TERRITORY, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY),
                    role("elder", "gui.guildengine.preset.sect.role.elder", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.CLAIM_TERRITORY, OrganizationPermission.EDIT_EMBLEM, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY),
                    role("grand_elder", "gui.guildengine.preset.sect.role.grand_elder", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.REMOVE_MEMBERS, OrganizationPermission.MANAGE_ROLES, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.MANAGE_TREASURY, OrganizationPermission.CLAIM_TERRITORY, OrganizationPermission.MANAGE_ALLIANCES, OrganizationPermission.EDIT_EMBLEM, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY, OrganizationPermission.WITHDRAW_TREASURY, OrganizationPermission.UPGRADE_ORGANIZATION, OrganizationPermission.VIEW_ACTIVITY_LOG)
            )
    ),
    COURT(
            "court",
            "gui.guildengine.preset.court.name",
            "gui.guildengine.preset.court.description",
            "gui.guildengine.preset.court.role.leader",
            "gui.guildengine.preset.court.role.member",
            List.of(
                    role("retainer", "gui.guildengine.preset.court.role.retainer", OrganizationPermission.CLAIM_TERRITORY, OrganizationPermission.VIEW_TREASURY),
                    role("minister", "gui.guildengine.preset.court.role.minister", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.MANAGE_ALLIANCES, OrganizationPermission.EDIT_EMBLEM, OrganizationPermission.VIEW_TREASURY),
                    role("chancellor", "gui.guildengine.preset.court.role.chancellor", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.REMOVE_MEMBERS, OrganizationPermission.MANAGE_ROLES, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.MANAGE_TREASURY, OrganizationPermission.MANAGE_ALLIANCES, OrganizationPermission.CHANGE_SETTINGS, OrganizationPermission.EDIT_EMBLEM, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY, OrganizationPermission.WITHDRAW_TREASURY, OrganizationPermission.UPGRADE_ORGANIZATION, OrganizationPermission.VIEW_ACTIVITY_LOG)
            )
    ),
    CONSORTIUM(
            "consortium",
            "gui.guildengine.preset.consortium.name",
            "gui.guildengine.preset.consortium.description",
            "gui.guildengine.preset.consortium.role.leader",
            "gui.guildengine.preset.consortium.role.member",
            List.of(
                    role("factor", "gui.guildengine.preset.consortium.role.factor", OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY),
                    role("steward", "gui.guildengine.preset.consortium.role.steward", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.MANAGE_TREASURY, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY, OrganizationPermission.WITHDRAW_TREASURY),
                    role("director", "gui.guildengine.preset.consortium.role.director", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.REMOVE_MEMBERS, OrganizationPermission.MANAGE_ROLES, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.MANAGE_TREASURY, OrganizationPermission.MANAGE_ALLIANCES, OrganizationPermission.CHANGE_SETTINGS, OrganizationPermission.EDIT_EMBLEM, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY, OrganizationPermission.WITHDRAW_TREASURY, OrganizationPermission.UPGRADE_ORGANIZATION, OrganizationPermission.VIEW_ACTIVITY_LOG)
            )
    ),
    ORDER(
            "order",
            "gui.guildengine.preset.order.name",
            "gui.guildengine.preset.order.description",
            "gui.guildengine.preset.order.role.leader",
            "gui.guildengine.preset.order.role.member",
            List.of(
                    role("sergeant", "gui.guildengine.preset.order.role.sergeant", OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.CLAIM_TERRITORY, OrganizationPermission.VIEW_TREASURY),
                    role("captain", "gui.guildengine.preset.order.role.captain", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.REMOVE_MEMBERS, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.CLAIM_TERRITORY, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY),
                    role("marshal", "gui.guildengine.preset.order.role.marshal", OrganizationPermission.INVITE_MEMBERS, OrganizationPermission.REMOVE_MEMBERS, OrganizationPermission.MANAGE_ROLES, OrganizationPermission.ASSIGN_MISSIONS, OrganizationPermission.MANAGE_TREASURY, OrganizationPermission.CLAIM_TERRITORY, OrganizationPermission.MANAGE_ALLIANCES, OrganizationPermission.CHANGE_SETTINGS, OrganizationPermission.EDIT_EMBLEM, OrganizationPermission.VIEW_TREASURY, OrganizationPermission.DEPOSIT_TREASURY, OrganizationPermission.WITHDRAW_TREASURY, OrganizationPermission.UPGRADE_ORGANIZATION, OrganizationPermission.VIEW_ACTIVITY_LOG)
            )
    );

    private final String id;
    private final String nameTranslationKey;
    private final String descriptionTranslationKey;
    private final String leaderTitleTranslationKey;
    private final String memberRoleTranslationKey;
    private final List<RoleDefinition> intermediateRoles;

    OrganizationPreset(
            String id,
            String nameTranslationKey,
            String descriptionTranslationKey,
            String leaderTitleTranslationKey,
            String memberRoleTranslationKey,
            List<RoleDefinition> intermediateRoles
    ) {
        this.id = id;
        this.nameTranslationKey = nameTranslationKey;
        this.descriptionTranslationKey = descriptionTranslationKey;
        this.leaderTitleTranslationKey = leaderTitleTranslationKey;
        this.memberRoleTranslationKey = memberRoleTranslationKey;
        this.intermediateRoles = List.copyOf(intermediateRoles);
    }

    public String id() {
        return id;
    }

    public String nameTranslationKey() {
        return nameTranslationKey;
    }

    public String descriptionTranslationKey() {
        return descriptionTranslationKey;
    }

    public String leaderTitle(String defaultLeaderTitle) {
        return leaderTitleTranslationKey.isBlank()
                ? defaultLeaderTitle
                : OrganizationRoleText.translated(leaderTitleTranslationKey);
    }

    public int intermediateRoleCount() {
        return intermediateRoles.size();
    }

    public List<OrganizationRole> createRoles() {
        java.util.ArrayList<OrganizationRole> roles = new java.util.ArrayList<>();
        roles.add(leaderTitleTranslationKey.isBlank()
                ? OrganizationRole.ownerRole()
                : OrganizationRole.ownerRole(OrganizationRoleText.translated(leaderTitleTranslationKey)));
        roles.add(OrganizationRole.memberRole(OrganizationRoleText.translated(memberRoleTranslationKey)));

        for (RoleDefinition definition : intermediateRoles) {
            roles.add(OrganizationRole.create(
                    "preset_" + id + "_" + definition.idSuffix(),
                    OrganizationRoleText.translated(definition.displayTranslationKey()),
                    Organization.SAVED_CUSTOM_ROLE_PRIORITY,
                    definition.permissions()
            ));
        }

        return List.copyOf(roles);
    }

    public static OrganizationPreset fromId(String id) {
        return Arrays.stream(values())
                .filter(preset -> preset.id.equals(id))
                .findFirst()
                .orElse(BLANK);
    }

    private static RoleDefinition role(
            String idSuffix,
            String displayTranslationKey,
            OrganizationPermission... permissions
    ) {
        return new RoleDefinition(
                idSuffix,
                displayTranslationKey,
                permissions.length == 0
                        ? List.of()
                        : List.copyOf(EnumSet.copyOf(Arrays.asList(permissions)))
        );
    }

    private record RoleDefinition(
            String idSuffix,
            String displayTranslationKey,
            Collection<OrganizationPermission> permissions
    ) {
    }
}
