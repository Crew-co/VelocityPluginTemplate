package com.example.template.command.impl

import com.example.template.command.ProxyCommand
import com.example.template.config.ConfigManager
import com.velocitypowered.api.command.CommandSource
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

/**
 * `/templatereload` (alias `/treload`) — reloads `config.yml` from disk without
 * restarting the proxy. Gated behind `template.reload`.
 */
class ReloadCommand(
    private val config: ConfigManager,
) : ProxyCommand(
        name = "templatereload",
        aliases = listOf("treload"),
        permission = "template.reload",
    ) {
    override fun execute(
        source: CommandSource,
        args: List<String>,
    ) {
        config.reload()
        source.sendMessage(Component.text("Configuration reloaded.", NamedTextColor.GREEN))
    }
}
