package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "admin_accounts",
    indices = [Index(value = ["username"], unique = true)]
)
data class AdminAccountEntity(
    @PrimaryKey val id: String,
    val username: String,
    val passwordHash: String,
    val passwordSalt: String,
    val mustChangePassword: Boolean = true,
    val createdAtMillis: Long,
    val lastLoginAtMillis: Long? = null
)

@Dao
interface AdminDao {
    @Query("SELECT * FROM admin_accounts WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<AdminAccountEntity?>

    @Query("SELECT * FROM admin_accounts WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(username: String): AdminAccountEntity?

    @Query("SELECT * FROM admin_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AdminAccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: AdminAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AdminAccountEntity)

    @Update
    suspend fun update(entity: AdminAccountEntity)
}
