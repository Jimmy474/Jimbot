package com.jimmy.database

import com.jimmy.logger
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.exists
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object Users : IdTable<ULong>("users") {
    override val id: Column<EntityID<ULong>> = ulong("id").uniqueIndex().entityId()
    val name = varchar("name", length = 25)
    val status = enumeration<UserStatus>("status").default(UserStatus.NewMember)
    val tags = array<String>("tag").default(emptyList())
}

class User(id: EntityID<ULong>): Entity<ULong>(id) {
    companion object : EntityClass<ULong,User>(Users)
    var name by Users.name
    var status by Users.status
    var tags by Users.tags

    fun toDTO() = UserDTO(id.value, name, status, tags)
    fun fromDTO(dto: UserDTO) {
        name = dto.name
        status = dto.status
        tags = dto.tags
    }

    override fun toString(): String {
        return "User(id=$id, name='$name', status=$status, tags=$tags)"
    }
}

data class UserDTO(
    val id: ULong,
    val name: String,
    val status: UserStatus = UserStatus.NewMember,
    val tags: List<String> = emptyList()
)

class UserService(val database: Database) {
    private val log = logger()


    fun init() {
        try {
            transaction {
                SchemaUtils.create(Users)
                val tableExists = Users.exists()
                if (tableExists) log.info("Users table created successfully")
                else log.error("Failed to create Users table")
            }
        } catch (e: Exception) {
            log.error("Error during initialization: ${e.message}", e)
            throw e
        }
    }

    suspend fun addUser(user: UserDTO): ULong = query {
        User.new(user.id){ fromDTO(user) }.id.value
    }

    suspend fun addUserSafe(user: UserDTO): ULong = query {
        User.findById(user.id)?.id?.value ?: addUser(user)
    }

    suspend fun getUserById(userId: ULong): UserDTO? = query {
        User.findById(userId)?.toDTO()
    }

    suspend fun approveUser(userId: ULong, uTag: String) = query {
        User.findByIdAndUpdate(userId){user ->
            val formattedTag = uTag.let { ut -> if (ut.startsWith('#')) ut else "#$ut" }
            if (!user.tags.contains(formattedTag)) user.tags += formattedTag
            user.status = UserStatus.Approved
        }
    }

    suspend fun joinClanUser(userId: ULong) = query {
        User.findByIdAndUpdate(userId){user -> user.status = UserStatus.InClan}
    }

    suspend fun exitUser(userId: ULong) = query {
        User.findByIdAndUpdate(userId){user -> user.status = UserStatus.Exited}
    }

    suspend fun deleteUser(userId: ULong) = query {
        User.findById(userId)?.delete()
    }

    suspend fun addTag(userId: ULong, tag: String): Boolean = query {
        var result = false
        User.findByIdAndUpdate(userId){user ->
            val formattedTag = tag.let { ut -> if (ut.startsWith('#')) ut else "#$ut" }
            if (!user.tags.contains(formattedTag)) {
                user.tags += formattedTag
                result = true
            }
        }
        result
    }

    suspend fun removeTag(userId: ULong, tag: String): Boolean = query {
        var result = false
        User.findByIdAndUpdate(userId){user ->
            val formattedTag = tag.let { ut -> if (ut.startsWith('#')) ut else "#$ut" }
            if (user.tags.contains(formattedTag)) {
                user.tags -= formattedTag
                result = true
            }
        }
        result
    }

    suspend fun getTags(userId: ULong): List<String> = query {
        User.findById(userId)?.tags ?: emptyList()
    }

    private suspend fun <T> query(block: suspend JdbcTransaction.() -> T): T = suspendTransaction { block() }
}

enum class UserStatus {
    NewMember,
    Approved,
    InClan,
    Exited
}
