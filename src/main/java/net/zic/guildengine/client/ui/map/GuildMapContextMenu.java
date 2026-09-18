package net.zic.guildengine.client.ui.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.zic.guildengine.client.ui.GuildEngineTheme;

import java.util.ArrayList;
import java.util.List;

public final class GuildMapContextMenu {

    private static final int PADDING = 5;
    private static final int ROW_HEIGHT = 14;
    private static final int MINIMUM_WIDTH = 116;

    private final List<Entry> entries = new ArrayList<>();
    private int x;
    private int y;
    private int width;
    private int height;
    private boolean open;

    public void open(int requestedX, int requestedY, int canvasWidth, int canvasHeight, List<Entry> newEntries) {
        entries.clear();
        entries.addAll(newEntries == null ? List.of() : newEntries);
        if (entries.isEmpty()) {
            close();
            return;
        }

        var font = Minecraft.getInstance().font;
        width = MINIMUM_WIDTH;
        for (Entry entry : entries) {
            width = Math.max(width, font.width(entry.label()) + PADDING * 2);
        }
        height = entries.size() * ROW_HEIGHT + PADDING * 2;
        x = Math.max(2, Math.min(requestedX, Math.max(2, canvasWidth - width - 2)));
        y = Math.max(2, Math.min(requestedY, Math.max(2, canvasHeight - height - 2)));
        open = true;
    }

    public void close() {
        open = false;
        entries.clear();
    }

    public boolean isOpen() {
        return open;
    }

    public boolean contains(double mouseX, double mouseY) {
        return open && mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public boolean click(double mouseX, double mouseY) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        int row = ((int) Math.floor(mouseY) - y - PADDING) / ROW_HEIGHT;
        if (row >= 0 && row < entries.size()) {
            Entry entry = entries.get(row);
            if (entry.action() != null) {
                entry.action().run();
                close();
            }
        }
        return true;
    }

    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!open) {
            return;
        }
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, GuildEngineTheme.BORDER_BRIGHT);
        graphics.fill(x, y, x + width, y + height, GuildEngineTheme.PANEL);
        var font = Minecraft.getInstance().font;
        for (int index = 0; index < entries.size(); index++) {
            Entry entry = entries.get(index);
            int rowTop = y + PADDING + index * ROW_HEIGHT;
            boolean hovered = entry.action() != null
                    && mouseX >= x
                    && mouseX < x + width
                    && mouseY >= rowTop
                    && mouseY < rowTop + ROW_HEIGHT;
            if (hovered) {
                graphics.fill(x + 2, rowTop, x + width - 2, rowTop + ROW_HEIGHT, GuildEngineTheme.PANEL_HOVERED);
            }
            int color = entry.action() == null ? GuildEngineTheme.TEXT_MUTED : GuildEngineTheme.TEXT_PRIMARY;
            graphics.text(font, entry.label().getVisualOrderText(), x + PADDING, rowTop + 3, color, true);
        }
    }

    public record Entry(Component label, Runnable action) {
        public static Entry action(Component label, Runnable action) {
            return new Entry(label, action);
        }

        public static Entry info(Component label) {
            return new Entry(label, null);
        }
    }
}
