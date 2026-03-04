package com.audiol.cobblespawnarchitect.screen

import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget
import com.cobblemon.mod.common.pokemon.RenderablePokemon
import com.cobblemon.mod.common.pokemon.Species
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import com.audiol.cobblespawnarchitect.editor.SpawnFileLoader
import com.audiol.cobblespawnarchitect.editor.SpawnFileSession

class SpawnPoolEditorScreen(
    private val species: Species,
    private val parent: Screen
) : Screen(Component.empty()) {

    private var renderablePokemon: RenderablePokemon? = null
    private lateinit var modelWidget: ModelWidget

    private var session: SpawnFileSession? = null
    private val spawnEntries = mutableListOf<JsonObject>()
    private var selectedEntry: JsonObject? = null

    private lateinit var entryList: SpawnEntryListWidget

    private lateinit var saveButton: Button
    private lateinit var resetButton: Button
    private lateinit var restoreButton: Button

    private var rootLeft = 0
    private var rootTop = 0
    private var rootWidth = 0
    private var rootHeight = 0

    private val headerHeight = 28
    private val breadcrumbHeight = 22
    private val dividerHeight = 1

    private var contentTop = 0
    private var contentHeight = 0

    private var leftWidth = 0
    private var rightX = 0

    // ─────────────────────────────
    // Leave guard
    // ─────────────────────────────

    override fun onClose() {
        tryLeave()
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (keyCode == 256) {
            tryLeave()
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    private fun tryLeave() {
        if (session?.hasUnsavedChanges() == true) {
            Minecraft.getInstance().setScreen(
                UnsavedChangesScreen(
                    current = this,
                    message = "You have unsaved changes to this spawn file.",
                    onSave = {
                        session?.saveWithBackup()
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

    fun isSelected(entry: JsonObject): Boolean {
        return selectedEntry == entry
    }

    // ─────────────────────────────
    // Init
    // ─────────────────────────────

    override fun init() {
        clearWidgets()
        calculateLayout()

        // Only create session once — preserve unsaved changes across init() calls
        if (session == null) {
            session = SpawnFileLoader.createSessionByDex(species.nationalPokedexNumber)
            rebuildEntriesFromSession()
        }

        leftWidth = (rootWidth * 0.40f).toInt()
        rightX = rootLeft + leftWidth

        val previewWidth = rootWidth - leftWidth - 40
        val previewHeight = (contentHeight * 0.65f).toInt()
        val previewX = rightX + 20
        val previewY = contentTop + 40

        renderablePokemon = RenderablePokemon(
            species,
            species.standardForm.aspects.toSet(),
            ItemStack.EMPTY
        )

        modelWidget = ModelWidget(
            pX = previewX,
            pY = previewY,
            pWidth = previewWidth,
            pHeight = previewHeight,
            pokemon = renderablePokemon!!,
            baseScale = (previewHeight * 0.020f),
            rotationY = 35f,
            offsetY = previewHeight * 0.1,
            shouldFollowCursor = true
        )

        addRenderableOnly(modelWidget)
        selectedEntry?.let { updatePreviewFromEntry(it) }

        val listTop = contentTop + 10
        val listHeight = rootTop + rootHeight - 60 - listTop

        entryList = SpawnEntryListWidget(this, rootLeft + 10, listTop, leftWidth - 20, listHeight)
        entryList.updateEntries(spawnEntries)
        addRenderableWidget(entryList)

        val bottomY = rootTop + rootHeight - 36
        val buttonWidth = (leftWidth - 40) / 3

        val addButton = Button.builder(Component.literal("Add")) {
            createNewEntry()
            entryList.updateEntries(spawnEntries)
        }.bounds(rootLeft + 10, bottomY, buttonWidth, 20).build()

        val duplicateButton = Button.builder(Component.literal("Duplicate")) {
            selectedEntry?.let {
                val clone = JsonParser.parseString(it.toString()).asJsonObject
                clone.addProperty(
                    "id",
                    generateNextId(it.get("id")?.asString ?: species.name.lowercase())
                )
                spawnEntries.add(clone)
                pushEntriesToSession()
                entryList.updateEntries(spawnEntries)
            }
        }.bounds(rootLeft + 20 + buttonWidth, bottomY, buttonWidth, 20).build()

        val deleteButton = Button.builder(Component.literal("Delete")) {
            selectedEntry?.let {
                spawnEntries.remove(it)
                pushEntriesToSession()
                selectedEntry = spawnEntries.firstOrNull()
                entryList.updateEntries(spawnEntries)
            }
        }.bounds(rootLeft + 30 + buttonWidth * 2, bottomY, buttonWidth, 20).build()

        addRenderableWidget(addButton)
        addRenderableWidget(duplicateButton)
        addRenderableWidget(deleteButton)

        val utilityY = contentTop + 10
        val restoreWidth = 110
        val resetWidth = 90
        val utilSpacing = 10

        val restoreX = rootLeft + rootWidth - 10 - restoreWidth
        val resetX = restoreX - utilSpacing - resetWidth

        resetButton = Button.builder(Component.literal("Reset")) {
            session?.reloadFromDisk()
            rebuildEntriesFromSession()
            entryList.updateEntries(spawnEntries)
        }.bounds(resetX, utilityY, resetWidth, 20).build()

        restoreButton = Button.builder(Component.literal("Restore Backup")) {
            session?.loadBackupIntoWorking()
            rebuildEntriesFromSession()
            entryList.updateEntries(spawnEntries)
        }.bounds(restoreX, utilityY, restoreWidth, 20).build()

        addRenderableWidget(resetButton)
        addRenderableWidget(restoreButton)

        // ── Save + Edit ──

        val bottomYFinal = rootTop + rootHeight - 36
        val saveWidth = 90
        val editWidth = 80
        val bottomSpacing = 8

        val saveX = rootLeft + rootWidth - 10 - saveWidth
        val editX = saveX - bottomSpacing - editWidth

        val editButton = Button.builder(Component.literal("Edit")) {
            selectedEntry?.let { entry ->
                Minecraft.getInstance().setScreen(
                    SpawnEntryEditScreen(species, entry, this)
                )
            }
        }.bounds(editX, bottomYFinal, editWidth, 20).build()

        saveButton = Button.builder(Component.literal("Save & Back")) {
            session?.saveWithBackup()
            Minecraft.getInstance().setScreen(parent)
        }.bounds(saveX, bottomYFinal, saveWidth, 20).build()

        addRenderableWidget(editButton)
        addRenderableWidget(saveButton)
    }

    // ─────────────────────────────
    // Layout
    // ─────────────────────────────

    private fun calculateLayout() {
        val marginX = (width * 0.10f).toInt()
        val marginY = (height * 0.10f).toInt()

        rootLeft = marginX
        rootTop = marginY
        rootWidth = width - marginX * 2
        rootHeight = height - marginY * 2

        contentTop = rootTop + headerHeight + breadcrumbHeight + dividerHeight
        contentHeight = rootHeight - headerHeight - breadcrumbHeight - dividerHeight
    }

    // ─────────────────────────────
    // Session / Entry Management
    // ─────────────────────────────

    private fun rebuildEntriesFromSession() {
        spawnEntries.clear()
        session?.workingJson?.let { json ->
            if (json.has("spawns")) {
                val array = json.getAsJsonArray("spawns")
                array.forEach { spawnEntries.add(it.asJsonObject) }
            }
        }
        selectedEntry = spawnEntries.firstOrNull()
    }

    private fun pushEntriesToSession() {
        val json = session?.workingJson ?: return
        val newArray = JsonArray()
        spawnEntries.forEach { newArray.add(it) }
        json.add("spawns", newArray)
    }

    private fun generateNextId(base: String): String {
        val prefix = base.substringBeforeLast("-")
        val numbers = spawnEntries.mapNotNull {
            it.get("id")?.asString?.substringAfterLast("-")?.toIntOrNull()
        }
        val next = (numbers.maxOrNull() ?: 0) + 1
        return "$prefix-$next"
    }

    private fun createNewEntry() {
        val newEntry = JsonObject()
        newEntry.addProperty("id", generateNextId(species.name.lowercase()))
        newEntry.addProperty("pokemon", species.name.lowercase())
        newEntry.addProperty("type", "pokemon")
        newEntry.addProperty("context", "grounded")
        newEntry.addProperty("bucket", "common")
        newEntry.addProperty("level", "1-25")
        newEntry.addProperty("weight", 5.0)
        newEntry.add("presets", JsonArray())
        newEntry.add("condition", JsonObject())
        newEntry.add("anticondition", JsonObject())
        newEntry.add("weightMultiplier", JsonObject())

        spawnEntries.add(newEntry)
        pushEntriesToSession()
        selectedEntry = newEntry
        updatePreviewFromEntry(newEntry)
    }

    // ─────────────────────────────
    // Preview
    // ─────────────────────────────

    private fun getRawPokemonString(): String {
        return selectedEntry?.get("pokemon")?.asString ?: species.name
    }

    private fun updatePreviewFromEntry(entry: JsonObject) {
        val pokemonString = entry.get("pokemon")?.asString ?: species.name.lowercase()
        val tokens = pokemonString.split(" ")
        val aspects = mutableSetOf<String>()

        tokens.drop(1).forEach { token ->
            if (token.startsWith("region_bias=")) {
                val region = token.substringAfter("=")
                aspects.add("region-bias-$region")
            } else {
                aspects.add(token)
            }
        }

        renderablePokemon = RenderablePokemon(species, aspects, ItemStack.EMPTY)
        modelWidget.pokemon = renderablePokemon!!
    }

    fun setSelectedEntry(entry: JsonObject) {
        selectedEntry = entry
        updatePreviewFromEntry(entry)
    }

    // ─────────────────────────────
    // Rendering
    // ─────────────────────────────

    override fun render(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        renderBackground(g, mouseX, mouseY, delta)

        g.fill(rootLeft, rootTop, rootLeft + rootWidth, rootTop + rootHeight, 0xCC101010.toInt())

        val previewWidth = rootWidth - leftWidth - 40
        val previewHeight = (contentHeight * 0.65f).toInt()
        val previewX = rightX + 20
        val previewY = contentTop + 40

        g.fill(previewX, previewY, previewX + previewWidth, previewY + previewHeight, 0xFF1A1A1A.toInt())

        super.render(g, mouseX, mouseY, delta)
        drawOverlay(g)

        val rawText = getRawPokemonString()
        val textWidth = font.width(rawText)
        val textY = rootTop + rootHeight - 36 + 6
        val textX = saveButton.x - 10 - textWidth
        g.drawString(font, rawText, textX, textY, 0x777777, false)
    }

    private fun drawOverlay(g: GuiGraphics) {
        val title = Component.literal("CobbleSpawn Architect").withStyle { it.withBold(true) }
        g.drawCenteredString(font, title, rootLeft + rootWidth / 2, rootTop + 8, 0xFFFFFF)

        val breadcrumb = "Species / #%04d %s / Spawn Pool".format(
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