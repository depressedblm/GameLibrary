package com.example.gamelibrary.database.dao

import androidx.room.*
import com.example.gamelibrary.database.entities.Game

@Dao
interface GameDao {
    @Insert
    suspend fun insert(game: Game): Long

    @Update
    suspend fun update(game: Game)

    @Delete
    suspend fun delete(game: Game)

    // Получить ВСЕ игры
    @Query("SELECT * FROM games")
    suspend fun getAllGames(): List<Game>

    // Получить игры конкретного пользователя (которые ОН создал/добавил)
    @Query("SELECT * FROM games WHERE userId = :userId")
    suspend fun getGamesByUser(userId: Long): List<Game>

    // Получить игру по ID
    @Query("SELECT * FROM games WHERE id = :gameId")
    suspend fun getGameById(gameId: Long): Game?

    // Поиск игр по названию
    @Query("SELECT * FROM games WHERE title LIKE '%' || :searchQuery || '%'")
    suspend fun searchGames(searchQuery: String): List<Game>

    // Получить игры по жанру
    @Query("SELECT * FROM games WHERE genre = :genre")
    suspend fun getGamesByGenre(genre: String): List<Game>

    // Получить последние добавленные игры
    @Query("SELECT * FROM games ORDER BY id DESC LIMIT :limit")
    suspend fun getRecentGames(limit: Int = 20): List<Game>
}