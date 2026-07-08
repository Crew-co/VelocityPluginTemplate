package com.example.template.messaging

import com.velocitypowered.api.proxy.Player
import com.velocitypowered.api.proxy.ProxyServer
import com.velocitypowered.api.proxy.messages.ChannelIdentifier
import com.velocitypowered.api.proxy.server.RegisteredServer

/**
 * Registers plugin-message channels and sends payloads on them.
 *
 * You MUST register a channel before Velocity will deliver a
 * `PluginMessageEvent` for it or let you send on it. Do that once on startup:
 * `pluginMessages.register(Channels.CUSTOM)`.
 *
 * Payloads are raw `ByteArray`s. For structured data, write with
 * `java.io.DataOutputStream` (over a `ByteArrayOutputStream`) and read with
 * `event.dataAsDataStream()` on the receiving side.
 */
class PluginMessageManager(
    private val proxy: ProxyServer,
) {
    fun register(vararg channels: ChannelIdentifier) {
        proxy.channelRegistrar.register(*channels)
    }

    fun unregister(vararg channels: ChannelIdentifier) {
        proxy.channelRegistrar.unregister(*channels)
    }

    /** Send to a specific player (delivered to their client). */
    fun sendToPlayer(
        player: Player,
        channel: ChannelIdentifier,
        data: ByteArray,
    ) {
        player.sendPluginMessage(channel, data)
    }

    /** Send to a backend server (delivered to any plugin listening there). */
    fun sendToServer(
        server: RegisteredServer,
        channel: ChannelIdentifier,
        data: ByteArray,
    ) {
        server.sendPluginMessage(channel, data)
    }
}
