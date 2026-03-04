package com.audiol.cobblespawnarchitect

import com.audiol.cobblespawnarchitect.screen.SpeciesSelectionScreen
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Minecraft

object ClientPacketHandler {

    fun register() {
        ClientPlayNetworking.registerGlobalReceiver(OpenEditorPacket.TYPE) { _, context ->

            context.client().execute {
                val client = context.client()
                client.setScreen(
                    SpeciesSelectionScreen()
                )
            }
        }
    }
}