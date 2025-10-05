package com.example.pjv4

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button
import android.widget.ImageButton

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<ImageButton>(R.id.btnSearchLine).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }
        findViewById<ImageButton>(R.id.btnSearch).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }
//        findViewById<ImageButton>(R.id.btnAccount).setOnClickListener {
//            startActivity(Intent(this, AccountActivity::class.java))
//        }
        findViewById<ImageButton>(R.id.btnAccount).setOnClickListener {
            startActivity(Intent(this, CategoryActivity::class.java))
        }
    }
}