package com.jimmy

data class Argument(
    val type: ArgumentType,
    val optional: Boolean = true,
    val name: String = type.n,
){
    val syntax = if(optional) "[${name}]" else name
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
    TownHall("Town Hall Parameter That Accepts Configured Town Hall Levels.", { JimbotStorage.thRange.map { it.toString() } }),
    TownHallFullRange("Town Hall Parameter That Accepts Configured Town Hall Levels.", { (9..JimbotStorage.thRange.last).map { it.toString() } }),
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

enum class CommandType(val description: String){
    Help("Commands For Entry Related Tasks"),
    Recruitment("Commands For Entry Related Tasks"),
    Leadership("Commands For Leadership Related Tasks"),
    Clan("Commands For Clan Related Tasks"),
    Player("Commands For Player Related Tasks"),
    Sync("Commands For Sync Related Tasks"),
    Management("Commands For Server Management Tasks");

    val n = name.lowercase()
}

enum class SubCommandType(val description: String) {
    ListAllCommands("Lists All Commands And Sub Commands"),
    ListGroupsCommands("Lists All Sub Commands For A Specific Command"),
    SubCommand("Detailed Info Of A Specific Sub Command"),
    Hello("Says Hello"),
    RsRole("Reset All Roles For A User"),
    Gatekeeper("Assigns Or Removes The Gatekeeper Role From The User."),
    Hierarchy("Promote Or Demotes A User In Leadership Hierarchy."),
    ModifyClan("Modify Clan TH Range And FWA Status"),
    Apply("Shows The Steps To Apply For A Spot In Our Clans."),
    C("Generates A Chocolate Clash Link"),
    Reqs("Shows The Basic Requirements To Join Our Clans"),
    Approve("Approves Player After Verification. Use Only If All Details Are Verified."),
    Unqualify("Unqualifies The User."),
    FWABase("Send An FWA Base Link For The Given Town Hall Level."),
    Restart("Re Starts Your Entry Process That Was Paused Because Of Missing Requirements"),
    Exit("Exits The User From The Clan."),
    THUpdate("Assigns TH Role 1 Higher Or Lower Than Their Currently Assigned Th Role."),
    SyncPost("Send The Sync Message To Sync Channel. Responses Will Be Sent To Clan Specific Rep Talk Channel   ."),
    Rep("Assigns Or Removes selected Clan's Rep Role To The User."),
    Profile("Shows The Profile For A User."),
    Enter("Assigns Appropriate Clan Roles To A User Based On All Linked Accounts."),
    RefreshTHRoles("Refreshes Town Hall roles for clan members."),
    ClanEmbeds("Sends Clan Embeds"),
    LazyCwl("Sends Lazy CWL Info"),
    WhatIsFwa("Sends FWA Info"),
    Rules("Sends Server Rules"),
    M1("Assigns M1 Cwl Role To User."),
    Staff("Assigns Or Removes The Staff Role Of Selected Clan From The User."),
    NewClan("Creates A New Clan And Associated Channels With The Given Name."),
    SpotsInitiate("Creates Messages In Spots Info Channel For Recruitment Tracking."),
    Temp("Temporary Command For Development Purposes."),
    RefreshTemplates("Refreshes Message Templates Based On The TOML File."),
    THUpgrades("Sends A List Of Priority Upgrades For All Townhalls"),
    WarWeight("Lets You Edit War Weights Of Users."),
    Link("Links Players In Game Account With The Selected User."),
    WarWeightList("Sends A List Of All Users With War Weights"),
    ChangeLeader("Changes Leader Of The Selected Clan."),
    ;

    val n = name.lowercase()
}

@Suppress("unused")
abstract class JimbotError : Exception() {
    open val description: String = ""

    data class InvalidArgument(override val description: String = "Argument Is Invalid") : JimbotError()
    data class MissingArgument(override val description: String = "Argument Is Missing") : JimbotError()
    data class CommandNotFound(override val description: String = "Command Not Found") : JimbotError()
    data class InvalidCommand(override val description: String = "Command Is Invalid") : JimbotError()
    data class InvalidSyntax(override val description: String = "Command Syntax Is Invalid") : JimbotError()
    data class InvalidRole(override val description: String = "Role Is Invalid") : JimbotError()
    data class InvalidUser(override val description: String = "User Is Invalid") : JimbotError()
    data class InvalidChannel(override val description: String = "Channel Is Invalid") : JimbotError()
    data class InvalidMember(override val description: String = "Member Is Invalid") : JimbotError()
    data class InvalidGuild(override val description: String = "Guild Is Invalid") : JimbotError()
    data class InvalidEmoji(override val description: String = "Emoji Is Invalid") : JimbotError()
    data class InvalidMessage(override val description: String = "Message Is Invalid") : JimbotError()
    data class UserNotFound(override val description: String = "User Not Found") : JimbotError()
    data class MemberNotFound(override val description: String = "Member Not Found") : JimbotError()
    data class RoleNotFound(override val description: String = "Role Not Found") : JimbotError()
    data class ChannelNotFound(override val description: String = "Channel Not Found") : JimbotError()
    data class GuildNotFound(override val description: String = "Guild Not Found") : JimbotError()
    data class EmojiNotFound(override val description: String = "Emoji Not Found") : JimbotError()
    data class MessageNotFound(override val description: String = "Message Not Found") : JimbotError()
    data class PermissionDenied(override val description: String = "Permission Denied") : JimbotError()
    data class InvalidDuration(override val description: String = "Duration Is Invalid") : JimbotError()
    data class InvalidColor(override val description: String = "Color Is Invalid") : JimbotError()
    data class PlayerNotLinked(override val description: String = "No Player Tag Is Linked With This User.") : JimbotError()
    data class PlayerNotInClan(override val description: String = "No Linked Account Of The Player Is In Any Family Clan.") : JimbotError()
}