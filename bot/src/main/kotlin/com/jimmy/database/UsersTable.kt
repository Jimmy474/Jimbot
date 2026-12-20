package com.jimmy.database

import com.jimmy.classes.logger
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction

object Users : IdTable<ULong>("users") {
    override val id: Column<EntityID<ULong>> = ulong("id").uniqueIndex().entityId()
    val name = varchar("name", length = 25)
    val status = enumeration<UserStatus>("status").default(UserStatus.NewMember)
    override val primaryKey = PrimaryKey(id)
}

class User(id: EntityID<ULong>) : Entity<ULong>(id) {
    companion object : EntityClass<ULong, User>(Users)

    var name by Users.name
    var status by Users.status
    val players by Player referrersOn Players.user
    val clans by Clan referrersOn Clans.leader

    fun toDTO() = UserDTO(id.value, name, status, players.map { it.toDTO() })
    fun fromDTO(dto: UserDTO) {
        name = dto.name
        status = dto.status
    }

    override fun toString(): String {
        return "User(id=$id, name='$name', status=$status, players=$players)"
    }
}

@Serializable
data class UserDTO(
    val id: ULong,
    val name: String,
    val status: UserStatus = UserStatus.NewMember,
    val players: List<PlayerDTO> = emptyList()
) {
    val mention: String
        get() {
            return "<@$id>"
        }
}

class UserService(val database: Database) {
    private val log = logger()

    suspend fun addUser(user: UserDTO): ULong = query {
        User.new(user.id) { fromDTO(user) }.id.value
    }

    suspend fun addUserSafe(user: UserDTO): ULong = query {
        User.findById(user.id)?.id?.value ?: addUser(user)
    }

    suspend fun getUserById(userId: ULong): UserDTO? = query {
        val user = User.findById(userId) ?: return@query null
        val players = Player.warmUpReferences(listOf(user.id), Players.user)
        warmUpPlayerRelations(players, knownUserIds = setOf(user.id))
        user.toDTO()
    }

    suspend fun approveUser(userId: ULong) = query {
        User.findByIdAndUpdate(userId) { user ->
            user.status = UserStatus.Approved
        }
    }

    suspend fun joinClanUser(userId: ULong) = query {
        User.findByIdAndUpdate(userId) { user -> user.status = UserStatus.InClan }
    }

    suspend fun exitUser(userId: ULong) = query {
        User.findByIdAndUpdate(userId) { user -> user.status = UserStatus.Exited }
    }

    suspend fun isStillALeader(userId: ULong): Boolean = query {
        User.findById(userId)?.clans?.empty() == false
    }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction(db = database) { block() }
}

internal fun warmUpUserRelations(users: Collection<User>) {
    if (users.isEmpty()) return

    val userIds = users.map { it.id }.distinct()
    val players = Player.warmUpReferences(userIds, Players.user)
    warmUpPlayerRelations(players, knownUserIds = userIds.toSet())
}

enum class UserStatus {
    NewMember,
    Approved,
    InClan,
    Exited
}
