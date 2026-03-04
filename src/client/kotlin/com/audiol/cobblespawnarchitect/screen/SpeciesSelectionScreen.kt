package com.audiol.cobblespawnarchitect.screen

import com.audiol.cobblespawnarchitect.editor.SpawnFileIndex
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies
import com.cobblemon.mod.common.client.gui.summary.widgets.ModelWidget
import com.cobblemon.mod.common.pokemon.Species
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import com.cobblemon.mod.common.pokemon.RenderablePokemon
import net.minecraft.world.item.ItemStack

class SpeciesSelectionScreen : Screen(Component.empty()) {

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

    private var selectedSpecies: Species? = null
    private var renderablePokemon: RenderablePokemon? = null
    private var allSpecies: List<Species> = emptyList()
    private var modelWidget: ModelWidget? = null

    private lateinit var backButton: Button
    private lateinit var searchBox: EditBox
    private lateinit var speciesList: SpeciesListWidget
    private lateinit var editButton: Button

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

        leftWidth = (rootWidth * 0.40f).toInt()
        rightX = rootLeft + leftWidth
    }

    override fun init() {
        clearWidgets()
        calculateLayout()

        backButton = Button.builder(Component.literal("← Back")) {
            Minecraft.getInstance().setScreen(null)
        }.bounds(rootLeft + 10, rootTop + headerHeight + 2, 70, 18).build()
        addRenderableWidget(backButton)

        val searchY = rootTop + headerHeight + breadcrumbHeight + 8
        val searchX = rootLeft + 10
        val searchWidth = leftWidth - 20

        searchBox = EditBox(
            font,
            searchX,
            searchY,
            searchWidth,
            20,
            Component.literal("Search Pokémon...")
        )
        searchBox.setResponder { filterSpecies(it) }
        addRenderableWidget(searchBox)

        val listTop = searchY + 22
        val listHeight = contentTop + contentHeight - listTop - 6
        speciesList = SpeciesListWidget(this, rootLeft + 10, listTop, leftWidth - 20, listHeight)
        addRenderableWidget(speciesList)

        val previewWidth = rootWidth - leftWidth - 40
        val previewHeight = (contentHeight * 0.60f).toInt()
        val previewX = rightX + 20
        val previewY = contentTop + 10

        val dummySpecies = PokemonSpecies.species.first()
        val dummyRenderable = RenderablePokemon(dummySpecies, dummySpecies.standardForm.aspects.toSet(), ItemStack.EMPTY)
        val initialRenderable = renderablePokemon ?: dummyRenderable

        modelWidget = ModelWidget(
            pX = previewX,
            pY = previewY,
            pWidth = previewWidth,
            pHeight = previewHeight,
            pokemon = initialRenderable,
            baseScale = (previewHeight * 0.020f),
            rotationY = 35F,
            offsetY = previewHeight * 0.1,
            shouldFollowCursor = true
        )
        addRenderableOnly(modelWidget!!)

        editButton = Button.builder(Component.literal("Edit Spawn Pool")) {
            selectedSpecies?.let { species ->
                Minecraft.getInstance().setScreen(
                    SpawnPoolEditorScreen(species, this)
                )
            }
        }.bounds(
            rightX + 20,
            rootTop + rootHeight - 36,
            rootWidth - leftWidth - 40,
            20
        ).build()

        addRenderableWidget(editButton)
        allSpecies = PokemonSpecies.species.sortedBy { it.nationalPokedexNumber }
        speciesList.updateFilter(allSpecies)
    }

    override fun resize(minecraft: Minecraft, width: Int, height: Int) {
        super.resize(minecraft, width, height)
        init()
    }

    private fun filterSpecies(text: String) {
        val query = text.trim().lowercase()

        if (query.isBlank()) {
            speciesList.updateFilter(allSpecies)
            return
        }

        val numericQuery = query.removePrefix("#")

        val filtered = allSpecies.filter { species ->
            val nameMatch = species.name.lowercase().contains(query)
            val dexString = species.nationalPokedexNumber.toString()
            val paddedDex = dexString.padStart(4, '0')
            val dexMatch = dexString.contains(numericQuery) || paddedDex.contains(numericQuery)
            nameMatch || dexMatch
        }

        speciesList.updateFilter(filtered)
    }

    fun setSelectedSpecies(species: Species) {
        selectedSpecies = species
        renderablePokemon = RenderablePokemon(species, species.standardForm.aspects.toSet(), ItemStack.EMPTY)
        modelWidget?.pokemon = renderablePokemon!!
    }

    fun getSelectedSpecies(): Species? = selectedSpecies

    // ─────────────────────────────
    // Rendering
    // ─────────────────────────────

    override fun render(g: GuiGraphics, mouseX: Int, mouseY: Int, delta: Float) {
        renderBackground(g, mouseX, mouseY, delta)

        g.fill(rootLeft, rootTop, rootLeft + rootWidth, rootTop + rootHeight, 0xCC101010.toInt())

        val previewWidth = rootWidth - leftWidth - 40
        val previewHeight = (contentHeight * 0.60f).toInt()
        val previewX = rightX + 20
        val previewY = contentTop + 10
        g.fill(previewX, previewY, previewX + previewWidth, previewY + previewHeight, 0xFF1A1A1A.toInt())

        super.render(g, mouseX, mouseY, delta)
        drawOverlay(g)
        drawPreviewInfo(g)
    }

    private fun drawOverlay(g: GuiGraphics) {
        val title = Component.literal("CobbleSpawn Architect").withStyle { it.withBold(true) }
        g.drawCenteredString(font, title, rootLeft + rootWidth / 2, rootTop + 8, 0xFFFFFF)
        g.drawCenteredString(font, "Species", rootLeft + rootWidth / 2, rootTop + headerHeight + 6, 0xBBBBBB)

        g.fill(
            rootLeft,
            rootTop + headerHeight + breadcrumbHeight,
            rootLeft + rootWidth,
            rootTop + headerHeight + breadcrumbHeight + 1,
            0xFF2A2A2A.toInt()
        )
    }

    private fun drawPreviewInfo(g: GuiGraphics) {
        val species = selectedSpecies ?: return

        val previewWidth = rootWidth - leftWidth - 40
        val previewHeight = (contentHeight * 0.60f).toInt()
        val previewX = rightX + 20
        val previewY = contentTop + 10

        val hasFile = SpawnFileIndex.hasSpawnFile(species.nationalPokedexNumber)
        g.drawCenteredString(
            font,
            if (hasFile) "✔ Spawn file found" else "✘ No spawn file",
            previewX + previewWidth / 2,
            previewY + previewHeight + 8,
            if (hasFile) 0x55FF55 else 0xFF5555
        )
    }

    override fun isPauseScreen() = false
}