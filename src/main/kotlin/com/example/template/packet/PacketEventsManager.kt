package com.example.template.packet

import com.github.retrooper.packetevents.PacketEvents
import com.github.retrooper.packetevents.event.PacketListenerCommon
import com.velocitypowered.api.plugin.PluginContainer
import com.velocitypowered.api.proxy.ProxyServer
import io.github.retrooper.packetevents.velocity.factory.VelocityPacketEventsBuilder
import org.slf4j.Logger
import java.nio.file.Path

/**
 * Owns the PacketEvents lifecycle and keeps it consistent with the rest of the
 * template's manager/registry style.
 *
 * Call order (see [com.example.template.TemplatePlugin]):
 *   1. [load]      — in the plugin constructor, BEFORE the proxy starts.
 *   2. [register]  — add your packet listeners.
 *   3. [init]      — on ProxyInitializeEvent; begins intercepting.
 *   4. [terminate] — on ProxyShutdownEvent; uninjects cleanly.
 *
 * To tune behaviour, reach the underlying API via
 * `PacketEvents.getAPI()` (e.g. `.getSettings().checkForUpdates(false)`).
 */
class PacketEventsManager(
    private val proxy: ProxyServer,
    private val container: PluginContainer,
    private val logger: Logger,
    private val dataDirectory: Path,
) {
    fun load() {
        if (PacketEvents.getAPI()?.isLoaded == true) return
        PacketEvents.setAPI(
            VelocityPacketEventsBuilder.build(proxy, container, logger, dataDirectory),
        )
        PacketEvents.getAPI().load()
    }

    fun register(vararg listeners: PacketListenerCommon) {
        val events = PacketEvents.getAPI().eventManager
        listeners.forEach { events.registerListener(it) }
    }

    fun init() {
        PacketEvents.getAPI().init()
    }

    fun terminate() {
        if (PacketEvents.getAPI()?.isInitialized == true) {
            PacketEvents.getAPI().terminate()
        }
    }
}
