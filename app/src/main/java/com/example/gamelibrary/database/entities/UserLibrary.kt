package com.example.gamelibrary.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_library",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Game::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class UserLibrary(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,        // ID пользователя
    val gameId: Long,        // ID игры из таблицы games
    val addedDate: Long = System.currentTimeMillis() , // Когда добавил
    val userPlayTime: Int = 0
)