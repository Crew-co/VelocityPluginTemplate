# Low-level packet handling (PacketEvents)

Velocity's public API doesn't expose raw Minecraft packets, so this template
bundles [PacketEvents](https://github.com/retrooper/packetevents), which injects
into the Netty pipeline to give you every packet in both directions. It's already
wired in — this doc explains how, how to extend it, and the sharp edges.

> Prefer the official API when it covers your need: `CommandExecuteEvent`,
> `ProxyPingEvent`, `PluginMessageEvent`, chat/tab-complete. PacketEvents is for
> when you need a packet the API doesn't surface. The two coexist fine.

## What's already set up

- **Build** — `packetevents-velocity` is an `implementation` dependency (CodeMC
  repo), bundled and **relocated** in `shadowJar` so it can't clash with another
  plugin that also ships PacketEvents.
- **Lifecycle** — `packet/PacketEventsManager.kt` wraps `load()` / `init()` /
  `terminate()`. `TemplatePlugin` calls `load()` in its constructor, `init()` on
  `ProxyInitializeEvent`, and `terminate()` on `ProxyShutdownEvent`.
- **Config gate** — everything is behind `packets.enabled` in `config.yml`. Set it
  to `false` to keep PacketEvents bundled but dormant (it's `load()`ed but never
  `init()`ed, so nothing is intercepted).
- **Examples** — `packet/listener/`:
  - `ChatFilterPacketListener` — reads inbound chat, cancels blocked words, replies.
  - `TabListPacketListener` — modifies an OUTBOUND packet: rewrites the tab-list
    header/footer from config.
  - `PacketFlowLogger` — logs every packet in both directions when `packets.debug-log`
    is on.

## Adding a listener

1. Extend `PacketListenerAbstract` and override `onPacketReceive` (client→proxy)
   and/or `onPacketSend` (proxy→client):

```kotlin
class MyPacketListener : PacketListenerAbstract(PacketListenerPriority.NORMAL) {
    override fun onPacketReceive(event: PacketReceiveEvent) {
        if (event.packetType != PacketType.Play.Client.CHAT_MESSAGE) return
        val wrapper = WrapperPlayClientChatMessage(event)
        // read wrapper.message, inspect event.user, event.isCancelled = true, etc.
    }
}
```

2. Register it in `TemplatePlugin.registerPacketListeners()`:

```kotlin
packetEvents.register(
    ChatFilterPacketListener(configManager),
    PacketFlowLogger(logger, configManager),
    MyPacketListener(),          // <-- add it here
)
```

Find the type + wrapper you need by browsing `PacketType.Play.Client.*` /
`PacketType.Play.Server.*` and the matching `com.github.retrooper.packetevents.wrapper.*`
classes. Each wrapper's getters/setters map to that packet's fields.

## Reading, cancelling, modifying, injecting

```kotlin
// READ — wrap the event and use getters.
val chat = WrapperPlayClientChatMessage(event).message

// CANCEL — drop the packet entirely.
event.isCancelled = true

// MODIFY — build the wrapper from the event, mutate a field; PacketEvents
// re-encodes it. This is exactly what TabListPacketListener does:
val footer = WrapperPlayServerPlayerListHeaderAndFooter(event)
footer.setHeader(Component.text("My Network"))   // net.kyori.adventure Component

// INJECT — send a brand-new packet to a player.
val user = event.user
user.sendPacket(WrapperPlayServerSystemChatMessage(false, Component.text("hi")))
```

`event.user` is a PacketEvents `User` (name, UUID, `sendMessage`, `sendPacket`).
On Velocity you can also map back to a Velocity `Player` via the proxy using the
user's UUID when you need the full API.

## Sharp edges

- **Signed chat (1.19.1+).** Rewriting the *content* of client chat packets breaks
  the client's signature chain. Cancelling is fine; for rewriting, prefer
  `PlayerChatEvent` or drop-and-resend as a system message.
- **Version differences.** Packet layouts change across Minecraft versions.
  PacketEvents abstracts most of it, but test against every version you advertise.
- **One instance per proxy.** If another bundled plugin also initialises
  PacketEvents, guard with the checks in `PacketEventsManager` (they already test
  `isLoaded` / `isInitialized`).
- **Keep listeners fast.** They run on Netty threads. Do no blocking I/O there;
  hand heavy work to `proxy.scheduler`.
- **Bump the version** in `gradle/libs.versions.toml` (`packetevents`) as new
  Minecraft versions land: <https://github.com/retrooper/packetevents/releases>.

## Removing it

If you don't want packet handling: delete the `packet/` package, the
`packetEvents` wiring in `TemplatePlugin`, the `packets` block in `TemplateConfig`,
the `implementation(libs.packetevents.velocity)` line, the two `relocate(...)`
calls, and the CodeMC repo in `settings.gradle.kts`.
