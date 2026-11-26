# Jimbot - KSP Command & Annotation Framework

A modern, compile-time Discord bot command and interaction routing framework built with Kotlin, [Kord](https://github.com/kordlib/kord), and [Kotlin Symbol Processing (KSP)](https://github.com/google/ksp). 

This project leverages compile-time annotation processing to eliminate command and interaction registration boilerplate, detect key/ID collisions during compilation, and execute event routing via $O(1)$ static lookup registries.

---

## 1. Architectural Overview

The repository is organized into a clean multi-module Gradle structure:

* **`:ksp-processor`**: Contains custom annotation definitions (`@SlashCommand`, `@ButtonHandler`, `@ModalHandler`, `@ReactionHandler`, `@RequireRoles`, `@RequireChannels`, `@AutoDefer`, `@Cooldown`, `@CommandCategory`) and the KSP `SymbolProcessor` implementation (`CommandProcessor`) that generates interaction dispatch registries and descriptors.
* **`:bot`**: Contains the core Discord bot application, event listeners, database persistence layer, Discord command synchronization, and command implementations.

### Why Annotations & KSP?
In standard architectures, adding Discord commands, button listeners, or modal handlers requires manual registration across multiple files (enums, startup scripts, router loops). 

With this annotation system:
1. **Zero Registration Boilerplate**: Commands and interaction handlers are discovered automatically at compile time.
2. **Compile-Time Safety**: Key collisions (duplicate slash commands, button IDs, modal IDs, or reaction emojis) fail the build immediately before runtime.
3. **$O(1)$ Direct Dispatching**: Generates static dispatch tables instead of runtime reflection or iterative $O(n)$ handler scans.
4. **Declarative Metadata**: Categories, permissions, cooldowns, auto-deferral, and validation rules live directly on the command definitions.

---

## 2. Completed Features

### 2.1 `@SlashCommand` Discovery & Metadata Overrides
* **Annotation**: `@SlashCommand(root = "...", sub = "...", description = "...", category = "...", roles = [...], channels = [...], autoDefer = true, cooldownSeconds = 10)`
* **Key Derivation**:
  * If `root` or `sub` are explicitly provided in the annotation, those values are used.
  * Defaults:
    * **Root Command**: Inferred from the base class name (e.g., `BaseRecruitmentCommand` $\rightarrow$ `recruitment`).
    * **Subcommand**: Inferred from the command class name (e.g., `Apply` $\rightarrow$ `apply`).
    * **Routing Key**: Formatted as `"root:sub"` (e.g., `"recruitment:apply"`).
* **Compile-Time Duplicate Detection**: Build fails with `Duplicate key Detected : [root:sub]` if two commands share the same key.

### 2.2 `@ButtonHandler`, `@ModalHandler` & `@ReactionHandler` $O(1)$ Routing
* **`@ButtonHandler(id = "...")`**: Maps button interactions directly into `GeneratedCommands.byButtonId`.
* **`@ModalHandler(id = "...")`**: Maps modal submissions directly into `GeneratedCommands.byModalId`.
* **`@ReactionHandler(emoji = "...")`**: Maps message reactions directly into `GeneratedCommands.byReactionEmoji`.
* **Compile-Time Safety**: Prevents duplicate handler keys across the codebase.

### 2.3 Command Categories & Dynamic Help Generation
* **Categories**: Group commands by custom category using `category = "..."` on `@SlashCommand` or `@CommandCategory("...")`.
* **Generated Category Map**: `GeneratedCommands.byCategory` maps each category name to its list of `CommandModule` instances.
* **Dynamic Help**: Commands like `ListAllCommands` and `SpecificCommand` inspect compile-time descriptors to render syntax, arguments, permissions, and cooldowns.

### 2.4 Declarative Permission System (`CommandPermissionEvaluator`)
* **Role & Channel Constraints**: Enforce role requirements via `@RequireRoles("lead", "co")` or `@RequireChannels("...")`.
* **Centralized Evaluation**: Role checks, dev-bot tech lead gating, bot exclusions, and owner bypasses are evaluated in `CommandPermissionEvaluator` before command execution.

### 2.5 Automated Discord Registration & Command Synchronization
* **`DiscordCommandRegistrar`**: Automatically creates and updates Discord guild application commands from `GeneratedCommands.bySlashName` without manual registration loops in `Main.kt`.
* **Automatic Subcommand & Argument Mapping**: Converts `ArgumentType` models into Kord Discord option types, choices, and autocompletion hooks.

### 2.6 Automatic Command Validation (`CommandValidator`)
* Validates required arguments and option formats (e.g. Hex color format `#RRGGBB`, player/clan tag prefixes `#`, TownHall and Count ranges) before executing command logic.

### 2.7 Quality of Life: Auto-Defer & Cooldowns
* **`@AutoDefer`**: Automatically defers Discord interactions (ephemeral or public) before long-running execution.
* **`@Cooldown` / `CooldownManager`**: Enforces rate limiting per user, guild, or channel with remaining duration reporting.
* **Execution Logging**: Logs start, completion time in ms, execution duration, and caught exceptions.

### 2.8 Externalized Server Configuration & Multi-Server Portability
* **File Resource (`resources/serverConfig.toml`)**: All server-specific properties are completely decoupled from code into a TOML resource file, allowing the bot to run on any server without code modifications:
  * **Guild ID & Server Branding**: `guildId`, `serverName`, and `serverNameWithEmoji`.
  * **Role Mapping**: `[[roles]]` defining role IDs, names, prefixes, and aliases (e.g. `lead`, `co`, `gate`, `th9`–`th18`).
  * **Channel & Tag Mapping**: `[channels]` (e.g., `apply`, `entry`, `spots`, `landing`) and `[tags]` (e.g., `new`, `miss`, `th9`–`th18`).
  * **Sync & Spots Settings**: `[sync]` category/details and `[[spots]]` defining Town Hall tiers and embed color themes.
  * **Dynamic Role Groups**: `[[roleGroups]]` configuring role hierarchy, separators, and dynamic clan/staff/rep/TH role bindings.
  * **Live Reloading**: Reloads all templates, role groups, and configurations dynamically via `/refreshtemplates`.

---

## 3. How to Use Completed Features

### 3.1 Creating an Annotated Slash Command

```kotlin
package com.jimmy.commands.management

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.Cooldown
import com.jimmy.annotations.CooldownType
import com.jimmy.annotations.RequireRoles
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.rest.builder.message.embed

@SlashCommand(
    description = "Refresh server templates",
    category = "Management"
)
@RequireRoles("lead", "co")
@Cooldown(durationSeconds = 15, type = CooldownType.USER)
@AutoDefer(ephemeral = true)
class RefreshTemplates : BaseManagementCommand() {

    override suspend fun execute(context: SlashCommandContext) {
        // Execute command logic
    }
}
```

### 3.2 Handling Discord Buttons with `@ButtonHandler`

```kotlin
@SlashCommand
class Temp : BaseManagementCommand() {

    companion object {
        const val TEMP_RUN = "TempRun"
    }

    override val description: String = "Temporary Command"

    override suspend fun execute(context: SlashCommandContext) {
        // Send message with button componentId = TEMP_RUN
    }

    @ButtonHandler(TEMP_RUN)
    suspend fun ButtonInteractionCreateEvent.tempRunButtonHandler() {
        val respond = interaction.deferEphemeralResponse()
        respond.respond { content = "Button action completed!" }
    }
}
```

---

## 4. Roadmap & Upcoming Features

Development continues across the planned roadmap phases (`docs/todo/`):

### 4.1 Phase 6: Advanced Capabilities
* **Dependency Injection Refinements**: Declarative Koin injection helpers for commands.
* **Plugin Architecture**: Modular submodules for pluggable bot feature sets.
* **Command DSL**: Kotlin type-safe DSL for building interactive discord flows.
