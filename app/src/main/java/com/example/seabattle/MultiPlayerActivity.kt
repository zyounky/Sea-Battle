package com.example.seabattle

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.seabattle.databinding.ActivityMultiPlayerBinding

class MultiPlayerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMultiPlayerBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMultiPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root) // root это корневой элемент (ConstraintLayout на котором все стоит)
    }
}