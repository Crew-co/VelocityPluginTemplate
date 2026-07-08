# Velocity Plugin Template (Kotlin)

A batteries-included starting point for a [Velocity](https://papermc.io/software/velocity) proxy plugin written in Kotlin. It ships with:

- **Quality-of-life Gradle setup** — Kotlin, a version catalog, the Shadow fat-jar plugin, and jpenilla's `run-velocity` task for one-command testing.
- **A small command framework** — write a command as a class, register it in one line.
- **A small event framework** — group your `@Subscribe` handlers into listener classes and register them together.
- **A config layer** — typed, commented YAML via Configurate, with a `ConfigManager` that creates/upgrades the file and reloads at runtime.
- **Packet & plugin-message handling** — a plugin-messaging manager, examples of modifying packet data through Velocity's API (custom channels, command rewriting, MOTD/ping), and **built-in low-level packet handling via PacketEvents** (lifecycle helper + example listeners).
- **A GitHub update checker** — opt-in, async, with an optional admin join notice.
- Working examples throughout (`/ping`, `/networkinfo`, `/templatereload`, a connection logger, a plugin-message echo, and command/ping rewriting).

---

## Requirements

- **JDK 17+** — that's all you strictly need installed. Gradle's toolchain support (via the Foojay resolver) will fetch a matching JDK automatically if yours doesn't fit.
- No global Gradle install needed — use the bundled wrapper (`./gradlew`).

---

## Quick start

```bash
# 1. Build the plugin jar
./gradlew build
#    -> build/libs/template-1.0.0.jar

# 2. Spin up a throwaway Velocity proxy with your plugin already loaded
./gradlew runVelocity
```

`runVelocity` downloads a Velocity proxy the first time, drops your freshly built jar into it, and starts it in your terminal. Type `end` (or Ctrl+C) to stop it. Its working files live in `run/`, which is git-ignored.

To use the plugin on a real proxy, copy `build/libs/template-<version>.jar` into your proxy's `plugins/` folder and restart.

---

## Make it yours

Everything identifying the plugin lives in **`gradle.properties`** — this is the single source of truth. Edit these, and both the jar and the generated `velocity-plugin.json` update automatically:

```properties
pluginId=template                       # lowercase [a-z0-9-_]; how others depend on you
pluginName=Template
pluginVersion=1.0.0
pluginDescription=...
pluginAuthor=YourName
group=com.example
pluginMain=com.example.template.TemplatePlugin
```

If you rename the package/main class, update `group` and `pluginMain` to match, and move the files under `src/main/kotlin/...` accordingly.

> **How the metadata works:** Velocity reads a `velocity-plugin.json` from your jar at runtime. Rather than hand-maintaining it (or wiring up the `kapt` annotation processor), this template keeps a token file at `src/main/resources/velocity-plugin.json` and fills it in from `gradle.properties` during `processResources`. One place to edit, no annotation processing.

---

## Adding a command

1. Create a class in `command/impl/` extending `ProxyCommand`:

```kotlin
package com.example.template.command.impl

import com.example.template.command.ProxyCommand
import com.velocitypowered.api.command.CommandSource
import net.kyori.adventure.text.Component

class HelloCommand : ProxyCommand(
    name = "hello",
    aliases = listOf("hi"),
    permission = "template.hello",   // optional; omit for no permission check
) {
    override fun execute(source: CommandSource, args: List<String>) {
        source.sendMessage(Component.text("Hello, ${args.firstOrNull() ?: "world"}!"))
    }

    // optional tab-completion
    override fun suggest(source: CommandSource, args: List<String>) =
        listOf("world", "there")
}
```

2. Register it in `TemplatePlugin.registerCommands()`:

```kotlin
CommandRegistry(this, proxy).register(
    PingCommand(),
    InfoCommand(proxy),
    HelloCommand(),          // <-- add it here
)
```

That's it. `CommandRegistry` builds the Velocity `CommandMeta` (name + aliases), enforces the permission (with a red "no permission" message), and hands the rest to your `execute`.

---

## Adding an event listener

1. Create a class in `listener/impl/` implementing `ProxyListener`, with one `@Subscribe` method per event:

```kotlin
package com.example.template.listener.impl

import com.example.template.listener.ProxyListener
import com.velocitypowered.api.event.Subscribe
import com.velocitypowered.api.event.player.KickedFromServerEvent

class KickListener : ProxyListener {
    @Subscribe
    fun onKick(event: KickedFromServerEvent) {
        // handle the kick...
    }
}
```

2. Register it in `TemplatePlugin.registerListeners()`:

```kotlin
ListenerRegistry(this, proxy).register(
    ConnectionListener(logger),
    KickListener(),          // <-- add it here
)
```

Browse available events under `com.velocitypowered.api.event.*` (packages like `connection`, `player`, `proxy`, `command`).

> **Note:** the main `TemplatePlugin` class is itself auto-registered by Velocity, so `@Subscribe` methods placed directly on it (like `onProxyInitialize`) also work without going through `ListenerRegistry`.

---

## Configuration

Config is a typed YAML file backed by [Configurate](https://github.com/SpongePowered/Configurate). The model lives in `config/TemplateConfig.kt`, and `ConfigManager` handles the file at `plugins/template/config.yml`.

On first start the file is written from the defaults; on later starts, any keys you've added are filled in with their defaults and saved back, so upgrades never leave a half-populated file.

**Add a setting** — add a `var` with a default (and optionally a `@Comment`) to `TemplateConfig`:

```kotlin
@ConfigSerializable
class Settings {
    var logConnections: Boolean = true
    var motd: String = "A Velocity network"
    var maxWarnings: Int = 3          // <-- new key, auto-added on next load
}
```

**Read it** anywhere you hold the `ConfigManager`: `config.config.settings.maxWarnings`. Because values are read live, they reflect reloads automatically.

**Reload at runtime** with `/templatereload` (permission `template.reload`), which calls `ConfigManager.reload()`.

Rules for the model classes: annotate every class with `@ConfigSerializable`, use `var` properties, and give each a default. To use a different format, swap the loader artifact in the version catalog (`configurate-hocon`, `configurate-gson`, …) and the loader class in `ConfigManager`.

---

## Plugin messages & modifying packet data

There are two levels to this, depending on what you need.

### 1. Official API (built in, no extra dependencies)

**Plugin messages (custom-payload packets).** Register a channel on startup, then handle it:

- `Channels.kt` defines the channel id (`template:main`).
- `PluginMessageManager` registers channels and sends payloads (`sendToPlayer`, `sendToServer`).
- `PluginMessageListener` shows the pattern: filter by `event.identifier`, read `event.data`, set `event.result` to `ForwardResult.handled()` (consume) or `forward()` (pass through), and optionally reply with modified bytes.

Send structured data with `java.io.DataOutputStream` and read it back with `event.dataAsDataStream()`.

**Modifying packet data via events.** `PacketDataListener` demonstrates rewriting the data those packets carry, entirely through the stable API:

- `CommandExecuteEvent` — rewrite `/hub` into `/server lobby`, or block/allow commands.
- `ProxyPingEvent` — override the server-list MOTD (pulled from config).

Other events in the same vein: `TabCompleteEvent` (suggestions), `PlayerChooseInitialServerEvent` (where a player first lands), and `PlayerChatEvent` (observe/deny chat — note signed-chat limits on *rewriting* content in 1.19.1+).

### 2. Raw low-level packets (PacketEvents, built in)

For reading/rewriting **any** packet the API doesn't surface, the template bundles
[PacketEvents](https://github.com/retrooper/packetevents) (injected into the Netty
pipeline). It's wired in and gated behind `packets.enabled` in config:

- `packet/PacketEventsManager.kt` owns the `load` → `register` → `init` → `terminate`
  lifecycle (booted from `TemplatePlugin`).
- `packet/listener/ChatFilterPacketListener.kt` — reads inbound chat and cancels
  blocked words (from config), replying to the player.
- `packet/listener/TabListPacketListener.kt` — modifies an outbound packet:
  rewrites the tab-list header/footer from config.
- `packet/listener/PacketFlowLogger.kt` — logs packets in both directions when
  `packets.debug-log` is on.

Add a listener by extending `PacketListenerAbstract` and registering it in
`TemplatePlugin.registerPacketListeners()`. Full details — reading, cancelling,
modifying, injecting packets, plus the signed-chat/versioning caveats and how to
remove it — are in **[docs/PACKETEVENTS.md](docs/PACKETEVENTS.md)**.

> Note: PacketEvents is relocated in `shadowJar` (mandatory) and pulled from the
> CodeMC repo, both already configured.

---

## Update checking

An opt-in GitHub update checker lives in `update/UpdateChecker.kt`. Enable it in config:

```yaml
updater:
  enabled: true
  repository: "YourName/your-repo"      # owner/repo
  notify-admins-on-join: true
```

On startup it asynchronously hits GitHub's `releases/latest` API, compares the tag
to your running version (segment-by-segment, so `1.10.0 > 1.9.0`), and logs the
result. If `notify-admins-on-join` is on, players holding `template.update.notify`
get a clickable "[Download]" message when they join.

It uses only the JDK HTTP client — no extra dependency — reading just the release
tag and building the release link itself. Unauthenticated GitHub allows ~60
checks/hour per IP, fine for a once-per-startup check. It never downloads or
installs anything; it only notifies.

---

## Project layout

```
├── build.gradle.kts            # plugins, deps, tasks
├── settings.gradle.kts         # repos + toolchain auto-provisioning
├── gradle.properties           # <- your plugin's identity lives here
├── gradle/libs.versions.toml   # all versions, in one place
├── docs/PACKETEVENTS.md        # optional raw-packet guide (PacketEvents)
└── src/main/
    ├── kotlin/com/example/template/
    │   ├── TemplatePlugin.kt            # entry point
    │   ├── command/
    │   │   ├── ProxyCommand.kt          # base class you extend
    │   │   ├── CommandRegistry.kt       # adapter -> Velocity
    │   │   └── impl/                    # PingCommand, InfoCommand, ReloadCommand
    │   ├── config/
    │   │   ├── TemplateConfig.kt        # typed config model
    │   │   └── ConfigManager.kt         # load / create / reload
    │   ├── messaging/
    │   │   ├── Channels.kt              # channel identifiers
    │   │   └── PluginMessageManager.kt  # register + send
    │   ├── packet/
    │   │   ├── PacketEventsManager.kt   # PacketEvents lifecycle
    │   │   └── listener/                # ChatFilter, TabList, PacketFlowLogger
    │   ├── update/
    │   │   └── UpdateChecker.kt         # GitHub release check (opt-in)
    │   └── listener/
    │       ├── ProxyListener.kt         # marker interface
    │       ├── ListenerRegistry.kt      # registers listeners
    │       └── impl/                    # Connection, PluginMessage, PacketData
    └── resources/
        └── velocity-plugin.json         # token file, filled at build time
```

---

## Gradle tasks & plugins

| Command | What it does |
| --- | --- |
| `./gradlew build` | Compiles and produces the shaded jar in `build/libs/`. |
| `./gradlew runVelocity` | Downloads a Velocity proxy and runs it with your plugin. |
| `./gradlew shadowJar` | Just the fat-jar step. |
| `./gradlew clean` | Deletes `build/`. |

The QoL plugins doing the work (all pinned in `gradle/libs.versions.toml`):

- **`org.jetbrains.kotlin.jvm`** — Kotlin support; also auto-adds the stdlib.
- **`com.gradleup.shadow`** — bundles the Kotlin stdlib (and any `implementation` deps) into the jar, since Velocity has no Kotlin runtime of its own.
- **`xyz.jpenilla.run-velocity`** — the `runVelocity` task.
- **`org.gradle.toolchains.foojay-resolver-convention`** — auto-downloads the right JDK.

---

## Continuous integration & releases

Two GitHub Actions workflows are included under `.github/workflows/`:

**`build.yml`** — on every push to `main`/`master` and on pull requests, it validates
the Gradle wrapper, builds the plugin, and uploads the jar as a run artifact. Nothing
to configure; it works as soon as the repo is on GitHub.

**`release.yml`** — on pushing a version tag, it builds and publishes a GitHub Release
with the jar attached and auto-generated notes:

```bash
git tag v1.2.0
git push origin v1.2.0
```

The tag name (minus a leading `v`) becomes the plugin version via
`-PpluginVersion=1.2.0`, so the jar is `template-1.2.0.jar` and the plugin reports
`1.2.0` — **you don't edit `gradle.properties` to cut a release.** It uses the
built-in `GITHUB_TOKEN` (no secrets to set up) and the `gh` CLI, so no third-party
release action is involved.

This pairs with the update checker: tag `vX.Y.Z`, and other servers running the
plugin with `updater.enabled` will detect the new release.

> To also publish to Modrinth/Hangar, add a step using their upload actions after
> the build; the jar is at `build/libs/*.jar`.

---

## Bundling extra libraries

Add them as `implementation(...)` in `build.gradle.kts` — Shadow will fold them into the jar. If a library is one that other plugins might also bundle (Gson, Guava, Caffeine…), **relocate** it to avoid clashes:

```kotlin
tasks.shadowJar {
    relocate("com.google.gson", "com.example.template.libs.gson")
}
```

---

## Prefer the `@Plugin` annotation instead?

If you'd rather declare metadata in code with `@Plugin` (and let the annotation processor generate `velocity-plugin.json`), you can. Delete `src/main/resources/velocity-plugin.json` and the `processResources` block, then:

```kotlin
// build.gradle.kts
plugins {
    kotlin("kapt")
}
dependencies {
    kapt(libs.velocity.api)
}
```

```kotlin
// TemplatePlugin.kt
@Plugin(id = "template", name = "Template", version = "1.0.0", authors = ["YourName"])
class TemplatePlugin @Inject constructor(/* ... */)
```

The resource approach is the default here because it keeps the version in one place and avoids the extra `kapt` step.

---

## Troubleshooting

- **`Did not find a valid velocity-plugin.json`** — the descriptor wasn't in the jar. Make sure `src/main/resources/velocity-plugin.json` exists and `pluginMain` in `gradle.properties` matches your real main-class path.
- **`ClassNotFoundException: kotlin.jvm.internal...` at runtime** — you're loading the plain `jar`, not the shaded one. Use `build/libs/<name>-<version>.jar` (produced by `shadowJar`), not any `-slim`/unshaded variant.
- **Wrong Java version** — Velocity needs Java 17+. The toolchain targets 17; let Gradle provision it, or install a JDK 17+.
- **Version bumps** — change dependency/plugin versions in `gradle/libs.versions.toml`, and the proxy version tested by `runVelocity` in the same file.
