package com.audiol.cobblespawnarchitect

import com.audiol.cobblespawnarchitect.datapack.DatapackGenerator
import com.audiol.cobblespawnarchitect.SchemaScanner
import com.mojang.brigadier.CommandDispatcher
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory
import com.audiol.cobblespawnarchitect.editor.SpawnFileLoader
import com.audiol.cobblespawnarchitect.OpenEditorPacket
import com.audiol.cobblespawnarchitect.editor.SpawnFileIndex

object CobbleSpawnArchitect : ModInitializer {

    const val MOD_ID = "cobblespawnarchitect"
    private val LOGGER = LoggerFactory.getLogger(MOD_ID)

    override fun onInitialize() {
        LOGGER.info("CobbleSpawn Architect initialized.")

        // on initialize packet for editor
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C()
            .register(OpenEditorPacket.TYPE, OpenEditorPacket.STREAM_CODEC)


        CommandRegistrationCallback.EVENT.register { dispatcher: CommandDispatcher<CommandSourceStack>, _, _ ->

            dispatcher.register(
                Commands.literal("cobblespawnarchitect")
                    .requires { source -> source.hasPermission(2) }

                    .then(
                        Commands.literal("generate")
                            .executes { context ->
                                DatapackGenerator.generate(context.source)
                                1
                            }
                    )
                    .then(
                        Commands.literal("schema")
                            .executes { context ->
                                SchemaScanner.scan(context.source)
                                1
                            }
                    )
                    .then(
                        Commands.literal("info")
                            .executes { context ->
                                context.source.sendSuccess(
                                    { Component.literal("CobbleSpawn Architect backend ready.") },
                                    false
                                )
                                1
                            }
                    )
                    .then(
                        Commands.literal("open")
                            .executes { context ->

                                val server = context.source.server
                                SpawnFileIndex.scan(server)
                                SpawnFileLoader.initialize(server)
                                val player = context.source.playerOrException

                                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(
                                    player,
                                    OpenEditorPacket
                                )
                                1
                            }
                    )
            )
        }
    }
}