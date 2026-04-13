package com.example.fedmood.activities

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.SessionManager
import com.example.fedmood.data.AppDatabase
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val session = SessionManager(this)
        if (session.getUserId() != -1) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
        }

        setContentView(R.layout.activity_login)
        val db = AppDatabase.getDatabase(this)

        findViewById<MaterialButton>(R.id.btnLogin).setOnClickListener {
            val user = findViewById<TextInputEditText>(R.id.etUsername).text.toString()
            val pass = findViewById<TextInputEditText>(R.id.etPassword).text.toString()

            lifecycleScope.launch {
                val account = db.userDao().login(user, pass)
                if (account != null) {
                    session.saveUserId(account.id)
                    startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this@LoginActivity, "Invalid login", Toast.LENGTH_SHORT).show()
                }
            }
        }

        findViewById<TextView>(R.id.btnGoToRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}