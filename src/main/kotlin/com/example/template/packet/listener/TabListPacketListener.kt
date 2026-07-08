package com.example.template.packet.listener

import com.example.template.config.ConfigManager
import com.github.retrooper.packetevents.event.PacketListenerAbstract
import com.github.retrooper.packetevents.event.PacketListenerPriority
import com.github.retrooper.packetevents.event.PacketSendEvent
import com.github.retrooper.packetevents.protocol.packettype.PacketType
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerListHeaderAndFooter
import net.kyori.adventure.text.Component

/**
 * Modifies an OUTBOUND packet — the counterpart to [ChatFilterPacketListener]
 * (which cancels an inbound one).
 *
 * When the backend sends a tab-list header/footer packet, this rewrites the text
 * from config before it reaches the client. The pattern for modifying any
 * outgoing packet is:
 *   1. Match the type in `onPacketSend`.
 *   2. Build the wrapper FROM the event (this binds it to the outgoing packet).
 *   3. Mutate the wrapper's fields (`setHeader`/`setFooter` here).
 *   4. Done — PacketEvents re-encodes the packet with your changes automatically
 *      (re-encode-by-default is on).
 *
 * Caveat: this only fires when the backend actually sends this packet. To set a
 * tab list unconditionally, send it yourself on join instead:
 *   `PacketEvents.getAPI().playerManager.getUser(player)
 *        .sendPacket(WrapperPlayServerPlayerListHeaderAndFooter(header, footer))`
 */
class TabListPacketListener(
    private val config: ConfigManager,
) : PacketListenerAbstract(PacketListenerPriority.NORMAL) {
    override fun onPacketSend(event: PacketSendEvent) {
        if (event.packetType != PacketType.Play.Server.PLAYER_LIST_HEADER_AND_FOOTER) return

        val tabList = config.config.packets.tabList
        if (!tabList.enabled) return

        val wrapper = WrapperPlayServerPlayerListHeaderAndFooter(event)
        if (tabList.header.isNotEmpty()) {
            wrapper.setHeader(Component.text(tabList.header))
        }
        if (tabList.footer.isNotEmpty()) {
            wrapper.setFooter(Component.text(tabList.footer))
        }
    }
}
