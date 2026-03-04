package com.audiol.cobblespawnarchitect.screen

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component
import kotlin.math.max
import kotlin.math.min

/**
 * A reusable dropdown overlay with search + scrollable list.
 *
 * Usage:
 *   val dropdown = DropdownWidget(
 *       x = rowX,
 *       y = rowY + rowHeight,   // appears below the clicked row
 *       w = 160,
 *       h = 120,
 *       options = listOf("common", "uncommon", "rare", "ultra-rare"),
 *       selected = "common",
 *       onSelect = { value ->
 *           // apply value to state
 *       },
 *       onClose = {
 *           // remove this widget from parent
 *       }
 *   )
 *
 * The parent screen is responsible for:
 *   - Adding this widget via addRenderableWidget()
 *   - Removing it in onClose callback
 *   - Rendering it last so it appears on top (add after other widgets)
 */
class DropdownWidget(
    x: Int,
    y: Int,
    w: Int,
    h: Int,
    private val options: List<String>,
    private val selected: String?,
    private val onSelect: (String) -> Unit,
    private val onClose: () -> Unit
) : AbstractWidget(x, y, w, h, Component.empty()) {

    private val mc get() = Minecraft.getInstance()

    // Layout
    private val searchBarHeight = 20
    private val itemHeight = 18
    private val scrollbarWidth = 4
    private val padding = 4

    // Search
    private var searchText = ""
    private var filteredOptions: List<String> = options

    // Scroll
    private var scrollOffset = 0
    private var isDraggingScrollbar = false
    private var dragStartY = 0
    private var dragStartScroll = 0

    // Search cursor blink
    private var cursorVisible = true
    private var cursorTimer = 0L

    private val listY get() = y + searchBarHeight + 2
    private val listHeight get() = height - searchBarHeight - 2
    private val listWidth get() = width - scrollbarWidth - 2
    private val contentHeight get() = filteredOptions.size * itemHeight
    private val maxScroll get() = max(0, contentHeight - listHeight)

    private fun clampScroll() {
        scrollOffset = scrollOffset.coerceIn(0, maxScroll)
    }

    private fun thumbRect(): Pair<Int, Int> {
        if (maxScroll == 0) return Pair(listY, listHeight)
        val thumbH = ((listHeight.toFloat() / contentHeight) * listHeight).toInt().coerceAtLeast(12)
        val thumbTop = listY + ((scrollOffset.toFloat() / maxScroll) * (listHeight - thumbH)).toInt()
        return Pair(thumbTop, thumbH)
    }

    private fun updateFilter() {
        filteredOptions = if (searchText.isBlank()) options
        else options.filter { it.contains(searchText, ignoreCase = true) }
        scrollOffset = 0
    }

    // ── Input ──────────────────────────────────────────────────────────────

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (!isMouseOver(mouseX, mouseY)) return false
        scrollOffset -= (scrollY * itemHeight).toInt()
        clampScroll()
        return true
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        // Click outside → close
        if (!isMouseOver(mouseX, mouseY)) {
            onClose()
            return false
        }

        val sbX = x + listWidth + 2

        // Scrollbar click
        if (mouseX >= sbX && mouseY >= listY && mouseY <= listY + listHeight) {
            isDraggingScrollbar = true
            dragStartY = mouseY.toInt()
            dragStartScroll = scrollOffset
            return true
        }

        // Click in list area → select item
        if (mouseY >= listY && mouseY <= listY + listHeight && mouseX < sbX) {
            val relY = mouseY.toInt() - listY + scrollOffset
            val index = relY / itemHeight
            if (index in filteredOptions.indices) {
                onSelect(filteredOptions[index])
                onClose()
            }
            return true
        }

        // Click in search bar — consumed, handled by keyPressed
        return true
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean {
        if (!isDraggingScrollbar || maxScroll == 0) return false
        val (_, thumbH) = thumbRect()
        val trackH = listHeight - thumbH
        val delta = mouseY.toInt() - dragStartY
        scrollOffset = dragStartScroll + ((delta.toFloat() / trackH) * maxScroll).toInt()
        clampScroll()
        return true
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        isDraggingScrollbar = false
        return super.mouseReleased(mouseX, mouseY, button)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        when (keyCode) {
            256 -> { onClose(); return true } // Escape
            259 -> { // Backspace
                if (searchText.isNotEmpty()) {
                    searchText = searchText.dropLast(1)
                    updateFilter()
                }
                return true
            }
        }
        return false
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        if (chr.isLetterOrDigit() || chr == '-' || chr == '_' || chr == ' ') {
            searchText += chr
            updateFilter()
            return true
        }
        return false
    }

    // ── Rendering ──────────────────────────────────────────────────────────

    override fun renderWidget(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        // Cursor blink
        val now = System.currentTimeMillis()
        if (now - cursorTimer > 500) {
            cursorVisible = !cursorVisible
            cursorTimer = now
        }

        // Panel background
        g.fill(x, y, x + width, y + height, 0xFF1A1A1A.toInt())

        // Border
        val border = 0xFF3A3A3A.toInt()
        g.fill(x, y, x + width, y + 1, border)
        g.fill(x, y + height - 1, x + width, y + height, border)
        g.fill(x, y, x + 1, y + height, border)
        g.fill(x + width - 1, y, x + width, y + height, border)

        // Search bar background
        g.fill(x + 1, y + 1, x + width - 1, y + searchBarHeight + 1, 0xFF101010.toInt())

        // Search icon placeholder + text
        val searchDisplay = if (searchText.isEmpty()) "§7search..." else searchText
        val cursor = if (cursorVisible && searchText.isNotEmpty()) "|" else ""
        g.drawString(mc.font, searchDisplay + cursor, x + padding + 2, y + (searchBarHeight - 8) / 2 + 1, 0xFFFFFF, false)

        // Divider below search bar
        g.fill(x, y + searchBarHeight + 1, x + width, y + searchBarHeight + 2, border)

        // List items
        g.enableScissor(x, listY, x + listWidth, listY + listHeight)

        val firstIdx = (scrollOffset / itemHeight).coerceAtLeast(0)
        val lastIdx = ((scrollOffset + listHeight) / itemHeight + 1).coerceAtMost(filteredOptions.size - 1)

        for (i in firstIdx..lastIdx) {
            val option = filteredOptions[i]
            val itemY = listY + i * itemHeight - scrollOffset
            val isSelected = option == selected
            val isHovered = mouseX >= x && mouseX < x + listWidth &&
                    mouseY >= itemY && mouseY < itemY + itemHeight

            when {
                isSelected -> g.fill(x + 1, itemY, x + listWidth, itemY + itemHeight, 0x334A90E2)
                isHovered  -> g.fill(x + 1, itemY, x + listWidth, itemY + itemHeight, 0x22FFFFFF)
            }

            val textY = itemY + (itemHeight - 8) / 2
            g.drawString(mc.font, option, x + padding + 2, textY, if (isSelected) 0x4A90E2 else 0xDDDDDD, false)

            // Checkmark for selected
            if (isSelected) {
                g.drawString(mc.font, "✔", x + listWidth - 12, textY, 0x4A90E2, false)
            }
        }

        g.disableScissor()

        // Empty state
        if (filteredOptions.isEmpty()) {
            g.drawCenteredString(mc.font, "No results", x + listWidth / 2, listY + listHeight / 2 - 4, 0x555555)
        }

        // Scrollbar track
        val sbX = x + listWidth + 2
        g.fill(sbX, listY, sbX + scrollbarWidth, listY + listHeight, 0xFF101010.toInt())

        // Scrollbar thumb
        if (maxScroll > 0) {
            val (thumbTop, thumbH) = thumbRect()
            val thumbColor = if (isDraggingScrollbar) 0xFF6AAFE6.toInt() else 0xFF4A90E2.toInt()
            g.fill(sbX, thumbTop, sbX + scrollbarWidth, thumbTop + thumbH, thumbColor)
        }
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {}
}