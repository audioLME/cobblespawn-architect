package com.audiol.cobblespawnarchitect.editor

import com.google.gson.Gson
import com.google.gson.JsonObject

class SpawnEntryDraft(
    val originalIndex: Int,
    val originalFile: SpeciesSpawnFile,
    val draftJson: JsonObject
) {

    companion object {
        private val gson = Gson()

        fun fromExisting(index: Int, file: SpeciesSpawnFile): SpawnEntryDraft {
            val original = file.getSpawn(index)

            // Deep copy using Gson serialization
            val copy = gson.fromJson(gson.toJson(original), JsonObject::class.java)

            return SpawnEntryDraft(index, file, copy)
        }
    }

    fun saveChanges() {
        originalFile.replaceSpawn(originalIndex, draftJson)
    }
}