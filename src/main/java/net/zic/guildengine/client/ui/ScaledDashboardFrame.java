package net.zic.guildengine.client.ui;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.zic.guildengine.config.ClientConfig;
import org.joml.Matrix3x2f;


public final class ScaledDashboardFrame extends UIFrame {

    private final Matrix3x2f dashboardTransform = new Matrix3x2f();

    public ScaledDashboardFrame() {
        setUseMinecraftScale(false);
        updateDashboardTransform();
    }

    private void updateDashboardTransform() {
        dashboardTransform
                .identity()
                .scale(effectiveDisplayScale() / (float) getMinecraftScale());
    }

    private float effectiveDisplayScale() {
        float configuredScale = ClientConfig.DASHBOARD_SCALE.get().floatValue();
        float vanillaGuiScale = Math.max(1.0F, (float) getMinecraftScale());


        float gentleMinecraftFactor =
                (float) Math.sqrt(vanillaGuiScale / 2.0F);

        return clamp(configuredScale * gentleMinecraftFactor, 1.15F, 2.55F);
    }

    private static float clamp(float value, float minimum, float maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    @Override
    public void onWindowResize(Minecraft minecraft) {
        updateDashboardTransform();
        updateDimensions(minecraft);
    }

    @Override
    public Matrix3x2f getBaseTransform() {
        return dashboardTransform;
    }

    @Override
    public int getWidth() {
        return Math.round(
                Minecraft.getInstance().getWindow().getWidth() / effectiveDisplayScale()
        );
    }

    @Override
    public int getHeight() {
        return Math.round(
                Minecraft.getInstance().getWindow().getHeight() / effectiveDisplayScale()
        );
    }
}
