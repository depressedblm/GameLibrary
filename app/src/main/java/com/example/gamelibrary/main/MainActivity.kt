package com.example.gamelibrary.main

import android.content.Intent
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gamelibrary.R
import com.example.gamelibrary.adapter.GameAdapter
import com.example.gamelibrary.auth.AuthActivity
import com.example.gamelibrary.database.AppDatabase
import com.example.gamelibrary.databinding.ActivityMainBinding
import com.example.gamelibrary.database.entities.Game
import com.example.gamelibrary.database.entities.UserLibrary
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var database: AppDatabase
    private lateinit var gameAdapter: GameAdapter
    private lateinit var myLibraryAdapter: GameAdapter
    private var isAdmin = false
    private var userId: Long = 0L
    private var currentTab = 0  // 0 = Все игры, 1 = Моя библиотека

    // Список доступных изображений
    private val availableImages = listOf(
        "cyberpunk.png",
        "elden_ring.png",
        "god_of_war.png",
        "hollow_knight.png",
        "witcher.png",
        "rust.png",
        "stalker2.png",
        "gta5.png",
        "default_game.png"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        try {
            database = AppDatabase.getDatabase(this)
            userId = intent.getLongExtra("USER_ID", 0L)
            isAdmin = intent.getBooleanExtra("IS_ADMIN", false)

            println("DEBUG: MainActivity started with userId: $userId, isAdmin: $isAdmin")

            setupUI()
            switchTab(0)  // Показываем все игры по умолчанию
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            val intent = Intent(this, AuthActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun setupUI() {
        binding.textWelcome.text = if (isAdmin) "Admin Panel" else "Game Library"
        binding.btnAddGame.visibility = if (isAdmin) android.view.View.VISIBLE else android.view.View.GONE

        // Адаптер для ВСЕХ игр
        gameAdapter = GameAdapter(
            onItemClick = { game ->
                if (isAdmin) {
                    editGame(game)
                } else {
                    showGameDetails(game)
                }
            },
            onItemLongClick = { game ->
                if (isAdmin) {
                    showGameOptions(game)
                } else {
                    // Для пользователя: проверить и добавить в библиотеку
                    checkAndAddToLibrary(game)
                }
            }
        )

        // Адаптер для БИБЛИОТЕКИ пользователя
        myLibraryAdapter = GameAdapter(
            onItemClick = { game ->
                showGameDetails(game)
            },
            onItemLongClick = { game ->
                if (!isAdmin) {
                    showRemoveFromLibraryDialog(game)
                }
            }
        )

        binding.recyclerGames.layoutManager = LinearLayoutManager(this)

        // Кнопки переключения вкладок
        binding.btnAllGames.setOnClickListener {
            switchTab(0)
        }

        binding.btnMyLibrary.setOnClickListener {
            switchTab(1)
        }

        binding.btnAddGame.setOnClickListener {
            if (isAdmin) {
                addNewGame()
            } else {
                Toast.makeText(this, "Admin only feature", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnLogout.setOnClickListener {
            val intent = Intent(this, AuthActivity::class.java)
            startActivity(intent)
            finish()
        }

        // Добавить примерные игры если база пустая
        lifecycleScope.launch {
            val games = database.gameDao().getAllGames()
            if (games.isEmpty()) {
                addSampleGames()
                switchTab(currentTab)  // Перезагружаем текущую вкладку
            }
        }
    }

    // ФУНКЦИЯ ПЕРЕКЛЮЧЕНИЯ ВКЛАДОК
    private fun switchTab(tabIndex: Int) {
        currentTab = tabIndex

        when (tabIndex) {
            0 -> { // Все игры
                binding.btnAllGames.isEnabled = false
                binding.btnMyLibrary.isEnabled = true
                binding.recyclerGames.adapter = gameAdapter
                loadAllGames()
            }
            1 -> { // Моя библиотека
                binding.btnAllGames.isEnabled = true
                binding.btnMyLibrary.isEnabled = false
                binding.recyclerGames.adapter = myLibraryAdapter
                loadMyLibrary()
            }
        }
    }

    // ЗАГРУЗИТЬ ВСЕ ИГРЫ
    private fun loadAllGames() {
        lifecycleScope.launch {
            try {
                val games = database.gameDao().getAllGames()
                val updatedGames = games.map { game ->
                    val validImageName = getValidImageName(game.imageResId)
                    game.copy(imageResId = validImageName)
                }
                gameAdapter.updateGames(updatedGames)
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Error loading games", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ЗАГРУЗИТЬ БИБЛИОТЕКУ ПОЛЬЗОВАТЕЛЯ
    private fun loadMyLibrary() {
        lifecycleScope.launch {
            try {
                val userGames = database.userLibraryDao().getUserGames(userId)
                val updatedGames = userGames.map { game ->
                    val validImageName = getValidImageName(game.imageResId)
                    game.copy(imageResId = validImageName)
                }
                myLibraryAdapter.updateGames(updatedGames)

                if (updatedGames.isEmpty()) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Your library is empty", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Error loading library", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ПРОВЕРИТЬ И ДОБАВИТЬ В БИБЛИОТЕКУ
    private fun checkAndAddToLibrary(game: Game) {
        lifecycleScope.launch {
            try {
                val isAlreadyAdded = database.userLibraryDao().isGameInLibrary(userId, game.id)

                runOnUiThread {
                    if (isAlreadyAdded > 0) {
                        Toast.makeText(this@MainActivity, "'${game.title}' is already in your library", Toast.LENGTH_SHORT).show()
                    } else {
                        showAddToLibraryDialog(game)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Error checking library", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ДОБАВИТЬ ИГРУ В БИБЛИОТЕКУ (диалог)
    private fun showAddToLibraryDialog(game: Game) {
        AlertDialog.Builder(this)
            .setTitle("Add to Library")
            .setMessage("Add '${game.title}' to your library?")
            .setPositiveButton("Add") { dialog, _ ->
                lifecycleScope.launch {
                    try {
                        val userLibrary = UserLibrary(
                            userId = userId,
                            gameId = game.id
                        )
                        database.userLibraryDao().addToLibrary(userLibrary)

                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "Game added to your library!", Toast.LENGTH_SHORT).show()
                            // Если мы на вкладке "Моя библиотека", обновляем ее
                            if (currentTab == 1) {
                                loadMyLibrary()
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "Error adding to library", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // УДАЛИТЬ ИГРУ ИЗ БИБЛИОТЕКИ
    private fun showRemoveFromLibraryDialog(game: Game) {
        AlertDialog.Builder(this)
            .setTitle("Remove from Library")
            .setMessage("Remove '${game.title}' from your library?")
            .setPositiveButton("Remove") { dialog, _ ->
                lifecycleScope.launch {
                    try {
                        database.userLibraryDao().removeGameFromLibrary(userId, game.id)

                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "Game removed from your library", Toast.LENGTH_SHORT).show()
                            loadMyLibrary() // Обновляем список библиотеки
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "Error removing from library", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ФУНКЦИЯ ДЛЯ ПОКАЗА ДЕТАЛЕЙ ИГРЫ
    // ФУНКЦИЯ ДЛЯ ПОКАЗА ДЕТАЛЕЙ ИГРЫ
    // ФУНКЦИЯ ДЛЯ ПОКАЗА ДЕТАЛЕЙ ИГРЫ С ИЗОБРАЖЕНИЕМ
    private fun showGameDetails(game: Game) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_game_details, null)

        // Находим элементы
        val imageView = dialogView.findViewById<android.widget.ImageView>(R.id.imageGameDetails)
        val titleView = dialogView.findViewById<android.widget.TextView>(R.id.textGameTitle)
        val genreView = dialogView.findViewById<android.widget.TextView>(R.id.textGameGenre)
        val yearView = dialogView.findViewById<android.widget.TextView>(R.id.textGameYear)
        val ratingView = dialogView.findViewById<android.widget.TextView>(R.id.textGameRating)
        val priceView = dialogView.findViewById<android.widget.TextView>(R.id.textGamePrice)
        val descView = dialogView.findViewById<android.widget.TextView>(R.id.textGameDescription)
        // ДОБАВЛЯЕМ TextView для времени игры
        val playTimeView = dialogView.findViewById<android.widget.TextView>(R.id.textViewPlayTime)
        // ДОБАВЛЯЕМ кнопку для добавления времени
        val buttonAddTime = dialogView.findViewById<android.widget.Button>(R.id.buttonAddTime)

        // Устанавливаем данные
        titleView.text = game.title
        genreView.text = "Genre: ${game.genre}"
        yearView.text = "Year: ${game.year}"
        ratingView.text = "Rating: ${String.format("%.1f", game.rating)}/5"
        priceView.text = "Price: $${String.format("%.2f", game.price)}"
        descView.text = "Description: ${game.description}"

        // Показываем "Загрузка..." пока грузим время
        playTimeView.text = "Loading play time..."

        // Загружаем изображение
        loadImageToDialog(imageView, game.imageResId)

        // СОЗДАЕМ АЛЕРТ ДИАЛОГ
        val dialog = AlertDialog.Builder(this)
            .setTitle("Game Details")
            .setView(dialogView)
            .setPositiveButton("Close") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        // ЗАГРУЖАЕМ ВРЕМЯ ИГРЫ ИЗ БАЗЫ
        lifecycleScope.launch {
            try {
                // Получаем время игры пользователя
                val playTimeMinutes = database.userLibraryDao().getUserPlayTime(userId, game.id) ?: 0

                // Конвертируем минуты в часы и минуты
                val hours = playTimeMinutes / 60
                val minutes = playTimeMinutes % 60

                // Обновляем TextView на UI потоке
                runOnUiThread {
                    playTimeView.text = "Play time: $hours hours $minutes minutes"
                }

            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    playTimeView.text = "Play time: Not played yet"
                }
            }
        }

        // КНОПКА ДЛЯ ДОБАВЛЕНИЯ ВРЕМЕНИ (если пользователь не админ)
        if (!isAdmin) {
            buttonAddTime?.visibility = android.view.View.VISIBLE
            buttonAddTime?.setOnClickListener {
                addPlayTimeToGame(game, 60) // Добавляем 60 минут (1 час)
                dialog.dismiss()
                // Показываем диалог снова с обновлённым временем
                showGameDetails(game)
            }
        } else {
            buttonAddTime?.visibility = android.view.View.GONE
        }

        dialog.show()
    }
    private fun addPlayTimeToGame(game: Game, minutes: Int) {
        lifecycleScope.launch {
            try {
                // Проверяем, есть ли игра в библиотеке
                val isInLibrary = database.userLibraryDao().isGameInLibrary(userId, game.id)

                if (isInLibrary > 0) {
                    // Если есть - добавляем время
                    database.userLibraryDao().addPlayTime(userId, game.id, minutes)
                    Toast.makeText(this@MainActivity, "Added $minutes minutes to '${game.title}'", Toast.LENGTH_SHORT).show()
                } else {
                    // Если нет - сначала добавляем в библиотеку
                    val userLibrary = UserLibrary(
                        userId = userId,
                        gameId = game.id,
                        userPlayTime = minutes
                    )
                    database.userLibraryDao().addToLibrary(userLibrary)
                    Toast.makeText(this@MainActivity, "Added to library with $minutes minutes", Toast.LENGTH_SHORT).show()

                    // Если мы на вкладке "Моя библиотека", обновляем
                    if (currentTab == 1) {
                        loadMyLibrary()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@MainActivity, "Error adding play time", Toast.LENGTH_SHORT).show()
            }
        }
    }
    // ФУНКЦИЯ ДЛЯ ЗАГРУЗКИ ИЗОБРАЖЕНИЯ
    private fun loadImageToDialog(imageView: android.widget.ImageView, imageName: String) {
        try {
            // Убираем расширение .png
            val cleanImageName = imageName.replace(".png", "").replace(".jpg", "")

            // Получаем ID ресурса
            val resourceId = resources.getIdentifier(cleanImageName, "drawable", packageName)

            if (resourceId != 0) {
                imageView.setImageResource(resourceId)
            } else {
                // Используем изображение по умолчанию
                val defaultId = resources.getIdentifier("default_game", "drawable", packageName)
                if (defaultId != 0) {
                    imageView.setImageResource(defaultId)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ФУНКЦИЯ ДЛЯ МЕНЮ ОПЦИЙ АДМИНА
    private fun showGameOptions(game: Game) {
        val options = arrayOf("✏️ Edit", "🗑️ Delete", "❌ Cancel")

        AlertDialog.Builder(this)
            .setTitle("Choose action for '${game.title}'")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> editGame(game)      // Edit
                    1 -> showDeleteConfirmation(game)  // Delete
                    2 -> dialog.dismiss()    // Cancel
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ФУНКЦИЯ ДЛЯ ПРОВЕРКИ ИЗОБРАЖЕНИЙ
    private fun getValidImageName(imageName: String?): String {
        if (imageName.isNullOrEmpty()) {
            return "default_game.png"
        }
        return if (availableImages.contains(imageName)) {
            imageName
        } else {
            "default_game.png"
        }
    }

    private suspend fun addSampleGames() {
        val sampleGames = listOf(
            Game(
                title = "Cyberpunk 2077",
                description = "Open-world RPG in Night City",
                genre = "RPG",
                year = 2020,
                userId = userId,
                rating = 4.2,
                price = 59.99,
                imageResId = "cyberpunk.png"
            ),
            Game(
                title = "Elden Ring",
                description = "Action RPG by FromSoftware",
                genre = "Action RPG",
                year = 2022,
                userId = userId,
                rating = 4.8,
                price = 69.99,
                imageResId = "elden_ring.png"
            ),
            Game(
                title = "God of War",
                description = "Kratos in Norse mythology",
                genre = "Action Adventure",
                year = 2018,
                userId = userId,
                rating = 4.7,
                price = 49.99,
                imageResId = "god_of_war.png"
            ),
            Game(
                title = "Hollow Knight",
                description = "Metroidvania adventure",
                genre = "Metroidvania",
                year = 2017,
                userId = userId,
                rating = 4.6,
                price = 14.99,
                imageResId = "hollow_knight.png"
            ),
            Game(
                title = "The Witcher 3",
                description = "Geralt's monster hunting adventure",
                genre = "RPG",
                year = 2015,
                userId = userId,
                rating = 4.9,
                price = 39.99,
                imageResId = "witcher.png"
            )
        )

        sampleGames.forEach { game ->
            database.gameDao().insert(game)
        }
    }

    // ФУНКЦИЯ: Добавление новой игры
    private fun addNewGame() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_game, null)

        val imageEditText = dialogView.findViewById<android.widget.EditText>(R.id.editImageName)
        imageEditText.hint = "Format: name.png"

        AlertDialog.Builder(this)
            .setTitle("Add New Game")
            .setView(dialogView)
            .setPositiveButton("Add") { dialog, _ ->
                val title = dialogView.findViewById<android.widget.EditText>(R.id.editTitle).text.toString()
                val genre = dialogView.findViewById<android.widget.EditText>(R.id.editGenre).text.toString()
                val year = dialogView.findViewById<android.widget.EditText>(R.id.editYear).text.toString().toIntOrNull() ?: 2024
                val rating = dialogView.findViewById<android.widget.EditText>(R.id.editRating).text.toString().toDoubleOrNull() ?: 0.0
                val price = dialogView.findViewById<android.widget.EditText>(R.id.editPrice).text.toString().toDoubleOrNull() ?: 0.0
                var imageName = dialogView.findViewById<android.widget.EditText>(R.id.editImageName).text.toString()
                val description = dialogView.findViewById<android.widget.EditText>(R.id.editDescription).text.toString()

                if (title.isNotEmpty() && genre.isNotEmpty()) {
                    imageName = getValidImageName(imageName)

                    lifecycleScope.launch {
                        val newGame = Game(
                            title = title,
                            genre = genre,
                            year = year,
                            description = description,
                            userId = userId,
                            rating = rating,
                            price = price,
                            imageResId = imageName
                        )

                        database.gameDao().insert(newGame)

                        runOnUiThread {
                            Toast.makeText(this@MainActivity, "Game added successfully!", Toast.LENGTH_SHORT).show()
                            loadAllGames() // Обновляем список всех игр
                        }
                    }
                } else {
                    Toast.makeText(this, "Please fill title and genre", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    // ФУНКЦИЯ: Редактирование игры
    private fun editGame(game: Game) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_game, null)

        dialogView.findViewById<android.widget.EditText>(R.id.editTitle).setText(game.title)
        dialogView.findViewById<android.widget.EditText>(R.id.editGenre).setText(game.genre)
        dialogView.findViewById<android.widget.EditText>(R.id.editYear).setText(game.year.toString())
        dialogView.findViewById<android.widget.EditText>(R.id.editRating).setText(game.rating.toString())
        dialogView.findViewById<android.widget.EditText>(R.id.editPrice).setText(game.price.toString())

        val imageEditText = dialogView.findViewById<android.widget.EditText>(R.id.editImageName)
        imageEditText.setText(game.imageResId)
        imageEditText.hint = "Format: name.png"

        dialogView.findViewById<android.widget.EditText>(R.id.editDescription).setText(game.description)

        AlertDialog.Builder(this)
            .setTitle("Edit Game: ${game.title}")
            .setView(dialogView)
            .setPositiveButton("Save") { dialog, _ ->
                var imageName = dialogView.findViewById<android.widget.EditText>(R.id.editImageName).text.toString()
                imageName = getValidImageName(imageName)

                val updatedGame = game.copy(
                    title = dialogView.findViewById<android.widget.EditText>(R.id.editTitle).text.toString(),
                    genre = dialogView.findViewById<android.widget.EditText>(R.id.editGenre).text.toString(),
                    year = dialogView.findViewById<android.widget.EditText>(R.id.editYear).text.toString().toIntOrNull() ?: game.year,
                    rating = dialogView.findViewById<android.widget.EditText>(R.id.editRating).text.toString().toDoubleOrNull() ?: game.rating,
                    price = dialogView.findViewById<android.widget.EditText>(R.id.editPrice).text.toString().toDoubleOrNull() ?: game.price,
                    imageResId = imageName,
                    description = dialogView.findViewById<android.widget.EditText>(R.id.editDescription).text.toString()
                )

                lifecycleScope.launch {
                    database.gameDao().update(updatedGame)

                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Game updated!", Toast.LENGTH_SHORT).show()
                        // Обновляем текущую вкладку
                        when (currentTab) {
                            0 -> loadAllGames()
                            1 -> loadMyLibrary()
                        }
                    }
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .setNeutralButton("Delete") { dialog, _ ->
                showDeleteConfirmation(game)
                dialog.dismiss()
            }
            .show()
    }

    // ФУНКЦИЯ: Подтверждение удаления
    private fun showDeleteConfirmation(game: Game) {
        AlertDialog.Builder(this)
            .setTitle("Delete Game")
            .setMessage("Are you sure you want to delete '${game.title}'?")
            .setPositiveButton("Delete") { dialog, _ ->
                lifecycleScope.launch {
                    database.gameDao().delete(game)
                    // Удаляем также из библиотек всех пользователей
                    database.userLibraryDao().removeGameFromLibrary(game.id)

                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Game deleted", Toast.LENGTH_SHORT).show()
                        // Обновляем текущую вкладку
                        when (currentTab) {
                            0 -> loadAllGames()
                            1 -> loadMyLibrary()
                        }
                    }
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}