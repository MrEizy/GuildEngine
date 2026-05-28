package net.zic.guildengine.client.ui.element;

import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;


public final class UiTextInput extends HoverAwareButton {

    private final Component placeholder;
    private final int maximumLength;
    private final Consumer<String> submitAction;
    private final Runnable focusAction;

    private String value;
    private boolean selected;

    public UiTextInput(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            String placeholder,
            String initialValue,
            int maximumLength,
            Consumer<String> submitAction
    ) {
        this(
                frame,
                x,
                y,
                width,
                height,
                Component.literal(placeholder),
                initialValue,
                maximumLength,
                submitAction,
                null
        );
    }

    public UiTextInput(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            Component placeholder,
            String initialValue,
            int maximumLength,
            Consumer<String> submitAction
    ) {
        this(frame, x, y, width, height, placeholder, initialValue, maximumLength, submitAction, null);
    }

    public UiTextInput(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            String placeholder,
            String initialValue,
            int maximumLength,
            Consumer<String> submitAction,
            Runnable focusAction
    ) {
        this(
                frame, x, y, width, height, Component.literal(placeholder), initialValue,
                maximumLength, submitAction, focusAction
        );
    }

    public UiTextInput(
            UIFrame frame,
            int x,
            int y,
            int width,
            int height,
            Component placeholder,
            String initialValue,
            int maximumLength,
            Consumer<String> submitAction,
            Runnable focusAction
    ) {
        super(frame, x, y);

        this.placeholder = placeholder;
        this.value = initialValue == null ? "" : initialValue;
        this.maximumLength = maximumLength;
        this.submitAction = submitAction;
        this.focusAction = focusAction;

        setWidth(width);
        setHeight(height);
    }

    @Override
    public void onClick() {
        if (focusAction != null) {
            focusAction.run();
        }

        selected = true;
    }

    public boolean charTyped(CharacterEvent event) {
        if (!selected || !event.isAllowedChatCharacter()) {
            return false;
        }

        String typed = event.codepointAsString();

        if (value.length() + typed.length() <= maximumLength) {
            value += typed;
        }

        return true;
    }

    public boolean keyPressed(KeyEvent event) {
        if (!selected) {
            return false;
        }

        return switch (event.key()) {
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (!value.isEmpty()) {
                    int previousCharacter = value.offsetByCodePoints(value.length(), -1);
                    value = value.substring(0, previousCharacter);
                }
                yield true;
            }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                if (submitAction != null) {
                    submitAction.accept(value);
                }
                yield true;
            }
            case GLFW.GLFW_KEY_ESCAPE -> {
                selected = false;
                yield true;
            }
            default -> false;
        };
    }

    @Override
    public void render(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        int background = isHovered() || selected
                ? GuildEngineTheme.PANEL_HOVERED
                : GuildEngineTheme.PANEL_RAISED;

        int border = selected
                ? GuildEngineTheme.GOLD
                : isHovered()
                ? GuildEngineTheme.BORDER_BRIGHT
                : GuildEngineTheme.BORDER;

        graphics.fill(0, 0, getWidth(), getHeight(), background);
        drawBorder(graphics, border);

        String visibleValue = visibleTextTail(value, getWidth() - 18);
        Component displayed = value.isEmpty()
                ? placeholder
                : Component.literal(visibleValue);

        int textColor = value.isEmpty()
                ? GuildEngineTheme.TEXT_DARK
                : GuildEngineTheme.TEXT_PRIMARY;

        FormattedCharSequence sequence = displayed.getVisualOrderText();

        int y = Math.max(
                3,
                (getHeight() - Minecraft.getInstance().font.lineHeight) / 2
        );

        graphics.text(
                Minecraft.getInstance().font,
                sequence,
                8,
                y,
                textColor,
                false
        );

        if (selected && !value.isEmpty() && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            int width = Minecraft.getInstance().font.width(
                    Component.literal(visibleValue).getVisualOrderText()
            );
            int cursorX = Math.min(getWidth() - 8, 9 + width);

            graphics.fill(
                    cursorX,
                    6,
                    cursorX + 1,
                    getHeight() - 6,
                    GuildEngineTheme.GOLD
            );
        }
    }


    private static String visibleTextTail(String text, int maximumWidth) {
        String visible = text;

        while (!visible.isEmpty()
                && Minecraft.getInstance().font.width(
                        Component.literal(visible).getVisualOrderText()
                ) > maximumWidth) {
            int nextCharacter = visible.offsetByCodePoints(0, 1);
            visible = visible.substring(nextCharacter);
        }

        return visible;
    }

    private void drawBorder(GuiGraphicsExtractor graphics, int color) {
        graphics.fill(0, 0, getWidth(), 1, color);
        graphics.fill(0, getHeight() - 1, getWidth(), getHeight(), color);
        graphics.fill(0, 0, 1, getHeight(), color);
        graphics.fill(getWidth() - 1, 0, getWidth(), getHeight(), color);
    }

    public String value() {
        return value;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
