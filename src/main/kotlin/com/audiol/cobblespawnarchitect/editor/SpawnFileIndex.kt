package com.audiol.cobblespawnarchitect.editor

import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.storage.LevelResource
import java.nio.file.Files
import java.nio.file.Path

object SpawnFileIndex {

    private val dexToFileMap = mutableMapOf<Int, Path>()

    fun scan(server: MinecraftServer) {

        dexToFileMap.clear()

        val worldPath: Path = server.getWorldPath(LevelResource.ROOT)

        val spawnFolder = worldPath
            .resolve("datapacks")
            .resolve("cobblespawnarchitect")
            .resolve("data")
            .resolve("cobblemon")
            .resolve("spawn_pool_world")

        if (!Files.exists(spawnFolder)) {
            println("[CobbleSpawnArchitect] Spawn folder not found.")
            return
        }

        Files.list(spawnFolder).use { stream ->
            stream
                .filter { it.fileName.toString().endsWith(".json") }
                .forEach { file ->

                    val name = file.fileName.toString()
                    val dexPart = name.substringBefore("_")

                    val dex = dexPart.toIntOrNull()
                    if (dex != null) {
                        dexToFileMap[dex] = file
                    }
                }
        }

        println("[CobbleSpawnArchitect] Indexed ${dexToFileMap.size} spawn files.")
    }

    fun hasSpawnFile(dex: Int): Boolean {
        return dexToFileMap.containsKey(dex)
    }

    fun getFileForDex(dex: Int): Path? {
        return dexToFileMap[dex]
    }
}