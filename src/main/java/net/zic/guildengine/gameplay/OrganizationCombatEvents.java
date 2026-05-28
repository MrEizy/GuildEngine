package net.zic.guildengine.gameplay;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationManager;

import java.util.Optional;


public final class OrganizationCombatEvents {

    private OrganizationCombatEvents() {
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer target)) {
            return;
        }

        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }

        if (attacker.getUUID().equals(target.getUUID())) {
            return;
        }

        OrganizationManager manager = OrganizationManager.get(target.level().getServer());
        Optional<Organization> targetOrganization =
                manager.findOrganizationForPlayer(target.getUUID());

        if (targetOrganization.isEmpty()) {
            return;
        }

        Organization organization = targetOrganization.get();

        if (!organization.containsMember(attacker.getUUID())) {
            return;
        }

        if (!organization.settings().friendlyFire()) {
            event.setCanceled(true);
        }
    }
}
