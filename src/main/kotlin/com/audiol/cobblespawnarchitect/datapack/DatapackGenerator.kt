package com.audiol.cobblespawnarchitect.datapack

import net.minecraft.commands.CommandSourceStack
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.MinecraftServer
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.world.level.storage.LevelResource
import java.nio.file.Files
import java.nio.file.Path
import java.nio.charset.StandardCharsets

object DatapackGenerator {

    fun generate(source: CommandSourceStack) {
        val server: MinecraftServer = source.server
        val resourceManager: ResourceManager = server.resourceManager
        val worldPath: Path = server.getWorldPath(LevelResource.ROOT)

        val datapackRoot = worldPath
            .resolve("datapacks")
            .resolve("cobblespawnarchitect")

        try {
            // Create datapack root
            Files.createDirectories(datapackRoot)

            // Write pack.mcmeta
            val packMeta = datapackRoot.resolve("pack.mcmeta")
            val metaContent = """
                {
                  "pack": {
                    "pack_format": 41,
                    "description": "CobbleSpawn Architect Generated Overrides"
                  }
                }
            """.trimIndent()
            Files.writeString(packMeta, metaContent)

            // Create spawn folder
            val spawnFolder = datapackRoot
                .resolve("data")
                .resolve("cobblemon")
                .resolve("spawn_pool_world")

            Files.createDirectories(spawnFolder)

            // 🔥 Get all resolved spawn_pool_world JSON resources
            val resources = resourceManager.listResources(
                "spawn_pool_world"
            ) { path -> path.path.endsWith(".json") }

            var copiedCount = 0

            for ((location: ResourceLocation, resource) in resources) {
                if (location.namespace != "cobblemon") continue

                val inputStream = resource.open()
                val jsonText = inputStream.readBytes().toString(StandardCharsets.UTF_8)

                val fileName = location.path.substringAfterLast("/")
                val targetFile = spawnFolder.resolve(fileName)

                Files.writeString(targetFile, jsonText)
                copiedCount++
            }

            source.sendSuccess(
                { Component.literal("Copied $copiedCount spawn files from resolved resource stack.") },
                false
            )

        } catch (e: Exception) {
            source.sendFailure(Component.literal("Generation failed: ${e.message}"))
            e.printStackTrace()
        }
    }
}