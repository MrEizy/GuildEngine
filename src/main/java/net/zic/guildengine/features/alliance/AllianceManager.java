package net.zic.guildengine.features.alliance;

import net.minecraft.server.MinecraftServer;
import net.zic.guildengine.config.Config;
import net.zic.guildengine.features.activity.OrganizationActivityCategory;
import net.zic.guildengine.features.activity.OrganizationActivityLogger;
import net.zic.guildengine.data.GuildEngineSavedData;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationPermission;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;


public final class AllianceManager {

    private final GuildEngineSavedData data;

    private AllianceManager(GuildEngineSavedData data) {
        this.data = data;
    }

    public static AllianceManager get(MinecraftServer server) {
        return new AllianceManager(GuildEngineSavedData.get(server));
    }

    public Optional<AllianceRequest> findRequest(UUID requestId) {
        return data.findAllianceRequest(requestId);
    }

    public Optional<OrganizationAlliance> findAlliance(UUID allianceId) {
        return data.findAlliance(allianceId);
    }

    public List<OrganizationAlliance> findAlliancesFor(UUID organizationId) {
        return data.alliances().stream()
                .filter(alliance -> alliance.involves(organizationId))
                .toList();
    }

    public List<AllianceRequest> findIncomingRequestsFor(UUID organizationId) {
        return data.allianceRequests().stream()
                .filter(request -> request.targetOrganizationId().equals(organizationId))
                .toList();
    }

    public List<AllianceRequest> findOutgoingRequestsFor(UUID organizationId) {
        return data.allianceRequests().stream()
                .filter(request -> request.senderOrganizationId().equals(organizationId))
                .toList();
    }

    public List<Organization> findAllianceCandidates(UUID organizationId) {
        return data.organizations().stream()
                .filter(organization -> !organization.id().equals(organizationId))
                .filter(organization -> data.findAllianceBetween(organizationId, organization.id()).isEmpty())
                .filter(organization -> data.findAllianceRequestBetween(organizationId, organization.id()).isEmpty())
                .sorted((left, right) -> left.name().compareToIgnoreCase(right.name()))
                .toList();
    }


    public Set<UUID> relatedOrganizationIds(UUID organizationId) {
        Set<UUID> ids = new LinkedHashSet<>();

        for (OrganizationAlliance alliance : findAlliancesFor(organizationId)) {
            UUID other = alliance.otherOrganizationId(organizationId);
            if (other != null) {
                ids.add(other);
            }
        }

        for (AllianceRequest request : data.allianceRequests()) {
            if (request.involves(organizationId)) {
                UUID other = request.otherOrganizationId(organizationId);
                if (other != null) {
                    ids.add(other);
                }
            }
        }

        return ids;
    }

    public ActionStatus proposeAlliance(UUID senderId, UUID targetOrganizationId) {
        Optional<Organization> sourceResult = authorizedOrganization(senderId);

        if (sourceResult.isEmpty()) {
            return authorizationFailure(senderId);
        }

        Organization source = sourceResult.get();
        Optional<Organization> targetResult = data.findById(targetOrganizationId);

        if (targetResult.isEmpty()) {
            return ActionStatus.ORGANIZATION_NOT_FOUND;
        }

        if (source.id().equals(targetOrganizationId)) {
            return ActionStatus.CANNOT_TARGET_SELF;
        }

        if (data.findAllianceBetween(source.id(), targetOrganizationId).isPresent()) {
            return ActionStatus.ALREADY_ALLIED;
        }

        if (data.findAllianceRequestBetween(source.id(), targetOrganizationId).isPresent()) {
            return ActionStatus.REQUEST_ALREADY_EXISTS;
        }

        Organization target = targetResult.get();
        data.addAllianceRequest(AllianceRequest.create(source.id(), targetOrganizationId));
        OrganizationActivityLogger.record(
                source,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_proposed",
                senderId,
                "",
                target.name(),
                ""
        );
        OrganizationActivityLogger.record(
                target,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_received",
                senderId,
                OrganizationActivityLogger.actorName(source, senderId, ""),
                source.name(),
                ""
        );
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    public ActionStatus acceptRequest(UUID senderId, UUID requestId) {
        Optional<Organization> organizationResult = authorizedOrganization(senderId);

        if (organizationResult.isEmpty()) {
            return authorizationFailure(senderId);
        }

        Optional<AllianceRequest> requestResult = data.findAllianceRequest(requestId);

        if (requestResult.isEmpty()) {
            return ActionStatus.REQUEST_NOT_FOUND;
        }

        Organization organization = organizationResult.get();
        AllianceRequest request = requestResult.get();

        if (!request.targetOrganizationId().equals(organization.id())) {
            return ActionStatus.NO_PERMISSION;
        }

        if (data.findById(request.senderOrganizationId()).isEmpty()) {
            data.removeAllianceRequest(request.id());
            return ActionStatus.ORGANIZATION_NOT_FOUND;
        }

        if (data.findAllianceBetween(
                request.senderOrganizationId(),
                request.targetOrganizationId()
        ).isPresent()) {
            data.removeAllianceRequest(request.id());
            return ActionStatus.ALREADY_ALLIED;
        }

        Optional<Organization> sourceOrganization = data.findById(request.senderOrganizationId());
        data.removeAllianceRequest(request.id());
        data.addAlliance(OrganizationAlliance.create(
                request.senderOrganizationId(),
                request.targetOrganizationId()
        ));
        sourceOrganization.ifPresent(source -> OrganizationActivityLogger.record(
                source,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_formed",
                senderId,
                OrganizationActivityLogger.actorName(organization, senderId, ""),
                organization.name(),
                ""
        ));
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_formed",
                senderId,
                "",
                sourceOrganization.map(Organization::name).orElse(""),
                ""
        );
        data.markChanged();

        return ActionStatus.SUCCESS;
    }

    public ActionStatus declineRequest(UUID senderId, UUID requestId) {
        Optional<Organization> organizationResult = authorizedOrganization(senderId);

        if (organizationResult.isEmpty()) {
            return authorizationFailure(senderId);
        }

        Optional<AllianceRequest> requestResult = data.findAllianceRequest(requestId);

        if (requestResult.isEmpty()) {
            return ActionStatus.REQUEST_NOT_FOUND;
        }

        if (!requestResult.get().targetOrganizationId().equals(organizationResult.get().id())) {
            return ActionStatus.NO_PERMISSION;
        }

        AllianceRequest request = requestResult.get();
        Optional<Organization> sourceOrganization = data.findById(request.senderOrganizationId());
        data.removeAllianceRequest(requestId);
        Organization organization = organizationResult.get();
        sourceOrganization.ifPresent(source -> OrganizationActivityLogger.record(
                source,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_declined",
                senderId,
                OrganizationActivityLogger.actorName(organization, senderId, ""),
                organization.name(),
                ""
        ));
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_declined",
                senderId,
                "",
                sourceOrganization.map(Organization::name).orElse(""),
                ""
        );
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    public ActionStatus cancelRequest(UUID senderId, UUID requestId) {
        Optional<Organization> organizationResult = authorizedOrganization(senderId);

        if (organizationResult.isEmpty()) {
            return authorizationFailure(senderId);
        }

        Optional<AllianceRequest> requestResult = data.findAllianceRequest(requestId);

        if (requestResult.isEmpty()) {
            return ActionStatus.REQUEST_NOT_FOUND;
        }

        if (!requestResult.get().senderOrganizationId().equals(organizationResult.get().id())) {
            return ActionStatus.NO_PERMISSION;
        }

        AllianceRequest request = requestResult.get();
        Optional<Organization> targetOrganization = data.findById(request.targetOrganizationId());
        Organization organization = organizationResult.get();
        data.removeAllianceRequest(requestId);
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_cancelled",
                senderId,
                "",
                targetOrganization.map(Organization::name).orElse(""),
                ""
        );
        targetOrganization.ifPresent(target -> OrganizationActivityLogger.record(
                target,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_cancelled",
                senderId,
                OrganizationActivityLogger.actorName(organization, senderId, ""),
                organization.name(),
                ""
        ));
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    public ActionStatus endAlliance(UUID senderId, UUID allianceId) {
        Optional<Organization> organizationResult = authorizedOrganization(senderId);

        if (organizationResult.isEmpty()) {
            return authorizationFailure(senderId);
        }

        Optional<OrganizationAlliance> allianceResult = data.findAlliance(allianceId);

        if (allianceResult.isEmpty()) {
            return ActionStatus.ALLIANCE_NOT_FOUND;
        }

        if (!allianceResult.get().involves(organizationResult.get().id())) {
            return ActionStatus.NO_PERMISSION;
        }

        Organization organization = organizationResult.get();
        OrganizationAlliance alliance = allianceResult.get();
        UUID otherId = alliance.otherOrganizationId(organization.id());
        Optional<Organization> otherOrganization = otherId == null ? Optional.empty() : data.findById(otherId);
        data.removeAlliance(allianceId);
        OrganizationActivityLogger.record(
                organization,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_ended",
                senderId,
                "",
                otherOrganization.map(Organization::name).orElse(""),
                ""
        );
        otherOrganization.ifPresent(other -> OrganizationActivityLogger.record(
                other,
                OrganizationActivityCategory.ALLIANCES,
                "alliance_ended",
                senderId,
                OrganizationActivityLogger.actorName(organization, senderId, ""),
                organization.name(),
                ""
        ));
        data.markChanged();
        return ActionStatus.SUCCESS;
    }

    private Optional<Organization> authorizedOrganization(UUID senderId) {
        if (!Config.ENABLE_ALLIANCES.get()) {
            return Optional.empty();
        }

        return data.findByMember(senderId)
                .filter(organization -> organization.hasPermission(
                        senderId,
                        OrganizationPermission.MANAGE_ALLIANCES
                ));
    }

    private ActionStatus authorizationFailure(UUID senderId) {
        if (!Config.ENABLE_ALLIANCES.get()) {
            return ActionStatus.FEATURE_DISABLED;
        }

        Optional<Organization> organization = data.findByMember(senderId);

        if (organization.isEmpty()) {
            return ActionStatus.NOT_IN_ORGANIZATION;
        }

        return ActionStatus.NO_PERMISSION;
    }

    public enum ActionStatus {
        SUCCESS,
        FEATURE_DISABLED,
        NOT_IN_ORGANIZATION,
        NO_PERMISSION,
        ORGANIZATION_NOT_FOUND,
        CANNOT_TARGET_SELF,
        ALREADY_ALLIED,
        REQUEST_ALREADY_EXISTS,
        REQUEST_NOT_FOUND,
        ALLIANCE_NOT_FOUND
    }
}
