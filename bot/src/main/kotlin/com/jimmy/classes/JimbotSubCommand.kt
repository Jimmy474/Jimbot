package com.jimmy.classes

import com.jimmy.JimbotStorage
import dev.kord.common.Color
import dev.kord.rest.builder.message.MessageBuilder
import dev.kord.rest.builder.message.embed
import kotlin.time.Clock

data class Argument(
    val type: ArgumentType,
    val optional: Boolean = true,
    val name: String = type.n,
    val options: List<Pair<String,String>>? = null
) {
    val syntax = if (optional) "[${name}]" else name
}

enum class ArgumentType(val description: String, val exs: () -> List<String>) {
    User(
        "User Parameter That Accepts Tag Or Id Of Any User. If Not Given It Uses The Author Instead",
        { listOf("@user", "1234567890") }),
    Player("Player Parameter That Accepts Tag Of Users In Game Account.", { listOf("#abc123efg", "#hj47hj85") }),
    Role("Role Parameter That Accepts Tag Or Id Of Any Role.", { listOf("@role", "1234567890") }),
    Timestamp("Timestamp Parameter That Accepts Epoch Seconds", { listOf("1234567890") }),
    Date("Date Parameter That Accepts Date in Format yyyy-MM-dd", { listOf("2026-12-03") }),
    Clan(
        "Clan Parameter That Accepts Clan Abbreviation Of A Family Clan.",
        { JimbotStorage.clansMap.map { it.key.uppercase() } }),
    Command("Command Parameter That Accepts Name Of Commands", { listOf("Entry", "Clan") }),
    SubCommand("SubCommand Parameter That Accepts Name Of Sub Commands", { listOf("Wel", "Hello") }),
    Bool("Bool Parameter That Accepts True Or False Type Values.", { listOf("True", "False") }),
    Count("Count Parameter That Accepts Only Numbers 1 - 5(Inclusive).", { listOf("1", "2", "3") }),
    TownHall("Town Hall Parameter That Accepts Configured Town Hall Levels.", { JimbotStorage.thRange.map { it.toString() } }),
    TownHallFullRange("Town Hall Parameter That Accepts Configured Town Hall Levels.", { JimbotStorage.thRangeFull.map { it.toString() } }),
    PlayerTag("PlayerTag Parameter That Accepts Only Players In Game Tag With HashTag.", { listOf("#1abcd2efg") }),
    ClanTag("ClanTag Parameter That Accepts Only Clans In Game Tag With HashTag.", { listOf("#1abcd2efg") }),
    String("String Parameter That Accepts Any String.", { listOf("Hello", "World") }),
    Color("Color Parameter That Accepts Hex Color Codes.", { listOf("#ffffff", "#000000") }),
    Integer("Integer Parameter That Accepts Only Numbers.", { listOf("1", "2", "3") }),
    Float("Float Parameter That Accepts Only Numbers.", { listOf("1", "2.0", "3.00") }),
    Channel("Channel Parameter That Accepts Channel.", { listOf("1234567890", "#general") }),
    Category("Category Parameter That Accepts Category.", { listOf("1234567890", "#general_category") }),
    Enum("Enum Parameter That Accepts Valid Enum Values.", { listOf("Value1", "Value2", "Value3") }),
    ;

    val n = name.lowercase()
}

enum class CommandType(val description: String) {
    Help("Commands For Entry Related Tasks"),
    Recruitment("Commands For Entry Related Tasks"),
    Leadership("Commands For Leadership Related Tasks"),
    Clan("Commands For Clan Related Tasks"),
    Player("Commands For Player Related Tasks"),
    Sync("Commands For Sync Related Tasks"),
    Management("Commands For Server Management Tasks");

    val n = name.lowercase()
}

@Suppress("unused")
sealed class JimbotException(val description: String): Exception(description) {
    data class InvalidArgument(override val message: String? = null): JimbotException("Argument Is Invalid")
    data class MissingArgument(override val message: String? = null): JimbotException("Argument Is Missing")
    data class CommandNotFound(override val message: String? = null): JimbotException("Command Not Found")
    data class InvalidCommand(override val message: String? = null): JimbotException("Command Is Invalid")
    data class InvalidSyntax(override val message: String? = null): JimbotException("Command Syntax Is Invalid")
    data class InvalidRole(override val message: String? = null): JimbotException("Role Is Invalid")
    data class InvalidUser(override val message: String? = null): JimbotException("User Is Invalid")
    data class InvalidChannel(override val message: String? = null): JimbotException("Channel Is Invalid")
    data class InvalidMember(override val message: String? = null): JimbotException("Member Is Invalid")
    data class InvalidGuild(override val message: String? = null): JimbotException("Guild Is Invalid")
    data class InvalidEmoji(override val message: String? = null): JimbotException("Emoji Is Invalid")
    data class InvalidMessage(override val message: String? = null): JimbotException("Message Is Invalid")
    data class UserNotFound(override val message: String? = null): JimbotException("User Not Found")
    data class MemberNotFound(override val message: String? = null): JimbotException("Member Not Found")
    data class RoleNotFound(override val message: String? = null): JimbotException("Role Not Found")
    data class ChannelNotFound(override val message: String? = null): JimbotException("Channel Not Found")
    data class ClanNotFound(override val message: String? = null): JimbotException("Clan Not Found")
    data class NotFound(override val message: String? = null): JimbotException("Not Found")
    data class PlayerNotFound(override val message: String? = null): JimbotException("Player Not Found")
    data class GuildNotFound(override val message: String? = null): JimbotException("Guild Not Found")
    data class EmojiNotFound(override val message: String? = null): JimbotException("Emoji Not Found")
    data class MessageNotFound(override val message: String? = null): JimbotException("Message Not Found")
    data class PermissionDenied(override val message: String? = null): JimbotException("Permission Denied")
    data class InvalidDuration(override val message: String? = null): JimbotException("Duration Is Invalid")
    data class InvalidColor(override val message: String? = null): JimbotException("Color Is Invalid")
    data class PlayerNotLinked(override val message: String? = null): JimbotException("No Player Tag Is Linked With This User.")
    data class PlayerNotInClan(override val message: String? = null): JimbotException("No Linked Account Of The Player Is In Any Family Clan.")
}

fun MessageBuilder.createErrorMessage(e: JimbotException) {
    embed {
        title = "${JimbotStorage.emojiMap["redcross"]} Error : ${e::class.simpleName} ${JimbotStorage.emojiMap["redcross"]}"
        color = Color(0x850322)
        field {
            name = "Reason"
            value = e.description
        }
        e.message?.let{
            field {
                name = "Message"
                value = it
            }
        }
        timestamp = Clock.System.now()
    }
}

fun MessageBuilder.createErrorMessage(e: Exception) {
    embed {
        title = "${JimbotStorage.emojiMap["redcross"]}  Error ${e::class.simpleName} ${JimbotStorage.emojiMap["redcross"]}"
        color = Color(0x850322)
        description = "An Error Occurred, Please Contact ${roleAliasMap["tLead"]?.mention}"
        timestamp = Clock.System.now()
    }
}