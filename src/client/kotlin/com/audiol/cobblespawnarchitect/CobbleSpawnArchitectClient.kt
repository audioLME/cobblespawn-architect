package com.audiol.cobblespawnarchitect

import net.fabricmc.api.ClientModInitializer

class CobbleSpawnArchitectClient : ClientModInitializer {

	override fun onInitializeClient() {
		ClientPacketHandler.register()
	}
}