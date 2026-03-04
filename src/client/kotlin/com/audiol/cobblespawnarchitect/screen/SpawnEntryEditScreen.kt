package com.audiol.cobblespawnarchitect.screen

import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget
import com.cobblemon.mod.common.pokemon.RenderablePokemon
import com.cobblemon.mod.common.pokemon.Species
import com.google.gson.JsonObject
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Checkbox
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack

class SpawnEntryEditScreen(
    private val species: Species,
    private val entry: JsonObject,
    private val parent: Screen
) : Screen(Component.empty()) {

    private lateinit var state: SpawnEntryState

    private val contentPadding = 20
    private val columnGap = 20
    private val bottomBarHeight = 80
    private val buttonHeight = 20
    private val rowHeight = 26
    private val buttonSpacing = 8
    private val rowSpacing = 6

    private var rootLeft = 0
    private var rootTop = 0
    private var rootWidth = 0
    private var rootHeight = 0

    private val headerHeight = 28
    private val breadcrumbHeight = 22
    private val dividerHeight = 1

    private var contentTop = 0
    private var contentBottom = 0

    private var leftColumnX = 0
    private var leftColumnWidth = 0
    private var rightColumnX = 0
    private var rightColumnWidth = 0

    private lateinit var modelWidget: ModelWidget
    private lateinit var settingsWidget: SpawnEntrySettingsWidget

    private lateinit var resetButton: Button
    private lateinit var shinyCheckbox: Checkbox

    private lateinit var multipliersButton: Button
    private lateinit var conditionsButton: Button
    private lateinit var extrasButton: Button

    private lateinit var cancelButton: Button
    private lateinit var saveButton: Button

    // Active overlay widgets — only one open at a time
    private var activeDropdown: DropdownWidget? = null
    private var activeEditBox: EditBox? = null
    private var activeEditConfirm: ((String) -> Unit)? = null
    private var activeEditPrefix: String = ""

    override fun init() {
        clearWidgets()

        if (!::state.isInitialized) {
            state = SpawnEntryState(species, entry)
        }

        // Clear any overlays on re-init
        activeDropdown = null
        activeEditBox = null
        activeEditConfirm = null

        calculateLayout()
        calculateColumns()

        setupResetButton()
        setupBottomRows()
        setupAlwaysShiny()
        setupPreview()
        setupSettingsWidget()
    }

    // ── Leave guard ────────────────────────────────────────────────────────

    private fun tryLeave() {
        if (state.hasUnsavedChanges()) {
            Minecraft.getInstance().setScreen(
                UnsavedChangesScreen(
                    current = this,
                    message = "Discard changes to this entry?",
                    onSave = {
                        saveEntry()
                        Minecraft.getInstance().setScreen(parent)
                    },
                    onDiscard = {
                        Minecraft.getInstance().setScreen(parent)
                    }
                )
            )
        } else {
            Minecraft.getInstance().setScreen(parent)
        }
    }

    private fun saveEntry() {
        state.normalizeEntry()
        entry.entrySet().clear()
        state.workingEntry.entrySet().forEach {
            entry.add(it.key, it.value.deepCopy())
        }
    }

    // ── Overlay management ─────────────────────────────────────────────────

    private fun closeOverlays() {
        activeDropdown?.let { removeWidget(it) }
        activeDropdown = null
        activeEditBox?.let { removeWidget(it) }
        activeEditBox = null
        activeEditConfirm = null
        activeEditPrefix = ""
    }

    private fun openDropdown(dropdown: DropdownWidget) {
        closeOverlays()
        val closeable = DropdownWidget(
            x = dropdown.x,
            y = dropdown.y,
            w = dropdown.width,
            h = dropdown.height,
            options = dropdown.let {
                // Re-extract options via reflection workaround — just re-open correctly via widget
                emptyList()
            },
            selected = null,
            onSelect = {},
            onClose = { closeOverlays() }
        )
        // Use the dropdown directly since it already has correct options/callbacks
        // We just need to wire onClose properly — rebuild it cleanly
        activeDropdown = dropdown
        addRenderableWidget(dropdown)
    }

    private fun openEditBox(rowIndex: Int, currentValue: String, prefix: String, onConfirm: (String) -> Unit) {
        closeOverlays()

        val boxX = leftColumnX + leftColumnWidth / 2
        val boxY = contentTop + 10 + rowIndex * rowHeight - 4  // rough alignment to row
        val boxW = leftColumnWidth / 2 - 10
        val boxH = rowHeight - 4

        val editBox = EditBox(font, boxX, boxY, boxW, boxH, Component.empty())
        editBox.value = currentValue
        editBox.setMaxLength(64)
        editBox.isFocused = true

        activeEditBox = editBox
        activeEditConfirm = onConfirm
        activeEditPrefix = prefix

        addRenderableWidget(editBox)
    }

    // ── Layout ─────────────────────────────────────────────────────────────

    private fun calculateLayout() {
        val marginX = (width * 0.05f).toInt()
        val marginY = (height * 0.05f).toInt()

        rootLeft = marginX
        rootTop = marginY
        rootWidth = width - marginX * 2
        rootHeight = height - marginY * 2

        contentTop = rootTop + headerHeight + breadcrumbHeight + dividerHeight
        contentBottom = rootTop + rootHeight - bottomBarHeight
    }

    private fun calculateColumns() {
        val usableWidth = rootWidth - contentPadding * 2

        leftColumnWidth = (usableWidth * 0.65f).toInt()
        rightColumnWidth = usableWidth - leftColumnWidth - columnGap

        leftColumnX = rootLeft + contentPadding
        rightColumnX = leftColumnX + leftColumnWidth + columnGap
    }

    // ── Widget setup ───────────────────────────────────────────────────────

    private fun setupResetButton() {
        resetButton = Button.builder(Component.literal("Reset Entry")) {
            state.reset()
            modelWidget.pokemon = RenderablePokemon(species, state.renderAspects, ItemStack.EMPTY)
            init()
        }.bounds(
            rightColumnX,
            contentTop + 10,
            rightColumnWidth,
            buttonHeight
        ).build()

        addRenderableWidget(resetButton)
    }

    private fun setupAlwaysShiny() {
        shinyCheckbox = Checkbox.builder(
            Component.literal("Always Shiny"),
            font
        ).pos(
            rightColumnX,
            extrasButton.y - 20 - 6
        ).selected(state.alwaysShiny)
            .onValueChange { _, value ->
                state.setShiny(value)
                modelWidget.pokemon = RenderablePokemon(species, state.renderAspects, ItemStack.EMPTY)
            }
            .build()

        addRenderableWidget(shinyCheckbox)
    }

    private fun setupPreview() {
        val containerTop = resetButton.y + resetButton.height + 6
        val containerBottom = shinyCheckbox.y - 6
        val containerHeight = containerBottom - containerTop
        val containerWidth = rightColumnWidth
        val dividerColor = 0xFF2A2A2A.toInt()

        addRenderableOnly(object :
            net.minecraft.client.gui.components.AbstractWidget(
                rightColumnX,
                containerTop,
                containerWidth,
                containerHeight,
                Component.empty()
            ) {
            override fun renderWidget(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
                g.fill(x, y, x + width, y + height, 0xFF1A1A1A.toInt())
                g.fill(x, y, x + width, y + 1, dividerColor)
                g.fill(x, y + height - 1, x + width, y + height, dividerColor)
                g.fill(x, y, x + 1, y + height, dividerColor)
                g.fill(x + width - 1, y, x + width, y + height, dividerColor)
            }
            override fun updateWidgetNarration(output: net.minecraft.client.gui.narration.NarrationElementOutput) {}
        })

        modelWidget = ModelWidget(
            pX = rightColumnX + 4,
            pY = containerTop + 4,
            pWidth = containerWidth - 8,
            pHeight = containerHeight - 8,
            pokemon = RenderablePokemon(species, state.renderAspects, ItemStack.EMPTY),
            baseScale = containerWidth * 0.018f,
            rotationY = 30f,
            offsetY = containerHeight * 0.10,
            shouldFollowCursor = true
        )

        addRenderableOnly(modelWidget)
    }

    private fun setupSettingsWidget() {
        settingsWidget = SpawnEntrySettingsWidget(
            x = leftColumnX,
            y = contentTop + 10,
            w = leftColumnWidth,
            h = contentBottom - contentTop - 20,
            rowHeight = rowHeight,
            state = state,
            onOpenDropdown = { dropdown ->
                openDropdown(dropdown)
            },
            onOpenEditBox = { rowIndex, currentValue, prefix, onConfirm ->
                openEditBox(rowIndex, currentValue, prefix, onConfirm)
            }
        )
        addRenderableWidget(settingsWidget)
    }

    private fun setupBottomRows() {
        val totalWidth = rootWidth - contentPadding * 2
        val buttonWidth = (totalWidth - buttonSpacing * 2) / 3
        val startX = rootLeft + contentPadding

        val bottomY = rootTop + rootHeight - buttonHeight - 12

        cancelButton = Button.builder(Component.literal("Cancel (ESC)")) {
            tryLeave()
        }.bounds(startX, bottomY, buttonWidth, buttonHeight).build()

        saveButton = Button.builder(Component.literal("Save & Back")) {
            saveEntry()
            Minecraft.getInstance().setScreen(parent)
        }.bounds(startX + (buttonWidth + buttonSpacing) * 2, bottomY, buttonWidth, buttonHeight).build()

        val actionRowY = bottomY - buttonHeight - rowSpacing

        multipliersButton = Button.builder(Component.literal("Weight Multipliers")) {}
            .bounds(startX, actionRowY, buttonWidth, buttonHeight).build()

        conditionsButton = Button.builder(Component.literal("Conditions")) {}
            .bounds(startX + buttonWidth + buttonSpacing, actionRowY, buttonWidth, buttonHeight).build()

        extrasButton = Button.builder(Component.literal("Extras")) {}
            .bounds(startX + (buttonWidth + buttonSpacing) * 2, actionRowY, buttonWidth, buttonHeight).build()

        addRenderableWidget(multipliersButton)
        addRenderableWidget(conditionsButton)
        addRenderableWidget(extrasButton)
        addRenderableWidget(cancelButton)
        addRenderableWidget(saveButton)
    }

    // ── Input ──────────────────────────────────────────────────────────────

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        // If edit box is open, Enter confirms, Escape cancels
        if (activeEditBox != null) {
            when (keyCode) {
                257, 335 -> { // Enter / numpad Enter
                    val value = activeEditBox!!.value
                    activeEditConfirm?.invoke(activeEditPrefix + value)
                    // Refresh model if form changed
                    modelWidget.pokemon = RenderablePokemon(species, state.renderAspects, ItemStack.EMPTY)
                    closeOverlays()
                    return true
                }
                256 -> { // Escape
                    closeOverlays()
                    return true
                }
            }
            return activeEditBox!!.keyPressed(keyCode, scanCode, modifiers)
        }

        // If dropdown is open, let it handle Escape
        if (activeDropdown != null) {
            if (keyCode == 256) {
                closeOverlays()
                return true
            }
            return activeDropdown!!.keyPressed(keyCode, scanCode, modifiers)
        }

        if (keyCode == 256) {
            tryLeave()
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        if (activeEditBox != null) return activeEditBox!!.charTyped(chr, modifiers)
        if (activeDropdown != null) return activeDropdown!!.charTyped(chr, modifiers)
        return super.charTyped(chr, modifiers)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        // If dropdown open and click is outside it → close
        if (activeDropdown != null && !activeDropdown!!.isMouseOver(mouseX, mouseY)) {
            closeOverlays()
            return true
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

    // ── Rendering ──────────────────────────────────────────────────────────

    override fun render(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        renderBackground(g, mouseX, mouseY, delta)
        g.fill(rootLeft, rootTop, rootLeft + rootWidth, rootTop + rootHeight, 0xCC101010.toInt())
        super.render(g, mouseX, mouseY, delta)
        drawOverlay(g)
    }

    private fun drawOverlay(g: GuiGraphics) {
        val title = Component.literal("Edit Spawn Entry").withStyle { it.withBold(true) }
        g.drawCenteredString(font, title, rootLeft + rootWidth / 2, rootTop + 8, 0xFFFFFF)

        val breadcrumb = "Species / #%04d %s / Edit Entry".format(
            species.nationalPokedexNumber,
            species.name
        )

        g.drawCenteredString(font, breadcrumb, rootLeft + rootWidth / 2, rootTop + headerHeight + 6, 0xBBBBBB)

        g.fill(
            rootLeft,
            rootTop + headerHeight + breadcrumbHeight,
            rootLeft + rootWidth,
            rootTop + headerHeight + breadcrumbHeight + 1,
            0xFF2A2A2A.toInt()
        )
    }

    override fun resize(minecraft: Minecraft, width: Int, height: Int) {
        super.resize(minecraft, width, height)
        init()
    }

    override fun isPauseScreen() = false
}