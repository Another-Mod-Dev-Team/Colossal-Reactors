package net.unfamily.colossal_reactors.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.util.Util;
import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.unfamily.colossal_reactors.ColossalReactors;
import net.unfamily.colossal_reactors.menu.TurbineBuilderMenu;
import net.unfamily.colossal_reactors.turbine.ElecCoilLoader;
import net.unfamily.colossal_reactors.network.TurbineBuilderBuildPayload;
import net.unfamily.colossal_reactors.compat.jei.ghost.IColossalGhostTarget;
import net.unfamily.colossal_reactors.network.BuilderMarkFilterSetPayload;
import net.unfamily.colossal_reactors.network.TurbineBuilderMarkInputPayload;
import net.minecraft.client.renderer.Rect2i;
import net.unfamily.colossal_reactors.network.TurbineBuilderCoilPayload;
import net.unfamily.colossal_reactors.network.TurbineBuilderOptionPayload;
import net.unfamily.colossal_reactors.network.TurbineBuilderSimSettingsPayload;
import net.unfamily.colossal_reactors.network.TurbineBuilderSizePayload;
import net.unfamily.colossal_reactors.network.TurbineBuilderWebsiteDesignPayload;
import net.unfamily.colossal_reactors.builder.web.BuilderWebsiteDesigns;
import net.unfamily.colossal_reactors.network.FluidTankDumpPayload;
import net.unfamily.colossal_reactors.client.BuilderBuildLockClient;
import net.unfamily.colossal_reactors.client.BuilderPreviewTracker;
import net.unfamily.colossal_reactors.network.BuilderPreviewTogglePayload;
import net.unfamily.colossal_reactors.network.TurbinePreviewPayload;
import net.unfamily.colossal_reactors.turbine.TurbineBuildMaterialCounter;
import net.unfamily.colossal_reactors.turbine.TurbinePlacementAxis;
import net.unfamily.colossal_reactors.turbine.TurbineGenerationDefinition;
import net.unfamily.colossal_reactors.turbine.TurbineGenerationLoader;
import net.unfamily.colossal_reactors.turbine.TurbineRodPatternLogic;
import net.unfamily.colossal_reactors.turbine.TurbineSimulation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Turbine Builder GUI. Background turbine_builder.png 250x250; simulation uses turbine_controller.png 230x240.
 * Like Deep Drawer Extractor: Simulation is a view mode (isSimulationView) on the same screen, not a separate Screen.
 */
public class TurbineBuilderScreen extends AbstractContainerScreen<TurbineBuilderMenu>
        implements IColossalGhostTarget {

    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(
            ColossalReactors.MODID, "textures/gui/turbine_builder.png");
    private static final int BUILDER_GUI_WIDTH = 250;
    private static final int GUI_WIDTH = BUILDER_GUI_WIDTH;
    private static final int BUILDER_GUI_HEIGHT = 250;
    private static final int REACTOR_GUI_HEIGHT = ReactorControllerGui.HEIGHT;
    private static final String WEBSITE_URL =
            "https://moddecoded.com/tools/colossal-reactors/turbine-calculator/";

    /** Close button (X): top right */
    private static final int CLOSE_BUTTON_Y = 5;
    private static final int CLOSE_BUTTON_SIZE = 12;
    private static final int CLOSE_BUTTON_X = GUI_WIDTH - CLOSE_BUTTON_SIZE - 5;

    /**
     * Tank at (12, 26), same dimensions as Resource Port: 12x54 fill with 1px inset
     */
    private static final int FLUID_BAR_X = 12;
    private static final int FLUID_BAR_Y = 28;
    private static final int FLUID_FILL_WIDTH = 12;
    private static final int FLUID_FILL_HEIGHT = 54;
    private static final int FLUID_FILL_INSET = 1;

    /** Dump (D): same size as build arrows; centered under the fluid tank. */
    private static final int DUMP_BUTTON_W = 14;
    private static final int DUMP_BUTTON_H = 12;
    private static final int DUMP_BUTTON_GAP_BELOW = 3;
    private static final int TANK_OUTER_W = FLUID_FILL_WIDTH + 2 * FLUID_FILL_INSET;
    private static final int TANK_OUTER_H = FLUID_FILL_HEIGHT + 2 * FLUID_FILL_INSET;
    private static final int FLUID_DUMP_X = FLUID_BAR_X + (TANK_OUTER_W - DUMP_BUTTON_W) / 2;
    private static final int FLUID_DUMP_Y = FLUID_BAR_Y + TANK_OUTER_H + DUMP_BUTTON_GAP_BELOW;

    /**
     * Size above buttons (centered). Buffer/inventory: left 35, right 35+9*18=197.
     */
    private static final int SIZE_LABEL_Y = 18;
    /**
     * Area buttons: ^ on row1; < V > on row2. Arrow block aligned with inventory left edge (35).
     */
    private static final int BUTTON_W = 14;
    private static final int BUTTON_H = 12;
    private static final int ROW1_Y = 28;
    private static final int ROW2_Y = 42;
    private static final int GAP = 3;
    private static final int INVENTORY_LEFT_X = 45;
    private static final int ARROW_GROUP_WIDTH = 3 * BUTTON_W + 2 * GAP;  // 48
    /**
     * Arrow block left edge = inventory left edge (35).
     */
    /** Arrow / Center / Preview sit just right of the tank (inventory stays at {@link #INVENTORY_LEFT_X}). */
    private static final int GROUP_LEFT_X = FLUID_BAR_X + TANK_OUTER_W + GAP;
    private static final int BUTTON_UP_X = GROUP_LEFT_X + ARROW_GROUP_WIDTH / 2 - BUTTON_W / 2;
    private static final int BUTTON_OFFSET_L_X = BUTTON_UP_X - BUTTON_W - GAP;
    private static final int BUTTON_OFFSET_R_X = BUTTON_UP_X + BUTTON_W + GAP;
    private static final int BUTTON_LEFT_X = GROUP_LEFT_X;
    private static final int BUTTON_DOWN_X = GROUP_LEFT_X + BUTTON_W + GAP;
    private static final int BUTTON_RIGHT_X = GROUP_LEFT_X + 2 * (BUTTON_W + GAP);
    private static final int CENTER_BUTTON_Y = ROW2_Y + BUTTON_H + GAP;
    private static final int CENTER_BUTTON_W = ARROW_GROUP_WIDTH;
    private static final int CENTER_BUTTON_X = GROUP_LEFT_X;
    /** Must match {@link net.unfamily.colossal_reactors.menu.TurbineBuilderMenu} buffer Y. */
    private static final int BUFFER_INV_Y = 102;
    /** Mark Input + right row 1 sit above the buffer with a clear gap. */
    private static final int MARK_INPUT_BUTTON_Y = BUFFER_INV_Y - BUTTON_H - GAP;
    /**
     * Warnings sit beside Center (same row), not under it.
     */
    private static final int STATUS_MESSAGE_X = CENTER_BUTTON_X + CENTER_BUTTON_W + GAP;
    private static final int STATUS_MESSAGE_Y = CENTER_BUTTON_Y;

    /**
     * 6 buttons: 3 cols x 2 rows
     * (Pattern, Placement, Coil, OpenTop, Simulation, Build/Stop).
     * Coil is last of row 0 (editable on Website; rewrites mdct1).
     * On Website, Placement (index 1) is hidden — Open Link occupies that slot;
     * Placement moves to the ←/−/→ row (those size arrows are unused for seeds).
     */
    private static final int RIGHT_EDGE_INSET = 12;
    /** Sit immediately after the arrow cluster (same gap as on 230), then fill to the right inset. */
    private static final int RIGHT_BLOCK_X = GROUP_LEFT_X + ARROW_GROUP_WIDTH + GAP;
    private static final int RIGHT_BUTTON_W =
            (GUI_WIDTH - RIGHT_EDGE_INSET - RIGHT_BLOCK_X - 2 * GAP) / 3; // 45 on 250-wide
    private static final int RIGHT_BUTTON_H = BUTTON_H;
    private static final int RIGHT_COL0_X = RIGHT_BLOCK_X;
    private static final int RIGHT_COL1_X = RIGHT_BLOCK_X + RIGHT_BUTTON_W + GAP;
    private static final int RIGHT_COL2_X = RIGHT_BLOCK_X + 2 * (RIGHT_BUTTON_W + GAP);
    private static final int RIGHT_ROW0_Y = ROW1_Y;
    private static final int RIGHT_ROW1_Y = MARK_INPUT_BUTTON_Y;
    /** Preview under Center, same width as Center. */
    private static final int PREVIEW_BUTTON_Y = CENTER_BUTTON_Y + BUTTON_H + GAP;
    private static final int PREVIEW_BUTTON_W = CENTER_BUTTON_W;
    private static final int PREVIEW_BUTTON_X = CENTER_BUTTON_X;
    /** Over Placement (col1) so Coil can stay last of row 0 on Website. */
    private static final int OPEN_LINK_BUTTON_X = RIGHT_COL1_X;
    private static final int OPEN_LINK_BUTTON_Y = RIGHT_ROW0_Y;
    /**
     * Efficient / Website EditBox: 2 right-button widths after ←/−/→;
     * rod-column coil material beside it; coil layers beside Preview.
     */
    private static final int DESIGN_EDIT_X = RIGHT_COL0_X;
    private static final int DESIGN_EDIT_Y = ROW2_Y;
    private static final int DESIGN_EDIT_W = 2 * RIGHT_BUTTON_W + GAP;
    private static final int DESIGN_EDIT_H = BUTTON_H;
    private static final int COIL_LAYERS_BUTTON_X = PREVIEW_BUTTON_X + PREVIEW_BUTTON_W + GAP;
    private static final int COIL_LAYERS_BUTTON_Y = PREVIEW_BUTTON_Y;
    private static final int COIL_LAYERS_BUTTON_W = 2 * RIGHT_BUTTON_W + GAP;
    private static final int ROD_COIL_BUTTON_X = RIGHT_COL2_X;
    private static final int ROD_COIL_BUTTON_Y = DESIGN_EDIT_Y;
    private static final int BUILD_BUTTON_COL_X = RIGHT_COL2_X;

    private int buildPercentTextX(Component percentText) {
        return BUILD_BUTTON_COL_X + (RIGHT_BUTTON_W - font.width(percentText)) / 2;
    }

    private static int buildPercentTextY(int lineHeight) {
        return RIGHT_ROW1_Y - lineHeight - GAP;
    }

    private static int buildInvalidBlocksTextY(int lineHeight) {
        return STATUS_MESSAGE_Y + (BUTTON_H - lineHeight) / 2;
    }

    /** Simulation view panel (same layout as reactor controller). */
    private static final int SIM_PANEL_X = 16;
    private static final int SIM_PANEL_Y = GuiPanelScrollbar.TEXT_TOP;
    private static final int SIM_LINE_HEIGHT = 12;
    private static final int SIM_TEXT_COLOR = 0xFFFFFF;

    /**
     * Simulation inherits {@link ReactorControllerGui} geometry (230×240), not builder 250.
     * Steam button / title / close X must use controller width.
     */
    private static final int SIM_GUI_WIDTH = ReactorControllerGui.WIDTH;
    private static final int SIM_CLOSE_BUTTON_X = ReactorControllerGui.closeButtonX(SIM_GUI_WIDTH);
    private static final int SIM_BUTTONS_HORIZONTAL_INSET = 12;
    private static final int STEAM_BUTTON_W = SIM_GUI_WIDTH - SIM_BUTTONS_HORIZONTAL_INSET * 2;
    private static final int STEAM_BUTTON_H = 20;
    private static final int COOLANT_BUTTON_BOTTOM_INSET = 13;

    private enum ViewMode { BUILDER, SIMULATION, WEBSITE_LINK }

    private ViewMode viewMode = ViewMode.BUILDER;

    private static final String TOOLTIP_LEFT_CLICK = "gui.colossal_reactors.turbine_builder.tooltip.left_click";
    private static final String TOOLTIP_RIGHT_CLICK = "gui.colossal_reactors.turbine_builder.tooltip.right_click";
    private static final String TOOLTIP_SHIFT_10 = "gui.colossal_reactors.turbine_builder.tooltip.shift_10";
    private static final String TOOLTIP_ALT_CTRL_5 = "gui.colossal_reactors.turbine_builder.tooltip.alt_ctrl_5";

    private static Tooltip tooltipWithValue(String valueKey, int value) {
        Component full = Component.translatable(valueKey, value)
                .append(Component.literal("\n"))
                .append(Component.translatable(TOOLTIP_LEFT_CLICK))
                .append(Component.literal("\n"))
                .append(Component.translatable(TOOLTIP_RIGHT_CLICK))
                .append(Component.literal("\n"))
                .append(Component.translatable(TOOLTIP_SHIFT_10))
                .append(Component.literal("\n"))
                .append(Component.translatable(TOOLTIP_ALT_CTRL_5));
        return Tooltip.create(full);
    }

    private Button closeButton;
    private Button buttonUp;
    private Button buttonOffsetLeft;
    private Button buttonOffsetRight;
    private Button buttonCenter;
    /** Website only: placement axis where ←/−/→ sit in classic mode. */
    private Button buttonWebsitePlacement;
    private Button buttonLeft;
    private Button buttonRight;
    private Button buttonDown;
    private Button buttonPreview;
    private Button buttonOpenLink;
    private EditBox designEditBox;
    /** Suppress C2S while {@link #syncDesignEditBoxFromBlockEntity()} rewrites the seed after coil cycles. */
    private boolean suppressDesignEditCallback;
    /** Flow / HyperFlow: Efficient↔Productive; other modes: empty disabled placeholder. */
    private Button buttonBladeVariant;
    private Button linkOpenButton;
    private Button linkCopyButton;
    private Button linkBackButton;
    private Component websiteStatusMessage = Component.empty();
    private int lastMarkClickSlotIndex = -1;
    private long lastMarkClickTime;
    private boolean previewButtonShowsHide;
    private int lastPreviewSettingsHash;
    private Button buttonMarkInput;
    private Button buttonDumpFluid;
    /** Right block: 0=Pattern, 1=Placement, 2=Coil, 3=OpenTop, 4=Simulation, 5=Build/Stop. */
    private static final int RIGHT_BUTTON_COUNT = 6;
    private final Button[] rightBlockButtons = new Button[RIGHT_BUTTON_COUNT];
    /** Coil zone layer count (below placement-axis column). */
    private Button coilLayersButton;
    /** Coil material for rod-column cells (above rods). */
    private Button rodCoilButton;
    /** Shown only in simulation view: cycles turbine steam generation recipe. */
    private Button steamGenerationButton;
    private final GuiPanelScrollbar simulationScrollbar = new GuiPanelScrollbar();

    public TurbineBuilderScreen(TurbineBuilderMenu menu, Inventory playerInventory, Component title) {
        // Builder texture 250x250; simulation still blits the 240-tall controller background at the top.
        super(menu, playerInventory, title, GUI_WIDTH, BUILDER_GUI_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        closeButton = Button.builder(Component.literal("\u2715"), b -> onCloseButtonClicked())
                .bounds(leftPos + CLOSE_BUTTON_X, topPos + CLOSE_BUTTON_Y, CLOSE_BUTTON_SIZE, CLOSE_BUTTON_SIZE)
                .build();
        addRenderableWidget(closeButton);
        buttonDumpFluid = Button.builder(Component.literal("D"), b -> onFluidDumpPressed())
                .bounds(leftPos + FLUID_DUMP_X, topPos + FLUID_DUMP_Y, DUMP_BUTTON_W, DUMP_BUTTON_H)
                .build();
        buttonDumpFluid.setTooltip(Tooltip.create(Component.translatable("gui.colossal_reactors.fluid_dump.tooltip")));
        addRenderableWidget(buttonDumpFluid);
        buttonUp = Button.builder(Component.literal("\u2191"), b -> sendSize(0, true))  // ↑
                .bounds(leftPos + BUTTON_UP_X, topPos + ROW1_Y, BUTTON_W, BUTTON_H)
                .build();
        buttonOffsetLeft = Button.builder(Component.literal("\u00AB"), b -> sendSize(4, true))
                .bounds(leftPos + BUTTON_OFFSET_L_X, topPos + ROW1_Y, BUTTON_W, BUTTON_H)
                .build();
        buttonOffsetRight = Button.builder(Component.literal("\u00BB"), b -> sendSize(5, true))
                .bounds(leftPos + BUTTON_OFFSET_R_X, topPos + ROW1_Y, BUTTON_W, BUTTON_H)
                .build();
        buttonLeft = Button.builder(Component.literal("\u2190"), b -> sendSize(1, true))  // ← changes first value (L = sizeRight)
                .bounds(leftPos + BUTTON_LEFT_X, topPos + ROW2_Y, BUTTON_W, BUTTON_H)
                .build();
        buttonDown = Button.builder(Component.literal("-"), b -> sendSize(3, true))  // Z/depth
                .bounds(leftPos + BUTTON_DOWN_X, topPos + ROW2_Y, BUTTON_W, BUTTON_H)
                .build();
        buttonRight = Button.builder(Component.literal("\u2192"), b -> sendSize(2, true))  // → changes second value (R = sizeLeft)
                .bounds(leftPos + BUTTON_RIGHT_X, topPos + ROW2_Y, BUTTON_W, BUTTON_H)
                .build();
        buttonWebsitePlacement = Button.builder(getPlacementAxisShortLabel(), b -> cyclePlacementAxis(true))
                .bounds(leftPos + GROUP_LEFT_X, topPos + ROW2_Y, ARROW_GROUP_WIDTH, BUTTON_H)
                .build();
        addRenderableWidget(buttonUp);
        addRenderableWidget(buttonOffsetLeft);
        addRenderableWidget(buttonOffsetRight);
        addRenderableWidget(buttonLeft);
        addRenderableWidget(buttonDown);
        addRenderableWidget(buttonRight);
        addRenderableWidget(buttonWebsitePlacement);

        buttonCenter = Button.builder(Component.translatable("gui.colossal_reactors.builder.center"), b -> sendSize(6, true))
                .bounds(leftPos + CENTER_BUTTON_X, topPos + CENTER_BUTTON_Y, CENTER_BUTTON_W, BUTTON_H)
                .build();
        addRenderableWidget(buttonCenter);

        buttonPreview = Button.builder(Component.translatable("gui.colossal_reactors.turbine_builder.preview"), b -> togglePreview())
                .bounds(leftPos + PREVIEW_BUTTON_X, topPos + PREVIEW_BUTTON_Y, PREVIEW_BUTTON_W, BUTTON_H)
                .build();
        buttonPreview.setTooltip(Tooltip.create(
                Component.translatable("gui.colossal_reactors.turbine_builder.preview.tooltip.line1")
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.preview.tooltip.line2"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.preview.tooltip.line3"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.preview.tooltip.line4"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.preview.tooltip.line5"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.preview.tooltip.line6"))));
        addRenderableWidget(buttonPreview);

        buttonOpenLink = Button.builder(Component.translatable("gui.colossal_reactors.builder.open_link"), b -> switchToWebsiteLinkView())
                .bounds(leftPos + OPEN_LINK_BUTTON_X, topPos + OPEN_LINK_BUTTON_Y, RIGHT_BUTTON_W, BUTTON_H)
                .build();
        addRenderableWidget(buttonOpenLink);

        designEditBox = new EditBox(font, leftPos + DESIGN_EDIT_X, topPos + DESIGN_EDIT_Y, DESIGN_EDIT_W, DESIGN_EDIT_H,
                Component.translatable("gui.colossal_reactors.builder.website_design"));
        designEditBox.setMaxLength(Integer.MAX_VALUE);
        designEditBox.setTooltip(Tooltip.create(Component.translatable("gui.colossal_reactors.builder.website_design.tooltip")));
        designEditBox.setResponder(this::onDesignEdited);
        if (menu.getBlockEntity() != null) {
            String code = menu.getBlockEntity().getWebsiteDesign();
            if (code != null && !code.isEmpty()) {
                designEditBox.setValue(code);
            }
        }
        addRenderableWidget(designEditBox);

        buttonBladeVariant = Button.builder(Component.empty(), b -> cycleBladeVariant(true))
                .bounds(leftPos + DESIGN_EDIT_X, topPos + DESIGN_EDIT_Y, DESIGN_EDIT_W, DESIGN_EDIT_H)
                .build();
        addRenderableWidget(buttonBladeVariant);

        int linkBtnY = BuilderWebsiteLinkGui.buttonY(topPos);
        int linkBtnW = BuilderWebsiteLinkGui.buttonWidth();
        linkOpenButton = Button.builder(Component.translatable("gui.colossal_reactors.builder.open_link"),
                        b -> Util.getPlatform().openUri(WEBSITE_URL))
                .bounds(BuilderWebsiteLinkGui.buttonX(leftPos, 0), linkBtnY, linkBtnW, BuilderWebsiteLinkGui.BUTTON_H).build();
        linkCopyButton = Button.builder(Component.translatable("gui.colossal_reactors.builder.copy_link"),
                        b -> {
                            if (minecraft != null) {
                                minecraft.keyboardHandler.setClipboard(WEBSITE_URL);
                            }
                        })
                .bounds(BuilderWebsiteLinkGui.buttonX(leftPos, 1), linkBtnY, linkBtnW, BuilderWebsiteLinkGui.BUTTON_H).build();
        linkBackButton = Button.builder(Component.translatable("gui.colossal_reactors.builder.back"),
                        b -> switchToBuilderView())
                .bounds(BuilderWebsiteLinkGui.buttonX(leftPos, 2), linkBtnY, linkBtnW, BuilderWebsiteLinkGui.BUTTON_H).build();
        addRenderableWidget(linkOpenButton);
        addRenderableWidget(linkCopyButton);
        addRenderableWidget(linkBackButton);

        buttonMarkInput = Button.builder(Component.translatable("gui.colossal_reactors.turbine_builder.mark_input"), b -> onMarkInputPressed())
                .bounds(leftPos + CENTER_BUTTON_X, topPos + MARK_INPUT_BUTTON_Y, CENTER_BUTTON_W, BUTTON_H)
                .build();
        buttonMarkInput.setTooltip(Tooltip.create(
                Component.translatable("gui.colossal_reactors.turbine_builder.mark_input.tooltip.line1")
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.mark_input.tooltip.line2"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.mark_input.tooltip.line3"))));
        addRenderableWidget(buttonMarkInput);

        int[] rowY = {RIGHT_ROW0_Y, RIGHT_ROW1_Y};
        int[] colX = {RIGHT_COL0_X, RIGHT_COL1_X, RIGHT_COL2_X};
        for (int i = 0; i < RIGHT_BUTTON_COUNT; i++) {
            int row = i / 3;
            int col = i % 3;
            Component label = getRightButtonLabel(i);
            final int buttonIndex = i;
            rightBlockButtons[i] = Button.builder(label, b -> onRightBlockClick(buttonIndex))
                    .bounds(leftPos + colX[col], topPos + rowY[row], RIGHT_BUTTON_W, RIGHT_BUTTON_H)
                    .build();
            addRenderableWidget(rightBlockButtons[i]);
        }
        coilLayersButton = Button.builder(getCoilLayersButtonLabel(), b -> onCoilLayersClick(true))
                .bounds(leftPos + COIL_LAYERS_BUTTON_X, topPos + COIL_LAYERS_BUTTON_Y, COIL_LAYERS_BUTTON_W, RIGHT_BUTTON_H)
                .build();
        addRenderableWidget(coilLayersButton);
        rodCoilButton = Button.builder(getRodCoilButtonLabel(), b -> onRodCoilClick(true))
                .bounds(leftPos + ROD_COIL_BUTTON_X, topPos + ROD_COIL_BUTTON_Y, RIGHT_BUTTON_W, RIGHT_BUTTON_H)
                .build();
        addRenderableWidget(rodCoilButton);
        int steamY = topPos + REACTOR_GUI_HEIGHT - STEAM_BUTTON_H - COOLANT_BUTTON_BOTTOM_INSET;
        int steamX = leftPos + SIM_BUTTONS_HORIZONTAL_INSET;
        steamGenerationButton = Button.builder(Component.translatable("gui.colossal_reactors.turbine_builder.simulation.steam_default"), b -> cycleSimulationGeneration(true))
                .bounds(steamX, steamY, STEAM_BUTTON_W, STEAM_BUTTON_H)
                .build();
        addRenderableWidget(steamGenerationButton);
        simulationScrollbar.createButtons(leftPos, topPos, this::addRenderableWidget, () -> {});
        updateWidgetVisibility();
        previewButtonShowsHide = BuilderPreviewTracker.isPreviewActive(menu.getBlockPos());
        updatePreviewButtonLabel();
        lastPreviewSettingsHash = computePreviewSettingsHash();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        updateWidgetVisibility();
        if (viewMode == ViewMode.BUILDER) {
            updateButtonTooltips();
            syncDesignEditBoxFromBlockEntity();
            BlockPos builderPos = menu.getBlockPos();
            if (BuilderPreviewTracker.isPreviewActive(builderPos)) {
                int hash = computePreviewSettingsHash();
                if (hash != lastPreviewSettingsHash) {
                    lastPreviewSettingsHash = hash;
                    BuilderPreviewTracker.noteRefreshRequested(builderPos);
                    ClientPacketDistributor.sendToServer(new TurbinePreviewPayload(builderPos));
                }
            } else {
                lastPreviewSettingsHash = computePreviewSettingsHash();
            }
        } else {
            updateSteamGenerationButtonLabel();
        }
    }

    private int computePreviewSettingsHash() {
        String design = menu.getBlockEntity() != null ? menu.getBlockEntity().getWebsiteDesign() : "";
        int bladeVariant = menu.getBlockEntity() != null ? menu.getBlockEntity().getBladeVariant() : 0;
        return java.util.Objects.hash(
                menu.getSizeLeft(),
                menu.getSizeRight(),
                menu.getSizeH(),
                menu.getSizeD(),
                menu.getSelectedCoilIndex(),
                menu.getSelectedRodCoilIndex(),
                menu.getCoilLayerCount(),
                menu.getRodPattern(),
                bladeVariant,
                design,
                menu.isOpenTop(),
                menu.getPlacementAxisOrdinal());
    }

    private List<TurbineGenerationDefinition> getVisibleGenerations() {
        return TurbineGenerationLoader.getVisibleDefinitions();
    }

    private void cycleSimulationGeneration(boolean next) {
        if (menu.getBlockEntity() == null || getVisibleGenerations().isEmpty()) return;
        ClientPacketDistributor.sendToServer(new TurbineBuilderSimSettingsPayload(menu.getBlockPos(), next));
    }

    private void updateSteamGenerationButtonLabel() {
        if (steamGenerationButton == null) return;
        List<TurbineGenerationDefinition> gens = getVisibleGenerations();
        Component clickHint = Component.translatable("gui.colossal_reactors.turbine_builder.simulation.click_hint");
        MutableComponent title = Component.translatable("gui.colossal_reactors.turbine_builder.simulation.steam_label");
        if (gens.isEmpty()) {
            steamGenerationButton.setMessage(Component.translatable("gui.colossal_reactors.turbine_builder.simulation.steam_default"));
            steamGenerationButton.setTooltip(Tooltip.create(title.append(Component.literal("\n")).append(clickHint)));
            return;
        }
        int simulationGenerationIndex = Math.min(menu.getSimGenerationIndex(), gens.size() - 1);
        TurbineGenerationDefinition def = gens.get(simulationGenerationIndex);
        var ra = minecraft != null && minecraft.level != null ? minecraft.level.registryAccess() : null;
        Component label = getGenerationDisplayName(def, ra);
        MutableComponent tooltip = title.copy()
                .append(Component.literal("\n"))
                .append(Component.translatable("jei.colossal_reactors.turbine_generation.rf_per_mb",
                        net.unfamily.colossal_reactors.turbine.TurbineGenerationLoader.formatRfPerSteamMb(def.rfProduction())))
                .append(Component.literal("\n"))
                .append(clickHint);
        steamGenerationButton.setMessage(label);
        steamGenerationButton.setTooltip(Tooltip.create(tooltip));
    }

    private static Component getGenerationDisplayName(TurbineGenerationDefinition def, net.minecraft.core.RegistryAccess ra) {
        if (ra == null || def.inputs().isEmpty()) {
            return Component.literal(def.generationId().toString());
        }
        for (String input : def.inputs()) {
            if (input == null || input.isBlank()) continue;
            Fluid f;
            if (input.startsWith("#")) {
                f = TurbineGenerationLoader.getFirstFluidFromTag(input, ra);
            } else {
                Identifier id = Identifier.tryParse(input);
                f = id != null ? BuiltInRegistries.FLUID.get(id).map(net.minecraft.core.Holder::value).orElse(Fluids.EMPTY) : Fluids.EMPTY;
            }
            if (f != null && f != Fluids.EMPTY) {
                return Component.translatable(f.getFluidType().getDescriptionId());
            }
        }
        return Component.literal(def.generationId().toString());
    }

    private void onCloseButtonClicked() {
        if (viewMode != ViewMode.BUILDER) {
            switchToBuilderView();
        } else {
            if (minecraft != null && minecraft.player != null) minecraft.player.closeContainer();
        }
    }

    private void onFluidDumpPressed() {
        if (menu.getBlockEntity() == null) return;
        ClientPacketDistributor.sendToServer(new FluidTankDumpPayload(menu.getBlockPos()));
    }

    private void onMarkInputPressed() {
        if (menu.getBlockEntity() == null) return;
        int mode = TurbineBuilderMarkInputPayload.MODE_NORMAL;
        if (minecraft != null && minecraft.getWindow() != null) {
            Window w = minecraft.getWindow();
            if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_SHIFT) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_SHIFT)) {
                mode = TurbineBuilderMarkInputPayload.MODE_SHIFT;
            } else if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_CONTROL) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_CONTROL)
                    || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_ALT) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_ALT)) {
                mode = TurbineBuilderMarkInputPayload.MODE_CTRL;
            }
        }
        ClientPacketDistributor.sendToServer(new TurbineBuilderMarkInputPayload(menu.getBlockEntity().getBlockPos(), mode));
    }

    private boolean isWebsitePattern() {
        return menu.getRodPattern() == TurbineRodPatternLogic.PATTERN_WEBSITE;
    }

    private boolean hasValidWebsiteDesign() {
        return menu.getBlockEntity() != null && menu.getBlockEntity().hasValidWebsiteDesign();
    }

    private void onDesignEdited(String value) {
        if (suppressDesignEditCallback || menu.getBlockEntity() == null) return;
        // Seed is only meaningful on Website mode; stale EditBox callbacks must not snap pattern back.
        if (!isWebsitePattern()) {
            return;
        }
        ClientPacketDistributor.sendToServer(new TurbineBuilderWebsiteDesignPayload(menu.getBlockPos(), value == null ? "" : value));
        if (value != null && !value.isBlank() && BuilderWebsiteDesigns.parseTurbine(value).isEmpty()) {
            websiteStatusMessage = Component.translatable("gui.colossal_reactors.builder.invalid_website_design");
        } else {
            websiteStatusMessage = Component.empty();
        }
    }

    /** Release Screen focus from the Website seed field so coil/pattern clicks are not swallowed. */
    private void clearDesignEditFocus() {
        if (designEditBox == null) {
            return;
        }
        if (getFocused() == designEditBox) {
            setFocused(null);
        } else {
            designEditBox.setFocused(false);
        }
    }

    private void pasteDesignFromClipboard() {
        if (minecraft == null || designEditBox == null) {
            return;
        }
        String clip = minecraft.keyboardHandler.getClipboard();
        if (clip == null) {
            return;
        }
        clip = clip.trim();
        if (clip.isEmpty()) {
            return;
        }
        designEditBox.setValue(clip);
    }

    private void switchToWebsiteLinkView() {
        viewMode = ViewMode.WEBSITE_LINK;
        menu.setHideAllSlotsForSimulationView(true);
        updateWidgetVisibility();
    }

    private void switchToSimulationView() {
        if (isWebsitePattern() && !hasValidWebsiteDesign()) {
            websiteStatusMessage = Component.translatable("gui.colossal_reactors.builder.set_website_design");
            return;
        }
        viewMode = ViewMode.SIMULATION;
        simulationScrollbar.resetScroll();
        menu.setHideAllSlotsForSimulationView(true);
        simulationScrollbar.ensureButtons(leftPos, topPos, this::addRenderableWidget, () -> {});
        updateWidgetVisibility();
        menu.broadcastChanges();
    }

    private void switchToBuilderView() {
        playUiClickSound();
        viewMode = ViewMode.BUILDER;
        simulationScrollbar.disposeButtons(this::removeWidget);
        menu.setHideAllSlotsForSimulationView(false);
        updateWidgetVisibility();
        menu.broadcastChanges();
    }

    /** Simulation view uses a custom {@link #extractRenderState} path; vanilla button click sounds are not played there. */
    private void playUiClickSound() {
        if (minecraft != null && minecraft.getSoundManager() != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private void updateWidgetVisibility() {
        boolean showBuilder = viewMode == ViewMode.BUILDER;
        boolean showLink = viewMode == ViewMode.WEBSITE_LINK;
        boolean website = showBuilder && isWebsitePattern();
        if (closeButton != null) {
            closeButton.visible = true;
            int closeX = viewMode == ViewMode.SIMULATION ? SIM_CLOSE_BUTTON_X : CLOSE_BUTTON_X;
            closeButton.setX(leftPos + closeX);
            closeButton.setY(topPos + CLOSE_BUTTON_Y);
        }
        if (buttonUp != null) {
            buttonUp.visible = showBuilder;
            buttonUp.active = showBuilder && !website;
        }
        if (buttonOffsetLeft != null) buttonOffsetLeft.visible = showBuilder;
        if (buttonOffsetRight != null) buttonOffsetRight.visible = showBuilder;
        if (buttonCenter != null) buttonCenter.visible = showBuilder;
        // Classic: ←/−/→ resize. Website: those slots become Placement (D-U…); size comes from the seed.
        if (buttonLeft != null) {
            buttonLeft.visible = showBuilder && !website;
            buttonLeft.active = showBuilder && !website;
        }
        if (buttonRight != null) {
            buttonRight.visible = showBuilder && !website;
            buttonRight.active = showBuilder && !website;
        }
        if (buttonDown != null) {
            buttonDown.visible = showBuilder && !website;
            buttonDown.active = showBuilder && !website;
        }
        if (buttonWebsitePlacement != null) {
            buttonWebsitePlacement.visible = website;
            buttonWebsitePlacement.active = website;
        }
        if (buttonPreview != null) buttonPreview.visible = showBuilder;
        if (buttonMarkInput != null) buttonMarkInput.visible = showBuilder;
        if (buttonDumpFluid != null) buttonDumpFluid.visible = showBuilder;
        if (buttonOpenLink != null) buttonOpenLink.visible = website;
        boolean variantMode = showBuilder && TurbineRodPatternLogic.usesBladeVariantToggle(menu.getRodPattern());
        if (designEditBox != null) {
            designEditBox.visible = website;
            designEditBox.active = website;
            if (!website) {
                // Widget-only clear leaves Screen.focused on the hidden box and blocks input.
                if (getFocused() == designEditBox) {
                    setFocused(null);
                } else {
                    designEditBox.setFocused(false);
                }
            }
        }
        if (buttonBladeVariant != null) {
            buttonBladeVariant.visible = showBuilder && !website;
            buttonBladeVariant.active = variantMode;
            if (variantMode) {
                buttonBladeVariant.setMessage(getBladeVariantLabel());
                buttonBladeVariant.setTooltip(Tooltip.create(getBladeVariantTooltip()));
            } else {
                buttonBladeVariant.setMessage(Component.empty());
                buttonBladeVariant.setTooltip(null);
            }
        }
        if (linkOpenButton != null) linkOpenButton.visible = showLink;
        if (linkCopyButton != null) linkCopyButton.visible = showLink;
        if (linkBackButton != null) linkBackButton.visible = showLink;
        for (int i = 0; i < rightBlockButtons.length; i++) {
            Button b = rightBlockButtons[i];
            if (b == null) continue;
            // Hide Placement (i=1) when website — Open Link occupies that column; Coil (i=2) stays.
            if (showLink) {
                b.visible = false;
            } else if (website && i == 1) {
                b.visible = false;
            } else {
                b.visible = showBuilder;
            }
        }
        if (coilLayersButton != null) coilLayersButton.visible = showBuilder;
        if (rodCoilButton != null) rodCoilButton.visible = showBuilder;
        if (steamGenerationButton != null) {
            steamGenerationButton.visible = viewMode == ViewMode.SIMULATION;
            if (viewMode == ViewMode.SIMULATION) updateSteamGenerationButtonLabel();
        }
    }

    private Component getRightButtonLabel(int index) {
        return switch (index) {
            case 0 -> Component.translatable("gui.colossal_reactors.turbine_builder.pattern." + menu.getRodPattern());
            case 1 -> getPlacementAxisShortLabel();
            case 2 -> getCoilButtonLabel();
            case 3 -> menu.isOpenTop()
                    ? Component.translatable("gui.colossal_reactors.turbine_builder.open_top.open")
                    : Component.translatable("gui.colossal_reactors.turbine_builder.open_top.closed");
            case 4 -> Component.translatable("gui.colossal_reactors.turbine_builder.simulation");
            case 5 -> menu.isBuilding()
                    ? Component.translatable("gui.colossal_reactors.turbine_builder.stop")
                    : Component.translatable("gui.colossal_reactors.turbine_builder.build");
            default -> Component.literal("?");
        };
    }

    /** Keep the seed EditBox in sync when the server rewrites mdct1/mdct2 (coil / layers cycle). */
    private void syncDesignEditBoxFromBlockEntity() {
        if (designEditBox == null || !designEditBox.visible || menu.getBlockEntity() == null) {
            return;
        }
        String code = menu.getBlockEntity().getWebsiteDesign();
        if (code == null) {
            code = "";
        }
        if (!code.equals(designEditBox.getValue())) {
            suppressDesignEditCallback = true;
            try {
                designEditBox.setValue(code);
            } finally {
                suppressDesignEditCallback = false;
            }
        }
    }

    private TurbinePlacementAxis currentPlacementAxis() {
        return TurbinePlacementAxis.fromIndex(menu.getPlacementAxisOrdinal());
    }

    private Component getPlacementAxisShortLabel() {
        return Component.translatable("gui.colossal_reactors.turbine_builder.placement_axis.short." + currentPlacementAxis().id());
    }

    private MutableComponent getPlacementAxisTooltip() {
        return Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.placement_axis.header")
                .append(Component.literal("\n"))
                .append(Component.translatable(
                        "gui.colossal_reactors.turbine_builder.tooltip.placement_axis.flow." + currentPlacementAxis().id()))
                .append(Component.literal("\n"))
                .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_left"))
                .append(Component.literal("\n"))
                .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_right"));
    }

    private boolean isShiftDown() {
        if (minecraft == null || minecraft.getWindow() == null) return false;
        Window w = minecraft.getWindow();
        return InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_SHIFT) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private Component getCoilButtonLabel() {
        if (minecraft != null && minecraft.level != null) {
            return ElecCoilLoader.getOptionDisplayName(minecraft.level.registryAccess(), menu.getSelectedCoilIndex());
        }
        return Component.translatable("block.minecraft.air");
    }

    private Component getRodCoilButtonLabel() {
        if (minecraft != null && minecraft.level != null) {
            return ElecCoilLoader.getOptionDisplayName(minecraft.level.registryAccess(), menu.getSelectedRodCoilIndex());
        }
        return Component.translatable("block.minecraft.air");
    }

    private void onRodCoilClick(boolean next) {
        if (menu.getBlockEntity() == null) return;
        clearDesignEditFocus();
        ClientPacketDistributor.sendToServer(new TurbineBuilderCoilPayload(menu.getBlockPos(), next, true));
    }

    private int interiorExtentAlongPlacementAxis() {
        int w = menu.getSizeLeft() + menu.getSizeRight() + 1;
        int h = menu.getSizeH() + 1;
        int d = menu.getSizeD() + 1;
        return switch (TurbinePlacementAxis.fromIndex(menu.getPlacementAxisOrdinal()).facing().getAxis()) {
            case Y -> net.unfamily.colossal_reactors.turbine.TurbineRodSpaceLayout.interiorHeight(h);
            case Z -> net.unfamily.colossal_reactors.turbine.TurbineRodSpaceLayout.interiorDepth(d);
            case X -> net.unfamily.colossal_reactors.turbine.TurbineRodSpaceLayout.interiorWidth(w);
            default -> net.unfamily.colossal_reactors.turbine.TurbineRodSpaceLayout.interiorHeight(h);
        };
    }

    /** Layer count shown in GUI (matches build/simulation applied layers). */
    private int effectiveCoilLayerCount() {
        return net.unfamily.colossal_reactors.turbine.TurbineRodSpaceLayout.appliedCoilLayerCount(
                interiorExtentAlongPlacementAxis(), menu.getCoilLayerCount());
    }

    private Component getCoilLayersButtonLabel() {
        return Component.translatable("gui.colossal_reactors.turbine_builder.coil_layers", effectiveCoilLayerCount());
    }

    private void onCoilLayersClick(boolean next) {
        if (menu.getBlockEntity() == null) return;
        clearDesignEditFocus();
        ClientPacketDistributor.sendToServer(new TurbineBuilderOptionPayload(menu.getBlockPos(), 2, next));
    }

    private void cyclePlacementAxis(boolean next) {
        if (menu.getBlockEntity() == null) return;
        ClientPacketDistributor.sendToServer(new TurbineBuilderOptionPayload(menu.getBlockPos(), 3, next));
    }

    private Component getBladeVariantLabel() {
        return Component.translatable("gui.colossal_reactors.turbine_builder.blade_variant." + menu.getBladeVariant());
    }

    private Component getBladeVariantTooltip() {
        return Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.blade_variant." + menu.getBladeVariant())
                .append(Component.literal("\n"))
                .append(Component.translatable(TOOLTIP_LEFT_CLICK))
                .append(Component.literal("\n"))
                .append(Component.translatable(TOOLTIP_RIGHT_CLICK));
    }

    private void cycleBladeVariant(boolean next) {
        if (menu.getBlockEntity() == null) return;
        ClientPacketDistributor.sendToServer(new TurbineBuilderOptionPayload(menu.getBlockPos(), 4, next));
    }

    private void onRightBlockClick(int index) {
        if (index == 4) {
            clearDesignEditFocus();
            switchToSimulationView();
            return;
        }
        if (menu.getBlockEntity() == null) return;
        clearDesignEditFocus();
        BlockPos pos = menu.getBlockPos();
        if (index == 0) ClientPacketDistributor.sendToServer(new TurbineBuilderOptionPayload(pos, 1, true));  // Pattern
        if (index == 1) cyclePlacementAxis(true);
        if (index == 2) ClientPacketDistributor.sendToServer(new TurbineBuilderCoilPayload(pos, true, false));  // Coil
        if (index == 3) ClientPacketDistributor.sendToServer(new TurbineBuilderOptionPayload(pos, 0, true));  // OpenTop
        if (index == 5) {
            if (isWebsitePattern() && !hasValidWebsiteDesign() && !menu.isBuilding()) {
                websiteStatusMessage = Component.translatable("gui.colossal_reactors.builder.set_website_design");
                return;
            }
            if (!menu.isBuilding() && BuilderBuildLockClient.blocks(pos)) {
                return;
            }
            ClientPacketDistributor.sendToServer(new TurbineBuilderBuildPayload(pos));
        }
    }

    private void updateButtonTooltips() {
        buttonUp.setTooltip(tooltipWithValue("gui.colossal_reactors.turbine_builder.tooltip.up_value", menu.getSizeH() + 1));
        buttonLeft.setTooltip(tooltipWithValue("gui.colossal_reactors.turbine_builder.tooltip.left_value", menu.getSizeLeft()));
        buttonRight.setTooltip(tooltipWithValue("gui.colossal_reactors.turbine_builder.tooltip.right_value", menu.getSizeRight()));
        buttonDown.setTooltip(tooltipWithValue("gui.colossal_reactors.turbine_builder.tooltip.behind_value", menu.getSizeD() + 1));
        if (buttonOffsetLeft != null) {
            buttonOffsetLeft.setTooltip(Tooltip.create(
                    Component.translatable("gui.colossal_reactors.builder.tooltip.offset_left")));
        }
        if (buttonOffsetRight != null) {
            buttonOffsetRight.setTooltip(Tooltip.create(
                    Component.translatable("gui.colossal_reactors.builder.tooltip.offset_right")));
        }
        // Button 0: Pattern
        rightBlockButtons[0].setTooltip(Tooltip.create(
                Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.pattern." + menu.getRodPattern())
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_left"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_right"))));
        rightBlockButtons[0].setMessage(getRightButtonLabel(0));
        if (buttonBladeVariant != null && buttonBladeVariant.visible && buttonBladeVariant.active) {
            buttonBladeVariant.setMessage(getBladeVariantLabel());
            buttonBladeVariant.setTooltip(Tooltip.create(getBladeVariantTooltip()));
        }
        // Button 1: Placement axis (classic right block; Website uses buttonWebsitePlacement)
        rightBlockButtons[1].setTooltip(Tooltip.create(getPlacementAxisTooltip()));
        rightBlockButtons[1].setMessage(getRightButtonLabel(1));
        if (buttonWebsitePlacement != null) {
            buttonWebsitePlacement.setMessage(getPlacementAxisShortLabel());
            buttonWebsitePlacement.setTooltip(Tooltip.create(getPlacementAxisTooltip()));
        }
        // Button 2: Coil (last of row 0; editable on Website)
        Component coilName = getCoilButtonLabel();
        rightBlockButtons[2].setMessage(coilName);
        rightBlockButtons[2].setTooltip(Tooltip.create(
                Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_value", coilName)
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_left"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_right"))));
        if (coilLayersButton != null) {
            coilLayersButton.setMessage(getCoilLayersButtonLabel());
            MutableComponent layersTip = Component.translatable(
                    "gui.colossal_reactors.turbine_builder.tooltip.coil_layers", effectiveCoilLayerCount());
            if (effectiveCoilLayerCount() < menu.getCoilLayerCount()) {
                layersTip.append(Component.literal("\n"))
                        .append(Component.translatable(
                                "gui.colossal_reactors.turbine_builder.tooltip.coil_layers_capped",
                                effectiveCoilLayerCount(), menu.getCoilLayerCount()));
            }
            layersTip.append(Component.literal("\n"))
                    .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_left"))
                    .append(Component.literal("\n"))
                    .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_right"));
            coilLayersButton.setTooltip(Tooltip.create(layersTip));
        }
        if (rodCoilButton != null) {
            Component rodCoilName = getRodCoilButtonLabel();
            rodCoilButton.setMessage(rodCoilName);
            rodCoilButton.setTooltip(Tooltip.create(
                    Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.rod_coil_value", rodCoilName)
                            .append(Component.literal("\n"))
                            .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.rod_coil"))
                            .append(Component.literal("\n"))
                            .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_left"))
                            .append(Component.literal("\n"))
                            .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_right"))));
        }
        // Button 3: Open top
        rightBlockButtons[3].setTooltip(Tooltip.create(
                Component.translatable(menu.isOpenTop()
                        ? "gui.colossal_reactors.turbine_builder.tooltip.open_top.open"
                        : "gui.colossal_reactors.turbine_builder.tooltip.open_top.closed")
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_left"))
                        .append(Component.literal("\n"))
                        .append(Component.translatable("gui.colossal_reactors.turbine_builder.tooltip.coil_right"))));
        rightBlockButtons[3].setMessage(getRightButtonLabel(3));
        // Button 4: Simulation
        rightBlockButtons[4].setMessage(getRightButtonLabel(4));
        rightBlockButtons[4].setTooltip(Tooltip.create(Component.translatable("gui.colossal_reactors.turbine_builder.simulation.tooltip")));
        // Button 5: Build/Stop (global lock disables Build when another builder is constructing)
        rightBlockButtons[5].setMessage(getRightButtonLabel(5));
        boolean selfBuilding = menu.isBuilding();
        boolean lockedByOther = !selfBuilding && BuilderBuildLockClient.blocks(menu.getBlockPos());
        rightBlockButtons[5].active = !lockedByOther;
        if (lockedByOther) {
            rightBlockButtons[5].setTooltip(Tooltip.create(BuilderBuildLockClient.busyTooltip()));
        } else {
            rightBlockButtons[5].setTooltip(Tooltip.create(Component.translatable(
                    selfBuilding
                            ? "gui.colossal_reactors.turbine_builder.stop.tooltip"
                            : "gui.colossal_reactors.turbine_builder.build.tooltip")));
        }
    }

    private int modifierStepAmount() {
        if (minecraft == null || minecraft.getWindow() == null) return 1;
        Window w = minecraft.getWindow();
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_SHIFT) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_SHIFT)) {
            return 10;
        }
        if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_CONTROL) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_CONTROL)
                || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT_ALT) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT_ALT)) {
            return 5;
        }
        return 1;
    }

    private void sendSize(int direction, boolean increment) {
        if (menu.getBlockEntity() == null) return;
        BlockPos pos = menu.getBlockPos();
        ClientPacketDistributor.sendToServer(new TurbineBuilderSizePayload(pos, direction, increment, modifierStepAmount()));
    }

    @Override
    public List<GhostDropTarget> getGhostDropTargets() {
        if (viewMode != ViewMode.BUILDER || menu.getBlockEntity() == null) {
            return List.of();
        }
        var pos = menu.getBlockEntity().getBlockPos();
        List<GhostDropTarget> targets = new ArrayList<>();
        for (int i = 0; i < TurbineBuilderMenu.BUFFER_SLOTS; i++) {
            Slot slot = menu.getSlot(i);
            if (!slot.isActive()) continue;
            int slotIndex = i;
            targets.add(new GhostDropTarget(
                    new Rect2i(leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18),
                    stack -> ClientPacketDistributor.sendToServer(
                            new BuilderMarkFilterSetPayload(pos, slotIndex, stack.copyWithCount(1)))));
        }
        return targets;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (viewMode == ViewMode.SIMULATION && event.button() == 0 && simulationScrollbar.mouseClicked(event.x(), event.y(), leftPos, topPos)) {
            return true;
        }
        int x = (int) event.x();
        int y = (int) event.y();
        if (event.button() == 2 && designEditBox != null && designEditBox.visible && isInWidget(x, y, designEditBox)) {
            pasteDesignFromClipboard();
            return true;
        }
        if (event.button() == 0 && viewMode == ViewMode.BUILDER && hoveredSlot != null
                && hoveredSlot.index >= 0 && hoveredSlot.index < TurbineBuilderMenu.BUFFER_SLOTS
                && menu.getBlockEntity() != null
                && !isShiftDown()) {
            long now = System.currentTimeMillis();
            boolean isDouble = hoveredSlot.index == lastMarkClickSlotIndex && now - lastMarkClickTime <= 250L;
            lastMarkClickSlotIndex = hoveredSlot.index;
            lastMarkClickTime = now;
            if (isDouble && hoveredSlot.getItem().isEmpty() && menu.hasMarkInputFilter(hoveredSlot.index)) {
                ClientPacketDistributor.sendToServer(new BuilderMarkFilterSetPayload(
                        menu.getBlockEntity().getBlockPos(), hoveredSlot.index, ItemStack.EMPTY));
                return true;
            }
        }
        if (event.button() == 1) {
            if (designEditBox != null && designEditBox.visible && isInWidget(x, y, designEditBox)) {
                designEditBox.setValue("");
                onDesignEdited("");
                playUiClickSound();
                return true;
            }
            if (viewMode == ViewMode.SIMULATION && steamGenerationButton != null && steamGenerationButton.visible && isInWidget(x, y, steamGenerationButton)) {
                cycleSimulationGeneration(false);
                playUiClickSound();
                return true;
            }
            if (buttonOffsetLeft != null && buttonOffsetLeft.visible && isInWidget(x, y, buttonOffsetLeft)) {
                sendSize(4, false);
                playUiClickSound();
                return true;
            }
            if (buttonOffsetRight != null && buttonOffsetRight.visible && isInWidget(x, y, buttonOffsetRight)) {
                sendSize(5, false);
                playUiClickSound();
                return true;
            }
            if (buttonUp != null && buttonUp.active && isInBounds(x, y, leftPos + BUTTON_UP_X, topPos + ROW1_Y)) {
                sendSize(0, false);
                playUiClickSound();
                return true;
            }
            if (buttonLeft != null && buttonLeft.active && isInBounds(x, y, leftPos + BUTTON_LEFT_X, topPos + ROW2_Y)) {
                sendSize(1, false);
                playUiClickSound();
                return true;
            }
            if (buttonDown != null && buttonDown.active && isInBounds(x, y, leftPos + BUTTON_DOWN_X, topPos + ROW2_Y)) {
                sendSize(3, false);
                playUiClickSound();
                return true;
            }
            if (buttonRight != null && buttonRight.active && isInBounds(x, y, leftPos + BUTTON_RIGHT_X, topPos + ROW2_Y)) {
                sendSize(2, false);
                playUiClickSound();
                return true;
            }
            if (coilLayersButton != null && coilLayersButton.visible && isInWidget(x, y, coilLayersButton)) {
                onCoilLayersClick(false);
                playUiClickSound();
                return true;
            }
            if (rodCoilButton != null && rodCoilButton.visible && isInWidget(x, y, rodCoilButton)) {
                onRodCoilClick(false);
                playUiClickSound();
                return true;
            }
            if (buttonBladeVariant != null && buttonBladeVariant.visible && buttonBladeVariant.active
                    && isInWidget(x, y, buttonBladeVariant)) {
                cycleBladeVariant(false);
                playUiClickSound();
                return true;
            }
            if (isInRightBlockButton(x, y, 0)) {
                clearDesignEditFocus();
                if (menu.getBlockEntity() != null)
                    ClientPacketDistributor.sendToServer(new TurbineBuilderOptionPayload(menu.getBlockPos(), 1, false));  // Pattern
                playUiClickSound();
                return true;
            }
            if (buttonWebsitePlacement != null && buttonWebsitePlacement.visible
                    && isInWidget(x, y, buttonWebsitePlacement)) {
                clearDesignEditFocus();
                cyclePlacementAxis(false);
                playUiClickSound();
                return true;
            }
            if (isInRightBlockButton(x, y, 1)) {
                clearDesignEditFocus();
                cyclePlacementAxis(false);
                playUiClickSound();
                return true;
            }
            if (isInRightBlockButton(x, y, 2)) {
                clearDesignEditFocus();
                if (menu.getBlockEntity() != null)
                    ClientPacketDistributor.sendToServer(new TurbineBuilderCoilPayload(menu.getBlockPos(), false, false));  // Coil
                playUiClickSound();
                return true;
            }
            if (isInRightBlockButton(x, y, 3)) {
                clearDesignEditFocus();
                if (menu.getBlockEntity() != null)
                    ClientPacketDistributor.sendToServer(new TurbineBuilderOptionPayload(menu.getBlockPos(), 0, true));  // OpenTop toggle
                playUiClickSound();
                return true;
            }
        }
        @SuppressWarnings("unchecked")
        List<GuiEventListener> listeners = (List<GuiEventListener>) (List<?>) children();
        Collections.reverse(listeners);
        try {
            return super.mouseClicked(event, doubleClick);
        } finally {
            Collections.reverse(listeners);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) {
            simulationScrollbar.mouseReleased();
        }
        return super.mouseReleased(event);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        simulationScrollbar.mouseMoved(mouseY);
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (viewMode == ViewMode.SIMULATION
                && simulationScrollbar.isInPanelArea(mouseX, mouseY, leftPos, topPos, SIM_PANEL_X)
                && simulationScrollbar.mouseScrolled(scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static boolean isInBounds(int x, int y, int left, int top) {
        return x >= left && x < left + BUTTON_W && y >= top && y < top + BUTTON_H;
    }

    private static boolean isInWidget(int x, int y, AbstractWidget widget) {
        return x >= widget.getX() && x < widget.getX() + widget.getWidth() && y >= widget.getY() && y < widget.getY() + widget.getHeight();
    }

    private boolean isInRightBlockButton(int x, int y, int index) {
        int row = index / 3;
        int col = index % 3;
        int left = leftPos + (col == 0 ? RIGHT_COL0_X : col == 1 ? RIGHT_COL1_X : RIGHT_COL2_X);
        int top = topPos + (row == 0 ? RIGHT_ROW0_Y : RIGHT_ROW1_Y);
        return x >= left && x < left + RIGHT_BUTTON_W && y >= top && y < top + RIGHT_BUTTON_H;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
        if (viewMode == ViewMode.WEBSITE_LINK) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, BuilderWebsiteLinkGui.BACKGROUND, leftPos, topPos, 0.0F, 0.0F,
                    BuilderWebsiteLinkGui.WIDTH, BuilderWebsiteLinkGui.HEIGHT,
                    BuilderWebsiteLinkGui.WIDTH, BuilderWebsiteLinkGui.HEIGHT);
        } else if (viewMode == ViewMode.SIMULATION) {
            int ctrlW = ReactorControllerGui.WIDTH;
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, ReactorControllerGui.BACKGROUND, leftPos, topPos, 0.0F, 0.0F, ctrlW, REACTOR_GUI_HEIGHT, ctrlW, REACTOR_GUI_HEIGHT);
        } else {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, GUI_WIDTH, BUILDER_GUI_HEIGHT, GUI_WIDTH, BUILDER_GUI_HEIGHT);
            int amount = menu.getFluidAmount();
            int capacity = menu.getFluidCapacity();
            int fluidId = menu.getFluidId();
            if (capacity > 0 && amount > 0 && fluidId >= 0) {
                Fluid fluid = BuiltInRegistries.FLUID.byId(fluidId);
                if (fluid != null && fluid != Fluids.EMPTY) {
                    int fillPixels = (FLUID_FILL_HEIGHT * amount) / capacity;
                    if (fillPixels > 0) {
                        int barLeft = leftPos + FLUID_BAR_X + FLUID_FILL_INSET;
                        int barBottom = topPos + FLUID_BAR_Y + FLUID_FILL_INSET + FLUID_FILL_HEIGHT;
                        int fillTop = barBottom - fillPixels;
                        FluidRenderHelper.drawFluidInTank(guiGraphics, new FluidStack(fluid, amount), barLeft, fillTop, FLUID_FILL_WIDTH, fillPixels);
                    }
                }
            }
        }
    }

    /**
     * Panel order: (1) Status + simulation stats, blank line, (2) Required for build + material counts.
     * Custom pattern: required-for-build only (stats are not determinable).
     */
    private int renderSimulationPanel(GuiGraphicsExtractor guiGraphics) {
        int y = SIM_PANEL_Y - simulationScrollbar.getScrollOffset();
        int contentStart = y;
        boolean customPattern = menu.getRodPattern() == TurbineRodPatternLogic.PATTERN_CUSTOM;
        if (!customPattern) {
            y = renderSimulationStatusAndStats(guiGraphics, y);
            y += SIM_LINE_HEIGHT;
        }
        y = renderSimulationBuildRequirements(guiGraphics, y);
        return y - contentStart;
    }

    private int renderSimulationStatusAndStats(GuiGraphicsExtractor guiGraphics, int y) {
        int textX = SIM_PANEL_X;
        ReactorPanelText.drawStatusLine(guiGraphics, font, textX, y,
                Component.translatable("gui.colossal_reactors.turbine_builder.simulation"), null);
        y += SIM_LINE_HEIGHT;
        if (isWebsiteCoilFillOne()) {
            guiGraphics.text(font,
                    Component.translatable("gui.colossal_reactors.turbine_builder.hint.coil_fill_one"),
                    textX, y, GuiTextColors.PANEL_YELLOW_LIGHT, false);
            y += SIM_LINE_HEIGHT;
        }

        TurbineSimulation.SimulationResult result = getSimulationResult();

        y = ReactorPanelText.drawMetricRow(guiGraphics, font, textX, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_controller.blades_valid.label",
                Component.translatable("gui.colossal_reactors.turbine_controller.blades_valid.value",
                        GuiNumberFormat.format(result.validBladeCount())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, textX, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_controller.energy_runtime.label",
                Component.translatable("gui.colossal_reactors.turbine_controller.energy_runtime.value",
                        GuiNumberFormat.format(result.rfPerTick())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, textX, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_controller.steam_runtime.label",
                Component.translatable("gui.colossal_reactors.turbine_controller.steam_runtime.value",
                        GuiNumberFormat.format(result.steamMbPerTick())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, textX, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_controller.efficiency.label",
                Component.translatable("gui.colossal_reactors.turbine_controller.efficiency.value",
                        String.format("%.2f", result.bladeEfficiency())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, textX, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.simulation.ratio.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.simulation.ratio.value",
                        GuiNumberFormat.formatTurbineRfPerMb((long) result.rfPerTick(), result.steamMbPerTick())));
        return y;
    }

    private int renderSimulationBuildRequirements(GuiGraphicsExtractor guiGraphics, int y) {
        guiGraphics.text(font, Component.translatable("gui.colossal_reactors.turbine_builder.simulation.required_for_build"),
                SIM_PANEL_X, y, GuiTextColors.PANEL_YELLOW_LIGHT, false);
        y += SIM_LINE_HEIGHT;
        return renderMaterialCounts(guiGraphics, y);
    }

    private int renderMaterialCounts(GuiGraphicsExtractor guiGraphics, int y) {
        TurbineBuildMaterialCounter.BuildMaterialCounts counts = getMaterialCounts();
        boolean customPattern = menu.getRodPattern() == TurbineRodPatternLogic.PATTERN_CUSTOM;
        String unknown = "?";
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, SIM_PANEL_X, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.calculate.frame_casings.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.calculate.frame_casings.value",
                        GuiNumberFormat.format(counts.frameCasings())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, SIM_PANEL_X, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.calculate.face_casings.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.calculate.face_casings.value",
                        GuiNumberFormat.format(counts.faceCasings())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, SIM_PANEL_X, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.calculate.closure_deck.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.calculate.closure_deck.value",
                        GuiNumberFormat.format(counts.closureDeckCasings())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, SIM_PANEL_X, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.calculate.rods.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.calculate.rods.value",
                        customPattern ? unknown : GuiNumberFormat.format(counts.rods())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, SIM_PANEL_X, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.calculate.rod_controllers.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.calculate.rod_controllers.value",
                        customPattern ? "1" : GuiNumberFormat.format(counts.rodControllers())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, SIM_PANEL_X, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.calculate.blades.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.calculate.blades.value",
                        customPattern ? unknown : GuiNumberFormat.format(counts.blades())));
        y = ReactorPanelText.drawMetricRow(guiGraphics, font, SIM_PANEL_X, y, SIM_LINE_HEIGHT,
                "gui.colossal_reactors.turbine_builder.calculate.coils.label",
                Component.translatable("gui.colossal_reactors.turbine_builder.calculate.coils.value",
                        GuiNumberFormat.format(counts.coilBlocks())));
        return y;
    }

    private TurbineBuildMaterialCounter.BuildMaterialCounts getMaterialCounts() {
        var p = builderSimParams();
        var masks = websiteSimMasks();
        return TurbineBuildMaterialCounter.estimate(
                minecraft != null && minecraft.level != null ? minecraft.level.registryAccess() : net.minecraft.core.RegistryAccess.EMPTY,
                p.sizeLeft(), p.sizeRight(), p.sizeHeight(), p.sizeDepth(),
                p.placementAxisOrdinal(), p.rodPattern(), p.coilIndex(), p.rodCoilIndex(), p.coilLayerCount(), p.openTop(),
                masks.rodOverride(), masks.climbProfile(), masks.bladeRingCap(), p.bladeVariant());
    }

    @Nullable
    private Identifier getSelectedGenerationId() {
        List<TurbineGenerationDefinition> gens = getVisibleGenerations();
        if (gens.isEmpty()) return null;
        int idx = Math.min(menu.getSimGenerationIndex(), gens.size() - 1);
        return gens.get(idx).generationId();
    }

    private TurbineSimulation.SimulationResult getSimulationResult() {
        if (minecraft == null || minecraft.level == null) {
            return new TurbineSimulation.SimulationResult(0, 0, 0, 0, 0, 1, 1);
        }
        var p = builderSimParams();
        var masks = websiteSimMasks();
        return TurbineBuilderSimulation.run(minecraft.level.registryAccess(),
                p.sizeLeft(), p.sizeRight(), p.sizeHeight(), p.sizeDepth(),
                p.placementAxisOrdinal(), p.rodPattern(), p.coilIndex(), p.rodCoilIndex(), p.coilLayerCount(),
                getSelectedGenerationId(),
                masks.rodOverride(), masks.climbProfile(), masks.bladeRingCap(), p.bladeVariant());
    }

    private record WebsiteSimMasks(
            @Nullable java.util.function.BiPredicate<Integer, Integer> rodOverride,
            boolean climbProfile,
            int bladeRingCap) {}

    private WebsiteSimMasks websiteSimMasks() {
        var be = menu.getBlockEntity();
        if (!isWebsitePattern() || be == null || !be.hasValidWebsiteDesign()) {
            return new WebsiteSimMasks(null, false, Integer.MAX_VALUE);
        }
        return new WebsiteSimMasks(be::websiteIsRodColumn, be.isWebsiteClimbProfile(), be.getWebsiteBladeRingCap());
    }

    /** Same size/coil/pattern fields as {@link net.unfamily.colossal_reactors.blockentity.TurbineBuilderBlockEntity} build. */
    private BuilderSimParams builderSimParams() {
        var be = menu.getBlockEntity();
        if (be != null) {
            return new BuilderSimParams(
                    be.getSizeLeft(), be.getSizeRight(), be.getSizeHeight(), be.getSizeDepth(),
                    be.getPlacementAxisIndex(), be.getRodPattern(), be.getSelectedCoilIndex(),
                    be.getSelectedRodCoilIndex(),
                    be.getCoilLayerCount(), be.isOpenTop(), be.getBladeVariant());
        }
        return new BuilderSimParams(
                menu.getSizeRight(), menu.getSizeLeft(), menu.getSizeH(), menu.getSizeD(),
                menu.getPlacementAxisOrdinal(), menu.getRodPattern(), menu.getSelectedCoilIndex(),
                menu.getSelectedRodCoilIndex(),
                menu.getCoilLayerCount(), menu.isOpenTop(), menu.getBladeVariant());
    }

    private record BuilderSimParams(
            int sizeLeft, int sizeRight, int sizeHeight, int sizeDepth,
            int placementAxisOrdinal, int rodPattern, int coilIndex, int rodCoilIndex, int coilLayerCount, boolean openTop,
            int bladeVariant) {}

    private static String formatFuelPerTickSim(int hundredths) {
        if (hundredths <= 0) return "0";
        int intPart = hundredths / 100;
        if (intPart >= 1000) {
            return GuiNumberFormat.format(hundredths / 100.0);
        }
        int frac = hundredths % 100;
        if (frac == 0) return String.valueOf(intPart);
        String fracStr = String.format("%02d", frac).replaceFirst("0+$", "");
        return intPart + "." + fracStr;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        if (viewMode == ViewMode.WEBSITE_LINK) {
            BuilderWebsiteLinkGui.drawBodyLocal(guiGraphics, font);
            return;
        }
        if (viewMode == ViewMode.SIMULATION) {
            guiGraphics.enableScissor(SIM_PANEL_X, SIM_PANEL_Y, GuiPanelScrollbar.TEXT_RIGHT, GuiPanelScrollbar.TEXT_BOTTOM);
            int contentHeight = renderSimulationPanel(guiGraphics);
            guiGraphics.disableScissor();
            simulationScrollbar.setContentHeight(contentHeight);
            Component simTitle = Component.translatable("gui.colossal_reactors.turbine_builder.simulation");
            int titleX = (SIM_GUI_WIDTH - font.width(simTitle)) / 2;
            guiGraphics.text(font, simTitle, titleX, 6, GuiTextColors.TITLE, false);
            return;
        }

        int titleX = (imageWidth - font.width(title)) / 2;
        guiGraphics.text(font, title, titleX, 6, GuiTextColors.TITLE, false);

        // Size: (L+R=X) x (Y+1) x (Z+1) — X and Y/Z as block count (+1)
        int totalW = menu.getSizeLeft() + menu.getSizeRight();
        Component sizeLabel = Component.translatable("gui.colossal_reactors.turbine_builder.size",
                menu.getSizeLeft(), menu.getSizeRight(), totalW + 1, menu.getSizeH() + 1, menu.getSizeD() + 1);
        int sizeX = (imageWidth - font.width(sizeLabel)) / 2;
        guiGraphics.text(font, sizeLabel, sizeX, SIZE_LABEL_Y, GuiTextColors.TITLE, false);

        if (menu.isBuildProgressVisible()) {
            int percent = menu.getBuildProgressPercent();
            float t = Math.max(0, Math.min(100, percent)) / 100f;
            int r = (int) (255 * (1f - t));
            int g = (int) (255 * t);
            int progressColor = 0xFF000000 | (r << 16) | (g << 8);
            Component percentText = Component.literal(percent + "%");
            guiGraphics.text(font, percentText, buildPercentTextX(percentText),
                    buildPercentTextY(font.lineHeight), progressColor, false);
        }
        if (menu.isInvalidBlocksDetected()) {
            guiGraphics.text(font, Component.translatable("gui.colossal_reactors.turbine_builder.warning.invalid_blocks"),
                    STATUS_MESSAGE_X, buildInvalidBlocksTextY(font.lineHeight), GuiTextColors.ERROR, false);
        }
        if (viewMode == ViewMode.BUILDER && !websiteStatusMessage.getString().isEmpty()) {
            int statusY = menu.isInvalidBlocksDetected()
                    ? STATUS_MESSAGE_Y + font.lineHeight + 1
                    : buildInvalidBlocksTextY(font.lineHeight);
            guiGraphics.text(font, websiteStatusMessage,
                    STATUS_MESSAGE_X, statusY, GuiTextColors.ERROR, false);
        } else if (viewMode == ViewMode.BUILDER && isWebsiteCoilFillOne()) {
            int statusY = menu.isInvalidBlocksDetected()
                    ? STATUS_MESSAGE_Y + font.lineHeight + 1
                    : buildInvalidBlocksTextY(font.lineHeight);
            guiGraphics.text(font,
                    Component.translatable("gui.colossal_reactors.turbine_builder.hint.coil_fill_one"),
                    STATUS_MESSAGE_X, statusY, GuiTextColors.PANEL_YELLOW_LIGHT, false);
        }
    }

    private boolean isWebsiteCoilFillOne() {
        return isWebsitePattern() && hasValidWebsiteDesign()
                && menu.getBlockEntity() != null
                && menu.getBlockEntity().isWebsiteCoilFillOne();
    }

    /** Ghost item + dark overlay in empty buffer slots with a mark-input filter (same as Reactor Builder). */
    private void renderMarkInputGhosts(GuiGraphicsExtractor guiGraphics) {
        if (menu.getBlockEntity() == null) return;
        guiGraphics.nextStratum();
        for (int i = 0; i < TurbineBuilderMenu.BUFFER_SLOTS; i++) {
            if (!menu.hasMarkInputFilter(i)) continue;
            Slot guiSlot = menu.getSlot(i);
            if (!guiSlot.getItem().isEmpty()) continue;
            ItemStack ghost = menu.getMarkInputFilter(i);
            if (ghost.isEmpty()) continue;
            renderMarkInputGhostItem(guiGraphics, ghost, guiSlot.x, guiSlot.y);
        }
    }

    private void renderMarkInputGhostItem(GuiGraphicsExtractor guiGraphics, ItemStack stack, int sx, int sy) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(leftPos + sx, topPos + sy);
        guiGraphics.item(stack, 0, 0);
        guiGraphics.fill(0, 0, 16, 16, 0x80000000);
        guiGraphics.pose().popMatrix();
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        super.extractTooltip(guiGraphics, mouseX, mouseY);
        if (viewMode != ViewMode.BUILDER) return;
        int left = leftPos + FLUID_BAR_X + FLUID_FILL_INSET;
        int top = topPos + FLUID_BAR_Y + FLUID_FILL_INSET;
        if (mouseX >= left && mouseX < left + FLUID_FILL_WIDTH && mouseY >= top && mouseY < top + FLUID_FILL_HEIGHT) {
            int amount = menu.getFluidAmount();
            int capacity = menu.getFluidCapacity();
            int fluidId = menu.getFluidId();
            Component amountLine = capacity > 0
                    ? Component.translatable("gui.colossal_reactors.resource_port.tank_tooltip", amount, capacity)
                    : Component.translatable("gui.colossal_reactors.resource_port.tank_empty");
            List<FormattedCharSequence> tooltipLines = new ArrayList<>();
            tooltipLines.add(amountLine.getVisualOrderText());
            if (fluidId >= 0) {
                Fluid fluid = BuiltInRegistries.FLUID.byId(fluidId);
                if (fluid != null && fluid != Fluids.EMPTY) {
                    FluidType type = fluid.getFluidType();
                    tooltipLines.add(Component.translatable(type.getDescriptionId()).getVisualOrderText());
                }
            }
            guiGraphics.setTooltipForNextFrame(font, tooltipLines, mouseX, mouseY);
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(guiGraphics, mouseX, mouseY, partialTick);
        if (viewMode == ViewMode.BUILDER) {
            renderMarkInputGhosts(guiGraphics);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (viewMode == ViewMode.WEBSITE_LINK) {
            extractContents(guiGraphics, mouseX, mouseY, partialTick);
            extractTooltip(guiGraphics, mouseX, mouseY);
        } else if (viewMode != ViewMode.BUILDER) {
            extractContents(guiGraphics, mouseX, mouseY, partialTick);
            simulationScrollbar.render(guiGraphics, leftPos, topPos);
            extractCarriedItem(guiGraphics, mouseX, mouseY);
            extractSnapbackItem(guiGraphics);
            extractTooltip(guiGraphics, mouseX, mouseY);
        } else {
            super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (viewMode != ViewMode.BUILDER && event.isEscape()) {
            switchToBuilderView();
            return true;
        }
        return super.keyPressed(event);
    }

    private void togglePreview() {
        BlockPos builderPos = menu.getBlockPos();
        boolean enabling = !BuilderPreviewTracker.isPreviewActive(builderPos);
        if (enabling && isWebsitePattern() && !hasValidWebsiteDesign()) {
            websiteStatusMessage = Component.translatable("gui.colossal_reactors.builder.set_website_design");
            return;
        }
        if (enabling) {
            BuilderPreviewTracker.setPreviewActive(builderPos, true);
            BuilderPreviewTracker.clearMarkersForBuilder(builderPos);
        } else {
            BuilderPreviewTracker.setPreviewActive(builderPos, false);
        }
        previewButtonShowsHide = enabling;
        updatePreviewButtonLabel();
        lastPreviewSettingsHash = computePreviewSettingsHash();
        if (enabling) {
            BuilderPreviewTracker.seedWorldHash(minecraft.level, builderPos);
            BuilderPreviewTracker.noteRefreshRequested(builderPos);
        }
        ClientPacketDistributor.sendToServer(new BuilderPreviewTogglePayload(builderPos, enabling, false));
    }

    private void updatePreviewButtonLabel() {
        if (buttonPreview != null) {
            buttonPreview.setMessage(Component.translatable(
                    previewButtonShowsHide
                            ? "gui.colossal_reactors.turbine_builder.preview.hide"
                            : "gui.colossal_reactors.turbine_builder.preview"));
        }
    }

    @Override
    public void onClose() {
        simulationScrollbar.disposeButtons(this::removeWidget);
        menu.setHideAllSlotsForSimulationView(false);
        super.onClose();
    }
}
