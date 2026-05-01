package com.example.seabattle

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.seabattle.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    // объявляется главный экран приложения. AppCompatActivity — базовый класс Android Activity.
    override fun onCreate(savedInstanceState: Bundle?) {  // — метод, который вызывается, когда экран создается.
        super.onCreate(savedInstanceState) // вызов родительской логики. Обязательная строка.
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        enableEdgeToEdge() // включает режим, при котором интерфейс может рисоваться “под” системными панелями: статус-баром и нижней навигацией.
//        setContentView(R.layout.activity_main) // подключает XML-разметку экрана activity_main.xml.
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets -> // Это обработчик системных отступов. ->>
//            val systemBars =
//                insets.getInsets(WindowInsetsCompat.Type.systemBars()) // получаем размеры отступов от системных панелей: слева, сверху, справа, снизу.
//            v.setPadding(
//                systemBars.left,
//                systemBars.top,
//                systemBars.right,
//                systemBars.bottom
//            ) // применяем эти отступы к корневому View.
//            insets // — возвращаем объект inset'ов обратно.
//        }
        // ->>> Он нужен, чтобы контент не залезал под статус-бар и нижнюю системную панель.
        //(кусок) “Возьми главный контейнер R.id.main и добавь ему padding, равный размеру системных панелей, чтобы UI выглядел правильно на современных Android-экранах.”
        val singleplayer = binding.ivSingleplayer
        val multiplayer = binding.ivMultiplayer
        singleplayer.setOnClickListener {
            val intent = Intent(this, SinglePlayerActivity::class.java)
            startActivity(intent)
        }
        multiplayer.setOnClickListener {
            val intent = Intent(this, MultiPlayerActivity::class.java)
            startActivity(intent)
        }

    }
    private fun openScreen(activityClass: Class<out Activity>) { // не любой вообще класс, а класс, который наследуется от Activity
        // То есть Class<*> — более общее, а Class<out Activity> — более точное.

    }

}
