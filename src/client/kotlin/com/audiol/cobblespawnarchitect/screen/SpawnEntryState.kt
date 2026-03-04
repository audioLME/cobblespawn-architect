package com.audiol.cobblespawnarchitect.screen

import com.cobblemon.mod.common.api.pokemon.PokemonProperties
import com.cobblemon.mod.common.pokemon.FormData
import com.cobblemon.mod.common.pokemon.Species
import com.google.gson.JsonObject

class SpawnEntryState(
    val species: Species,
    entry: JsonObject
) {

    val originalEntry: JsonObject = entry.deepCopy()
    val workingEntry: JsonObject = entry.deepCopy()

    private var props: PokemonProperties = PokemonProperties.parse(
        workingEntry.get("pokemon")?.asString ?: species.name.lowercase()
    )

    // ─────────────────────────────────────────────────────────────
    // Read-only accessors for the UI
    // ─────────────────────────────────────────────────────────────

    val alwaysShiny: Boolean
        get() = props.shiny == true

    val selectedForm: FormData?
        get() {
            val currentAspects = props.aspects
            if (currentAspects.isEmpty()) return null
            return species.forms.firstOrNull { form ->
                form != species.standardForm && form.aspects.isNotEmpty() &&
                        form.aspects.all { it in currentAspects }
            }
        }

    val availableForms: List<FormData>
        get() = species.forms.filter { it != species.standardForm }

    /**
     * Full aspects for the 3D preview — includes shiny if toggled.
     */
    val renderAspects: Set<String>
        get() {
            val aspects = selectedForm?.aspects?.toSet()
                ?: species.standardForm.aspects.toSet()
            return if (alwaysShiny) aspects + "shiny" else aspects
        }

    /**
     * Reads context from whichever key exists.
     * "context" is current, "spawnablePositionType" is outdated.
     */
    val context: String?
        get() = workingEntry.get("context")?.asString
            ?: workingEntry.get("spawnablePositionType")?.asString

    // ─────────────────────────────────────────────────────────────
    // Dirty check
    // ─────────────────────────────────────────────────────────────

    /**
     * Returns true if workingEntry differs from the original entry.
     * Used to decide whether to show the unsaved changes prompt.
     */
    fun hasUnsavedChanges(): Boolean {
        return workingEntry.toString() != originalEntry.toString()
    }

    // ─────────────────────────────────────────────────────────────
    // Mutation
    // ─────────────────────────────────────────────────────────────

    fun setShiny(value: Boolean) {
        props.shiny = if (value) true else null
        props.updateAspects()
        commitPokemonString()
    }

    fun setForm(form: FormData?) {
        if (form == null || form == species.standardForm) {
            val shinyWas = props.shiny
            props = PokemonProperties.parse(species.name.lowercase())
            props.shiny = shinyWas
        } else {
            val shinyWas = props.shiny
            val formTokens = form.aspects.joinToString(" ")
            val raw = buildString {
                append(species.name.lowercase())
                if (formTokens.isNotBlank()) append(" $formTokens")
                if (shinyWas == true) append(" shiny")
            }
            props = PokemonProperties.parse(raw)
        }
        props.updateAspects()
        commitPokemonString()
    }

    // ─────────────────────────────────────────────────────────────
    // Reset
    // ─────────────────────────────────────────────────────────────

    fun reset() {
        workingEntry.entrySet().clear()
        originalEntry.entrySet().forEach { workingEntry.add(it.key, it.value.deepCopy()) }
        props = PokemonProperties.parse(
            workingEntry.get("pokemon")?.asString ?: species.name.lowercase()
        )
    }

    /**
     * Normalizes outdated JSON keys before saving.
     * spawnablePositionType -> context
     */
    fun normalizeEntry() {
        if (workingEntry.has("spawnablePositionType") && !workingEntry.has("context")) {
            val value = workingEntry.get("spawnablePositionType").asString
            workingEntry.remove("spawnablePositionType")
            workingEntry.addProperty("context", value)
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Internal
    // ─────────────────────────────────────────────────────────────

    private fun commitPokemonString() {
        workingEntry.addProperty("pokemon", toSpawnString())
    }

    /**
     * Produces a valid Cobblemon spawn file pokemon string.
     * CustomPokemonProperty instances serialize themselves — future-proof.
     */
    private fun toSpawnString(): String {
        val parts = mutableListOf<String>()
        parts.add(species.name.lowercase())
        props.customProperties.forEach { parts.add(it.asString()) }
        if (props.shiny == true) parts.add("shiny")
        return parts.joinToString(" ")
    }
}