package com.jimmy.classes

import com.jimmy.JimbotStorage

data class Argument(
    val type: ArgumentType,
    val optional: Boolean = true,
    val name: String = type.n,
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
    Clan(
        "Clan Parameter That Accepts Clan Abbreviation Of A Family Clan.",
        { JimbotStorage.clansMap.map { it.key.uppercase() } }),
    Command("Command Parameter That Accepts Name Of Commands", { listOf("Entry", "Clan") }),
    SubCommand("SubCommand Parameter That Accepts Name Of Sub Commands", { listOf("Wel", "Hello") }),
    Bool("Bool Parameter That Accepts True Or False Type Values.", { listOf("True", "False") }),
    Count("Count Parameter That Accepts Only Numbers 1 - 5(Inclusive).", { listOf("1", "2", "3") }),
    TownHall("Town Hall Parameter That Accepts Town Hall Levels From 13 to 18.", { listOf("13", "14", "15") }),
    PlayerTag("PlayerTag Parameter That Accepts Only Players In Game Tag With HashTag.", { listOf("#1abcd2efg") }),
    ClanTag("ClanTag Parameter That Accepts Only Clans In Game Tag With HashTag.", { listOf("#1abcd2efg") }),
    String("String Parameter That Accepts Any String.", { listOf("Hello", "World") }),
    Color("Color Parameter That Accepts Hex Color Codes.", { listOf("#ffffff", "#000000") }),
    Integer("Integer Parameter That Accepts Only Numbers.", { listOf("1", "2", "3") }),
    Channel("Channel Parameter That Accepts Channel.", { listOf("1234567890", "#general") }),
    Category("Category Parameter That Accepts Category.", { listOf("1234567890", "#general_category") }),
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
enum class JimbotError(val description: String) {
    InvalidArgument("Argument Is Invalid"),
    MissingArgument("Argument Is Missing"),
    CommandNotFound("Command Not Found"),
    InvalidCommand("Command Is Invalid"),
    InvalidSyntax("Command Syntax Is Invalid"),
    InvalidRole("Role Is Invalid"),
    InvalidUser("User Is Invalid"),
    InvalidChannel("Channel Is Invalid"),
    InvalidMember("Member Is Invalid"),
    InvalidGuild("Guild Is Invalid"),
    InvalidEmoji("Emoji Is Invalid"),
    InvalidMessage("Message Is Invalid"),
    UserNotFound("User Not Found"),
    MemberNotFound("Member Not Found"),
    RoleNotFound("Role Not Found"),
    ChannelNotFound("Channel Not Found"),
    GuildNotFound("Guild Not Found"),
    EmojiNotFound("Emoji Not Found"),
    MessageNotFound("Message Not Found"),
    PermissionDenied("Permission Denied"),
    InvalidDuration("Duration Is Invalid"),
    InvalidColor("Color Is Invalid"),
    PlayerNotLinked("No Player Tag Is Linked With This User."),
    PlayerNotInClan("No Linked Account Of The Player Is In Any Family Clan."),
}