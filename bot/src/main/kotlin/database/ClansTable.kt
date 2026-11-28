package com.jimmy.database

import com.jimmy.JimbotStorage
import com.jimmy.classes.logger
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.datetime.CurrentTimestampWithTimeZone
import org.jetbrains.exposed.v1.datetime.timestampWithTimeZone
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import java.time.OffsetDateTime

object Clans : ULongIdTable("clans") {
    val name = varchar("name", 25)
    val abbreviation = varchar("abbreviation", 5)
    val tag = varchar("tag", 20)
    val isFWA = bool("isFWA").default(false)
    val thMin = integer("th_min").default(JimbotStorage.thRange.first)
    val thMax = integer("th_max").default(JimbotStorage.thRange.last)
    val leader = reference("leader_id", Users)
    val mainRole = ulong("main_role")
    val staffRole = ulong("staff_role")
    val repRole = ulong("rep_role")
    val category = ulong("category")
    val announcementChannel = ulong("announcement_channel")
    val staffChannel = ulong("staff_channel")
    val chatChannel = ulong("chat_channel")
    val clanCapitalChatChannel = ulong("clan_capital_chat_channel")
    val botSpamChannel = ulong("bot_spam_channel")
    val donationsLogChannel = ulong("donations_log_channel")
    val donationSummaryChannel = ulong("donation_summary_channel")
    val warLogChannel = ulong("war_log_channel")
    val clanLogChannel = ulong("clan_log_channel")
    val feedChannel = ulong("feed_channel")
    val capitalGoldTrackerChannel = ulong("capital_gold_tracker_channel")
    val clanGamesChannel = ulong("clan_games_channel")
    val voiceChannel = ulong("voice_channel")
    val repTalkChannel = ulong("rep_talk_channel")
    val lastWarLogUpdate = timestampWithTimeZone("last_war_log_update").defaultExpression(CurrentTimestampWithTimeZone)
    val lastRaidSeasonUpdate = timestampWithTimeZone("last_raid_season_update").defaultExpression(CurrentTimestampWithTimeZone)
}

class Clan(id: EntityID<ULong>) : ULongEntity(id) {
    companion object : ULongEntityClass<Clan>(Clans)

    var name by Clans.name
    var abbreviation by Clans.abbreviation
    var tag by Clans.tag
    var isFWA by Clans.isFWA
    var thMin by Clans.thMin
    var thMax by Clans.thMax
    var leader by User referencedOn Clans.leader
    var mainRole by Clans.mainRole
    var staffRole by Clans.staffRole
    var repRole by Clans.repRole
    var category by Clans.category
    var announcementChannel by Clans.announcementChannel
    var staffChannel by Clans.staffChannel
    var chatChannel by Clans.chatChannel
    var clanCapitalChatChannel by Clans.clanCapitalChatChannel
    var botSpamChannel by Clans.botSpamChannel
    var donationsLogChannel by Clans.donationsLogChannel
    var donationSummaryChannel by Clans.donationSummaryChannel
    var warLogChannel by Clans.warLogChannel
    var clanLogChannel by Clans.clanLogChannel
    var feedChannel by Clans.feedChannel
    var capitalGoldTrackerChannel by Clans.capitalGoldTrackerChannel
    var clanGamesChannel by Clans.clanGamesChannel
    var voiceChannel by Clans.voiceChannel
    var repTalkChannel by Clans.repTalkChannel
    var lastWarLogUpdate by Clans.lastWarLogUpdate
    var lastRaidSeasonUpdate by Clans.lastRaidSeasonUpdate


    val players by Player optionalReferrersOn  Players.clan

    fun toDTO() = ClanDTO(
        id.value,
        name,
        abbreviation,
        tag,
        isFWA,
        thMin,
        thMax,
        leader.toDTO(),
        mainRole,
        staffRole,
        repRole,
        category,
        announcementChannel,
        staffChannel,
        chatChannel,
        clanCapitalChatChannel,
        botSpamChannel,
        donationsLogChannel,
        donationSummaryChannel,
        warLogChannel,
        clanLogChannel,
        feedChannel,
        capitalGoldTrackerChannel,
        clanGamesChannel,
        voiceChannel,
        repTalkChannel,
        players.map { it.toDTO() },
        lastWarLogUpdate,
        lastRaidSeasonUpdate
    )

    fun fromDTO(dto: ClanDTO) {
        name = dto.name
        abbreviation = dto.abbreviation
        tag = dto.tag
        isFWA = dto.isFWA
        thMin = dto.thMin
        thMax = dto.thMax
        leader = User.findById(dto.leader.id)!!
        mainRole = dto.mainRole
        staffRole = dto.staffRole
        repRole = dto.repRole
        category = dto.category
        announcementChannel = dto.announcementChannel
        staffChannel = dto.staffChannel
        chatChannel = dto.chatChannel
        clanCapitalChatChannel = dto.clanCapitalChatChannel
        botSpamChannel = dto.botSpamChannel
        donationsLogChannel = dto.donationsLogChannel
        donationSummaryChannel = dto.donationSummaryChannel
        warLogChannel = dto.warLogChannel
        clanLogChannel = dto.clanLogChannel
        feedChannel = dto.feedChannel
        capitalGoldTrackerChannel = dto.capitalGoldTrackerChannel
        clanGamesChannel = dto.clanGamesChannel
        voiceChannel = dto.voiceChannel
        repTalkChannel = dto.repTalkChannel
        lastWarLogUpdate = dto.lastWarLogUpdate
        lastRaidSeasonUpdate = dto.lastRaidSeasonUpdate
    }

    override fun toString(): String {
        return "Clan(name='$name', abbreviation='$abbreviation', tag='$tag')"
    }
}

@Serializable
data class ClanDTO(
    val id: ULong,
    val name: String,
    val abbreviation: String,
    val tag: String,
    val isFWA: Boolean = false,
    val thMin: Int = 13,
    val thMax: Int = 18,
    val leader: UserDTO,
    val mainRole: ULong,
    val staffRole: ULong,
    val repRole: ULong,
    val category: ULong,
    val announcementChannel: ULong,
    val staffChannel: ULong,
    val chatChannel: ULong,
    val clanCapitalChatChannel: ULong,
    val botSpamChannel: ULong,
    val donationsLogChannel: ULong,
    val donationSummaryChannel: ULong,
    val warLogChannel: ULong,
    val clanLogChannel: ULong,
    val feedChannel: ULong,
    val capitalGoldTrackerChannel: ULong,
    val clanGamesChannel: ULong,
    val voiceChannel: ULong,
    val repTalkChannel: ULong,
    val players: List<PlayerDTO> = emptyList(),
    @Serializable(with = OffsetDateTimeSerializer::class)
    val lastWarLogUpdate: OffsetDateTime,
    @Serializable(with = OffsetDateTimeSerializer::class)
    val lastRaidSeasonUpdate: OffsetDateTime,
) {
    val mention = "<@&$mainRole>"
    val repsMention = "<@&$repRole>"

    class OffsetDateTimeSerializer: KSerializer<OffsetDateTime>{
        override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("OffsetDateTime", PrimitiveKind.STRING)

        override fun serialize(encoder: Encoder, value: OffsetDateTime) {
            encoder.encodeString(value.toString())
        }

        override fun deserialize(decoder: Decoder): OffsetDateTime {
            return OffsetDateTime.parse(decoder.decodeString())
        }
    }
}

class ClanService(val database: Database) {
    private val log = logger()

    suspend fun addNewClan(clan: ClanDTO): ULong = query { Clan.new { fromDTO(clan) }.id.value }

    suspend fun updateLeader(userId: ULong, clanTag: String): Pair<ClanDTO, UserDTO>? = query {
        val user = User.findById(userId) ?: return@query null
        val formattedTag = clanTag.let { ut -> if (ut.startsWith('#')) ut else "#$ut" }
        val clan = Clan.find { Clans.tag eq formattedTag }.firstOrNull() ?: return@query null
        val oldLeader = clan.leader
        clan.leader = user
        warmUpUserRelations(listOf(oldLeader))
        warmUpClanRelations(listOf(clan))
        clan.toDTO() to oldLeader.toDTO()
    }

    suspend fun getClanById(clanId: ULong): ClanDTO? = query {
        val clan = Clan.findById(clanId) ?: return@query null
        warmUpClanRelations(listOf(clan))
        clan.toDTO()
    }

    suspend fun getClanByTag(tag: String): ClanDTO? = query {
        val clan = Clan.find { Clans.tag eq tag }.firstOrNull() ?: return@query null
        warmUpClanRelations(listOf(clan))
        clan.toDTO()
    }

    suspend fun getAllClans(): List<ClanDTO> = query {
        val clans = Clan.all().toList()
        warmUpClanRelations(clans)
        clans.map { it.toDTO() }
    }

    suspend fun updateInfo(clanId: ULong, isFWA: Boolean, thMin: Int, thMax: Int): ClanDTO? = query {
        Clan.findById(clanId)?.let { clan ->
            clan.isFWA = isFWA
            clan.thMin = thMin
            clan.thMax = thMax
            warmUpClanRelations(listOf(clan))
            clan.toDTO()
        }
    }

    suspend fun updateLastWarLogUpdate(clanId: ULong, lastWarLogUpdate: OffsetDateTime): ClanDTO? = query {
        Clan.findById(clanId)?.let { clan ->
            clan.lastWarLogUpdate = lastWarLogUpdate
            warmUpClanRelations(listOf(clan))
            clan.toDTO()
        }
    }

    suspend fun updateLastRaidSeasonUpdate(clanId: ULong, lastRaidSeasonUpdate: OffsetDateTime): ClanDTO? = query {
        Clan.findById(clanId)?.let { clan ->
            clan.lastRaidSeasonUpdate = lastRaidSeasonUpdate
            warmUpClanRelations(listOf(clan))
            clan.toDTO()
        }
    }

    suspend fun removeClanById(clanId: ULong) = query { Clan.findById(clanId)?.delete() }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }
}

internal fun warmUpClanRelations(clans: Collection<Clan>) {
    if (clans.isEmpty()) return

    val clanIds = clans.map { it.id }.distinct()
    val leaderIds = clans.map { it.readValues[Clans.leader] }.distinct()
    val clanPlayers = Player.warmUpOptReferences(clanIds, Players.clan)
    val leaderPlayers = Player.warmUpReferences(leaderIds, Players.user)

    User.find { Users.id inList leaderIds }.forEach { }
    warmUpPlayerRelations(
        (clanPlayers + leaderPlayers).distinctBy { it.id },
        knownUserIds = leaderIds.toSet(),
        knownClanIds = clanIds.toSet()
    )
}