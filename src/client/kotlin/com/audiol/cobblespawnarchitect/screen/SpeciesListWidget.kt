package com.audiol.cobblespawnarchitect.screen

import com.cobblemon.mod.common.pokemon.Species
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component

/**
 * Hand-rolled scissored scroll list.
 * No AbstractSelectionList, no config libs — zero positioning surprises.
 *
 * Supports:
 *  - Mouse wheel scrolling
 *  - Click-drag on the scrollbar
 *  - Click entry to select
 */
class SpeciesListWidget(
    private val owner: SpeciesSelectionScreen,
    x: Int,
    y: Int,
    w: Int,
    h: Int
) : AbstractWidget(x, y, w, h, Component.empty()) {

    private val mc get() = Minecraft.getInstance()

    var entries: List<Species> = emptyList()
        private set

    private var scrollOffset = 0
    private val itemH = 22
    private val scrollbarW = 5

    // Scrollbar drag state
    private var isDraggingScrollbar = false
    private var dragStartY = 0
    private var dragStartScroll = 0

    // ── Public API ────────────────────────────────────────────────────────

    fun updateFilter(species: List<Species>) {
        entries = species
        scrollOffset = 0
    }

    // ── Layout helpers ────────────────────────────────────────────────────

    private val contentH get() = entries.size * itemH
    private val maxScroll get() = (contentH - height).coerceAtLeast(0)
    private val listW get() = width - scrollbarW - 2

    private fun clampScroll() {
        scrollOffset = scrollOffset.coerceIn(0, maxScroll)
    }

    private fun thumbRect(): Pair<Int, Int> {
        if (maxScroll == 0) return Pair(y, height)
        val thumbH = ((height.toFloat() / contentH) * height).toInt().coerceAtLeast(20)
        val thumbTop = y + ((scrollOffset.toFloat() / maxScroll) * (height - thumbH)).toInt()
        return Pair(thumbTop, thumbH)
    }

    private fun isOverScrollbar(mx: Double, my: Double): Boolean {
        val sbX = x + listW + 2
        return mx >= sbX && mx <= sbX + scrollbarW && my >= y && my <= y + height
    }

    // ── Input ─────────────────────────────────────────────────────────────

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (!isMouseOver(mouseX, mouseY)) return false
        scrollOffset -= (scrollY * itemH * 2.5).toInt()
        clampScroll()
        return true
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isMouseOver(mouseX, mouseY)) return false

        if (isOverScrollbar(mouseX, mouseY)) {
            isDraggingScrollbar = true
            dragStartY = mouseY.toInt()
            dragStartScroll = scrollOffset
            return true
        }

        val relY = mouseY.toInt() - y + scrollOffset
        val index = relY / itemH
        if (index in entries.indices) {
            owner.setSelectedSpecies(entries[index])
        }
        return true
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean {
        if (!isDraggingScrollbar) return false
        if (maxScroll == 0) return true
        val (_, thumbH) = thumbRect()
        val trackH = height - thumbH
        val delta = mouseY.toInt() - dragStartY
        scrollOffset = dragStartScroll + ((delta.toFloat() / trackH) * maxScroll).toInt()
        clampScroll()
        return true
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        isDraggingScrollbar = false
        return super.mouseReleased(mouseX, mouseY, button)
    }

    // ── Rendering ─────────────────────────────────────────────────────────

    override fun renderWidget(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        g.enableScissor(x, y, x + width, y + height)

        if (entries.isEmpty()) {
            g.disableScissor()
            g.drawCenteredString(mc.font, "No results", x + width / 2, y + height / 2 - 4, 0x555555)
            return
        }

        val firstIdx = (scrollOffset / itemH).coerceAtLeast(0)
        val lastIdx = ((scrollOffset + height) / itemH + 1).coerceAtMost(entries.size - 1)

        for (i in firstIdx..lastIdx) {
            val species = entries[i]
            val rowY = y + i * itemH - scrollOffset
            val rowX = x
            val isSelected = owner.getSelectedSpecies() == species
            val isHovered = mouseX >= rowX && mouseX <= rowX + listW &&
                    mouseY >= rowY && mouseY <= rowY + itemH

            if (isSelected) {
                g.fill(rowX, rowY, rowX + 2, rowY + itemH, 0xFF2ECC71.toInt())
                g.fill(rowX + 2, rowY, rowX + listW, rowY + itemH, 0x222ECC71)
            } else if (isHovered) {
                g.fill(rowX, rowY, rowX + listW, rowY + itemH, 0x22FFFFFF)
            }

            g.drawString(
                mc.font, "#%04d".format(species.nationalPokedexNumber),
                rowX + 4, rowY + (itemH - 8) / 2, 0x3FAF5F, false
            )

            val nameColor = if (isSelected) 0xFFFFFF else 0xBBBBBB
            g.drawString(
                mc.font, species.name,
                rowX + 42, rowY + (itemH - 8) / 2, nameColor, false
            )
        }

        // Use g.disableScissor() NOT RenderSystem.disableScissor() to keep GuiGraphics state in sync
        g.disableScissor()

        // Scrollbar track
        val sbX = x + listW + 2
        g.fill(sbX, y, sbX + scrollbarW, y + height, 0xFF1A1A1A.toInt())

        // Scrollbar thumb
        if (maxScroll > 0) {
            val (thumbTop, thumbH) = thumbRect()
            val thumbColor = if (isDraggingScrollbar)
                0xFF2ECC71.toInt()   // brighter while dragging
            else
                0xFF27AE60.toInt()   // normal green
            g.fill(sbX, thumbTop, sbX + scrollbarW, thumbTop + thumbH, thumbColor)
        }
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {}
}