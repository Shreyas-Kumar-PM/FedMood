package com.example.fedmood.data

import androidx.room.*

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun register(user: User): Long

    @Query("SELECT * FROM user_table WHERE username = :user AND password = :pass LIMIT 1")
    suspend fun login(user: String, pass: String): User?
}