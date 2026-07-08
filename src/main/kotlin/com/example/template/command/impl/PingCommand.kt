package com.example.template.command.impl

import com.example.template.command.ProxyCommand
import com.velocitypowered.api.command.CommandSource
import com.velocitypowered.api.proxy.Player
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

/**
 * `/ping` (alias `/latency`) — tells the player their current ping.
 * Gated behind the `template.ping` permission.
 */
class PingCommand : ProxyCommand(
    name = "ping",
    aliases = listOf("latency"),
    permission = "template.ping",
) {
    override fun execute(
        source: CommandSource,
        args: List<String>,
    ) {
        if (source !is Player) {
            source.sendMessage(Component.text("Only players have a ping.", NamedTextColor.RED))
            return
        }
        source.sendMessage(
            Component.text("Your ping is ", NamedTextColor.GRAY)
                .append(Component.text("${source.ping}ms", NamedTextColor.AQUA)),
        )
    }
}
