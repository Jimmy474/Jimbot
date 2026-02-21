package com.jimmy

data class JimbotCommand(
    val commandType: CommandType,
    val commands: List<JimbotSubCommand>,
    val validators: List<Validator> = emptyList(),
) {
    val description: String get() = commandType.description
}

data class JimbotSubCommand(
    val subCommandType: SubCommandType,
    val arguments: List<Argument> = emptyList(),
    val subValidators: List<Validator> = emptyList(),
){
    val description: String get() = subCommandType.description
    fun getCommand(): String = "/${subCommandType.n}"
    val syntax = "/${subCommandType.n} " + arguments.joinToString(" ") { it.syntax }
}

data class Argument(
    val type: ArgumentType,
    val optional: Boolean = true,
    val name: String = type.n,
){
    val syntax = if(optional) "[${name}]" else name
}

enum class ArgumentType(val description: String,val exs: List<String>) {
    User("User Parameter That Accepts Tag Or Id Of Any User. If Not Given It Uses The Author Instead",listOf("@user","1234567890")),
    Role("Role Parameter That Accepts Tag Or Id Of Any Role.",listOf("@role","1234567890")),
    Timestamp("Timestamp Parameter That Accepts Epoch Seconds",listOf("1234567890")),
    Clan("Clan Parameter That Accepts Clan Abbreviation Of A Family Clan.", JimbotStorage.clansList.map { it.key.uppercase() }),
    Command("Command Parameter That Accepts Name Of Commands",listOf("Entry","Clan")),
    SubCommand("SubCommand Parameter That Accepts Name Of Sub Commands",listOf("Wel","Hello")),
    Bool("Bool Parameter That Accepts True Or False Type Values.",listOf("True","False")),
    Count("Count Parameter That Accepts Only Numbers 1 - 5(Inclusive).",listOf("1","2","3")),
    PlayerTag("PlayerTag Parameter That Accepts Only Players In Game Tag With HashTag.",listOf("#1abcd2efg")),
    ClanTag("ClanTag Parameter That Accepts Only Clans In Game Tag With HashTag.",listOf("#1abcd2efg")),
    String("String Parameter That Accepts Any String.",listOf("Hello","World")),
    Color("Color Parameter That Accepts Hex Color Codes.",listOf("#ffffff","#000000")),

    ;val n = name.lowercase()
}

enum class CommandType(val description: String){
    Help("Commands For Entry Related Tasks"),
    Recruitment("Commands For Entry Related Tasks"),
    Leadership("Commands For Leadership Related Tasks"),
    Clan("Commands For Clan Related Tasks"),
    Player("Commands For Player Related Tasks"),
    Sync("Commands For Sync Related Tasks"),
    Management("Commands For Server Management Tasks"),

    ;val n = name.lowercase()
}

enum class SubCommandType(val description: String) {
    ListAllCommands("Lists All Commands And Sub Commands"),
    ListGroupsCommands("Lists All Sub Commands For A Specific Command"),
    SubCommand("Detailed Info Of A Specific Sub Command"),
    Hello("Says Hello"),
    RsRole("Reset All Roles For A User"),
    Gatekeeper("Makes The User Gatekeeper."),
    UnGatekeeper("Removes User From Gatekeeper."),
    Promote("Promote User"),
    Demote("Demote User"),
    Wel("Welcome Message Will Be Sent # Amount Of Times.(5 Is Max)"),
    C("Generates A Chocolate Clash Link"),
    Reqs("Shows The Basic Requirements To Join Our Clans"),
    Approve("Approves Player After Verification. Use Only If All Details Are Verified."),
    Restart("Re Starts Your Entry Process That Was Paused Because Of Missing Requirements"),
    Exit("Exits The User From The Clan."),
    THUp("Assigns TH Role 1 Higher Than Current Assuming That Player Has Upgraded Their Town Hall In Game."),
    THDown("Assigns TH Role 1 Lower Than Current Assuming That Someone Accidentally Used `THUp` On This User."),
    SyncPost("Send The Sync Message To Sync Channel. Responses Will Be Sent To Clan Specific Rep Talk Channel."),
    Rep("Assigns Selected Clans Rep Role To User."),
    UnRep("Removes All Rep Roles From User."),
    Profile("Shows The Profile For A User."),
    Enter("Assigns Appropriate Clan Roles To A User Based On All Linked Accounts."),
    ClanEmbeds("Sends Clan Embeds"),
    LazyCwl("Sends Lazy CWL Info"),
    WhatIsFwa("Sends FWA Info"),
    Rules("Sends Server Rules"),
    M1("Assigns M1 Cwl Role To User."),
    Staff("Assigns User Staff Role Of Selected Clan"),
    UnStaff("Removes User From All Clans Staff Role"),
    NewClan("Creates A New Clan And Associated Channels With The Given Name."),

    ;val n = name.lowercase()
}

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

data class JimbotException(
    val type: JimbotError,
    val context: String? = null
) {
    override fun toString(): String {
        return context?.let { "${type.description}: $it" } ?: type.description
    }
}