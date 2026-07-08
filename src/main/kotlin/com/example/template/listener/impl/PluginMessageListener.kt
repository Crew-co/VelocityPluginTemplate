package com.example.template.listener.impl

import com.example.template.listener.ProxyListener
import com.example.template.messaging.Channels
import com.velocitypowered.api.event.Subscribe
import com.velocitypowered.api.event.connection.PluginMessageEvent
import com.velocitypowered.api.proxy.ServerConnection
import org.slf4j.Logger

/**
 * Handles incoming plugin messages (custom-payload packets).
 *
 * Key points:
 *  - Filter by `event.identifier` so you only touch your own channel.
 *  - Set `event.result` to control forwarding:
 *      • `ForwardResult.handled()`  — consume it; do NOT pass the bytes on.
 *      • `ForwardResult.forward()`  — let the raw bytes continue to the other side.
 *  - Read bytes via `event.data` (raw) or `event.dataAsDataStream()` (structured).
 *  - `event.source` is who sent it: a [ServerConnection] (from a backend) or a Player.
 */
class PluginMessageListener(
    private val logger: Logger,
) : ProxyListener {
    @Subscribe
    fun onPluginMessage(event: PluginMessageEvent) {
        // Not our channel? Leave it completely alone.
        if (event.identifier != Channels.CUSTOM) return

        // It's ours — consume it so Velocity doesn't forward the raw bytes onward.
        event.result = PluginMessageEvent.ForwardResult.handled()

        val payload = event.data.toString(Charsets.UTF_8)
        logger.info("Plugin message on '{}': {}", event.identifier.id, payload)

        // Example of modifying + replying: echo it back uppercased, but only if it
        // came from a backend server connection.
        val source = event.source
        if (source is ServerConnection) {
            val reply = payload.uppercase().toByteArray(Charsets.UTF_8)
            source.sendPluginMessage(Channels.CUSTOM, reply)
        }
    }
}
