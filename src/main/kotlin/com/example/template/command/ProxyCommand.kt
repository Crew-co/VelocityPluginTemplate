package com.example.template.command

import com.velocitypowered.api.command.CommandSource

/**
 * Base class for a proxy command.
 *
 * To add a command: subclass this, pass a [name] (and optional [aliases] /
 * [permission]) to the constructor, implement [execute], then register the
 * instance via [CommandRegistry] in `TemplatePlugin`.
 */
abstract class ProxyCommand(
    /** Primary label, e.g. "ping" for `/ping`. */
    val name: String,
    /** Extra labels that trigger the same command. */
    val aliases: List<String> = emptyList(),
    /** If non-null, the source must hold this permission node to run the command. */
    val permission: String? = null,
) {
    /**
     * Runs when the command is invoked.
     *
     * @param source who ran it (a Player or the console).
     * @param args the arguments after the label, already split on spaces.
     */
    abstract fun execute(
        source: CommandSource,
        args: List<String>,
    )

    /** Optional tab-completion. Return suggestions for the current [args]. */
    open fun suggest(
        source: CommandSource,
        args: List<String>,
    ): List<String> = emptyList()
}
