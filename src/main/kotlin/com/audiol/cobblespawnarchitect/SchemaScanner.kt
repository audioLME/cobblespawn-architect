package com.audiol.cobblespawnarchitect

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.minecraft.commands.CommandSourceStack
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.storage.LevelResource
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

object SchemaScanner {

    fun scan(source: CommandSourceStack) {
        val server: MinecraftServer = source.server
        val worldPath: Path = server.getWorldPath(LevelResource.ROOT)

        val spawnFolder = worldPath
            .resolve("datapacks")
            .resolve("cobblespawnarchitect")
            .resolve("data")
            .resolve("cobblemon")
            .resolve("spawn_pool_world")

        if (!Files.exists(spawnFolder)) {
            source.sendFailure(Component.literal("Spawn folder not found. Generate datapack first."))
            return
        }

        val spawnEntryKeys = mutableSetOf<String>()
        val conditionKeys = mutableSetOf<String>()
        val antiConditionKeys = mutableSetOf<String>()
        val weightMultiplierKeys = mutableSetOf<String>()
        val allNestedKeys = mutableSetOf<String>()

        Files.list(spawnFolder).use { paths ->
            paths.filter { it.toString().endsWith(".json") }.forEach { path ->
                val jsonText = Files.readString(path, StandardCharsets.UTF_8)
                val root = JsonParser.parseString(jsonText).asJsonObject

                val spawns = root.getAsJsonArray("spawns") ?: return@forEach

                spawns.forEach { element ->
                    if (!element.isJsonObject) return@forEach
                    val spawnObj = element.asJsonObject

                    spawnObj.keySet().forEach { spawnEntryKeys.add(it) }

                    // Condition
                    spawnObj.getAsJsonObject("condition")?.let {
                        it.keySet().forEach { key -> conditionKeys.add(key) }
                        collectNestedKeys(it, allNestedKeys)
                    }

                    // AntiCondition
                    spawnObj.getAsJsonObject("anticondition")?.let {
                        it.keySet().forEach { key -> antiConditionKeys.add(key) }
                        collectNestedKeys(it, allNestedKeys)
                    }

                    // WeightMultiplier
                    spawnObj.getAsJsonObject("weightMultiplier")?.let {
                        it.keySet().forEach { key -> weightMultiplierKeys.add(key) }
                        collectNestedKeys(it, allNestedKeys)
                    }

                    collectNestedKeys(spawnObj, allNestedKeys)
                }
            }
        }

        val report = JsonObject()
        report.add("spawnEntryKeys", toJsonArray(spawnEntryKeys))
        report.add("conditionKeys", toJsonArray(conditionKeys))
        report.add("anticonditionKeys", toJsonArray(antiConditionKeys))
        report.add("weightMultiplierKeys", toJsonArray(weightMultiplierKeys))
        report.add("allNestedKeys", toJsonArray(allNestedKeys))

        val reportFile = spawnFolder.parent.resolve("schema_report.json")
        Files.writeString(reportFile, report.toString())

        source.sendSuccess(
            { Component.literal("Schema scan complete. Found ${spawnEntryKeys.size} spawn fields.") },
            false
        )
    }

    private fun collectNestedKeys(obj: JsonObject, collector: MutableSet<String>) {
        obj.entrySet().forEach { (key, value) ->
            collector.add(key)
            if (value.isJsonObject) {
                collectNestedKeys(value.asJsonObject, collector)
            }
        }
    }

    private fun toJsonArray(set: Set<String>) =
        JsonArray().apply {
            set.sorted().forEach { add(it) }
        }
}