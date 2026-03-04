package com.audiol.cobblespawnarchitect.screen

import com.google.gson.JsonObject
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component

class SpawnEntryListWidget(
    private val owner: SpawnPoolEditorScreen,
    x: Int,
    y: Int,
    w: Int,
    h: Int
) : AbstractWidget(x, y, w, h, Component.empty()) {

    private val mc get() = Minecraft.getInstance()

    var entries: List<JsonObject> = emptyList()
        private set

    private var scrollOffset = 0
    private val itemH = 22
    private val scrollbarW = 5

    private var isDraggingScrollbar = false
    private var dragStartY = 0
    private var dragStartScroll = 0

    // ── Public API ─────────────────────────────────────────────

    fun updateEntries(list: List<JsonObject>) {
        entries = list
        scrollOffset = 0
    }

    // ── Layout Helpers ─────────────────────────────────────────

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

    // ── Input ──────────────────────────────────────────────────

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
            owner.setSelectedEntry(entries[index])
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

    // ── Rendering ──────────────────────────────────────────────

    override fun renderWidget(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {

        g.enableScissor(x, y, x + width, y + height)

        if (entries.isEmpty()) {
            g.disableScissor()
            g.drawCenteredString(mc.font, "No entries", x + width / 2, y + height / 2 - 4, 0x555555)
            return
        }

        val firstIdx = (scrollOffset / itemH).coerceAtLeast(0)
        val lastIdx = ((scrollOffset + height) / itemH + 1).coerceAtMost(entries.size - 1)

        for (i in firstIdx..lastIdx) {
            val entry = entries[i]
            val rowY = y + i * itemH - scrollOffset
            val rowX = x
            val isSelected = owner.isSelected(entry)
            val isHovered = mouseX >= rowX && mouseX <= rowX + listW &&
                    mouseY >= rowY && mouseY <= rowY + itemH

            if (isSelected) {
                g.fill(rowX, rowY, rowX + 2, rowY + itemH, 0xFF4A90E2.toInt())
                g.fill(rowX + 2, rowY, rowX + listW, rowY + itemH, 0x221E3A6E)
            } else if (isHovered) {
                g.fill(rowX, rowY, rowX + listW, rowY + itemH, 0x22FFFFFF)
            }

            val id = entry.get("id")?.asString ?: "unknown"

            g.drawString(
                mc.font,
                id,
                rowX + 8,
                rowY + (itemH - 8) / 2,
                if (isSelected) 0xFFFFFF else 0xBBBBBB,
                false
            )
        }

        g.disableScissor()

        // Scrollbar
        val sbX = x + listW + 2
        g.fill(sbX, y, sbX + scrollbarW, y + height, 0xFF1A1A1A.toInt())

        if (maxScroll > 0) {
            val (thumbTop, thumbH) = thumbRect()
            val thumbColor = if (isDraggingScrollbar) 0xFF6AAFE6.toInt() else 0xFF4A90E2.toInt()
            g.fill(sbX, thumbTop, sbX + scrollbarW, thumbTop + thumbH, thumbColor)
        }
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {}
}