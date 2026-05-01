package com.example.seabattle

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.seabattle.databinding.ActivitySinglePlayerBinding

class SinglePlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySinglePlayerBinding

    private var selectedDifficulty = Difficulty.EASY
    private var selectedGameMode = GameMode.CLASSIC
    private var selectedFieldSize = FieldSize.EIGHT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivitySinglePlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.apply {
            val classic = ivClassic
            val vsAi = ivVsAi
            val training = ivTraining

            val easy = ivEasy
            val medium = ivMedium
            val hard = ivHard

            val eightEight = ivEightxeight
            val tenTen = ivTenxten

            val back = ivBackSingeplayer
            val startGame = ivSingleplayerStartgame

            setupSingleSelection(easy, medium, hard) { selectedView ->
                when (selectedView) {
                    easy -> selectedDifficulty = Difficulty.EASY
                    medium -> selectedDifficulty = Difficulty.MEDIUM
                    hard -> selectedDifficulty = Difficulty.HARD
                }
            }

            setupSingleSelection(classic, vsAi, training) { selectedView ->
                when (selectedView) {
                    classic -> selectedGameMode = GameMode.CLASSIC
                    vsAi -> selectedGameMode = GameMode.VS_AI
                    training -> selectedGameMode = GameMode.TRAINING
                }
            }

            setupSingleSelection(eightEight, tenTen) { selectedView ->
                when (selectedView) {
                    eightEight -> selectedFieldSize = FieldSize.EIGHT
                    tenTen -> selectedFieldSize = FieldSize.TEN
                }
            }

            back.setOnClickListener {
                finish()
            }

            startGame.setOnClickListener {
                val settings = GameSettings(
                    difficulty = selectedDifficulty,
                    gameMode = selectedGameMode,
                    fieldSize = selectedFieldSize
                )

                val intent = Intent(
                    this@SinglePlayerActivity,
                    StartGameActivity::class.java
                )
                intent.putExtra("settings", settings)
                startActivity(intent)
            }
        }
    }

    private fun setupSingleSelection(
        vararg views: View,
        onSelected: (View) -> Unit
    ) {
        views.forEach { selected ->
            selected.setOnClickListener {
                views.forEach { view ->
                    view.alpha = if (view == selected) 1f else 0.5f
                }
                onSelected(selected)
            }
        }
    }
}