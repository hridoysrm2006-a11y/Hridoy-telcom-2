package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE mobileNumber = :mobile OR customerCode = :identifier LIMIT 1")
    suspend fun findByMobileOrCode(mobile: String, identifier: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE mobileNumber = :mobile LIMIT 1")
    suspend fun getByMobile(mobile: String): CustomerEntity?

    @Query("SELECT * FROM customers ORDER BY createdAtMillis DESC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers")
    suspend fun getAll(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE qrToken = :qrToken LIMIT 1")
    suspend fun findByQrToken(qrToken: String): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun countCustomers(): Int

    @Query("UPDATE customers SET verificationStatus = :status WHERE id = :customerId")
    suspend fun updateVerificationStatus(customerId: String, status: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomerEntity)

    @Update
    suspend fun update(entity: CustomerEntity)
}
