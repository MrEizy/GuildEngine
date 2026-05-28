package net.zic.guildengine.client.render;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.zic.guildengine.emblem.OrganizationEmblem;

public final class OrganizationFlagRenderState extends BlockEntityRenderState {

    public OrganizationEmblem emblem = OrganizationEmblem.defaultEmblem();
    public String displayName = "";
}
