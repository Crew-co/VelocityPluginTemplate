package com.example.template.packet.listener

import com.example.template.config.ConfigManager
import com.github.retrooper.packetevents.event.PacketListenerAbstract
import com.github.retrooper.packetevents.event.PacketListenerPriority
import com.github.retrooper.packetevents.event.PacketReceiveEvent
import com.github.retrooper.packetevents.protocol.packettype.PacketType
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatMessage
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

/**
 * Raw inbound-packet handling. Reads the client's chat packet, and if it contains
 * a blocked word (from config) drops the packet before it reaches the backend and
 * tells the player.
 *
 * The pattern for ANY packet is the same:
 *   1. Check `event.packetType` against the type you care about.
 *   2. Wrap it: `WrapperPlay<Bound><Name>(event)`.
 *   3. Read via the wrapper's getters (here `.message`).
 *   4. Optionally `event.isCancelled = true` to drop it, or mutate the wrapper to
 *      rewrite it (see docs/PACKETEVENTS.md for the caveats around signed chat).
 */
class ChatFilterPacketListener(
    private val config: ConfigManager,
) : PacketListenerAbstract(PacketListenerPriority.NORMAL) {
    override fun onPacketReceive(event: PacketReceiveEvent) {
        if (event.packetType != PacketType.Play.Client.CHAT_MESSAGE) return

        val message = WrapperPlayClientChatMessage(event).message
        val blocked =
            config.config.packets.blockedWords.any { word ->
                word.isNotBlank() && message.contains(word, ignoreCase = true)
            }
        if (!blocked) return

        // Drop the packet so the message never reaches the server...
        event.isCancelled = true
        // ...and tell the player why.
        event.user.sendMessage(
            Component.text("Your message was blocked.", NamedTextColor.RED),
        )
    }
}
