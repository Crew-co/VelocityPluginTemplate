package com.example.template.listener.impl

import com.example.template.listener.ProxyListener
import com.example.template.update.UpdateChecker
import com.velocitypowered.api.event.Subscribe
import com.velocitypowered.api.event.connection.PostLoginEvent
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor

/**
 * Sends a clickable "update available" notice to players holding
 * `template.update.notify` when they join. Only registered when the updater is
 * enabled and `updater.notify-admins-on-join` is true.
 */
class UpdateNotifyListener(
    private val updateChecker: UpdateChecker,
) : ProxyListener {
    @Subscribe
    fun onPostLogin(event: PostLoginEvent) {
        if (!updateChecker.updateAvailable) return

        val player = event.player
        if (!player.hasPermission("template.update.notify")) return

        val latest = updateChecker.latestVersion ?: return
        val url = updateChecker.releaseUrl

        player.sendMessage(
            Component.text("A new version of Template ($latest) is available. ", NamedTextColor.YELLOW)
                .append(
                    Component.text("[Download]", NamedTextColor.AQUA)
                        .clickEvent(ClickEvent.openUrl(url))
                        .hoverEvent(HoverEvent.showText(Component.text("Open the release page"))),
                ),
        )
    }
}
