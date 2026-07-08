package com.example.template.packet.listener

import com.example.template.config.ConfigManager
import com.github.retrooper.packetevents.event.PacketListenerAbstract
import com.github.retrooper.packetevents.event.PacketListenerPriority
import com.github.retrooper.packetevents.event.PacketReceiveEvent
import com.github.retrooper.packetevents.event.PacketSendEvent
import org.slf4j.Logger

/**
 * When `packets.debug-log` is enabled, logs every packet in both directions.
 * Demonstrates the two hooks and reading packet metadata without a wrapper:
 *   - onPacketReceive: client -> proxy
 *   - onPacketSend:    proxy  -> client
 *
 * Runs at MONITOR priority (last) so it observes the final state after other
 * listeners have had their say. It never modifies anything.
 */
class PacketFlowLogger(
    private val logger: Logger,
    private val config: ConfigManager,
) : PacketListenerAbstract(PacketListenerPriority.MONITOR) {
    override fun onPacketReceive(event: PacketReceiveEvent) {
        if (!config.config.packets.debugLog) return
        logger.info("[recv] {} <- {}", event.packetType, event.user.name ?: "unknown")
    }

    override fun onPacketSend(event: PacketSendEvent) {
        if (!config.config.packets.debugLog) return
        logger.info("[send] {} -> {}", event.packetType, event.user.name ?: "unknown")
    }
}
