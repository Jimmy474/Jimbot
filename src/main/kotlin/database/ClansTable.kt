package com.jimmy.database

import com.jimmy.logger
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.ULongIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.ULongEntity
import org.jetbrains.exposed.v1.dao.ULongEntityClass
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.exists
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object Clans: ULongIdTable("clans"){
    val name = varchar("name", 25)
    val abbreviation = varchar("abbreviation", 5)
    val tag = varchar("tag", 20)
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
}

class Clan(id: EntityID<ULong>) : ULongEntity(id) {
    companion object : ULongEntityClass<Clan>(Clans)
    var name by Clans.name
    var abbreviation by Clans.abbreviation
    var tag by Clans.tag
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

    fun toDTO() = ClanDTO(
        id.value,
        name,
        abbreviation,
        tag,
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
        repTalkChannel
    )
    fun fromDTO(dto: ClanDTO) {
        name = dto.name
        abbreviation = dto.abbreviation
        tag = dto.tag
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
) {
    val mention = "<@&$mainRole>"
    val repsMention = "<@&$repRole>"
}

class ClanService(val database: Database) {
    private val log = logger()

    fun init() {
        try {
            transaction {
                SchemaUtils.create(Clans)
                val tableExists = Clans.exists()
                if (tableExists) log.info("Clans table created successfully")
                else log.error("Failed to create Clans table")
            }
        } catch (e: Exception) {
            log.error("Failed to create Clans table", e)
        }
    }

    suspend fun addNewClan(clan: ClanDTO): ULong = query{ Clan.new { fromDTO(clan) }.id.value }

    suspend fun updateLeader(userId: ULong, clanTag: String): Boolean = query{
        val user = User.findById(userId) ?: return@query false
        val formattedTag = clanTag.let { ut -> if (ut.startsWith('#')) ut else "#$ut" }
        val clan = Clan.find { Clans.tag eq formattedTag }.firstOrNull() ?: return@query false
        clan.leader = user
        true
    }

    suspend fun getClanById(clanId: ULong): ClanDTO? = query { Clan.findById(clanId)?.toDTO() }
    suspend fun getAllClans(): List<ClanDTO> = query { Clan.all().map { it.toDTO() } }

    suspend fun removeClanById(clanId: ULong) = query { Clan.findById(clanId)?.delete() }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction { block() }
}