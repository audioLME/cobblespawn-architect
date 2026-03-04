package com.audiol.cobblespawnarchitect.screen

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component
import kotlin.math.max
import kotlin.math.min

class SpawnEntrySettingsWidget(
    x: Int,
    y: Int,
    w: Int,
    h: Int,
    private val rowHeight: Int,
    private val state: SpawnEntryState,
    private val onOpenDropdown: (dropdown: DropdownWidget) -> Unit,
    private val onOpenEditBox: (rowIndex: Int, currentValue: String, prefix: String, onConfirm: (String) -> Unit) -> Unit
) : AbstractWidget(x, y, w, h, Component.empty()) {

    private val mc get() = Minecraft.getInstance()

    private val scrollbarWidth = 5
    private var scrollOffset = 0
    private var maxScroll = 0

    private var isDraggingScrollbar = false
    private var dragStartY = 0
    private var dragStartScroll = 0

    // Fixed-choice fields
    private val contextOptions = listOf("grounded", "seafloor", "underwater", "surface", "airborne")
    private val bucketOptions = listOf("common", "uncommon", "rare", "ultra-rare")

    // Row definitions:
    // Triple of (label, value lambda, field type)
    // FieldType drives what happens on click
    sealed class FieldType {
        object Locked : FieldType()                          // Type — not editable
        object IdSuffix : FieldType()                        // ID — edit suffix only
        object FormDropdown : FieldType()                    // Form — dropdown from species forms
        data class Dropdown(val options: List<String>) : FieldType()  // Context, Bucket
        object TextInput : FieldType()                       // Preset, Weight, Level
    }

    private data class Row(
        val label: String,
        val valueFn: () -> String,
        val type: FieldType
    )

    private val rows: List<Row> = listOf(
        Row("ID",      { state.workingEntry.get("id")?.asString ?: "—" },          FieldType.IdSuffix),
        Row("Form",    { state.selectedForm?.name ?: "Normal" },                    FieldType.FormDropdown),
        Row("Preset",  { state.workingEntry.getAsJsonArray("presets")
            ?.joinToString(", ") { it.asString } ?: "—" },                         FieldType.TextInput),
        Row("Type",    { state.workingEntry.get("type")?.asString ?: "—" },        FieldType.Locked),
        Row("Context", { state.context ?: "—" },                                   FieldType.Dropdown(contextOptions)),
        Row("Bucket",  { state.workingEntry.get("bucket")?.asString ?: "—" },      FieldType.Dropdown(bucketOptions)),
        Row("Level",   { state.workingEntry.get("level")?.asString ?: "—" },       FieldType.TextInput),
        Row("Weight",  { state.workingEntry.get("weight")?.asString ?: "—" },      FieldType.TextInput)
    )

    private val contentHeight get() = rows.size * rowHeight
    private val listWidth get() = width - scrollbarWidth - 2

    private val colorLabel = 0xBBBBBB
    private val colorValue = 0xFFFFFF
    private val colorLocked = 0x666666

    private fun clampScroll() {
        scrollOffset = min(max(scrollOffset, 0), maxScroll)
    }

    private fun thumbRect(): Pair<Int, Int> {
        if (maxScroll == 0) return Pair(y, height)
        val thumbHeight = ((height.toFloat() / contentHeight) * height)
            .toInt().coerceAtLeast(20)
        val thumbTop = y + ((scrollOffset.toFloat() / maxScroll) * (height - thumbHeight)).toInt()
        return Pair(thumbTop, thumbHeight)
    }

    // ── Input ──────────────────────────────────────────────────────────────

    override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (!isMouseOver(mouseX, mouseY)) return false
        scrollOffset -= (scrollY * rowHeight).toInt()
        clampScroll()
        return true
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isMouseOver(mouseX, mouseY)) return false

        // Scrollbar
        val sbX = x + listWidth + 2
        if (mouseX >= sbX && mouseX <= sbX + scrollbarWidth) {
            isDraggingScrollbar = true
            dragStartY = mouseY.toInt()
            dragStartScroll = scrollOffset
            return true
        }

        // Row click
        val relY = mouseY.toInt() - y + scrollOffset
        val index = relY / rowHeight
        if (index !in rows.indices) return true

        val row = rows[index]
        val rowScreenY = y + index * rowHeight - scrollOffset

        handleRowClick(index, row, rowScreenY)
        return true
    }

    private fun handleRowClick(index: Int, row: Row, rowScreenY: Int) {
        val dropdownX = x
        val dropdownY = rowScreenY + rowHeight
        val dropdownW = listWidth
        val dropdownH = 140

        when (val type = row.type) {
            is FieldType.Locked -> { /* do nothing */ }

            is FieldType.Dropdown -> {
                val current = row.valueFn()
                val dropdown = DropdownWidget(
                    x = dropdownX,
                    y = dropdownY,
                    w = dropdownW,
                    h = dropdownH,
                    options = type.options,
                    selected = current,
                    onSelect = { value ->
                        when (row.label) {
                            "Context" -> state.workingEntry.addProperty("context", value)
                            "Bucket"  -> state.workingEntry.addProperty("bucket", value)
                        }
                    },
                    onClose = {}
                )
                onOpenDropdown(dropdown)
            }

            is FieldType.FormDropdown -> {
                val formOptions = listOf("Normal") + state.availableForms.map { it.name }
                val current = state.selectedForm?.name ?: "Normal"
                val dropdown = DropdownWidget(
                    x = dropdownX,
                    y = dropdownY,
                    w = dropdownW,
                    h = dropdownH,
                    options = formOptions,
                    selected = current,
                    onSelect = { value ->
                        val form = state.availableForms.firstOrNull { it.name == value }
                        state.setForm(form)
                    },
                    onClose = {}
                )
                onOpenDropdown(dropdown)
            }

            is FieldType.IdSuffix -> {
                val currentId = state.workingEntry.get("id")?.asString ?: ""
                val prefix = state.species.name.lowercase() + "-"
                val currentSuffix = if (currentId.startsWith(prefix)) currentId.removePrefix(prefix) else currentId
                onOpenEditBox(index, currentSuffix, prefix) { newSuffix ->
                    val newId = "$prefix$newSuffix"
                    state.workingEntry.addProperty("id", newId)
                }
            }

            is FieldType.TextInput -> {
                val current = row.valueFn()
                onOpenEditBox(index, current, "") { newValue ->
                    when (row.label) {
                        "Preset" -> {
                            val arr = com.google.gson.JsonArray()
                            if (newValue.isNotBlank()) arr.add(newValue.trim())
                            state.workingEntry.add("presets", arr)
                        }
                        "Level"  -> state.workingEntry.addProperty("level", newValue)
                        "Weight" -> newValue.toDoubleOrNull()?.let {
                            state.workingEntry.addProperty("weight", it)
                        }
                    }
                }
            }
        }
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean {
        if (!isDraggingScrollbar || maxScroll == 0) return false
        val (_, thumbHeight) = thumbRect()
        val trackHeight = height - thumbHeight
        val delta = mouseY.toInt() - dragStartY
        scrollOffset = dragStartScroll + ((delta.toFloat() / trackHeight) * maxScroll).toInt()
        clampScroll()
        return true
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        isDraggingScrollbar = false
        return super.mouseReleased(mouseX, mouseY, button)
    }

    // ── Rendering ──────────────────────────────────────────────────────────

    override fun renderWidget(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        maxScroll = max(0, contentHeight - height)

        g.enableScissor(x, y, x + width, y + height)

        var yCursor = y - scrollOffset
        val valueX = x + listWidth / 2

        rows.forEachIndexed { index, row ->
            val rowY = yCursor
            val isLocked = row.type is FieldType.Locked

            // Alternating row tint
            if (index % 2 != 0) {
                g.fill(x, rowY, x + listWidth, rowY + rowHeight, 0x0AFFFFFF)
            }

            // Hover highlight for clickable rows
            val isHovered = !isLocked &&
                    mouseX >= x && mouseX < x + listWidth &&
                    mouseY >= rowY && mouseY < rowY + rowHeight
            if (isHovered) {
                g.fill(x, rowY, x + listWidth, rowY + rowHeight, 0x18FFFFFF)
            }

            val textY = rowY + (rowHeight - 8) / 2

            // Label
            g.drawString(mc.font, row.label, x + 4, textY, colorLabel, false)

            // Value
            val value = try { row.valueFn() } catch (e: Exception) { "?" }
            val valueColor = if (isLocked) colorLocked else colorValue
            g.drawString(mc.font, value, valueX, textY, valueColor, false)

            // Arrow indicator for dropdown/editable rows
            if (!isLocked) {
                val arrow = when (row.type) {
                    is FieldType.Dropdown, is FieldType.FormDropdown -> "▼"
                    else -> "✎"
                }
                g.drawString(mc.font, arrow, x + listWidth - 12, textY, 0x666666, false)
            }

            yCursor += rowHeight
        }

        g.disableScissor()

        // Scrollbar track
        val sbX = x + listWidth + 2
        g.fill(sbX, y, sbX + scrollbarWidth, y + height, 0xFF1A1A1A.toInt())

        // Scrollbar thumb
        if (maxScroll > 0) {
            val (thumbTop, thumbHeight) = thumbRect()
            val color = if (isDraggingScrollbar) 0xFF6AAFE6.toInt() else 0xFF4A90E2.toInt()
            g.fill(sbX, thumbTop, sbX + scrollbarWidth, thumbTop + thumbHeight, color)
        }
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {}
}