package com.jimmy

import com.jimmy.database.emojiMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.event.interaction.GuildChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

data class Validator(
    val type: ValidatorType,
    val flakes: Set<Snowflake>,
    val isBlackListed: Boolean = false,
){
    context(g: GuildChatInputCommandInteractionCreateEvent)
    suspend fun validate(): Boolean {
        if(g.interaction.user.isBot) return false
        else if(g.interaction.user.isOwner()) return true

        val validationResult = when(type){
            ValidatorType.Role -> {
                g.interaction.user.roleIds.intersect(flakes).isEmpty()
            }
            ValidatorType.Channel -> {
                !flakes.contains(g.interaction.channelId)
            }
        } == isBlackListed

        if (!validationResult) {
            val errorMessage = when(type) {
                ValidatorType.Role -> {
                    if (isBlackListed) {
                        "You Have A Role That Is Not Allowed To Use This Command."
                    } else {
                        "You Don't Have The Required Role To Use This Command."
                    }
                }
                ValidatorType.Channel -> {
                    if (isBlackListed) {
                        "This Command Cannot Be Used In This Channel."
                    } else {
                        "This Command Can Only Be Used In Specific Channels."
                    }
                }
            }

            g.interaction.respondEphemeral {
                embed {
                    title = "${emojiMap["redcross"]} Permission Denied ${emojiMap["redcross"]}"
                    color = Color(0xFF0000)
                    description = errorMessage
                    timestamp = Clock.System.now()
                }
            }
        }

        return validationResult
    }
}

enum class ValidatorType{
    Role,
    Channel,
}

fun roleSet(vararg roleAliases: String): Set<Snowflake> = roleAliases.mapNotNull{ alias -> roleAliasMap[alias]?.let{ Snowflake(it.id)}}.toSet()
fun channelSet(vararg channelAliases: String): Set<Snowflake> = channelAliases.mapNotNull{ alias -> channelsList[alias]?.let{ Snowflake(it)}}.toSet()
