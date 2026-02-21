# Command Refactor Plan (Class-per-command)

## Problem in current structure

Today command behavior is split across:

- command schema (`Commands.kt`)
- registration (`Main.kt#createGuildCommands`)
- dispatch (`CommandImpls.kt#handleSlashCommands` + group handlers)
- multi-step flow handlers (`Main.kt` button/modal/reaction handlers + storage maps)

That split makes single-command changes high-friction and increases risk of mismatched names/IDs.

## Target structure

Use one class per slash subcommand (ex: `ApproveCommand`, `ExitCommand`, `SyncPostCommand`) implementing a shared `CommandModule` interface.

Each command class owns:

1. slash identity (`root`, `sub`)
2. argument extraction
3. validation and permission checks
4. execution
5. follow-up interactions (button/modal/reaction)
6. state lookup for multi-step workflows

## Suggested package layout

```text
src/main/kotlin/commands/
  CommandFramework.kt        # interfaces + contexts + validation model
  CommandRouter.kt           # single dispatcher
  recruitment/
    ApproveCommand.kt
    RestartCommand.kt
  clan/
    ExitCommand.kt
  sync/
    SyncPostCommand.kt
```

## Migration strategy (safe + incremental)

1. **Introduce framework** (`CommandModule`, `CommandRouter`) without changing behavior.
2. **Migrate one command first** (recommend `/clan exit`, since it has multi-step logic).
3. Wire slash/button/modal/reaction events to router first; fallback to old handlers until each command is migrated.
4. Move command metadata near implementation (optional: keep an adapter to build Discord command registration from module metadata).
5. Delete old group dispatch functions once all commands are migrated.

## ID safety improvements

Replace free-form string IDs with typed constants, grouped by command:

- `object ExitIds { const val modal = "EXIT_CONFIRMATION"; ... }`
- store `ButtonId`, `ModalId` as sealed classes or enums

For state keys, use typed wrappers (`MessageId`, `UserId`) or at least central helper methods to prevent mismatch bugs.

## Example command shape

```kotlin
class ExitCommand(
  private val flows: ExitFlowStore,
) : CommandModule {
  override val root = "clan"
  override val sub = "exit"

  override suspend fun validate(context: SlashCommandContext): ValidationResult {
    // role/channel checks
    return ValidationResult.ok()
  }

  override suspend fun execute(context: SlashCommandContext) {
    // read args, create confirmation message, save flow state
  }

  override suspend fun onModal(context: ModalContext): Boolean {
    // if modal id matches exit ids, continue flow
    return true
  }

  override suspend fun onReaction(context: ReactionContext): Boolean {
    // if tracked message matches, finalize flow
    return true
  }
}
```

## What this gives you

- You can open **one file** and understand full command lifecycle.
- Lower chance of missing updates when renaming parameters or IDs.
- Easier tests: command class can be unit tested in isolation.
- Cleaner onboarding for contributors.
