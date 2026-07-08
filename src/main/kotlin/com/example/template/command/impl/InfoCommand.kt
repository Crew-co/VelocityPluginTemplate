package com.example.template.command.impl

import com.example.template.command.ProxyCommand
import com.velocitypowered.api.command.CommandSource
import com.velocitypowered.api.proxy.ProxyServer
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

/**
 * `/networkinfo` (alias `/netinfo`) — reports how many players are online and
 * how many backend servers are registered. No permission required.
 *
 * Shows how to (a) use the injected [ProxyServer] and (b) provide tab-completion.
 */
class InfoCommand(
    private val proxy: ProxyServer,
) : ProxyCommand(
        name = "networkinfo",
        aliases = listOf("netinfo"),
    ) {
    override fun execute(
        source: CommandSource,
        args: List<String>,
    ) {
        val players = proxy.playerCount
        val servers = proxy.allServers.size
        source.sendMessage(
            Component.text("Network: ", NamedTextColor.GRAY)
                .append(Component.text("$players online", NamedTextColor.GREEN))
                .append(Component.text(" across ", NamedTextColor.GRAY))
                .append(Component.text("$servers servers", NamedTextColor.GREEN)),
        )
    }

    override fun suggest(
        source: CommandSource,
        args: List<String>,
    ): List<String> = if (args.size <= 1) listOf("status") else emptyList()
}
