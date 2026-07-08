package com.example.template.listener

import com.velocitypowered.api.proxy.ProxyServer

/**
 * Registers [ProxyListener]s with Velocity's event manager in one call.
 *
 * Under the hood this is just `eventManager.register(plugin, listener)` for each
 * one — the thin wrapper keeps `TemplatePlugin` tidy and gives you a single place
 * to add cross-cutting behaviour (logging, metrics) later if you want.
 */
class ListenerRegistry(
    private val plugin: Any,
    private val proxy: ProxyServer,
) {
    fun register(vararg listeners: ProxyListener) {
        val eventManager = proxy.eventManager
        listeners.forEach { listener -> eventManager.register(plugin, listener) }
    }
}
