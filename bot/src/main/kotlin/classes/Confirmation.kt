package com.jimmy.classes

import com.jimmy.JimbotStorage
import com.jimmy.authorFooter
import com.lycoon.clashapi.models.player.Player
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import kotlinx.coroutines.Job

interface Confirmation {
    val authorizer: Member
    val autoCancelJob: Job
    val player: Player?

    suspend fun onConfirm(message: Message)

    suspend fun onDecline(message: Message) {
        message.channel.createEmbed {
            title = "${JimbotStorage.emojiMap["redcross"]} Action Canceled ${JimbotStorage.emojiMap["redcross"]}"
            description = "Confirmation Was Responded With Declined."
            color = Color(0XFF0000)
            authorFooter(authorizer)
        }
    }

    fun getStorageMap(): ConcurrentHashMap<Snowflake, out Confirmation>
}
