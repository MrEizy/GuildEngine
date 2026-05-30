package net.zic.guildengine.client.ui.container;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.guildengine.client.ui.DashboardInputHandler;
import net.zic.guildengine.client.ui.GuildEngineTheme;
import net.zic.guildengine.client.ui.element.UiButton;
import net.zic.guildengine.client.ui.element.UiSurface;
import net.zic.guildengine.client.ui.element.UiText;
import net.zic.guildengine.client.ui.element.UiTextInput;
import net.zic.guildengine.mission.MissionManager;
import net.zic.guildengine.mission.MissionObjectiveType;
import net.zic.guildengine.network.payload.MissionActionPayload;
import net.zic.guildengine.network.payload.OrganizationDashboardPayload;
import net.zic.guildengine.organization.Organization;
import net.zic.guildengine.organization.OrganizationRoleText;
import net.zic.guildengine.organization.OrganizationPermission;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class CreateMissionPanel extends UiSurface implements DashboardInputHandler {

    private static final int[] DEADLINE_MINUTES = {0, 5, 15, 30, 60, 180, 360, 720, 1440, 4320, 10080};
    private static final String[] DEADLINE_LABEL_KEYS = {
            "gui.guildengine.mission.deadline.none",
            "gui.guildengine.mission.deadline.minutes_5",
            "gui.guildengine.mission.deadline.minutes_15",
            "gui.guildengine.mission.deadline.minutes_30",
            "gui.guildengine.mission.deadline.hour_1",
            "gui.guildengine.mission.deadline.hours_3",
            "gui.guildengine.mission.deadline.hours_6",
            "gui.guildengine.mission.deadline.hours_12",
            "gui.guildengine.mission.deadline.day_1",
            "gui.guildengine.mission.deadline.days_3",
            "gui.guildengine.mission.deadline.days_7"
    };

    private final UIFrame frame;
    private final UiTextInput titleInput;
    private final UiTextInput descriptionInput;
    private final UiTextInput rewardInput;
    private final UiText validationText;
    private final RenderableElement setupHost;
    private final List<OrganizationDashboardPayload.MemberView> assignableMembers;
    private final List<OrganizationDashboardPayload.RoleView> assignableRoles;
    private final List<OrganizationDashboardPayload.TreasuryStackView> rewardTreasuryStacks;
    private final List<OrganizationDashboardPayload.TreasuryStackView> rewardInventoryStacks;
    private final boolean mayFundFromTreasury;

    private UiTextInput activeInput;
    private UiTextInput objectiveTargetInput;
    private Page page = Page.ASSIGNMENT;
    private boolean openToMembers = true;
    private boolean allowMultipleAcceptances;
    private boolean targetRoleOnly;
    private String selectedAssigneeId = "";
    private String selectedAssigneeName = "";
    private String selectedTargetRoleId = "";
    private String selectedTargetRoleName = "";
    private MissionObjectiveType objectiveType = MissionObjectiveType.FREEFORM;
    private String objectiveTargetId = "minecraft:zombie";
    private int objectiveAmount = 1;
    private int deadlineIndex = 0;
    private boolean automaticCompletion;
    private boolean showTargetSuggestions;
    private String itemRewardSource = MissionManager.REWARD_SOURCE_NONE;
    private int itemRewardSlot = -1;
    private int itemRewardAmount = 1;
    private int memberOffset;
    private int rewardStackOffset;

    public CreateMissionPanel(UIFrame frame, OrganizationDashboardPayload payload, Runnable cancelAction) {
        super(frame, 8, 84, GuildEngineTheme.DASHBOARD_WIDTH - 16, 258,
                GuildEngineTheme.PANEL, GuildEngineTheme.BORDER);
        this.frame = frame;

        addChild(new UiText(frame, 18, 16, 360, 18, Component.translatable("gui.guildengine.mission.create.title"), GuildEngineTheme.GOLD, 1.4f));
        if (!payload.hasOrganization()
                || !payload.featureEnabled(OrganizationDashboardPayload.FEATURE_MISSIONS)
                || !payload.viewerHasPermission(OrganizationPermission.ASSIGN_MISSIONS)) {
            addChild(new UiText(frame, 18, 53, 470, 14,
                    Component.translatable("gui.guildengine.mission.create.no_permission"), GuildEngineTheme.TEXT_MUTED, 0.9f));
            titleInput = null;
            descriptionInput = null;
            rewardInput = null;
            validationText = null;
            setupHost = null;
            assignableMembers = List.of();
            assignableRoles = List.of();
            rewardTreasuryStacks = List.of();
            rewardInventoryStacks = List.of();
            mayFundFromTreasury = false;
            return;
        }

        addChild(new UiText(frame, 18, 40, 450, 11,
                Component.translatable("gui.guildengine.mission.create.rewards_hint"), GuildEngineTheme.TEXT_MUTED, 0.76f));
        assignableMembers = payload.members().stream()
                .filter(OrganizationDashboardPayload.MemberView::missionAssignable)
                .toList();
        assignableRoles = createAssignableRoles(payload);
        if (!assignableRoles.isEmpty()) {
            selectedTargetRoleId = assignableRoles.getFirst().roleId();
            selectedTargetRoleName = assignableRoles.getFirst().displayName();
        }
        rewardTreasuryStacks = List.copyOf(payload.treasuryStacks());
        rewardInventoryStacks = List.copyOf(payload.inventoryStacks());
        mayFundFromTreasury = payload.viewerCanWithdrawTreasury() && payload.viewerCanViewTreasury();

        addChild(new UiText(frame, 18, 60, 120, 10, Component.translatable("gui.guildengine.mission.create.field.title"), GuildEngineTheme.GOLD_MUTED, 0.73f));
        titleInput = new UiTextInput(frame, 18, 75, 342, 24, Component.translatable("gui.guildengine.mission.create.placeholder.title"), "",
                MissionManager.MAX_TITLE_LENGTH, ignored -> submit(), () -> focus(Field.TITLE));
        addChild(titleInput);

        addChild(new UiText(frame, 18, 106, 120, 10, Component.translatable("gui.guildengine.mission.create.field.description"), GuildEngineTheme.GOLD_MUTED, 0.73f));
        descriptionInput = new UiTextInput(frame, 18, 121, 342, 24, Component.translatable("gui.guildengine.mission.create.placeholder.description"), "",
                MissionManager.MAX_DESCRIPTION_LENGTH, ignored -> submit(), () -> focus(Field.DESCRIPTION));
        addChild(descriptionInput);

        addChild(new UiText(frame, 18, 152, 120, 10, Component.translatable("gui.guildengine.mission.create.field.reward"), GuildEngineTheme.GOLD_MUTED, 0.73f));
        rewardInput = new UiTextInput(frame, 18, 167, 342, 24, Component.translatable("gui.guildengine.mission.create.placeholder.reward"), "",
                MissionManager.MAX_REWARD_LENGTH, ignored -> submit(), () -> focus(Field.REWARD));
        addChild(rewardInput);

        validationText = new UiText(frame, 18, 201, 342, 11,
                Component.translatable("gui.guildengine.mission.create.validation_hint"), GuildEngineTheme.TEXT_MUTED, 0.70f);
        addChild(validationText);
        addChild(new UiButton(frame, 171, 224, 88, 23, Component.translatable("gui.guildengine.cancel"), cancelAction));
        addChild(new UiButton(frame, 267, 224, 93, 23, Component.translatable("gui.guildengine.mission.create.post"), this::submit));

        UiSurface setup = new UiSurface(frame, 380, 60, 236, 187,
                GuildEngineTheme.PANEL_RAISED, GuildEngineTheme.BORDER);
        setup.addChild(new UiText(frame, 10, 9, 180, 10, Component.translatable("gui.guildengine.mission.create.setup"), GuildEngineTheme.TEXT_MUTED, 0.74f));
        setup.addChild(new UiButton(frame, 10, 25, 67, 21, Component.translatable("gui.guildengine.mission.create.assignment"), () -> setPage(Page.ASSIGNMENT)));
        setup.addChild(new UiButton(frame, 83, 25, 67, 21, Component.translatable("gui.guildengine.mission.create.objective"), () -> setPage(Page.OBJECTIVE)));
        setup.addChild(new UiButton(frame, 156, 25, 68, 21, Component.translatable("gui.guildengine.mission.create.reward_setup"), () -> setPage(Page.REWARD)));
        setupHost = new RenderableElement(frame, 0, 0);
        setup.addChild(setupHost);
        addChild(setup);

        rebuildSetupPage(false);
        focus(Field.TITLE);
    }

    private void setPage(Page newPage) {
        storeTargetInput();
        showTargetSuggestions = false;
        page = newPage;
        rebuildSetupPage(false);
    }

    private void rebuildSetupPage(boolean preserveTargetFocus) {
        setupHost.removeChildren();
        objectiveTargetInput = null;
        if (page == Page.ASSIGNMENT) {
            buildAssignmentPage();
        } else if (page == Page.OBJECTIVE) {
            buildObjectivePage();
        } else {
            buildRewardPage();
        }

        if (preserveTargetFocus && objectiveTargetInput != null) {
            activeInput = objectiveTargetInput;
            objectiveTargetInput.setSelected(true);
        }
    }

    private void buildAssignmentPage() {
        setupHost.addChild(new UiText(frame, 10, 55, 180, 10, Component.translatable("gui.guildengine.mission.create.assignment_type"), GuildEngineTheme.TEXT_MUTED, 0.70f));
        setupHost.addChild(new UiButton(frame, 10, 69, 103, 20, Component.translatable("gui.guildengine.mission.create.open_board"), () -> setOpenToMembers(true)));
        setupHost.addChild(new UiButton(frame, 121, 69, 103, 20, Component.translatable("gui.guildengine.mission.create.direct"), () -> setOpenToMembers(false)));

        if (openToMembers) {
            setupHost.addChild(new UiText(frame, 10, 97, 180, 10, Component.translatable("gui.guildengine.mission.create.scope"), GuildEngineTheme.TEXT_MUTED, 0.68f));
            setupHost.addChild(new UiButton(frame, 10, 111, 103, 19,
                    Component.translatable("gui.guildengine.mission.create.target_all"), () -> setTargetRoleOnly(false)));
            UiButton roleTarget = new UiButton(frame, 121, 111, 103, 19,
                    Component.translatable("gui.guildengine.mission.create.target_role"), () -> setTargetRoleOnly(true));
            roleTarget.setDisabled(assignableRoles.isEmpty());
            setupHost.addChild(roleTarget);

            if (targetRoleOnly) {
                setupHost.addChild(new UiButton(frame, 10, 137, 24, 18,
                        Component.translatable("gui.guildengine.control.left"), () -> cycleTargetRole(-1)));
                setupHost.addChild(new UiText(frame, 39, 142, 146, 9,
                        Component.literal(shorten(localizedRoleName(selectedTargetRoleName), 23)), GuildEngineTheme.TEXT_PRIMARY, 0.65f));
                setupHost.addChild(new UiButton(frame, 200, 137, 24, 18,
                        Component.translatable("gui.guildengine.control.right"), () -> cycleTargetRole(1)));
            } else {
                setupHost.addChild(new UiText(frame, 10, 138, 214, 16,
                        Component.translatable("gui.guildengine.mission.create.open_hint_short"), GuildEngineTheme.TEXT_MUTED, 0.60f));
            }

            setupHost.addChild(new UiButton(frame, 10, 162, 214, 18,
                    Component.translatable(allowMultipleAcceptances
                            ? "gui.guildengine.mission.create.multiple_enabled"
                            : "gui.guildengine.mission.create.multiple_disabled"),
                    this::toggleMultipleAcceptances));
            return;
        }

        setupHost.addChild(new UiText(frame, 10, 98, 180, 10, Component.translatable("gui.guildengine.mission.create.member_target"), GuildEngineTheme.TEXT_MUTED, 0.68f));
        int shown = Math.max(0, Math.min(assignableMembers.size() - memberOffset, 2));
        int y = 112;
        if (shown <= 0) {
            setupHost.addChild(new UiText(frame, 10, y, 212, 22,
                    Component.translatable("gui.guildengine.mission.create.no_members"), GuildEngineTheme.TEXT_MUTED, 0.68f));
            return;
        }
        for (int i = 0; i < shown; i++) {
            OrganizationDashboardPayload.MemberView member = assignableMembers.get(memberOffset + i);
            setupHost.addChild(new UiButton(frame, 10, y, 175, 20, member.name(), () -> selectAssignee(member)));
            y += 23;
        }
        if (assignableMembers.size() > 2) {
            setupHost.addChild(new UiButton(frame, 191, 112, 33, 18,
                    Component.translatable("gui.guildengine.control.up"), () -> scrollMembers(-1)));
            setupHost.addChild(new UiButton(frame, 191, 135, 33, 18,
                    Component.translatable("gui.guildengine.control.down"), () -> scrollMembers(1)));
        }
    }

    private boolean assignmentReady() {
        return (openToMembers && (!targetRoleOnly || !selectedTargetRoleId.isBlank())) || (!openToMembers && !selectedAssigneeId.isBlank());
    }

    private void setTargetRoleOnly(boolean roleOnly) {
        targetRoleOnly = roleOnly && !assignableRoles.isEmpty();
        if (targetRoleOnly && selectedTargetRoleId.isBlank() && !assignableRoles.isEmpty()) {
            selectTargetRole(assignableRoles.getFirst());
            return;
        }
        rebuildSetupPage(false);
    }

    private void selectTargetRole(OrganizationDashboardPayload.RoleView role) {
        selectedTargetRoleId = role.roleId();
        selectedTargetRoleName = role.displayName();
        rebuildSetupPage(false);
    }

    private void cycleTargetRole(int direction) {
        if (assignableRoles.isEmpty()) {
            selectedTargetRoleId = "";
            selectedTargetRoleName = "";
            targetRoleOnly = false;
            rebuildSetupPage(false);
            return;
        }
        int current = 0;
        for (int index = 0; index < assignableRoles.size(); index++) {
            if (assignableRoles.get(index).roleId().equals(selectedTargetRoleId)) {
                current = index;
                break;
            }
        }
        int next = (current + direction + assignableRoles.size()) % assignableRoles.size();
        selectTargetRole(assignableRoles.get(next));
    }

    private void scrollMembers(int direction) {
        int maximum = Math.max(0, assignableMembers.size() - 2);
        memberOffset = Math.max(0, Math.min(maximum, memberOffset + direction));
        rebuildSetupPage(false);
    }

    private void buildObjectivePage() {
        setupHost.addChild(new UiText(frame, 10, 52, 90, 10, Component.translatable("gui.guildengine.mission.create.objective_header"), GuildEngineTheme.TEXT_MUTED, 0.68f));
        setupHost.addChild(new UiButton(frame, 10, 64, 22, 20, Component.translatable("gui.guildengine.control.left"), () -> cycleObjective(-1)));
        setupHost.addChild(new UiText(frame, 38, 70, 150, 11, Component.translatable(objectiveType.translationKey()), GuildEngineTheme.GOLD_MUTED, 0.72f));
        setupHost.addChild(new UiButton(frame, 202, 64, 22, 20, Component.translatable("gui.guildengine.control.right"), () -> cycleObjective(1)));

        if (objectiveType.requiresRegistryTarget()) {
            buildRegistryTargetControls();
            if (showTargetSuggestions) {
                return;
            }
            buildAmountRow(120);
            buildCompletionRow(141);
            buildDeadlineRow(162);
            return;
        }

        setupHost.addChild(new UiText(frame, 10, 94, 214, 25,
                Component.translatable(objectiveType == MissionObjectiveType.VISIT_LOCATION
                        ? "gui.guildengine.mission.create.visit_hint"
                        : "gui.guildengine.mission.create.manual_hint"), GuildEngineTheme.TEXT_MUTED, 0.68f));
        buildCompletionRow(124);
        buildDeadlineRow(151);
    }

    private void buildRegistryTargetControls() {
        boolean entityTarget = objectiveType == MissionObjectiveType.KILL_ENTITY;
        setupHost.addChild(new UiText(frame, 10, 88, 120, 9,
                Component.translatable(entityTarget
                        ? "gui.guildengine.mission.create.entity_id"
                        : "gui.guildengine.mission.create.item_id"), GuildEngineTheme.TEXT_MUTED, 0.65f));

        int width = showTargetSuggestions ? 162 : 214;
        objectiveTargetInput = new UiTextInput(frame, 10, 98, width, 19,
                Component.translatable(entityTarget
                        ? "gui.guildengine.mission.create.entity_placeholder"
                        : "gui.guildengine.mission.create.item_placeholder"),
                objectiveTargetId, MissionManager.MAX_OBJECTIVE_TARGET_LENGTH,
                ignored -> closeTargetSuggestions(), () -> focus(Field.TARGET));
        setupHost.addChild(objectiveTargetInput);

        if (!showTargetSuggestions) {
            return;
        }

        setupHost.addChild(new UiButton(frame, 178, 98, 46, 19,
                Component.translatable("gui.guildengine.mission.create.use_typed"), this::closeTargetSuggestions));
        setupHost.addChild(new UiText(frame, 10, 122, 190, 9,
                Component.translatable("gui.guildengine.mission.create.registry_matches"), GuildEngineTheme.TEXT_MUTED, 0.64f));

        List<String> suggestions = targetSuggestions();
        if (suggestions.isEmpty()) {
            setupHost.addChild(new UiText(frame, 10, 139, 212, 12,
                    Component.translatable("gui.guildengine.mission.create.no_registry_matches"), GuildEngineTheme.TEXT_MUTED, 0.64f));
            return;
        }

        int y = 133;
        for (String suggestion : suggestions) {
            setupHost.addChild(new UiButton(frame, 10, y, 214, 15,
                    Component.literal(suggestion), () -> selectTargetSuggestion(suggestion)));
            y += 17;
        }
    }

    private void buildAmountRow(int y) {
        setupHost.addChild(new UiText(frame, 10, y + 4, 80, 9,
                Component.translatable("gui.guildengine.mission.create.amount"), GuildEngineTheme.TEXT_MUTED, 0.65f));
        setupHost.addChild(new UiButton(frame, 103, y, 28, 18,
                Component.translatable("gui.guildengine.control.decrease"), () -> adjustAmount(-1)));
        setupHost.addChild(new UiText(frame, 137, y + 5, 39, 10,
                Integer.toString(objectiveAmount), GuildEngineTheme.TEXT_PRIMARY, 0.70f));
        setupHost.addChild(new UiButton(frame, 196, y, 28, 18,
                Component.translatable("gui.guildengine.control.increase"), () -> adjustAmount(1)));
    }

    private void buildCompletionRow(int y) {
        setupHost.addChild(new UiText(frame, 10, y + 4, 90, 9,
                Component.translatable("gui.guildengine.mission.create.completion"), GuildEngineTheme.TEXT_MUTED, 0.65f));
        UiButton mode = new UiButton(frame, 103, y, 121, 18,
                Component.translatable(automaticCompletion
                        ? "gui.guildengine.mission.create.completion.auto"
                        : "gui.guildengine.mission.create.completion.review"),
                this::toggleAutomaticCompletion);
        mode.setDisabled(!objectiveType.supportsAutomaticCompletion());
        setupHost.addChild(mode);
    }

    private void buildDeadlineRow(int y) {
        setupHost.addChild(new UiText(frame, 10, y + 4, 80, 9,
                Component.translatable("gui.guildengine.mission.create.time_limit"), GuildEngineTheme.TEXT_MUTED, 0.65f));
        setupHost.addChild(new UiButton(frame, 103, y, 24, 18,
                Component.translatable("gui.guildengine.control.left"), () -> cycleDeadline(-1)));
        setupHost.addChild(new UiText(frame, 131, y + 5, 63, 9,
                Component.translatable(DEADLINE_LABEL_KEYS[deadlineIndex]), GuildEngineTheme.TEXT_PRIMARY, 0.62f));
        setupHost.addChild(new UiButton(frame, 200, y, 24, 18,
                Component.translatable("gui.guildengine.control.right"), () -> cycleDeadline(1)));
    }

    private void buildRewardPage() {
        setupHost.addChild(new UiText(frame, 10, 53, 100, 9,
                Component.translatable("gui.guildengine.mission.create.reward_source"), GuildEngineTheme.TEXT_MUTED, 0.65f));
        setupHost.addChild(new UiButton(frame, 10, 64, 22, 19,
                Component.translatable("gui.guildengine.control.left"), () -> cycleRewardSource(-1)));
        setupHost.addChild(new UiText(frame, 38, 70, 145, 10,
                Component.translatable(rewardSourceTranslationKey()), GuildEngineTheme.GOLD_MUTED, 0.68f));
        setupHost.addChild(new UiButton(frame, 202, 64, 22, 19,
                Component.translatable("gui.guildengine.control.right"), () -> cycleRewardSource(1)));

        if (MissionManager.REWARD_SOURCE_NONE.equals(itemRewardSource)) {
            setupHost.addChild(new UiText(frame, 10, 96, 214, 38,
                    Component.translatable("gui.guildengine.mission.create.reward_text_only_hint"), GuildEngineTheme.TEXT_MUTED, 0.68f));
            return;
        }

        List<OrganizationDashboardPayload.TreasuryStackView> stacks = rewardSourceStacks();
        setupHost.addChild(new UiText(frame, 10, 90, 200, 10,
                Component.translatable("gui.guildengine.mission.create.select_reward_stack"), GuildEngineTheme.TEXT_MUTED, 0.65f));
        if (stacks.isEmpty()) {
            setupHost.addChild(new UiText(frame, 10, 106, 214, 25,
                    Component.translatable("gui.guildengine.mission.create.no_reward_items"), GuildEngineTheme.TEXT_MUTED, 0.68f));
            return;
        }

        int end = Math.min(stacks.size(), rewardStackOffset + 2);
        int y = 103;
        for (int index = rewardStackOffset; index < end; index++) {
            OrganizationDashboardPayload.TreasuryStackView stack = stacks.get(index);
            boolean selected = stack.slot() == itemRewardSlot;
            setupHost.addChild(new UiButton(frame, 10, y, 175, 18,
                    Component.translatable(selected
                            ? "gui.guildengine.mission.create.reward_item_selected"
                            : "gui.guildengine.mission.create.reward_item", shorten(stack.displayName(), 19), stack.count()),
                    () -> selectRewardStack(stack)));
            y += 21;
        }
        setupHost.addChild(new UiButton(frame, 191, 103, 33, 18,
                Component.translatable("gui.guildengine.control.up"), () -> scrollRewardStacks(-1)));
        setupHost.addChild(new UiButton(frame, 191, 124, 33, 18,
                Component.translatable("gui.guildengine.control.down"), () -> scrollRewardStacks(1)));

        setupHost.addChild(new UiText(frame, 10, 151, 75, 9,
                Component.translatable("gui.guildengine.mission.create.reward_amount"), GuildEngineTheme.TEXT_MUTED, 0.65f));
        setupHost.addChild(new UiButton(frame, 103, 146, 28, 18,
                Component.translatable("gui.guildengine.control.decrease"), () -> adjustRewardAmount(-1)));
        setupHost.addChild(new UiText(frame, 139, 151, 40, 10,
                Integer.toString(itemRewardAmount), GuildEngineTheme.TEXT_PRIMARY, 0.70f));
        setupHost.addChild(new UiButton(frame, 196, 146, 28, 18,
                Component.translatable("gui.guildengine.control.increase"), () -> adjustRewardAmount(1)));
        setupHost.addChild(new UiText(frame, 10, 168, 214, 12,
                Component.translatable("gui.guildengine.mission.create.reward_escrow_hint"), GuildEngineTheme.TEXT_MUTED, 0.60f));
    }

    private void cycleRewardSource(int direction) {
        String[] available = mayFundFromTreasury
                ? new String[]{MissionManager.REWARD_SOURCE_NONE, MissionManager.REWARD_SOURCE_INVENTORY, MissionManager.REWARD_SOURCE_TREASURY}
                : new String[]{MissionManager.REWARD_SOURCE_NONE, MissionManager.REWARD_SOURCE_INVENTORY};
        int current = 0;
        for (int index = 0; index < available.length; index++) {
            if (available[index].equals(itemRewardSource)) {
                current = index;
                break;
            }
        }
        itemRewardSource = available[(current + direction + available.length) % available.length];
        itemRewardSlot = -1;
        itemRewardAmount = 1;
        rewardStackOffset = 0;
        rebuildSetupPage(false);
    }

    private String rewardSourceTranslationKey() {
        return switch (itemRewardSource) {
            case MissionManager.REWARD_SOURCE_INVENTORY -> "gui.guildengine.mission.create.reward_source.inventory";
            case MissionManager.REWARD_SOURCE_TREASURY -> "gui.guildengine.mission.create.reward_source.treasury";
            default -> "gui.guildengine.mission.create.reward_source.text";
        };
    }

    private List<OrganizationDashboardPayload.TreasuryStackView> rewardSourceStacks() {
        return MissionManager.REWARD_SOURCE_TREASURY.equals(itemRewardSource) ? rewardTreasuryStacks : rewardInventoryStacks;
    }

    private void selectRewardStack(OrganizationDashboardPayload.TreasuryStackView stack) {
        itemRewardSlot = stack.slot();
        itemRewardAmount = Math.min(itemRewardAmount, stack.count());
        if (itemRewardAmount <= 0) itemRewardAmount = 1;
        rebuildSetupPage(false);
    }

    private void scrollRewardStacks(int direction) {
        int maximum = Math.max(0, rewardSourceStacks().size() - 2);
        rewardStackOffset = Math.max(0, Math.min(maximum, rewardStackOffset + direction));
        rebuildSetupPage(false);
    }

    private void adjustRewardAmount(int adjustment) {
        int maximum = rewardSourceStacks().stream()
                .filter(stack -> stack.slot() == itemRewardSlot)
                .mapToInt(OrganizationDashboardPayload.TreasuryStackView::count)
                .findFirst().orElse(1);
        itemRewardAmount = Math.max(1, Math.min(maximum, itemRewardAmount + adjustment));
        rebuildSetupPage(false);
    }

    private static String shorten(String value, int maximumLength) {
        return value.length() <= maximumLength ? value : value.substring(0, maximumLength - 2) + "..";
    }

    private static String localizedRoleName(String roleName) {
        return OrganizationRoleText.component(roleName, "gui.guildengine.role.member").getString();
    }

    private List<String> targetSuggestions() {
        String query = objectiveTargetId.strip().toLowerCase(Locale.ROOT);
        return (objectiveType == MissionObjectiveType.KILL_ENTITY
                ? BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                : BuiltInRegistries.ITEM.keySet().stream())
                .map(Object::toString)
                .filter(id -> query.isBlank() || id.contains(query))
                .sorted(Comparator.comparing((String id) -> !id.startsWith(query)).thenComparing(id -> id))
                .limit(3)
                .toList();
    }

    private void setOpenToMembers(boolean open) {
        openToMembers = open;
        if (open) {
            selectedAssigneeId = "";
            selectedAssigneeName = "";
        } else {
            targetRoleOnly = false;
        }
        rebuildSetupPage(false);
    }

    private void toggleMultipleAcceptances() {
        allowMultipleAcceptances = !allowMultipleAcceptances;
        rebuildSetupPage(false);
    }

    private void selectAssignee(OrganizationDashboardPayload.MemberView member) {
        selectedAssigneeId = member.playerId();
        selectedAssigneeName = member.name();
        rebuildSetupPage(false);
    }

    private void cycleObjective(int direction) {
        storeTargetInput();
        showTargetSuggestions = false;
        MissionObjectiveType[] types = MissionObjectiveType.values();
        int index = (objectiveType.ordinal() + direction + types.length) % types.length;
        objectiveType = types[index];
        if (objectiveType.usesItemTarget() && objectiveTargetId.equals("minecraft:zombie")) {
            objectiveTargetId = "minecraft:iron_ingot";
        } else if (objectiveType == MissionObjectiveType.KILL_ENTITY && objectiveTargetId.equals("minecraft:iron_ingot")) {
            objectiveTargetId = "minecraft:zombie";
        }
        if (!objectiveType.supportsAutomaticCompletion()) {
            automaticCompletion = false;
        }
        rebuildSetupPage(false);
    }

    private void cycleDeadline(int direction) {
        deadlineIndex = (deadlineIndex + direction + DEADLINE_MINUTES.length) % DEADLINE_MINUTES.length;
        rebuildSetupPage(false);
    }

    private void adjustAmount(int amount) {
        objectiveAmount = Math.max(1, Math.min(999, objectiveAmount + amount));
        rebuildSetupPage(false);
    }

    private void toggleAutomaticCompletion() {
        if (!objectiveType.supportsAutomaticCompletion()) {
            automaticCompletion = false;
            return;
        }
        automaticCompletion = !automaticCompletion;
        rebuildSetupPage(false);
    }

    private void selectTargetSuggestion(String suggestion) {
        objectiveTargetId = suggestion;
        showTargetSuggestions = false;
        activeInput = titleInput;
        titleInput.setSelected(true);
        rebuildSetupPage(false);
    }

    private void closeTargetSuggestions() {
        storeTargetInput();
        showTargetSuggestions = false;
        activeInput = titleInput;
        titleInput.setSelected(true);
        rebuildSetupPage(false);
    }

    private void storeTargetInput() {
        if (objectiveTargetInput != null) {
            objectiveTargetId = objectiveTargetInput.value().strip();
        }
    }

    private void focus(Field field) {
        if (titleInput != null) titleInput.setSelected(field == Field.TITLE);
        if (descriptionInput != null) descriptionInput.setSelected(field == Field.DESCRIPTION);
        if (rewardInput != null) rewardInput.setSelected(field == Field.REWARD);
        if (objectiveTargetInput != null) objectiveTargetInput.setSelected(field == Field.TARGET);

        if (field == Field.TARGET) {
            activeInput = objectiveTargetInput;
            if (!showTargetSuggestions) {
                storeTargetInput();
                showTargetSuggestions = true;
                rebuildSetupPage(true);
            }
            return;
        }

        if (showTargetSuggestions) {
            showTargetSuggestions = false;
            rebuildSetupPage(false);
        }
        activeInput = switch (field) {
            case TITLE -> titleInput;
            case DESCRIPTION -> descriptionInput;
            case REWARD -> rewardInput;
            case TARGET -> objectiveTargetInput;
        };
    }

    private void submit() {
        if (titleInput == null) return;
        storeTargetInput();
        String title = titleInput.value().strip();
        String description = descriptionInput.value().strip();
        String reward = rewardInput.value().strip();
        if (title.length() < MissionManager.MIN_TITLE_LENGTH) {
            showError("gui.guildengine.mission.create.error.title");
            return;
        }
        if (!openToMembers && selectedAssigneeId.isBlank()) {
            showError("gui.guildengine.mission.create.error.assignee");
            return;
        }
        if (openToMembers && targetRoleOnly && selectedTargetRoleId.isBlank()) {
            showError("gui.guildengine.mission.create.error.role");
            return;
        }
        if (objectiveType.requiresRegistryTarget() && objectiveTargetId.isBlank()) {
            showError("gui.guildengine.mission.create.error.target");
            return;
        }
        if (!MissionManager.REWARD_SOURCE_NONE.equals(itemRewardSource) && itemRewardSlot < 0) {
            showError("gui.guildengine.mission.create.error.reward_item");
            return;
        }

        validationText.setText(Component.translatable(openToMembers ? "gui.guildengine.mission.create.posting" : "gui.guildengine.mission.create.assigning"));
        validationText.setTextColor(GuildEngineTheme.JADE);
        int deadlineMinutes = DEADLINE_MINUTES[deadlineIndex];
        String targetRoleId = openToMembers && targetRoleOnly ? selectedTargetRoleId : "";
        MissionActionPayload payload = openToMembers
                ? allowMultipleAcceptances
                        ? MissionActionPayload.createCompetitive(title, description, reward, objectiveType, objectiveTargetId,
                                objectiveAmount, deadlineMinutes, automaticCompletion, itemRewardSource, itemRewardSlot, itemRewardAmount, targetRoleId)
                        : MissionActionPayload.createOpen(title, description, reward, objectiveType, objectiveTargetId,
                                objectiveAmount, deadlineMinutes, automaticCompletion, itemRewardSource, itemRewardSlot, itemRewardAmount, targetRoleId)
                : MissionActionPayload.createDirect(selectedAssigneeId, title, description, reward, objectiveType,
                        objectiveTargetId, objectiveAmount, deadlineMinutes, automaticCompletion, itemRewardSource, itemRewardSlot, itemRewardAmount);
        ClientPacketDistributor.sendToServer(payload);
    }

    private void showError(String translationKey) {
        validationText.setText(Component.translatable(translationKey));
        validationText.setTextColor(GuildEngineTheme.DANGER);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        boolean editingTarget = activeInput != null && activeInput == objectiveTargetInput;
        boolean handled = activeInput != null && activeInput.charTyped(event);
        if (handled && editingTarget) {
            storeTargetInput();
            showTargetSuggestions = true;
            rebuildSetupPage(true);
        }
        return handled;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean editingTarget = activeInput != null && activeInput == objectiveTargetInput;
        boolean handled = activeInput != null && activeInput.keyPressed(event);
        if (handled && editingTarget && event.key() == GLFW.GLFW_KEY_BACKSPACE) {
            storeTargetInput();
            showTargetSuggestions = true;
            rebuildSetupPage(true);
        } else if (handled && editingTarget && event.key() == GLFW.GLFW_KEY_ESCAPE) {
            closeTargetSuggestions();
        }
        return handled;
    }

    private static List<OrganizationDashboardPayload.RoleView> createAssignableRoles(OrganizationDashboardPayload payload) {
        int viewerAuthority = payload.roles().stream()
                .filter(role -> role.roleId().equals(payload.viewerRoleId()))
                .mapToInt(OrganizationDashboardPayload.RoleView::authorityScore)
                .findFirst()
                .orElse(-1);
        return payload.roles().stream()
                .filter(role -> !Organization.OWNER_ROLE_ID.equals(role.roleId()))
                .filter(role -> role.authorityScore() < viewerAuthority)
                .toList();
    }

    private enum Page { ASSIGNMENT, OBJECTIVE, REWARD }
    private enum Field { TITLE, DESCRIPTION, REWARD, TARGET }
}
