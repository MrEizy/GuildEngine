package net.zic.guildengine.client.ui;

import java.util.Arrays;

public enum DashboardThemePreset {

    GOLD(
            "gold", "Gold",
            0x78080705, 0xF21B1813, 0xF026211A, 0xF0211D17, 0xF02A251D, 0xF01D1B18,
            0xFF514128, 0xFFF0E6D2, 0xFFB2A48B, 0xFF776D5D,
            0xFFF1C232, 0xFFC5A45D, 0xFF725526, 0xFF83652B, 0xF0352E22, 0xFF453821
    ),
    JADE(
            "jade", "Jade",
            0x78050706, 0xF2141A18, 0xF01A2420, 0xF017211E, 0xF0202C28, 0xF018201E,
            0xFF33594F, 0xFFE4F0EC, 0xFF9EB9AF, 0xFF607970,
            0xFF45B293, 0xFF79BDAA, 0xFF24584C, 0xFF447E70, 0xF023382F, 0xFF20372F
    ),
    CRIMSON(
            "crimson", "Crimson",
            0x780A0505, 0xF21D1614, 0xF0281D1B, 0xF0231A18, 0xF02F221F, 0xF0221918,
            0xFF643732, 0xFFF1E7E3, 0xFFBEAAA3, 0xFF806864,
            0xFFE55E59, 0xFFCB8780, 0xFF712D2A, 0xFF8C4740, 0xF03A2722, 0xFF452622
    ),
    AZURE(
            "azure", "Azure",
            0x7804060B, 0xF214181D, 0xF019212A, 0xF0161D25, 0xF01E2933, 0xF0181E25,
            0xFF334F68, 0xFFE4EDF5, 0xFF9EAFBF, 0xFF617386,
            0xFF63A9F0, 0xFF94B9DD, 0xFF2E537D, 0xFF47719B, 0xF023303C, 0xFF233343
    ),
    VIOLET(
            "violet", "Violet",
            0x7808050B, 0xF21B161E, 0xF0261E2B, 0xF0211A27, 0xF02C2233, 0xF01F1926,
            0xFF563B60, 0xFFF0E8F4, 0xFFB6A5BF, 0xFF76667F,
            0xFFC688F2, 0xFFBEA0D7, 0xFF613D77, 0xFF795490, 0xF034293D, 0xFF372840
    ),
    ROSE(
            "rose", "Rose",
            0x780A0508, 0xF21E161A, 0xF02A1E24, 0xF0241A20, 0xF030222A, 0xF021191F,
            0xFF613844, 0xFFF4E8EE, 0xFFBEA7B1, 0xFF806872,
            0xFFF188B7, 0xFFD8A2B8, 0xFF773D58, 0xFF96546E, 0xF03B2932, 0xFF422933
    ),
    IVORY(
            "ivory", "Ivory",
            0x78070606, 0xF2191917, 0xF021201D, 0xF01D1C1A, 0xF0272521, 0xF01B1A19,
            0xFF57534B, 0xFFF7F3E9, 0xFFC8C2B5, 0xFF7D776C,
            0xFFF6F0DF, 0xFFDED5C1, 0xFF8B8273, 0xFFA69D8D, 0xF032302B, 0xFF403D37
    );

    private final String id;
    private final String displayName;
    private final int veil;
    private final int root;
    private final int navigation;
    private final int panel;
    private final int panelRaised;
    private final int panelDisabled;
    private final int border;
    private final int textPrimary;
    private final int textMuted;
    private final int textDark;
    private final int accent;
    private final int accentMuted;
    private final int accentDark;
    private final int borderBright;
    private final int panelHovered;
    private final int selectedBackground;

    private DashboardThemePreset(
            String id,
            String displayName,
            int veil,
            int root,
            int navigation,
            int panel,
            int panelRaised,
            int panelDisabled,
            int border,
            int textPrimary,
            int textMuted,
            int textDark,
            int accent,
            int accentMuted,
            int accentDark,
            int borderBright,
            int panelHovered,
            int selectedBackground
    ) {
        this.id = id;
        this.displayName = displayName;
        this.veil = veil;
        this.root = root;
        this.navigation = navigation;
        this.panel = panel;
        this.panelRaised = panelRaised;
        this.panelDisabled = panelDisabled;
        this.border = border;
        this.textPrimary = textPrimary;
        this.textMuted = textMuted;
        this.textDark = textDark;
        this.accent = accent;
        this.accentMuted = accentMuted;
        this.accentDark = accentDark;
        this.borderBright = borderBright;
        this.panelHovered = panelHovered;
        this.selectedBackground = selectedBackground;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public int veil() { return veil; }
    public int root() { return root; }
    public int navigation() { return navigation; }
    public int panel() { return panel; }
    public int panelRaised() { return panelRaised; }
    public int panelDisabled() { return panelDisabled; }
    public int border() { return border; }
    public int textPrimary() { return textPrimary; }
    public int textMuted() { return textMuted; }
    public int textDark() { return textDark; }
    public int accent() { return accent; }
    public int accentMuted() { return accentMuted; }
    public int accentDark() { return accentDark; }
    public int borderBright() { return borderBright; }
    public int panelHovered() { return panelHovered; }
    public int selectedBackground() { return selectedBackground; }

    public DashboardThemePreset next() {
        DashboardThemePreset[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public DashboardThemePreset previous() {
        DashboardThemePreset[] values = values();
        return values[(ordinal() + values.length - 1) % values.length];
    }

    public static DashboardThemePreset fromId(String id) {
        return Arrays.stream(values())
                .filter(preset -> preset.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(GOLD);
    }
}
