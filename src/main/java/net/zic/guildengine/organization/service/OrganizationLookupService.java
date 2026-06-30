package net.zic.guildengine.organization.service;

import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class OrganizationLookupService {

    private final GuildEngineSavedData data;

    public OrganizationLookupService(GuildEngineSavedData data) {
        this.data = data;
    }

    public Optional<Organization> byMember(UUID playerId) {
        return data.findByMember(playerId);
    }

    public Optional<Organization> byId(UUID organizationId) {
        return data.findById(organizationId);
    }

    public Optional<Organization> byName(String name) {
        return data.findByName(name.strip());
    }

    public List<Organization> pendingInvitationsFor(UUID playerId) {
        return data.findOrganizationsWithPendingInvitation(playerId);
    }
}
