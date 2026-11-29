package com.jimmy.classes

import com.jimmy.JimbotStorage
import com.jimmy.authorFooter
import com.jimmy.klash.model.Player
import dev.kord.cache.api.ConcurrentHashMap
import dev.kord.common.Color
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.channel.createEmbed
import dev.kord.core.entity.Member
import dev.kord.core.entity.channel.Channel
import dev.kord.core.entity.channel.TextChannel
import kotlinx.coroutines.Job

interface Confirmation {
    val authorizer: Member
    val autoCancelJob: Job
    val player: Player?

    suspend fun onConfirm(channel: Channel)

    suspend fun onDecline(channel: Channel) {
        if(channel !is TextChannel) return
        channel.createEmbed {
            title = "${JimbotStorage.emojiMap["redcross"]} Action Canceled ${JimbotStorage.emojiMap["redcross"]}"
            description = "Confirmation Was Responded With Declined."
            color = Color(0XFF0000)
            authorFooter(authorizer)
        }
    }

    fun getStorageMap(): ConcurrentHashMap<Snowflake, out Confirmation>
}
