package com.jimmy.classes

import com.jimmy.commands.ButtonContext
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.common.entity.TextInputStyle
import dev.kord.core.behavior.edit
import dev.kord.core.behavior.interaction.modal
import dev.kord.core.entity.Embed
import dev.kord.core.entity.Message
import dev.kord.core.event.interaction.ModalSubmitInteractionCreateEvent
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import dev.turingcomplete.textcaseconverter.StandardTextCases
import dev.turingcomplete.textcaseconverter.StandardWordsSplitters
import dev.turingcomplete.textcaseconverter.toTextCase
import generated.ButtonIds
import generated.ModalIds
import kotlin.time.Clock
import kotlin.time.Instant

class Paging<T, K : PagingFilter>(
    val filter: K,
    val getTitle: suspend (K) -> String,
    val getPageCount: suspend (K) -> Int,
    val getPage: suspend (Int, K) -> List<T>,
    val pageConfig: PageConfig<T>,
) {
    var currentPage: Int = 0
        private set

    var maxPagesCount: Int = 0
        private set

    suspend fun fromEmbed(embed: Embed) {
        embed.fields.forEach {
            if (it.name == "Page") currentPage = it.value.split("/")[0].toInt() - 1
        }
        filter.fromFilterValues(embed.fields.associate { it.name.toTextCase(StandardTextCases.STRICT_CAMEL_CASE) to it.value })
        maxPagesCount = getPageCount(filter)
    }

    suspend fun fromMap(map: Map<String, String?>) {
        filter.fromFilterValues(map)
        maxPagesCount = getPageCount(filter)
    }

    fun resetPage() {
        currentPage = 0
    }

    fun nextPage() {
        if (hasNext()) currentPage++
    }

    fun previousPage() {
        if (hasPrevious()) currentPage--
    }

    fun jump(page: Int) {
        if (maxPagesCount <= 0) {
            currentPage = 0
            return
        }

        currentPage = page.coerceIn(0, maxPagesCount - 1)
    }

    fun hasNext() = currentPage < maxPagesCount - 1

    fun hasPrevious() = currentPage > 0

    context(bc: ButtonContext)
    suspend fun buttonHandler() {
        with(bc.event) {
            interaction.deferPublicMessageUpdate()
            showPage(interaction.message) {
                if (bc.buttonId == pageConfig.previousId) previousPage() else if (bc.buttonId == pageConfig.nextId) nextPage()
            }
        }
    }

    context(bc: ButtonContext)
    suspend fun onJumpHandler() {
        with(bc.event) {
            val embed = interaction.message.embeds.firstOrNull() ?: return
            fromEmbed(embed)
            interaction.modal(pageConfig.jumpModalId.title, pageConfig.jumpModalId.id) {
                label("Page") {
                    description = "Page to jump to, Max Page : $maxPagesCount"
                    textInput(TextInputStyle.Short, "page") {
                        required = true
                        allowedLength = 1..maxPagesCount.toString().length
                    }
                }
            }
        }
    }

    context(m: ModalSubmitInteractionCreateEvent)
    suspend fun onJumpModalSubmit() {
        val page = m.interaction.textInputs["page"]?.value?.toInt() ?: throw JimbotException.MissingArgument()
        m.interaction.deferPublicMessageUpdate()
        m.interaction.message?.let { msg ->
            showPage(msg) {
                it.jump(page - 1)
            }
        }
    }

    suspend fun showPage(message: Message, pageModification: (Paging<T, K>) -> Unit = {}) {
        val embed = message.embeds.firstOrNull() ?: return
        fromEmbed(embed)
        pageModification(this)
        message.edit {
            render()
        }
    }

    context(mb: MessageBuilder)
    suspend fun render() {
        mb.components?.clear()
        if (maxPagesCount == 0) {
            mb.content = "The Applied Filters Yielded No Results\n${filter.toFilterValues().entries.joinToString("\n") { "${it.key}: ${it.value}" }}"
            return
        }
        mb.embed {
            field {
                name = "Page"
                value = "${currentPage+1}/$maxPagesCount"
                inline = true
            }
            filter.toFilterValues().forEach { [key, any] ->
                any?.takeIf { it.isNotBlank() }
                    ?.let {
                        field {
                            name = key.toTextCase(StandardTextCases.PASCAL_SNAKE_CASE, StandardWordsSplitters.STRICT_UPPER_CASE).replace("_", " ")
                            value = any
                            inline = true
                        }
                    }
            }
        }
        var i = (currentPage * filter.pageSize) + 1
        mb.embed {
            this.title = getTitle(filter)
            description =
                if (currentPage in 0..<maxPagesCount) {
                    getPage(currentPage, filter).joinToString(pageConfig.separator, pageConfig.prefix, pageConfig.suffix) {
                        pageConfig.transform(i++, it)
                    }
                } else "Given Page ${currentPage+1} is Out Of Bounds, Valid Page is in Range `1` to `$maxPagesCount`"
            timestamp = Clock.System.now()
        }
        mb.actionRow {
            interactionButton(ButtonStyle.Secondary, pageConfig.previousId.id) {
                label = pageConfig.previousId.title
                emoji = DiscordPartialEmoji(name = pageConfig.previousId.emoji)
                disabled = !hasPrevious()
            }
            interactionButton(ButtonStyle.Primary, pageConfig.refreshId.id) {
                label = pageConfig.refreshId.title
                emoji = DiscordPartialEmoji(name = pageConfig.refreshId.emoji)
            }
            interactionButton(ButtonStyle.Primary, pageConfig.jumpId.id) {
                label = pageConfig.jumpId.title
                emoji = DiscordPartialEmoji(name = pageConfig.jumpId.emoji)
            }
            interactionButton(ButtonStyle.Secondary, pageConfig.nextId.id) {
                label = pageConfig.nextId.title
                emoji = DiscordPartialEmoji(name = pageConfig.nextId.emoji)
                disabled = !hasNext()
            }
        }
    }
}

data class PageConfig<T>(
    val previousId: ButtonIds.ButtonId,
    val refreshId: ButtonIds.ButtonId,
    val jumpId: ButtonIds.ButtonId,
    val nextId: ButtonIds.ButtonId,
    val jumpModalId: ModalIds,
    val separator: String = "\n",
    val prefix: String = "",
    val suffix: String = "",
    val transform: (Int, T) -> String,
)

abstract class PagingFilter(
    var pageSize: Int = 10,
    var before: Instant? = null,
    var after: Instant? = null,
) {

    init {
        require(pageSize > 0) { "Page size must be positive and greater than zero" }
    }

    fun toFilterValues(): Map<String, String?> {
        return buildMap {
            put("pageSize", pageSize.toString())
            put("before", before?.toString())
            put("after", after?.toString())

            putAll(customFilterValues())
        }
    }

    fun fromFilterValues(values: Map<String, String?>) {
        values["pageSize"]?.toIntOrNull()?.let {
            require(it > 0) { "Page size must be positive" }
            pageSize = it
        }

        before = values["before"]?.let(Instant::parse)
        after = values["after"]?.let(Instant::parse)

        readCustomFilterValues(values)
    }

    protected abstract fun customFilterValues(): Map<String, String?>

    protected abstract fun readCustomFilterValues(values: Map<String, String?>)
}
