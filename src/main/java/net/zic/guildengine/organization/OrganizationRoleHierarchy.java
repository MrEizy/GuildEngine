package net.zic.guildengine.organization;

import java.util.Comparator;

public final class OrganizationRoleHierarchy {

    private static final int INTERMEDIATE_BASE_AUTHORITY = 1;
    private static final int OWNER_AUTHORITY = Integer.MAX_VALUE;

    private OrganizationRoleHierarchy() {
    }

    public static int authority(OrganizationRole role) {
        if (role == null) {
            return -1;
        }

        if (Organization.OWNER_ROLE_ID.equals(role.id())) {
            return OWNER_AUTHORITY;
        }

        if (Organization.MEMBER_ROLE_ID.equals(role.id())) {
            return 0;
        }

        return INTERMEDIATE_BASE_AUTHORITY + role.permissions().stream()
                .mapToInt(OrganizationPermission::hierarchyWeight)
                .sum();
    }

    public static int authorityWithPermission(
            OrganizationRole role,
            OrganizationPermission permission,
            boolean enabled
    ) {
        if (role == null
                || Organization.OWNER_ROLE_ID.equals(role.id())
                || Organization.MEMBER_ROLE_ID.equals(role.id())) {
            return authority(role);
        }

        int authority = authority(role);
        boolean current = role.hasPermission(permission);

        if (current == enabled) {
            return authority;
        }

        return enabled
                ? authority + permission.hierarchyWeight()
                : authority - permission.hierarchyWeight();
    }

    public static boolean outranks(OrganizationRole actorRole, OrganizationRole targetRole) {
        return authority(actorRole) > authority(targetRole);
    }

    public static int newIntermediateRoleAuthority() {
        return INTERMEDIATE_BASE_AUTHORITY;
    }

    public static Comparator<OrganizationRole> displayOrder() {
        return Comparator.comparingInt(OrganizationRoleHierarchy::authority)
                .reversed()
                .thenComparing(OrganizationRole::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(OrganizationRole::id);
    }
}
