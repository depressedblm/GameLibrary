package com.example.gamelibrary.auth

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.example.gamelibrary.database.AppDatabase
import com.example.gamelibrary.database.entities.User
import com.example.gamelibrary.databinding.ActivityAuthBinding
import com.example.gamelibrary.main.MainActivity
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAuthBinding
    private lateinit var database: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = AppDatabase.getDatabase(this)

        binding.btnLogin.setOnClickListener { login() }
        binding.btnRegister.setOnClickListener { register() }

        // Создаем админа при первом запуске
        lifecycleScope.launch {
            createAdminIfNeeded()
        }
    }

    private suspend fun createAdminIfNeeded() {
        val admin = database.userDao().getUserByUsername("admin")
        if (admin == null) {
            database.userDao().insert(
                User(
                    username = "admin",
                    password = "admin123",
                    isAdmin = true
                )
            )
        }
    }

    private fun login() {
        val username = binding.editUsername.text.toString().trim()
        val password = binding.editPassword.text.toString().trim()

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                println("DEBUG: Trying to login user: $username")
                val user = database.userDao().getUser(username, password)
                println("DEBUG: User found: $user")

                if (user != null) {
                    runOnUiThread {
                        val intent = Intent(this@AuthActivity, MainActivity::class.java)
                        intent.putExtra("USER_ID", user.id)
                        intent.putExtra("IS_ADMIN", user.isAdmin)
                        println("DEBUG: Starting MainActivity with userId: ${user.id}")
                        startActivity(intent)
                        finish()
                    }
                } else {
                    runOnUiThread {
                        Toast.makeText(this@AuthActivity, "Invalid credentials", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Login error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun register() {
        val username = binding.editUsername.text.toString().trim()
        val password = binding.editPassword.text.toString().trim()

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val existingUser = database.userDao().getUserByUsername(username)
            if (existingUser != null) {
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "User already exists", Toast.LENGTH_SHORT).show()
                }
            } else {
                val userId = database.userDao().insert(
                    User(
                        username = username,
                        password = password,
                        isAdmin = false
                    )
                )
                runOnUiThread {
                    Toast.makeText(this@AuthActivity, "Registration successful. ID: $userId", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}