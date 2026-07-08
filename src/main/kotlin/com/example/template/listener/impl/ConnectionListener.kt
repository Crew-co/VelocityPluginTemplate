package com.example.template.listener.impl

import com.example.template.config.ConfigManager
import com.example.template.listener.ProxyListener
import com.velocitypowered.api.event.Subscribe
import com.velocitypowered.api.event.connection.DisconnectEvent
import com.velocitypowered.api.event.connection.PostLoginEvent
import com.velocitypowered.api.event.player.ServerConnectedEvent
import net.kyori.adventure.text.Component
import org.slf4j.Logger

/**
 * Logs connection activity (toggleable via config) and greets players on login
 * using the configurable welcome message.
 *
 * Each @Subscribe method handles one event type. Browse more under
 * `com.velocitypowered.api.event.*`.
 */
class ConnectionListener(
    private val logger: Logger,
    private val config: ConfigManager,
) : ProxyListener {
    @Subscribe
    fun onPostLogin(event: PostLoginEvent) {
        val name = event.player.username
        if (config.config.settings.logConnections) {
            logger.info("{} connected to the proxy.", name)
        }
        val welcome = config.config.messages.welcome.replace("{player}", name)
        event.player.sendMessage(Component.text(welcome))
    }

    @Subscribe
    fun onServerConnected(event: ServerConnectedEvent) {
        if (config.config.settings.logConnections) {
            logger.info("{} is now on {}.", event.player.username, event.server.serverInfo.name)
        }
    }

    @Subscribe
    fun onDisconnect(event: DisconnectEvent) {
        if (config.config.settings.logConnections) {
            logger.info("{} left the proxy.", event.player.username)
        }
    }
}
