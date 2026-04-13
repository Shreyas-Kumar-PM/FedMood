package com.example.fedmood.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fedmood.R
import com.example.fedmood.data.AppDatabase
import com.example.fedmood.data.User
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register) // Create a layout similar to Login

        val db = AppDatabase.getDatabase(this)

        findViewById<MaterialButton>(R.id.btnRegister).setOnClickListener {
            val user = findViewById<TextInputEditText>(R.id.etRegUsername).text.toString()
            val pass = findViewById<TextInputEditText>(R.id.etRegPassword).text.toString()

            if (user.isNotEmpty() && pass.isNotEmpty()) {
                lifecycleScope.launch {
                    db.userDao().register(User(username = user, password = pass))
                    Toast.makeText(this@RegisterActivity, "Account Created!", Toast.LENGTH_SHORT).show()
                    finish() // Goes back to Login screen
                }
            }
        }
    }
}