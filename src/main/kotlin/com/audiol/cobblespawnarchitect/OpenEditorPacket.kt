package com.audiol.cobblespawnarchitect

import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.network.RegistryFriendlyByteBuf

object OpenEditorPacket : CustomPacketPayload {

    val ID = ResourceLocation("cobblespawnarchitect", "open_editor")

    val TYPE = CustomPacketPayload.Type<OpenEditorPacket>(ID)

    val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, OpenEditorPacket> =
        StreamCodec.unit(OpenEditorPacket)

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}