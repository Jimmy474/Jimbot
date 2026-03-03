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
    RoleInfo(id = 1385169016489902100UL, name = "--------CWL--------", aliases = listOf("cwlLns")),
    RoleInfo(id = 1385169728472875028UL, name = "M1", aliases = listOf("m1")),
    RoleInfo(id = 1378034187868831864UL, name = "--------Clan--------", aliases = listOf("clanLns")),
    RoleInfo(id = 1377714782484037735UL, name = "--------Staff--------", aliases = listOf("stfLns")),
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
    "apply" to 1478436708545593425UL,
    "entry" to 1380480508802236568UL,
    "spots" to 1379868259469234277UL,
    "landing" to 1377976117708849172UL,
    "support" to 1379133640860110878UL,
    "memLog" to 1380096243518148638UL,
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
    "staffCat" to 1380475191075016724UL,
)

val tagList = mapOf(
    "new" to 1380484694738600019UL,
    "miss" to 1380484750430699580UL,
    "reApp" to 1380484868844163143UL,
    "susHis" to 1380590631285559337UL,
    "banHis" to 1380590737950900356UL,
    "comp" to 1381552229634408458UL,
    "Uth" to 1478398010093211708UL,
    "th13" to 1478396095754272951UL,
    "th14" to 1478396190751195147UL,
    "th15" to 1478396259986313419UL,
    "th16" to 1478396289837170821UL,
    "th17" to 1478396320333959219UL,
    "th18" to 1478396350881337475UL,
)

val roleAliasMap = rolesList.associateBy { it.aliases.firstOrNull() ?: it.name }

object SyncHelper {
    val details = Snowflake(channelsList["syncDet"]!!)
    val category = Snowflake(1383114783959679147UL)

    val rolesToChannel = JimbotStorage.clansList.associate { Snowflake(it.repRole) to Snowflake(it.repTalkChannel) }
}

const val REQUIRED_TOWNHALL_LEVEL = 13
const val REQUIRED_GOBLIN_LEVEL = 7
const val REQUIRED_BLIMP_LEVEL = 2
const val REQUIRED_BALLOON_LEVEL = 9

const val REQUIRED_DRAGON_LEVEL = 9
const val REQUIRED_VALKYRIE_LEVEL = 9
const val REQUIRED_EDRAG_LEVEL = 5
const val REQUIRED_YETI_LEVEL = 4