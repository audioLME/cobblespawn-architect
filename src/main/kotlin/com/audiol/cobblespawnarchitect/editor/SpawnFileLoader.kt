package com.audiol.cobblespawnarchitect.editor

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.storage.LevelResource
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

object SpawnFileLoader {

    private lateinit var spawnFolder: Path

    fun initialize(server: MinecraftServer) {

        val worldPath: Path = server.getWorldPath(LevelResource.ROOT)

        spawnFolder = worldPath
            .resolve("datapacks")
            .resolve("cobblespawnarchitect")
            .resolve("data")
            .resolve("cobblemon")
            .resolve("spawn_pool_world")
    }

    fun loadByDex(dex: Int): JsonObject? {

        if (!::spawnFolder.isInitialized) return null

        val padded = dex.toString().padStart(4, '0')

        val matchingFile = Files.list(spawnFolder)
            .filter { it.fileName.toString().startsWith(padded) }
            .findFirst()
            .orElse(null)
            ?: return null

        return try {
            val jsonText = Files.readString(matchingFile, StandardCharsets.UTF_8)
            JsonParser.parseString(jsonText).asJsonObject
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    fun createSessionByDex(dex: Int): SpawnFileSession? {

        if (!::spawnFolder.isInitialized) return null

        val padded = dex.toString().padStart(4, '0')

        val matchingFile = Files.list(spawnFolder)
            .filter { it.fileName.toString().startsWith(padded) }
            .findFirst()
            .orElse(null)
            ?: return null

        return try {
            val jsonText = Files.readString(matchingFile, StandardCharsets.UTF_8)
            val json = JsonParser.parseString(jsonText).asJsonObject
            SpawnFileSession(matchingFile, json)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}