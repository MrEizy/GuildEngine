package net.zic.guildengine.network.payload.dashboard;

import net.zic.guildengine.network.payload.OrganizationDashboardPayload.RoleView;
import net.zic.guildengine.organization.OrganizationRoleHierarchy;
import net.zic.guildengine.organization.service.OrganizationPermissionService;

public final class RolesPayloadBuilder implements DashboardPayloadBuilder {
    @Override
    public void build(DashboardPayloadContext context, DashboardPayloadDraft draft) {
        if (context.organization().isEmpty()
                || !context.includeForPanel(DashboardPanelId.includesRoles(context.panelId()))) {
            return;
        }

        var organization = context.organization().get();
        draft.roles = organization.roles().stream()
                .sorted(OrganizationRoleHierarchy.displayOrder())
                .map(role -> new RoleView(
                        role.id(),
                        role.displayName(),
                        OrganizationRoleHierarchy.authority(role),
                        OrganizationPermissionService.rolePermissionFlags(role)
                ))
                .toList();
    }
}
