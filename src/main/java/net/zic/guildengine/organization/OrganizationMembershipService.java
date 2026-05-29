package net.zic.guildengine.organization;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.Config;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.territory.TerritoryManager;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.zic.guildengine.organization.OrganizationManager.AcceptStatus;
import net.zic.guildengine.organization.OrganizationManager.CancelInviteStatus;
import net.zic.guildengine.organization.OrganizationManager.CreationStatus;
import net.zic.guildengine.organization.OrganizationManager.DeclineStatus;
import net.zic.guildengine.organization.OrganizationManager.DisbandStatus;
import net.zic.guildengine.organization.OrganizationManager.InviteStatus;
import net.zic.guildengine.organization.OrganizationManager.JoinStatus;
import net.zic.guildengine.organization.OrganizationManager.KickStatus;
import net.zic.guildengine.organization.OrganizationManager.LeaveStatus;

/**
 * Mutates organisation membership, invitations and lifecycle state.
 */
public final class OrganizationMembershipService {

    private final MinecraftServer server;
    private final GuildEngineSavedData data;

    OrganizationMembershipService(MinecraftServer server, GuildEngineSavedData data) {
        this.server = server;
        this.data = data;
    }

    CreationStatus createOrganization(
            UUID ownerId,
            String ownerName,
            String requestedName
    ) {
        return createOrganization(ownerId, ownerName, requestedName, "");
    }

    CreationStatus createOrganization(
            UUID ownerId,
            String ownerName,
            String requestedName,
            String requestedMotto
    ) {
        String name = requestedName.strip();
        String motto = requestedMotto == null ? "" : requestedMotto.strip();

        if (!OrganizationInputPolicy.isValidName(name)) {
            return CreationStatus.INVALID_NAME;
        }

        if (!OrganizationInputPolicy.isValidMotto(motto)) {
            return CreationStatus.INVALID_MOTTO;
        }

        if (data.findByMember(ownerId).isPresent()) {
            return CreationStatus.ALREADY_IN_ORGANIZATION;
        }

        if (data.hasOrganizationNamed(name)) {
            return CreationStatus.NAME_TAKEN;
        }

        data.addOrganization(
                Organization.create(
                        name,
                        ownerId,
                        ownerName,
                        Config.DEFAULT_FRIENDLY_FIRE.get(),
                        Config.MAX_MEMBERS.get(),
                        Config.LEADER_TITLE.get(),
                        motto
                )
        );

        return CreationStatus.SUCCESS;
    }

    InviteStatus inviteMember(UUID senderId, UUID targetId) {
        return inviteMember(senderId, targetId, "");
    }

    InviteStatus inviteMember(
            UUID senderId,
            UUID targetId,
            String targetName
    ) {
        Optional<Organization> senderOrganization =
                data.findByMember(senderId);

        if (senderOrganization.isEmpty()) {
            return InviteStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = senderOrganization.get();

        if (!organization.hasPermission(
                senderId,
                OrganizationPermission.INVITE_MEMBERS
        )) {
            return InviteStatus.NO_PERMISSION;
        }

        if (data.findByMember(targetId).isPresent()) {
            return InviteStatus.TARGET_ALREADY_IN_ORGANIZATION;
        }

        if (organization.settings().recruitmentMode() == RecruitmentMode.CLOSED) {
            return InviteStatus.RECRUITMENT_CLOSED;
        }

        if (organization.memberCount() >= maximumMembersFor(organization)) {
            return InviteStatus.ORGANIZATION_FULL;
        }

        if (!organization.addInvitation(targetId, targetName)) {
            return InviteStatus.ALREADY_INVITED;
        }

        data.markChanged();

        return InviteStatus.SUCCESS;
    }

    CancelInviteStatus cancelInvitation(
            UUID senderId,
            UUID targetId
    ) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return CancelInviteStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(
                senderId,
                OrganizationPermission.INVITE_MEMBERS
        )) {
            return CancelInviteStatus.NO_PERMISSION;
        }

        if (!organization.removeInvitation(targetId)) {
            return CancelInviteStatus.INVITATION_NOT_FOUND;
        }

        data.markChanged();

        return CancelInviteStatus.SUCCESS;
    }

    AcceptStatus acceptInvitation(
            UUID playerId,
            String playerName,
            String requestedOrganizationName
    ) {
        Optional<Organization> result =
                data.findByName(requestedOrganizationName.strip());

        return result.map(organization ->
                acceptInvitation(playerId, playerName, organization.id())
        ).orElse(AcceptStatus.ORGANIZATION_NOT_FOUND);
    }

    AcceptStatus acceptInvitation(
            UUID playerId,
            String playerName,
            UUID organizationId
    ) {
        if (data.findByMember(playerId).isPresent()) {
            return AcceptStatus.ALREADY_IN_ORGANIZATION;
        }

        Optional<Organization> result = data.findById(organizationId);

        if (result.isEmpty()) {
            return AcceptStatus.ORGANIZATION_NOT_FOUND;
        }

        Organization organization = result.get();

        if (!organization.hasPendingInvite(playerId)) {
            return AcceptStatus.NOT_INVITED;
        }

        if (organization.memberCount() >= maximumMembersFor(organization)) {
            return AcceptStatus.ORGANIZATION_FULL;
        }

        organization.addMember(playerId, playerName);
        clearInvitationsFor(playerId);

        data.markChanged();

        return AcceptStatus.SUCCESS;
    }

    DeclineStatus declineInvitation(
            UUID playerId,
            String requestedOrganizationName
    ) {
        Optional<Organization> result =
                data.findByName(requestedOrganizationName.strip());

        if (result.isEmpty()) {
            return DeclineStatus.ORGANIZATION_NOT_FOUND;
        }

        return declineInvitation(playerId, result.get().id());
    }

    DeclineStatus declineInvitation(
            UUID playerId,
            UUID organizationId
    ) {
        Optional<Organization> result = data.findById(organizationId);

        if (result.isEmpty()) {
            return DeclineStatus.ORGANIZATION_NOT_FOUND;
        }

        Organization organization = result.get();

        if (!organization.removeInvitation(playerId)) {
            return DeclineStatus.NOT_INVITED;
        }

        data.markChanged();

        return DeclineStatus.SUCCESS;
    }


    List<Organization> findOpenOrganizations(UUID playerId) {
        if (data.findByMember(playerId).isPresent()) {
            return List.of();
        }

        return data.organizations().stream()
                .filter(organization ->
                        organization.settings().recruitmentMode() == RecruitmentMode.OPEN
                )
                .filter(organization ->
                        organization.memberCount() < maximumMembersFor(organization)
                )
                .sorted((left, right) -> left.name().compareToIgnoreCase(right.name()))
                .toList();
    }

    JoinStatus joinOpenOrganization(
            UUID playerId,
            String playerName,
            UUID organizationId
    ) {
        if (data.findByMember(playerId).isPresent()) {
            return JoinStatus.ALREADY_IN_ORGANIZATION;
        }

        Optional<Organization> result = data.findById(organizationId);

        if (result.isEmpty()) {
            return JoinStatus.ORGANIZATION_NOT_FOUND;
        }

        Organization organization = result.get();

        if (organization.settings().recruitmentMode() != RecruitmentMode.OPEN) {
            return JoinStatus.NOT_OPEN;
        }

        if (organization.memberCount() >= maximumMembersFor(organization)) {
            return JoinStatus.ORGANIZATION_FULL;
        }

        organization.addMember(playerId, playerName);
        clearInvitationsFor(playerId);
        data.markChanged();

        return JoinStatus.SUCCESS;
    }

    LeaveStatus leaveOrganization(UUID playerId) {
        Optional<Organization> result = data.findByMember(playerId);

        if (result.isEmpty()) {
            return LeaveStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (organization.isOwner(playerId)) {
            return LeaveStatus.OWNER_MUST_DISBAND;
        }

        organization.removeMember(playerId);
        data.markChanged();

        return LeaveStatus.SUCCESS;
    }

    KickStatus kickMember(UUID senderId, UUID targetId) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return KickStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.hasPermission(
                senderId,
                OrganizationPermission.REMOVE_MEMBERS
        )) {
            return KickStatus.NO_PERMISSION;
        }

        if (organization.isOwner(targetId)) {
            return KickStatus.CANNOT_KICK_OWNER;
        }

        if (!organization.containsMember(targetId)) {
            return KickStatus.TARGET_NOT_IN_ORGANIZATION;
        }

        if (!canManageMember(organization, senderId, targetId)) {
            return KickStatus.NO_PERMISSION;
        }

        organization.removeMember(targetId);
        data.markChanged();

        return KickStatus.SUCCESS;
    }


    public int maximumMembersFor(Organization organization) {
        return Math.min(
                organization.settings().memberLimit(),
                Config.MAX_MEMBERS.get()
        );
    }

    DisbandStatus disbandOrganization(UUID senderId) {
        Optional<Organization> result = data.findByMember(senderId);

        if (result.isEmpty()) {
            return DisbandStatus.NOT_IN_ORGANIZATION;
        }

        Organization organization = result.get();

        if (!organization.isOwner(senderId)) {
            return DisbandStatus.NO_PERMISSION;
        }


        TerritoryManager.get(server).removeAnchorsForOrganization(organization.id());
        data.removeOrganization(organization.id());

        return DisbandStatus.SUCCESS;
    }

    void refreshKnownName(UUID playerId, String playerName) {
        Optional<Organization> membership = data.findByMember(playerId);

        if (membership.isPresent()
                && membership.get().updateKnownName(playerId, playerName)) {
            data.markChanged();
        }

        for (Organization organization : data.organizations()) {
            if (organization.updateInvitationKnownName(playerId, playerName)) {
                data.markChanged();
            }
        }
    }

    private boolean canManageMember(
            Organization organization,
            UUID senderId,
            UUID targetId
    ) {
        if (organization.isOwner(senderId)) {
            return true;
        }

        OrganizationRole senderRole = organization.getMemberRole(senderId);
        OrganizationRole targetRole = organization.getMemberRole(targetId);

        if (senderRole == null || targetRole == null) {
            return false;
        }

        return senderRole.priority() > targetRole.priority();
    }

    private void clearInvitationsFor(UUID playerId) {
        for (Organization organization : data.organizations()) {
            organization.removeInvitation(playerId);
        }
    }


}
