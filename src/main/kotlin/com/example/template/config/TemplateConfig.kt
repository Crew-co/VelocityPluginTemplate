package com.example.template.config

import org.spongepowered.configurate.objectmapping.ConfigSerializable
import org.spongepowered.configurate.objectmapping.meta.Comment

/**
 * Typed model of `config.yml`.
 *
 * Configurate maps YAML onto these classes. Rules for it to work:
 *  - Annotate every class (and nested class) with [ConfigSerializable].
 *  - Use `var` (mutable) properties, each with a default value.
 *  - `@Comment` lines are written into the file as YAML comments.
 *
 * Add a new option by adding a `var` with a default; existing config files pick
 * up the new key automatically (with its default) on next load.
 */
@ConfigSerializable
class TemplateConfig {
    @Comment("General plugin behaviour.")
    var settings: Settings = Settings()

    @Comment("Player-facing messages. Plain text.")
    var messages: Messages = Messages()

    @Comment("Low-level packet handling (PacketEvents).")
    var packets: Packets = Packets()

    @Comment("GitHub-based update checker.")
    var updater: Updater = Updater()

    @ConfigSerializable
    class Settings {
        @Comment("Log players connecting, switching servers, and leaving.")
        var logConnections: Boolean = true

        @Comment("MOTD shown in the multiplayer server list (the server-list ping).")
        var motd: String = "A Velocity network powered by Template"
    }

    @ConfigSerializable
    class Messages {
        @Comment("Sent to a player just after login. {player} becomes their name.")
        var welcome: String = "Welcome, {player}!"

        @Comment("Shown when a player lacks permission for a command.")
        var noPermission: String = "You don't have permission to use this command."
    }

    @ConfigSerializable
    class Packets {
        @Comment("Master switch for the PacketEvents integration.")
        var enabled: Boolean = true

        @Comment("Log every packet flowing through, in both directions. Very noisy — debugging only.")
        var debugLog: Boolean = false

        @Comment("Chat messages containing any of these words (case-insensitive) are blocked.")
        var blockedWords: List<String> = listOf("badword")

        @Comment("Rewrite the tab-list header/footer on outgoing packets.")
        var tabList: TabList = TabList()

        @ConfigSerializable
        class TabList {
            @Comment("Whether to rewrite the tab-list header/footer.")
            var enabled: Boolean = true

            @Comment("Header text. Empty string = leave the header untouched.")
            var header: String = "My Network"

            @Comment("Footer text. Empty string = leave the footer untouched.")
            var footer: String = "play.example.com"
        }
    }

    @ConfigSerializable
    class Updater {
        @Comment("Check GitHub for a newer release when the proxy starts.")
        var enabled: Boolean = false

        @Comment("Repository to check, as \"owner/repo\" (e.g. \"PaperMC/Velocity\").")
        var repository: String = "YourName/your-repo"

        @Comment("Also notify players holding 'template.update.notify' when they join, if an update is out.")
        var notifyAdminsOnJoin: Boolean = true
    }
}
