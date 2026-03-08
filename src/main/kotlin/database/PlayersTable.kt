package com.jimmy.database

import com.jimmy.logger
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object Players : IdTable<String>("players") {
    override val id = varchar("id", 12).uniqueIndex().entityId()
    val user = reference("user_id", Users)
    val clan = reference("clan_id", Clans)
    val warWeight = integer("war_weight").default(0)
}

class Player(id: EntityID<String>) : Entity<String>(id) {
    companion object : EntityClass<String, Player>(Players)

    var user by User referencedOn Players.user
    var clan by Clan referencedOn Players.clan
    var warWeight by Players.warWeight

    fun toDTO() = PlayerDTO(id.value, user.id.value, clan.id.value, warWeight)
    fun fromDTO(dto: PlayerDTO) {
        user = User.findById(dto.userId)!!
        clan = Clan.findById(dto.clanId)!!
        warWeight = dto.warWeight
    }
}

@Serializable
data class PlayerDTO(
    val id: String,
    val userId: ULong,
    val clanId: ULong,
    val warWeight: Int = 0
) {
    val userMention: String
        get() {
            return "<@$userId>"
        }
}

class PlayerService(val database: Database) {
    private val log = logger()

    fun init() {
        try {
            transaction {
                SchemaUtils.create(Players)
                val tableExists = Players.exists()
                if (tableExists) log.info("Players table created successfully")
                else log.error("Failed to create Players table")
            }
        } catch (e: Exception) {
            log.error("Error during initialization: ${e.message}", e)
            throw e
        }
    }

    suspend fun addPlayer(tag: String, userId: ULong, clanId: ULong) = query {
        Player.new(tag) {
            user = User.findById(userId)!!
            clan = Clan.findById(clanId)!!
        }
    }

    suspend fun getPlayer(tag: String): PlayerDTO? = query { Player.findById(tag)?.toDTO() }

    suspend fun getPlayers(): List<PlayerDTO> = query { Player.all().map { it.toDTO() } }

    suspend fun getPlayersByClanId(clanId: ULong): List<PlayerDTO> = query {
        val temp = Players.innerJoin(Users).select(Players.columns)
            .where { (Players.clan eq clanId) and (Users.status eq UserStatus.InClan) }
        Player.wrapRows(temp).map { it.toDTO() }
    }

    suspend fun updatePlayer(tag: String, dto: PlayerDTO) = query { Player.findById(tag)?.fromDTO(dto) }
    suspend fun deletePlayer(tag: String): Unit = query {
        Player.findById(tag)?.delete()
    }

    suspend fun updateWarWeight(tag: String, weight: Int): Boolean = query {
        Player.findById(tag)?.let {
            it.warWeight = weight
            return@query true
        }
        false
    }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction { block() }

}