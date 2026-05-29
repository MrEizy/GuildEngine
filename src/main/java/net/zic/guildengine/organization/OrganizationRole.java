package net.zic.guildengine.organization;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class OrganizationRole {

    private static final Codec<OrganizationPermission> PERMISSION_CODEC =
            Codec.STRING.xmap(
                    OrganizationPermission::fromId,
                    OrganizationPermission::id
            );

    public static final Codec<OrganizationRole> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("id")
                            .forGetter(OrganizationRole::id),

                    Codec.STRING.fieldOf("display_name")
                            .forGetter(OrganizationRole::displayName),

                    Codec.INT.fieldOf("priority")
                            .forGetter(OrganizationRole::savedPriority),

                    PERMISSION_CODEC.listOf()
                            .optionalFieldOf("permissions", List.of())
                            .forGetter(OrganizationRole::permissionsForSaving)
            ).apply(instance, OrganizationRole::new));

    private final String id;
    private final int savedPriority;
    private final Set<OrganizationPermission> permissions;

    private String displayName;

    private OrganizationRole(
            String id,
            String displayName,
            int savedPriority,
            List<OrganizationPermission> savedPermissions
    ) {
        this.id = id;
        this.displayName = displayName;
        this.savedPriority = savedPriority;
        this.permissions = new LinkedHashSet<>(savedPermissions);
    }

    public static OrganizationRole create(
            String id,
            String displayName,
            int savedPriority,
            Collection<OrganizationPermission> permissions
    ) {
        return new OrganizationRole(
                id,
                displayName,
                savedPriority,
                List.copyOf(permissions)
        );
    }

    public static OrganizationRole ownerRole() {
        return ownerRole(OrganizationRoleText.translated("gui.guildengine.role.owner"));
    }

    public static OrganizationRole ownerRole(String displayName) {
        return create(
                Organization.OWNER_ROLE_ID,
                displayName,
                100,
                EnumSet.allOf(OrganizationPermission.class)
        );
    }

    public static OrganizationRole memberRole() {
        return memberRole(OrganizationRoleText.translated("gui.guildengine.role.member"));
    }

    public static OrganizationRole memberRole(String displayName) {
        return create(
                Organization.MEMBER_ROLE_ID,
                displayName,
                10,
                EnumSet.noneOf(OrganizationPermission.class)
        );
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    private int savedPriority() {
        return savedPriority;
    }

    public Set<OrganizationPermission> permissions() {
        return Collections.unmodifiableSet(permissions);
    }

    public boolean hasPermission(OrganizationPermission permission) {
        return permissions.contains(permission);
    }

    public boolean rename(String newDisplayName) {
        if (displayName.equals(newDisplayName)) {
            return false;
        }

        displayName = newDisplayName;
        return true;
    }

    public boolean setPermission(
            OrganizationPermission permission,
            boolean enabled
    ) {
        if (enabled) {
            return permissions.add(permission);
        }

        return permissions.remove(permission);
    }

    private List<OrganizationPermission> permissionsForSaving() {
        return List.copyOf(permissions);
    }
}
