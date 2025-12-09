package com.example.gamelibrary.model

data class GameModel(
    val id: Int,
    val title: String,
    val description: String,
    val genre: String,
    val rating: Float,
    val price: Double,
    val imageResId: String
)