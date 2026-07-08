package com.example.template.command

import com.velocitypowered.api.command.SimpleCommand
import com.velocitypowered.api.proxy.ProxyServer
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

/**
 * Registers [ProxyCommand]s with Velocity's command manager.
 *
 * The [plugin] argument is the main plugin instance; Velocity uses it to
 * associate registered commands with your plugin.
 */
class CommandRegistry(
    private val plugin: Any,
    private val proxy: ProxyServer,
) {
    fun register(vararg commands: ProxyCommand) {
        val manager = proxy.commandManager
        for (command in commands) {
            val meta =
                manager
                    .metaBuilder(command.name)
                    .aliases(*command.aliases.toTypedArray())
                    .plugin(plugin)
                    .build()
            manager.register(meta, Adapter(command))
        }
    }

    /** Bridges the friendly [ProxyCommand] API onto Velocity's [SimpleCommand]. */
    private class Adapter(
        private val command: ProxyCommand,
    ) : SimpleCommand {
        override fun execute(invocation: SimpleCommand.Invocation) {
            val source = invocation.source()
            val permission = command.permission
            if (permission != null && !source.hasPermission(permission)) {
                source.sendMessage(
                    Component.text(
                        "You don't have permission to use this command.",
                        NamedTextColor.RED,
                    ),
                )
                return
            }
            command.execute(source, invocation.arguments().toList())
        }

        override fun suggest(invocation: SimpleCommand.Invocation): List<String> =
            command.suggest(invocation.source(), invocation.arguments().toList())
    }
}
