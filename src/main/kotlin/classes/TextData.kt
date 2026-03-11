package com.jimmy.classes

import com.jimmy.JimbotStorage
import com.jimmy.database.emojiMap
import kotlinx.serialization.Serializable

@Serializable
data class TextData(
    val applyInfo: String,
    val requirements: String,
    val approved: String,
    val failedReq: String,
    val clanEmbed: String,
    val lazyCwl: String,
    val whatIsFwa: String,
    val thUpgradeFaqs: List<String>,
    val rules: String,
    val fwaBases: Map<String, String>
)

fun reqsInjection(thLevel: Int, list: List<Boolean>? = null): String {
    var message = JimbotStorage.data.requirements

    list?.forEachIndexed { i, value ->
        message = message.replace("\\[\\($i\\)]".toRegex(), if (value) "<[greentick]>" else "<[redcross]>")
    } ?: run{
        (0..10).forEach { i ->
            message = message.replace("\\[\\($i\\)]".toRegex(), "")
        }
        return injectEmoji(message)
    }

    val neg = if (thLevel !in JimbotStorage.thRange) "<[redcross]>" else ""
    for (th in JimbotStorage.thRange) {
        val regex = Regex("TH$th(?!\\s*<[greentick|redcross]*>)") // optional: avoid re-replacing
        message = message.replace(regex, if (thLevel == th) "TH$th <[greentick]>" else "TH$th $neg")
    }

    return injectEmoji(message)
}

fun injectEmoji(text: String): String {
    val regex = Regex("<\\[(.+?)]>")

    return regex.replace(text) { match ->
        val name = match.groupValues[1]
        emojiMap[name]?.toString() ?: match.value
    }
}