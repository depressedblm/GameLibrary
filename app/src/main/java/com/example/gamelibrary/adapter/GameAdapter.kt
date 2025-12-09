package com.example.gamelibrary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.gamelibrary.R
import com.example.gamelibrary.database.entities.Game

class GameAdapter(
    private var games: List<Game> = emptyList(),
    private val onItemClick: (Game) -> Unit = {},
    private val onItemLongClick: (Game) -> Unit = {}  // Изменено на Unit вместо Boolean
) : RecyclerView.Adapter<GameAdapter.GameViewHolder>() {

    class GameViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageGame: ImageView = itemView.findViewById(R.id.imageGame)
        val textTitle: TextView = itemView.findViewById(R.id.textTitle)
        val textGenre: TextView = itemView.findViewById(R.id.textGenre)
        val textRating: TextView = itemView.findViewById(R.id.textRating)
        val textPrice: TextView = itemView.findViewById(R.id.textPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GameViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_game, parent, false)
        return GameViewHolder(view)
    }

    override fun onBindViewHolder(holder: GameViewHolder, position: Int) {
        val game = games[position]

        holder.textTitle.text = game.title
        holder.textGenre.text = game.genre
        holder.textRating.text = "⭐ ${game.rating}"
        holder.textPrice.text = "$${game.price}"

        // Загрузка изображения с проверкой и fallback на default_game.png
        loadGameImage(holder.imageGame, game.imageResId)

        // Обычный клик
        holder.itemView.setOnClickListener {
            onItemClick(game)
        }

        // Долгий клик (для админа - редактирование)
        holder.itemView.setOnLongClickListener {
            onItemLongClick(game)
            true  // Возвращаем true, чтобы показать, что событие обработано
        }
    }

    override fun getItemCount(): Int = games.size

    fun updateGames(newGames: List<Game>) {
        games = newGames
        notifyDataSetChanged()
    }

    // ФУНКЦИЯ ДЛЯ ЗАГРУЗКИ ИЗОБРАЖЕНИЯ С ПРОВЕРКОЙ
    private fun loadGameImage(imageView: ImageView, imageName: String) {
        try {
            // Сначала пытаемся загрузить указанное изображение
            val resourceId = getImageResourceId(imageView, imageName)

            if (resourceId != 0) {
                // Если изображение найдено, загружаем его
                imageView.setImageResource(resourceId)
            } else {
                // Если изображение не найдено, загружаем изображение по умолчанию
                loadDefaultImage(imageView)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // В случае ошибки загружаем изображение по умолчанию
            loadDefaultImage(imageView)
        }
    }

    // ФУНКЦИЯ ДЛЯ ПОЛУЧЕНИЯ ID РЕСУРСА ПО ИМЕНИ ФАЙЛА
    private fun getImageResourceId(imageView: ImageView, imageName: String): Int {
        val context = imageView.context

        // Убираем расширение .png из имени файла (если есть)
        val cleanImageName = imageName.replace(".png", "").replace(".jpg", "")

        // Получаем ID ресурса по имени
        return context.resources.getIdentifier(
            cleanImageName,
            "drawable",
            context.packageName
        )
    }

    // ФУНКЦИЯ ДЛЯ ЗАГРУЗКИ ИЗОБРАЖЕНИЯ ПО УМОЛЧАНИЮ
    private fun loadDefaultImage(imageView: ImageView) {
        try {
            val context = imageView.context
            val defaultResourceId = context.resources.getIdentifier(
                "default_game",  // Имя файла БЕЗ расширения .png
                "drawable",
                context.packageName
            )

            if (defaultResourceId != 0) {
                imageView.setImageResource(defaultResourceId)
            } else {
                // Если default_game.png тоже не найден, используем системную иконку
                imageView.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            imageView.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }
}