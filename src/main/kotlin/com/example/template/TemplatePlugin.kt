package com.example.template

import com.example.template.command.CommandRegistry
import com.example.template.command.impl.InfoCommand
import com.example.template.command.impl.PingCommand
import com.example.template.command.impl.ReloadCommand
import com.example.template.config.ConfigManager
import com.example.template.listener.ListenerRegistry
import com.example.template.listener.impl.ConnectionListener
import com.example.template.listener.impl.PacketDataListener
import com.example.template.listener.impl.PluginMessageListener
import com.example.template.listener.impl.UpdateNotifyListener
import com.example.template.messaging.Channels
import com.example.template.messaging.PluginMessageManager
import com.example.template.packet.PacketEventsManager
import com.example.template.packet.listener.ChatFilterPacketListener
import com.example.template.packet.listener.PacketFlowLogger
import com.example.template.packet.listener.TabListPacketListener
import com.example.template.update.UpdateChecker
import com.google.inject.Inject
import com.velocitypowered.api.event.Subscribe
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent
import com.velocitypowered.api.plugin.PluginContainer
import com.velocitypowered.api.plugin.annotation.DataDirectory
import com.velocitypowered.api.proxy.ProxyServer
import org.slf4j.Logger
import java.nio.file.Path

/**
 * Entry point. Velocity constructs this class (via Guice) using the constructor
 * below, and automatically registers it as an event listener — which is why the
 * @Subscribe methods here run without any manual registration.
 *
 * Injected for us:
 *  - `ProxyServer`      — the proxy API.
 *  - `Logger`           — SLF4J logger.
 *  - `@DataDirectory`   — this plugin's folder (plugins/<id>/), for the config.
 *  - `PluginContainer`  — this plugin's descriptor (used for the version + PacketEvents).
 *
 * Plugin metadata lives in `src/main/resources/velocity-plugin.json`, generated
 * from `gradle.properties` at build time.
 */
class TemplatePlugin
    @Inject
    constructor(
        private val proxy: ProxyServer,
        private val logger: Logger,
        @DataDirectory private val dataDirectory: Path,
        private val container: PluginContainer,
    ) {
        private val pluginVersion: String = container.description.version.orElse("unknown")
        private val configManager = ConfigManager(dataDirectory, logger)
        private val pluginMessages = PluginMessageManager(proxy)
        private val packetEvents = PacketEventsManager(proxy, container, logger, dataDirectory)

        init {
            // PacketEvents must be prepared before the proxy accepts connections,
            // so this happens at construction time rather than on init.
            packetEvents.load()
        }

        @Subscribe
        fun onProxyInitialize(event: ProxyInitializeEvent) {
            configManager.load()
            pluginMessages.register(Channels.CUSTOM)
            registerCommands()
            registerListeners()
            registerPacketListeners()
            setupUpdater()
            logger.info("Template plugin enabled.")
        }

        @Subscribe
        fun onProxyShutdown(event: ProxyShutdownEvent) {
            packetEvents.terminate()
        }

        private fun registerCommands() {
            CommandRegistry(this, proxy).register(
                PingCommand(),
                InfoCommand(proxy),
                ReloadCommand(configManager),
            )
        }

        private fun registerListeners() {
            ListenerRegistry(this, proxy).register(
                ConnectionListener(logger, configManager),
                PluginMessageListener(logger),
                PacketDataListener(configManager),
            )
        }

        private fun registerPacketListeners() {
            if (!configManager.config.packets.enabled) return
            packetEvents.register(
                ChatFilterPacketListener(configManager),
                TabListPacketListener(configManager),
                PacketFlowLogger(logger, configManager),
            )
            packetEvents.init()
        }

        private fun setupUpdater() {
            val updater = configManager.config.updater
            if (!updater.enabled) return

            val checker = UpdateChecker(logger, pluginVersion, updater.repository)
            checker.checkAsync()

            if (updater.notifyAdminsOnJoin) {
                ListenerRegistry(this, proxy).register(UpdateNotifyListener(checker))
            }
        }
    }
