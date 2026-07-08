package com.example.template.messaging

import com.velocitypowered.api.proxy.messages.ChannelIdentifier
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier

/**
 * The plugin-message channels this plugin speaks on.
 *
 * Modern channels are namespaced ("namespace:name"). Use [MinecraftChannelIdentifier.create]
 * for your own, or [MinecraftChannelIdentifier.from] to parse a full "ns:name" string.
 */
object Channels {
    /** Your custom channel: `template:main`. */
    val CUSTOM: ChannelIdentifier = MinecraftChannelIdentifier.create("template", "main")
}
