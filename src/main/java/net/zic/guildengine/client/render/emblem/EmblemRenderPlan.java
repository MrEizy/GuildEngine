package net.zic.guildengine.client.render.emblem;

import java.util.List;

public record EmblemRenderPlan(int canvasSize, List<EmblemPrimitive> primitives) {
}
