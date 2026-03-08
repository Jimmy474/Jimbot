package com.jimmy.commands.management

import com.jimmy.ButtonIds
import com.jimmy.SubCommandType
import com.jimmy.authorFooter
import com.jimmy.commands.ButtonContext
import com.jimmy.commands.SlashCommandContext
import com.jimmy.valueOfOrNull
import dev.kord.common.Color
import dev.kord.common.entity.ButtonStyle
import dev.kord.common.entity.DiscordPartialEmoji
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Message
import dev.kord.rest.NamedFile
import dev.kord.rest.builder.component.actionRow
import dev.kord.rest.builder.message.embed
import io.ktor.client.request.forms.*
import io.ktor.utils.io.*
import kotlin.time.Clock

class TempCommand : BaseManagementCommand() {
    override val sub: SubCommandType = Temp

    override suspend fun execute(context: SlashCommandContext) {
        with(context.event) {
            interaction.respondPublic {
                content = "test"
                embed {
                    title = "Temp Test"
                    description =
                        "This is a temp test. press buttons to run the temp function. <a:Verify:1380113460288946207>"
                    color = Color(0x00FF00)
                    timestamp = Clock.System.now()
                    authorFooter()
                    timestamp = Clock.System.now()
                }
                actionRow {
                    interactionButton(ButtonStyle.Primary, ButtonIds.TempRun.name) {
                        emoji = DiscordPartialEmoji(name = "✅")
                    }
                    interactionButton(ButtonStyle.Secondary, ButtonIds.TempDelete.name) {
                        emoji = DiscordPartialEmoji(name = "❌")
                    }
                }
            }

        }
    }

    override suspend fun onButton(context: ButtonContext): Boolean {
        val bId = Enum.valueOfOrNull<ButtonIds>(context.event.interaction.componentId) ?: return false
        with(context.event) {
            when (bId) {
                TempRun -> {
                    val respond = interaction.deferEphemeralResponse()
                    respond.respond { content = "Temp Runner Started" }
                    tempRunner(interaction.message)
                    respond.delete()
                }

                TempDelete -> interaction.message.delete()
                else -> return false
            }
            return true
        }
    }

    suspend fun tempRunner(msg: Message) {
        println(msg.getAuthorAsMember().nickname)
//    val userService: UserService by inject(UserService::class.java)
//
//    log.debug("Testing UserService: $userService")
//    val id = userService.addUser(User(Random.nextULong(), "test user"))
//    log.info("Added test user with ID: $id")

//    log.debug("User by ID: ${userService.getUserById(3988706819288883499UL)}")

//    msg.getGuild().roles.collectLatest {role ->
//        log.debug("RoleInfo(${role.id}UL, \"${role.name}\")")
//    }

//    msg.channel.createEmbed {
//        title = "tes "
//        description = "test <a:Verify:1380113460288946207>"
//    }

//    msg.getGuild().emojis.collectLatest {emoji ->
//        log.debug("\"${emoji.name}\" to ${emoji.id}UL,")
//    }

//    val mem = msg.getGuild().getMember(Snowflake(1202670542973444116UL))
//    mem.edit {
//        roles?.add(Snowflake(roleAliasMap["th17"]!!.id))
//    }
//    mem.addRole(Snowflake(roleAliasMap["th17"]!!.id))
//    manageNickname(mem)

        val names = listOf("resources/rules.png")
        val sentMessage = msg.channel.createMessage {
            names.forEach { name ->
                val inpS = Thread.currentThread().contextClassLoader.getResourceAsStream(name)?.readAllBytes()
                files.add(NamedFile(name, ChannelProvider { ByteReadChannel(inpS!!) }))
            }
        }

        val imageUrls = sentMessage.attachments.zip(names).joinToString("\n\n") { "${it.second} : ${it.first.url}" }
        println(imageUrls)
    }
}