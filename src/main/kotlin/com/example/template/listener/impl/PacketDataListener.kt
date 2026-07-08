package com.example.template.listener.impl

import com.example.template.config.ConfigManager
import com.example.template.listener.ProxyListener
import com.velocitypowered.api.event.Subscribe
import com.velocitypowered.api.event.command.CommandExecuteEvent
import com.velocitypowered.api.event.proxy.ProxyPingEvent
import com.velocitypowered.api.proxy.server.ServerPing
import net.kyori.adventure.text.Component

/**
 * Modifying the contents of packets through Velocity's official, stable API.
 * Each event below wraps a packet whose data you can rewrite or cancel:
 *
 *  - [CommandExecuteEvent] — the command a player runs. Rewrite it, block it,
 *    or force it to run on the backend server.
 *  - [ProxyPingEvent] — the server-list ping (MOTD, player count, favicon…).
 *
 * These cover the vast majority of "modify packet data" needs. For arbitrary,
 * low-level packet read/write on any packet type, see docs/PACKETEVENTS.md.
 *
 * Note on chat: `PlayerChatEvent` can observe chat, but on modern Minecraft
 * (1.19.1+) chat is cryptographically signed, so rewriting message *content* is
 * restricted. Prefer denying/allowing over rewriting there.
 */
class PacketDataListener(
    private val config: ConfigManager,
) : ProxyListener {
    @Subscribe
    fun onCommandExecute(event: CommandExecuteEvent) {
        // `command` is the text without the leading slash, e.g. "hub" or "msg bob hi".
        val command = event.command

        // Rewrite "/hub" (and "/hub anything") into "/server lobby".
        if (command == "hub" || command.startsWith("hub ")) {
            event.result = CommandExecuteEvent.CommandResult.command("server lobby")
        }
    }

    @Subscribe
    fun onProxyPing(event: ProxyPingEvent) {
        val motd: Component = Component.text(config.config.settings.motd)
        val modified: ServerPing =
            event.ping
                .asBuilder()
                .description(motd)
                .build()
        event.ping = modified
    }
}
