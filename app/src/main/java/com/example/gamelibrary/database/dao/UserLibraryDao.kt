package com.example.gamelibrary.database.dao

import androidx.room.*
import com.example.gamelibrary.database.entities.UserLibrary
import com.example.gamelibrary.database.entities.Game

@Dao
interface UserLibraryDao {

    // 1. Основные операции с библиотекой
    // ===================================

    // Добавить игру в библиотеку
    @Insert
    suspend fun addToLibrary(userLibrary: UserLibrary)

    // Получить все записи библиотеки пользователя
    @Query("SELECT * FROM user_library WHERE userId = :userId")
    suspend fun getUserLibrary(userId: Long): List<UserLibrary>

    // Получить ВСЕ игры пользователя (JOIN с таблицей games)
    @Query("SELECT games.* FROM games " +
            "INNER JOIN user_library ON games.id = user_library.gameId " +
            "WHERE user_library.userId = :userId " +
            "ORDER BY user_library.addedDate DESC")
    suspend fun getUserGames(userId: Long): List<Game>

    // Удалить из библиотеки
    @Delete
    suspend fun removeFromLibrary(userLibrary: UserLibrary)

    // Удалить конкретную игру из библиотеки пользователя
    @Query("DELETE FROM user_library WHERE userId = :userId AND gameId = :gameId")
    suspend fun removeGameFromLibrary(userId: Long, gameId: Long)

    // Удалить игру из ВСЕХ библиотек пользователей
    @Query("DELETE FROM user_library WHERE gameId = :gameId")
    suspend fun removeGameFromLibrary(gameId: Long)

    // Проверить, есть ли игра уже в библиотеке
    @Query("SELECT COUNT(*) FROM user_library WHERE userId = :userId AND gameId = :gameId")
    suspend fun isGameInLibrary(userId: Long, gameId: Long): Int

    // 2. Функции для времени игры
    // ============================

    // Обновить время игры для пользователя
    @Query("UPDATE user_library SET userPlayTime = :playTime WHERE userId = :userId AND gameId = :gameId")
    suspend fun updatePlayTime(userId: Long, gameId: Long, playTime: Int)

    // Добавить время к существующему
    @Query("UPDATE user_library SET userPlayTime = userPlayTime + :additionalTime WHERE userId = :userId AND gameId = :gameId")
    suspend fun addPlayTime(userId: Long, gameId: Long, additionalTime: Int)

    // Получить время игры пользователя для конкретной игры
    @Query("SELECT userPlayTime FROM user_library WHERE userId = :userId AND gameId = :gameId")
    suspend fun getUserPlayTime(userId: Long, gameId: Long): Int?

    // Получить игры пользователя с их временем (JOIN с временем из user_library)
    @Query("SELECT games.*, user_library.userPlayTime as userPlayTime FROM games " +
            "INNER JOIN user_library ON games.id = user_library.gameId " +
            "WHERE user_library.userId = :userId " +
            "ORDER BY user_library.userPlayTime DESC")
    suspend fun getUserGamesWithPlayTime(userId: Long): List<GameWithPlayTime>

    // Получить общее время игр пользователя (сумма по всем играм)
    @Query("SELECT SUM(userPlayTime) FROM user_library WHERE userId = :userId")
    suspend fun getTotalPlayTime(userId: Long): Int?

    // Получить статистику по времени игры
    @Query("SELECT COUNT(*) as gameCount, SUM(userPlayTime) as totalTime, AVG(userPlayTime) as avgTime " +
            "FROM user_library WHERE userId = :userId")
    suspend fun getPlayTimeStats(userId: Long): PlayTimeStats?

    // 3. Вспомогательные классы данных
    // =================================

    // Класс для возврата игры с временем пользователя
    data class GameWithPlayTime(
        @ColumnInfo(name = "id")
        val id: Long,

        @ColumnInfo(name = "title")
        val title: String,

        @ColumnInfo(name = "genre")
        val genre: String,

        @ColumnInfo(name = "year")
        val year: Int,

        @ColumnInfo(name = "description")
        val description: String,

        @ColumnInfo(name = "userId")
        val userId: Long,

        @ColumnInfo(name = "rating")
        val rating: Double,

        @ColumnInfo(name = "price")
        val price: Double,

        @ColumnInfo(name = "imageResId")
        val imageResId: String,

        @ColumnInfo(name = "userPlayTime")
        val userPlayTime: Int       // Время конкретного пользователя
    )

    // Класс для статистики времени игры
    data class PlayTimeStats(
        @ColumnInfo(name = "gameCount")
        val gameCount: Int,

        @ColumnInfo(name = "totalTime")
        val totalTime: Int?,

        @ColumnInfo(name = "avgTime")
        val avgTime: Double?
    )

    // 4. Дополнительные полезные функции
    // ===================================

    // Получить самые играемые игры (топ N)
    @Query("SELECT games.* FROM games " +
            "INNER JOIN user_library ON games.id = user_library.gameId " +
            "WHERE user_library.userId = :userId " +
            "ORDER BY user_library.userPlayTime DESC " +
            "LIMIT :limit")
    suspend fun getTopPlayedGames(userId: Long, limit: Int): List<Game>

    // Получить недавно добавленные игры
    @Query("SELECT games.* FROM games " +
            "INNER JOIN user_library ON games.id = user_library.gameId " +
            "WHERE user_library.userId = :userId " +
            "ORDER BY user_library.addedDate DESC " +
            "LIMIT :limit")
    suspend fun getRecentlyAddedGames(userId: Long, limit: Int): List<Game>

    // Очистить историю времени для игры (сбросить на 0)
    @Query("UPDATE user_library SET userPlayTime = 0 WHERE userId = :userId AND gameId = :gameId")
    suspend fun resetPlayTime(userId: Long, gameId: Long)

    // Проверить, играл ли пользователь в игру (есть ли время)
    @Query("SELECT userPlayTime > 0 FROM user_library WHERE userId = :userId AND gameId = :gameId")
    suspend fun hasUserPlayedGame(userId: Long, gameId: Long): Boolean?
}