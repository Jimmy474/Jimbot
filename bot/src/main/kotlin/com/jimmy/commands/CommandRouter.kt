package com.jimmy.commands

import com.jimmy.JimbotStorage
import com.jimmy.annotations.CooldownType
import com.jimmy.asSnowflake
import com.jimmy.classes.*
import dev.kord.common.Color
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.getChannelOfOrNull
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.entity.interaction.GuildChatInputCommandInteraction
import dev.kord.core.entity.interaction.SubCommand
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.core.event.message.ReactionAddEvent
import dev.kord.core.on
import dev.kord.rest.builder.message.embed
import generated.ButtonIds
import generated.GeneratedCommands
import generated.ModalIds
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.system.measureTimeMillis
import kotlin.time.Clock

object CommandRouter {
    val modules: Map<String,CommandModule> = GeneratedCommands.bySlashName
    private val commandLogger = JimLogger.commandLogger
    private val buttonIdsById = GeneratedCommands.byButtonId.keys.associateBy { it.id }
    private val modalIdsById = GeneratedCommands.byModalId.keys.associateBy { it.id }

    internal fun resolveButtonId(id: String): ButtonIds.ButtonId = buttonIdsById[id]
        ?: ButtonIds.ButtonId(id, null, "Unknown", "Unknown")

    internal fun resolveModalId(id: String): ModalIds? = modalIdsById[id]

    internal fun parseModalId(modalId: String): Pair<String, String?> {
        val id = modalId.replace("\\[.*]".toRegex(), "")
        val extraData = ".*\\[(?<extraData>.*)]".toRegex().find(modalId)?.groups?.get("extraData")?.value
        return id to extraData
    }

    suspend fun routeSlash(event: GuildChatInputCommandInteractionCreateEvent): ValidationResult {
        val sub = (event.interaction.command as? SubCommand)?.name?.lowercase()
        val root = event.interaction.command.rootName.lowercase()
        val key = if (sub != null) "$root:$sub" else root

        val module = GeneratedCommands.bySlashName[key]
            ?: return ValidationResult.deny("Command not found")

        val context = SlashCommandContext(event)

        val permResult = module.validate(context)
        if (!permResult.allowed) {
            return permResult
        }

        val argResult = CommandValidator.validateArguments(module, event)
        if (!argResult.allowed) {
            return argResult
        }

        val descriptor = GeneratedCommands.descriptorsByKey[key]
        val cooldownSec = if (descriptor != null && descriptor.cooldownSeconds > 0L) {
            descriptor.cooldownSeconds
        } else {
            module.cooldownSeconds
        }

        val cooldownType = descriptor?.cooldownType ?: module.cooldownType

        if (cooldownSec > 0L) {
            val targetId = when (cooldownType) {
                CooldownType.USER -> event.interaction.user.id
                CooldownType.GUILD -> event.interaction.data.guildId.value ?: GUILD_ID
                CooldownType.CHANNEL -> event.interaction.channelId
            }
            val cdResult = CooldownManager.checkCooldown(cooldownType, targetId, key, cooldownSec)
            if (cdResult is CooldownResult.OnCooldown) {
                return ValidationResult.deny("Command is on cooldown. Please wait ${cdResult.remainingSeconds}s before trying again.")
            }
        }

        return ValidationResult.ok(module)
    }

    suspend fun routeButton(event: ButtonInteractionCreateEvent): Boolean {
        if (!JimbotStorage.env.isProduction && !event.interaction.user.asMember(GUILD_ID).roleIds.contains(roleAliasMap["tLead"]!!.sf)) return false
        if (event.interaction.user.isBot) return false
        val buttonId = resolveButtonId(event.interaction.componentId)
        val context = ButtonContext(event, buttonId)
        val handler = GeneratedCommands.byButtonId[buttonId]
        if (handler != null) {
            return handler(context)
        }
        return modules.any { it.value.onButton(context) }
    }

    suspend fun routeModal(event: ModalSubmitInteractionCreateEvent): Boolean {
        if (!JimbotStorage.env.isProduction && !event.interaction.user.asMember(GUILD_ID).roleIds.contains(roleAliasMap["tLead"]!!.sf)) return false
        if (event.interaction.user.isBot) return false
        val [id, extraData] = parseModalId(event.interaction.modalId)
        val modalId = resolveModalId(id)
        val context = ModalContext(event, id, extraData, modalId)
        val handler = modalId?.let { GeneratedCommands.byModalId[it] }
        if (handler != null) {
            return handler(context)
        }
        return modules.any { it.value.onModal(context) }
    }

    suspend fun routeReaction(event: ReactionAddEvent): Boolean {
        if (event.getUser().isBot) return false
        val context = ReactionContext(event)
        val emojiName = event.emoji.name
        val handler = GeneratedCommands.byReactionEmoji[emojiName]
        if (handler != null) {
            return handler(context)
        }
        return modules.any { it.value.onReaction(context) }
    }

    fun initialize(jimBot: Kord) {
        jimBot.on<GuildChatInputCommandInteractionCreateEvent> {
            val user = interaction.user
            val root = interaction.command.rootName
            val sub = (interaction.command as? SubCommand)?.name?.let { " $it" } ?: ""
            val optionsStr = interaction.command.options.entries.joinToString(" ") { "${it.key}:${it.value}" }
            val key = "${root.lowercase()}:${(interaction.command as? SubCommand)?.name?.lowercase() ?: ""}"

            commandLogger.info(
                "STARTED: {}[{}]({}) /{}{} {}",
                user.username,
                user.id,
                interaction.channelId,
                root,
                sub,
                optionsStr
            )

            val context = SlashCommandContext(this)
            (val allowed, val reason, val module1 = module) = routeSlash(this)

            if (!allowed) {
                interaction.respondEphemeral {
                    content = "An error occurred: $reason"
                }
                commandLogger.warn(
                    "DENIED: {}[{}] /{}{} Reason: {}",
                    user.username,
                    user.id,
                    root,
                    sub,
                    reason
                )
                return@on
            }

            val module = module1 ?: return@on
            val descriptor = GeneratedCommands.descriptorsByKey[key]

            val autoDefer = descriptor?.autoDefer ?: module.autoDefer
            val autoDeferEphemeral = descriptor?.autoDeferEphemeral ?: module.autoDeferEphemeral

            if (autoDefer) {
                if (autoDeferEphemeral) {
                    context.deferredEphemeral = interaction.deferEphemeralResponse()
                } else {
                    context.deferredPublic = interaction.deferPublicResponse()
                }
            }

            val duration = measureTimeMillis {
                try {
                    module.execute(context)
                } catch (e: JimbotException) {
                    currentCoroutineContext().ensureActive()
                    commandLogger.error("JIMBOT ERROR executing /{}{} for {}[{}]: {}, {}", root, sub, user.username, user.id, e.description, e.message, e)
                    if (autoDefer) {
                        if (autoDeferEphemeral) context.deferredEphemeral?.respond { createErrorMessage(e) }
                        else context.deferredPublic?.respond { createErrorMessage(e) }
                    }else interaction.respondEphemeral { createErrorMessage(e) }
	                relayError(context.event.interaction,e)
                }catch (e: Exception){
                    currentCoroutineContext().ensureActive()
                    commandLogger.error("ERROR executing /{}{} for {}[{}]: {}", root, sub, user.username, user.id, e.message, e)
                    if (autoDefer) {
                        if (autoDeferEphemeral) context.deferredEphemeral?.respond { createErrorMessage(e) }
                        else context.deferredPublic?.respond { createErrorMessage(e) }
                    }else interaction.respondEphemeral { createErrorMessage(e) }
	                relayError(context.event.interaction, e)
                }
            }


            commandLogger.info(
                "FINISHED: {}[{}] /{}{} in {}ms",
                user.username,
                user.id,
                root,
                sub,
                duration
            )
        }


        jimBot.on<ButtonInteractionCreateEvent> {
            val result = routeButton(this)
            if (!result) {
                interaction.respondEphemeral { content = "Button not found" }
            }
        }

        jimBot.on<ModalSubmitInteractionCreateEvent> {
            val result = routeModal(this)
            if (!result) {
                interaction.respondEphemeral { content = "Modal not found" }
            }
        }

        jimBot.on<ReactionAddEvent> {
            val _ = routeReaction(this)
        }

    }

	suspend fun relayError(interaction: GuildChatInputCommandInteraction, e: Exception){
		channelsList["errors"]?.let { interaction.guild.getChannelOfOrNull<TextChannel>(it.asSnowflake()) }?.createMessage {
			content = roleAliasMap["tLead"]?.mention
			embed{
				title = "ERROR"
				description = e.stackTraceToString().substring(0,4096)
				color = Color(0xFF0853)
				e.message?.let{
					field {
						name = "Message"
						value = it
					}
				}
				timestamp = Clock.System.now()
			}
		}
	}
}