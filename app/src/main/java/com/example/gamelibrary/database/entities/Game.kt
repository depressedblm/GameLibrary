package com.example.gamelibrary.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "games",
    foreignKeys = [ForeignKey(
        entity = User::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class Game(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val genre: String,
    val year: Int,            // Год выпуска игры
    val description: String = "",
    val userId: Long,         // Кто создал/добавил игру

    val rating: Double = 0.0,    // Рейтинг игры
    val price: Double = 0.0,     // Цена игры
    val imageResId: String = ""
    // УБРАТЬ: val playTime: Int = 0 ← Время игры хранится в UserLibrary!
)