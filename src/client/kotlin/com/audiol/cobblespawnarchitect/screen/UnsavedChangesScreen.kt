package com.audiol.cobblespawnarchitect.screen

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/**
 * A reusable "unsaved changes" popup with three options:
 *   - Save    → onSave() then leaves
 *   - Discard → onDiscard() then leaves
 *   - Cancel  → stays on the current screen
 */
class UnsavedChangesScreen(
    private val current: Screen,
    private val message: String = "You have unsaved changes.",
    private val onSave: () -> Unit,
    private val onDiscard: () -> Unit
) : Screen(Component.literal("Unsaved Changes")) {

    private val panelWidth = 300
    private val panelHeight = 120
    private val buttonWidth = 60
    private val buttonHeight = 20
    private val buttonSpacing = 8

    override fun init() {
        val panelX = (width - panelWidth) / 2
        val panelY = (height - panelHeight) / 2

        val totalButtonsWidth = buttonWidth * 3 + buttonSpacing * 2
        val buttonsStartX = panelX + (panelWidth - totalButtonsWidth) / 2
        val buttonY = panelY + panelHeight - buttonHeight - 12

        // Save
        addRenderableWidget(
            Button.builder(Component.literal("Save")) {
                onSave()
            }.bounds(buttonsStartX, buttonY, buttonWidth, buttonHeight).build()
        )

        // Discard
        addRenderableWidget(
            Button.builder(Component.literal("Discard")) {
                onDiscard()
            }.bounds(buttonsStartX + buttonWidth + buttonSpacing, buttonY, buttonWidth, buttonHeight).build()
        )

        // Cancel — just go back to the current screen, no action
        addRenderableWidget(
            Button.builder(Component.literal("Cancel")) {
                Minecraft.getInstance().setScreen(current)
            }.bounds(buttonsStartX + (buttonWidth + buttonSpacing) * 2, buttonY, buttonWidth, buttonHeight).build()
        )
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        // Escape = Cancel — go back to current screen
        if (keyCode == 256) {
            Minecraft.getInstance().setScreen(current)
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun render(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        val panelX = (width - panelWidth) / 2
        val panelY = (height - panelHeight) / 2

        // Blur + dim background
        renderBackground(g, mouseX, mouseY, delta)

        // Panel background
        g.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFF101010.toInt())

        // Border
        val borderColor = 0xFF3A3A3A.toInt()
        g.fill(panelX, panelY, panelX + panelWidth, panelY + 1, borderColor)
        g.fill(panelX, panelY + panelHeight - 1, panelX + panelWidth, panelY + panelHeight, borderColor)
        g.fill(panelX, panelY, panelX + 1, panelY + panelHeight, borderColor)
        g.fill(panelX + panelWidth - 1, panelY, panelX + panelWidth, panelY + panelHeight, borderColor)

        // Buttons rendered by super
        super.render(g, mouseX, mouseY, delta)

        // Text drawn AFTER super.render so it sits on top of everything
        g.drawCenteredString(
            font,
            Component.literal("Unsaved Changes").withStyle { it.withBold(true) },
            panelX + panelWidth / 2,
            panelY + 14,
            0xFFFFFF
        )

        g.drawCenteredString(
            font,
            message,
            panelX + panelWidth / 2,
            panelY + 34,
            0xBBBBBB
        )
    }

    override fun isPauseScreen() = false
}