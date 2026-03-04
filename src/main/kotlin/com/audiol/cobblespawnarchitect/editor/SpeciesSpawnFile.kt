package com.audiol.cobblespawnarchitect.editor

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

class SpeciesSpawnFile(
    val speciesId: String,
    val filePath: Path,
    val rootJson: JsonObject
) {

    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    val spawns: JsonArray
        get() = rootJson.getAsJsonArray("spawns")

    fun getSpawn(index: Int): JsonObject {
        return spawns.get(index).asJsonObject
    }

    fun addSpawn(spawn: JsonObject) {
        spawns.add(spawn)
        EditorState.markDirty()
    }

    fun removeSpawn(index: Int) {
        spawns.remove(index)
        EditorState.markDirty()
    }

    fun replaceSpawn(index: Int, newSpawn: JsonObject) {
        spawns.set(index, newSpawn)
        EditorState.markDirty()
    }

    fun save() {
        val jsonText = gson.toJson(rootJson)
        Files.writeString(filePath, jsonText, StandardCharsets.UTF_8)
        EditorState.clearDirty()
    }
}