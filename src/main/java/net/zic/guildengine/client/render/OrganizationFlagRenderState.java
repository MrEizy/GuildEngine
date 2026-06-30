package net.zic.guildengine.client.render;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.zic.guildengine.features.emblem.OrganizationEmblem;

public final class OrganizationFlagRenderState extends BlockEntityRenderState {

    public OrganizationEmblem emblem = OrganizationEmblem.defaultEmblem();
    public String displayName = "";
    public int tierLevel = 1;
    public int blockX;
    public int blockY;
    public int blockZ;
    public int minimumY;
    public int maximumY;
}
