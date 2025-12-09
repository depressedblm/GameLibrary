package com.example.gamelibrary.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.gamelibrary.database.dao.GameDao
import com.example.gamelibrary.database.dao.UserDao
import com.example.gamelibrary.database.dao.UserLibraryDao  // ← ДОБАВЬТЕ ЭТОТ ИМПОРТ
import com.example.gamelibrary.database.entities.Game
import com.example.gamelibrary.database.entities.User
import com.example.gamelibrary.database.entities.UserLibrary  // ← ДОБАВЬТЕ ЭТОТ ИМПОРТ

@Database(
    entities = [User::class, Game::class, UserLibrary::class],  // ← ДОБАВЬТЕ UserLibrary
    version = 3,  // ← УВЕЛИЧЬТЕ ВЕРСИЮ! (была 1, станет 2)
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun gameDao(): GameDao
    abstract fun userLibraryDao(): UserLibraryDao  // ← ДОБАВЬТЕ ЭТУ ФУНКЦИЮ

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "game_database"
                )
                    .fallbackToDestructiveMigration()  // ВАЖНО! Удаляет старую БД при обновлении
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}