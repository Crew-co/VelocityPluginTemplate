package com.example.template.config

import org.slf4j.Logger
import org.spongepowered.configurate.CommentedConfigurationNode
import org.spongepowered.configurate.yaml.NodeStyle
import org.spongepowered.configurate.yaml.YamlConfigurationLoader
import java.nio.file.Files
import java.nio.file.Path

/**
 * Loads, creates, and reloads `config.yml` in the plugin's data directory.
 *
 * On first run the file is created from the defaults in [TemplateConfig]. On
 * later runs, missing keys are filled in with their defaults and written back,
 * so upgrades never leave a half-populated file. Read the current values any
 * time via [config]; call [reload] to re-read from disk.
 */
class ConfigManager(
    private val dataDirectory: Path,
    private val logger: Logger,
) {
    private val configPath: Path = dataDirectory.resolve("config.yml")

    private val loader: YamlConfigurationLoader =
        YamlConfigurationLoader.builder()
            .path(configPath)
            .nodeStyle(NodeStyle.BLOCK)
            .indent(2)
            .build()

    @Volatile
    var config: TemplateConfig = TemplateConfig()
        private set

    /** Reads the file (creating/upgrading it if needed) and updates [config]. */
    fun load(): TemplateConfig {
        try {
            Files.createDirectories(dataDirectory)
            val root: CommentedConfigurationNode = loader.load()
            val loaded = root.get(TemplateConfig::class.java) ?: TemplateConfig()
            // Persist defaults/new keys back to disk.
            root.set(TemplateConfig::class.java, loaded)
            loader.save(root)
            config = loaded
        } catch (e: Exception) {
            logger.error("Failed to load config.yml — keeping previous/default values.", e)
        }
        return config
    }

    /** Alias for [load]; re-reads the file from disk. */
    fun reload(): TemplateConfig = load()
}
