package com.jimmy

import dev.kord.common.entity.Snowflake

val GUILD_ID = Snowflake(1377693725005844500UL)

data class RoleInfo(
    val id: ULong,
    val name: String,
    val prefix: String? = null,
    val aliases: List<String> = listOf()
){
    val mention: String get() { return "<@&$id>" }
    val sf: Snowflake get() { return Snowflake(id) }
}

data class RoleGroup(
    val name: String,
    val separator: RoleInfo,
    val roles: List<RoleInfo>,
    val sameWeight: Boolean = false,
)

data class ToBeRemovedClanInfo(
    val name: String,
    val tag: String,
    val channelId: Snowflake,
    val channel2Id: Snowflake,
    val leaderId: Snowflake,
    val roleId: Snowflake,
)

val rolesList = listOf(
    RoleInfo(id = 1378997753249796190UL, name = "Jimbot"),
    RoleInfo(id = 1377697512835645592UL, name = "Dyno"),
    RoleInfo(id = 1377696878438776906UL, name = "ClashPerk"),
    RoleInfo(id = 1380476463228260397UL, name = "Carl", aliases = listOf("carl")),
    RoleInfo(id = 1378033748615888896UL, name = "--------Recruitment--------", aliases = listOf("recLns")),
    RoleInfo(id = 1378033957786095696UL, name = "Gatekeeper", prefix = "GK", aliases = listOf("gate")),
    RoleInfo(id = 1378034286933835948UL, name = "--------Leadership--------", aliases = listOf("leadLns")),
    RoleInfo(id = 1377694070025093263UL, name = "Tech Lead", prefix = "TLead", aliases = listOf("tLead")),
    RoleInfo(id = 1377702019204255774UL, name = "Leader", prefix = "Lead", aliases = listOf("lead")),
    RoleInfo(id = 1377702601302343720UL, name = "Co-Leader", prefix = "Co", aliases = listOf("co")),
    RoleInfo(id = 1377705296407040120UL, name = "Elder", prefix = "Eld", aliases = listOf("eld")),
    RoleInfo(id = 1379123948993773608UL, name = "Trainee", prefix = "Trn", aliases = listOf("trn")),
    RoleInfo(id = 1383114904868749442UL, name = "--------Sync--------", aliases = listOf("repLns")),
    RoleInfo(id = 1383115018324676678UL, name = "LL Rep", aliases = listOf("llRep")),
    RoleInfo(id = 1383115055171895327UL, name = "LC Rep", aliases = listOf("lcRep")),
    RoleInfo(id = 1383115085089865810UL, name = "BK Rep", aliases = listOf("bkRep")),
    RoleInfo(id = 1385169016489902100UL, name = "--------CWL--------", aliases = listOf("cwlLns")),
    RoleInfo(id = 1385169728472875028UL, name = "M1", aliases = listOf("m1")),
    RoleInfo(id = 1378034187868831864UL, name = "--------Clan--------", aliases = listOf("clanLns")),
    RoleInfo(id = 1377711756264210442UL, name = "LaLoon Legion", prefix = "LL", aliases = listOf("ll")),
    RoleInfo(id = 1377711376897675274UL, name = "Legends Clans", prefix = "LC", aliases = listOf("lc")),
    RoleInfo(id = 1377711718230261782UL, name = "Blitz Kings", prefix = "BK", aliases = listOf("bk")),
    RoleInfo(id = 1377714782484037735UL, name = "--------Staff--------", aliases = listOf("stfLns")),
    RoleInfo(id = 1377715035714883637UL, name = "LL Staff", prefix = "LLS", aliases = listOf("lls")),
    RoleInfo(id = 1377714936066740265UL, name = "LC Staff", prefix = "LCS", aliases = listOf("lcs")),
    RoleInfo(id = 1377715048234881114UL, name = "BK Staff", prefix = "BKS", aliases = listOf("bks")),
    RoleInfo(id = 1382985180108689458UL, name = "--------TH--------", aliases = listOf("thLns")),
    RoleInfo(id = 1382985463585050764UL, name = "TH18", prefix = "TH18", aliases = listOf("th18")),
    RoleInfo(id = 1382985434178523176UL, name = "TH17", prefix = "TH17", aliases = listOf("th17")),
    RoleInfo(id = 1382985405435084880UL, name = "TH16", prefix = "TH16", aliases = listOf("th16")),
    RoleInfo(id = 1382985357997637632UL, name = "TH15", prefix = "TH15", aliases = listOf("th15")),
    RoleInfo(id = 1382985327492202577UL, name = "TH14", prefix = "TH14", aliases = listOf("th14")),
    RoleInfo(id = 1382985257170763816UL, name = "TH13", prefix = "TH13", aliases = listOf("th13")),
    RoleInfo(id = 1378034886119522385UL, name = "--------New-Member--------", aliases = listOf("newLns")),
    RoleInfo(id = 1378035832291856434UL, name = "Approved", aliases = listOf("app")),
    RoleInfo(id = 1378035044903424120UL, name = "Member", aliases = listOf("member")),
    RoleInfo(id = 1378035125958479962UL, name = "Re-Apply", prefix = "RE", aliases = listOf("reApp")),
    RoleInfo(id = 1378034736038940732UL, name = "Missing-Requirements", prefix = "Miss", aliases = listOf("miss")),
    RoleInfo(id = 1378034651926626304UL, name = "Unqualified", prefix = "UQ", aliases = listOf("uqf")),
    RoleInfo(id = 1377693725005844500UL, name = "@everyone"),
)

val channelsList = mapOf(
    "entry" to 1380480508802236568UL,
    "spots" to 1379868259469234277UL,
    "reApp" to 1378038290724294777UL,
    "landing" to 1377976117708849172UL,
    "approved" to 1378037009347645470UL,
    "support" to 1379133640860110878UL,
    "memLog" to 1380096243518148638UL,
    "missing" to 1378038544748122232UL,
    "whatFwa" to 1378993541774053376UL,
    "fwaBaseGuide" to 1380505707757047818UL,
    "clans" to 1378993746292768869UL,
    "fwaBases" to 1379003663871115285UL,
    "exitLog" to 1379729140105875548UL,

    "raidVE" to 1378802551377367121UL,
    "cgVE" to 1379729488820306091UL,
    "eosVE" to 1379729517995622410UL,
    "cwlVE" to 1379729547238572102UL,

    "syncDet" to 1383117541932531752UL,
    "llRep" to 1383117727467831316UL,
    "lcRep" to 1383118204494417920UL,
    "bkRep" to 1383118237067382896UL,
)

val tagList = mapOf(
    "new" to 1380484694738600019UL,
    "miss" to 1380484750430699580UL,
    "reApp" to 1380484868844163143UL,
    "susHis" to 1380590631285559337UL,
    "banHis" to 1380590737950900356UL,
    "comp" to 1381552229634408458UL,
)

val roleAliasMap = rolesList.associateBy { it.aliases.firstOrNull() ?: it.name }

val roleGroups = listOf(
    RoleGroup(
        "Leadership",
        roleAliasMap["leadLns"]!!,
        listOf(roleAliasMap["lead"]!!,roleAliasMap["co"]!!,roleAliasMap["eld"]!!,roleAliasMap["trn"]!!)
    ),
    RoleGroup(
        "Staff",
        roleAliasMap["stfLns"]!!,
        listOf(roleAliasMap["lcs"]!!,roleAliasMap["bks"]!!,roleAliasMap["lls"]!!),
        true
    ),
    RoleGroup(
        "Clan",
        roleAliasMap["clanLns"]!!,
        listOf(roleAliasMap["lc"]!!,roleAliasMap["bk"]!!,roleAliasMap["ll"]!!),
        true
    ),
    RoleGroup(
        "New",
        roleAliasMap["newLns"]!!,
        listOf(roleAliasMap["app"]!!,roleAliasMap["member"]!!,roleAliasMap["reApp"]!!,roleAliasMap["miss"]!!,roleAliasMap["uqf"]!!),
    ),
    RoleGroup(
        "TH",
        roleAliasMap["thLns"]!!,
        listOf(roleAliasMap["th18"]!!,roleAliasMap["th17"]!!,roleAliasMap["th16"]!!,roleAliasMap["th15"]!!,roleAliasMap["th14"]!!,roleAliasMap["th13"]!!),
    ),
    RoleGroup(
        "Rep",
        roleAliasMap["repLns"]!!,
        listOf(roleAliasMap["llRep"]!!,roleAliasMap["lcRep"]!!,roleAliasMap["bkRep"]!!),
    ),
)

object SyncHelper {
    val details = Snowflake(channelsList["syncDet"]!!)

    val rolesToChannel = mapOf(
        Snowflake(roleAliasMap["llRep"]!!.id) to Snowflake(channelsList["llRep"]!!),
        Snowflake(roleAliasMap["lcRep"]!!.id) to Snowflake(channelsList["lcRep"]!!),
        Snowflake(roleAliasMap["bkRep"]!!.id) to Snowflake(channelsList["bkRep"]!!)
    )
}

const val REQUIRED_TOWNHALL_LEVEL = 13
const val REQUIRED_GOBLIN_LEVEL = 7
const val REQUIRED_BLIMP_LEVEL = 2
const val REQUIRED_BALLOON_LEVEL = 9

const val REQUIRED_DRAGON_LEVEL = 9
const val REQUIRED_VALKYRIE_LEVEL = 9
const val REQUIRED_EDRAG_LEVEL = 5
const val REQUIRED_YETI_LEVEL = 4