package net.zic.guildengine.client.ui.element;

import com.mojang.blaze3d.platform.InputConstants;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;

public final class TreasuryItemSlotButton extends HoverAwareButton {

    private final OrganizationDashboardPayload.TreasuryStackView stackView;
    private final ItemStack displayStack;
    private final Runnable action;
    private final Runnable shiftAction;
    private boolean selected;

    public TreasuryItemSlotButton(
            UIFrame frame,
            int x,
            int y,
            int size,
            OrganizationDashboardPayload.TreasuryStackView stackView,
            Runnable action
    ) {
        this(frame, x, y, size, stackView, action, null);
    }

    public TreasuryItemSlotButton(
            UIFrame frame,
            int x,
            int y,
            int size,
            OrganizationDashboardPayload.TreasuryStackView stackView,
            Runnable action,
            Runnable shiftAction
    ) {
        super(frame, x, y);
        this.stackView = stackView;
        this.displayStack = displayStackFor(stackView);
        this.action = action;
        this.shiftAction = shiftAction;
        setWidth(size);
        setHeight(size);
    }

    @Override
    public void onClick() {
        if (stackView == null) {
            return;
        }

        if (isShiftDown() && shiftAction != null) {
            shiftAction.run();
            return;
        }

        if (action != null) {
            action.run();
        }
    }

    @Override
    public void render(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        int border = selected
                ? GuildEngineTheme.GOLD
                : isHovered() && stackView != null
                ? GuildEngineTheme.BORDER_BRIGHT
                : GuildEngineTheme.BORDER;
        int background = selected
                ? GuildEngineTheme.PANEL_HOVERED
                : GuildEngineTheme.PANEL;

        graphics.fill(0, 0, getWidth(), getHeight(), background);
        graphics.fill(0, 0, getWidth(), 1, border);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), border);
        graphics.fill(0, 0, 1, getHeight(), border);
        graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), border);

        if (!displayStack.isEmpty()) {
            graphics.fakeItem(displayStack, 3, 3);
            graphics.itemDecorations(
                    Minecraft.getInstance().font,
                    displayStack,
                    3,
                    3,
                    stackView.count() > 1 ? Integer.toString(stackView.count()) : null
            );
        }
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    private static boolean isShiftDown() {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), InputConstants.KEY_RSHIFT);
    }

    private static ItemStack displayStackFor(OrganizationDashboardPayload.TreasuryStackView stackView) {
        if (stackView == null || stackView.itemId().isBlank()) {
            return ItemStack.EMPTY;
        }

        try {
            Identifier itemId = Identifier.parse(stackView.itemId());
            if (!BuiltInRegistries.ITEM.containsKey(itemId)) {
                return ItemStack.EMPTY;
            }
            return new ItemStack(BuiltInRegistries.ITEM.getValue(itemId), Math.max(1, stackView.count()));
        } catch (RuntimeException exception) {
            return ItemStack.EMPTY;
        }
    }
}
