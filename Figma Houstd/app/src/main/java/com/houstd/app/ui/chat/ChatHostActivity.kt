package com.houstd.app.ui.chat

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.houstd.app.R

class ChatHostActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_host)

        if (savedInstanceState == null) {
            val fragment = ChatFragment().apply {
                arguments = intent.extras
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit()
        }
    }
}
