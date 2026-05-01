package com.example.seabattle

import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.View
import android.widget.GridLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.seabattle.databinding.ActivityPlayGameBinding
import java.util.ArrayDeque
import kotlin.random.Random

class PlayGameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayGameBinding

    // базовые настройки боя
    private var boardSize = 8
    private var isPlayerTurn = true
    private var gameFinished = false

    // сюда сохраняю сложность и режим
    private var currentDifficulty: Difficulty = Difficulty.EASY
    private var currentMode: GameMode = GameMode.VS_AI

    // логические поля игрока и бота
    private lateinit var playerBoard: Array<Array<BattleCellState>>
    private lateinit var botBoard: Array<Array<BattleCellState>>

    // view клетки для отрисовки
    private lateinit var playerCells: Array<Array<View>>
    private lateinit var botCells: Array<Array<View>>

    // стандартный набор кораблей
    private val fleet = listOf(4, 3, 3, 2, 2, 2, 1, 1, 1, 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityPlayGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val settings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("settings", GameSettings::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("settings")
        }

        boardSize = settings?.fieldSize?.size ?: 8
        currentDifficulty = settings?.difficulty ?: Difficulty.EASY
        currentMode = settings?.gameMode ?: GameMode.VS_AI

        binding.tvModeInfo.text = "MODE\n${currentMode.name.replace("_", " ")}"
        binding.tvDifficultyInfo.text = "DIFFICULTY\n${currentDifficulty.name}"
        binding.tvTurnInfo.text = "TURN\nPLAYER"

        binding.btnNewGame.setOnClickListener {
            startNewGame()
        }

        binding.btnExit.setOnClickListener {
            finish()
        }

        startNewGame()
    }

    private fun startNewGame() {
        gameFinished = false
        isPlayerTurn = true

        // сначала оба поля пустые
        playerBoard = Array(boardSize) { Array(boardSize) { BattleCellState.WATER } }
        botBoard = Array(boardSize) { Array(boardSize) { BattleCellState.WATER } }

        // случайная расстановка
        placeFleetRandomly(playerBoard)
        placeFleetRandomly(botBoard)

        createBoardViews()
        renderBoards()

        binding.tvTurnInfo.text = "TURN\nPLAYER"
        binding.tvBattleStatus.text = "Tap the enemy board to make a shot"
    }

    private fun createBoardViews() {
        binding.gridEnemyBoard.removeAllViews()
        binding.gridPlayerBoard.removeAllViews()

        binding.gridEnemyBoard.rowCount = boardSize
        binding.gridEnemyBoard.columnCount = boardSize

        binding.gridPlayerBoard.rowCount = boardSize
        binding.gridPlayerBoard.columnCount = boardSize

        val cellSize = if (boardSize == 8) 34.dp else 27.dp

        botCells = Array(boardSize) { row ->
            Array(boardSize) { col ->
                createEnemyCell(row, col, cellSize)
            }
        }

        playerCells = Array(boardSize) { row ->
            Array(boardSize) { col ->
                createPlayerCell(row, col, cellSize)
            }
        }

        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                val enemyParams = GridLayout.LayoutParams().apply {
                    width = cellSize
                    height = cellSize
                    rowSpec = GridLayout.spec(row)
                    columnSpec = GridLayout.spec(col)
                    setMargins(1.dp, 1.dp, 1.dp, 1.dp)
                }

                val playerParams = GridLayout.LayoutParams().apply {
                    width = cellSize
                    height = cellSize
                    rowSpec = GridLayout.spec(row)
                    columnSpec = GridLayout.spec(col)
                    setMargins(1.dp, 1.dp, 1.dp, 1.dp)
                }

                binding.gridEnemyBoard.addView(botCells[row][col], enemyParams)
                binding.gridPlayerBoard.addView(playerCells[row][col], playerParams)
            }
        }
    }

    private fun createEnemyCell(row: Int, col: Int, cellSize: Int): View {
        return View(this).apply {
            layoutParams = GridLayout.LayoutParams().apply {
                width = cellSize
                height = cellSize
            }

            setBackgroundResource(R.drawable.bg_cell_empty)

            setOnClickListener {
                if (gameFinished) return@setOnClickListener
                if (!isPlayerTurn) return@setOnClickListener

                val state = botBoard[row][col]

                // второй раз в ту же клетку не стреляем
                if (state == BattleCellState.HIT || state == BattleCellState.MISS) {
                    return@setOnClickListener
                }

                if (state == BattleCellState.SHIP) {
                    botBoard[row][col] = BattleCellState.HIT

                    // если корабль добит - закрашиваю клетки вокруг
                    if (isShipSunk(botBoard, row, col)) {
                        markAroundSunkShip(botBoard, row, col)
                        binding.tvBattleStatus.text = "Ship destroyed!"
                    } else {
                        binding.tvBattleStatus.text = "Hit! Nice shot."
                    }
                } else {
                    botBoard[row][col] = BattleCellState.MISS
                    binding.tvBattleStatus.text = "Miss. Bot is thinking..."
                }

                renderBoards()

                if (!hasShipsLeft(botBoard)) {
                    gameFinished = true
                    binding.tvTurnInfo.text = "TURN\nFINISHED"
                    binding.tvBattleStatus.text = "You win!"
                    Toast.makeText(this@PlayGameActivity, "You win!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                isPlayerTurn = false
                binding.tvTurnInfo.text = "TURN\nBOT"

                Handler(Looper.getMainLooper()).postDelayed({
                    botMove()
                }, 700)
            }
        }
    }

    private fun createPlayerCell(row: Int, col: Int, cellSize: Int): View {
        return View(this).apply {
            layoutParams = GridLayout.LayoutParams().apply {
                width = cellSize
                height = cellSize
            }
            setBackgroundResource(R.drawable.bg_cell_empty)
        }
    }

    private fun botMove() {
        if (gameFinished) return

        val shot = chooseBotShot() ?: return
        val row = shot.first
        val col = shot.second

        if (playerBoard[row][col] == BattleCellState.SHIP) {
            playerBoard[row][col] = BattleCellState.HIT

            // если бот добил корабль, тоже отмечаю клетки вокруг
            if (isShipSunk(playerBoard, row, col)) {
                markAroundSunkShip(playerBoard, row, col)
                binding.tvBattleStatus.text = "Bot destroyed your ship!"
            } else {
                binding.tvBattleStatus.text = "Bot hit your ship!"
            }
        } else {
            playerBoard[row][col] = BattleCellState.MISS
            binding.tvBattleStatus.text = "Bot missed. Your turn."
        }

        renderBoards()

        if (!hasShipsLeft(playerBoard)) {
            gameFinished = true
            binding.tvTurnInfo.text = "TURN\nFINISHED"
            binding.tvBattleStatus.text = "Bot wins!"
            Toast.makeText(this, "Bot wins!", Toast.LENGTH_SHORT).show()
            return
        }

        isPlayerTurn = true
        binding.tvTurnInfo.text = "TURN\nPLAYER"
    }

    private fun chooseBotShot(): Pair<Int, Int>? {

        // клетки, по которым еще не стреляли
        val availableShots = mutableListOf<Pair<Int, Int>>()

        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                val state = playerBoard[row][col]
                if (state != BattleCellState.HIT && state != BattleCellState.MISS) {
                    availableShots.add(row to col)
                }
            }
        }

        if (availableShots.isEmpty()) return null

        return when (currentDifficulty) {

            Difficulty.EASY -> {
                availableShots.random()
            }

            Difficulty.MEDIUM -> {
                availableShots.random()
            }

            Difficulty.HARD -> {
                // hard сразу ищет живую клетку корабля игрока
                for (row in 0 until boardSize) {
                    for (col in 0 until boardSize) {
                        if (playerBoard[row][col] == BattleCellState.SHIP) {
                            return row to col
                        }
                    }
                }

                availableShots.random()
            }
        }
    }

    private fun renderBoards() {
        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                renderEnemyCell(botCells[row][col], botBoard[row][col])
                renderPlayerCell(playerCells[row][col], playerBoard[row][col])
            }
        }
    }

    private fun renderEnemyCell(view: View, state: BattleCellState) {
        when (state) {
            BattleCellState.WATER -> view.setBackgroundResource(R.drawable.bg_cell_empty)
            BattleCellState.SHIP -> view.setBackgroundResource(R.drawable.bg_cell_empty) // корабли бота скрываю
            BattleCellState.HIT -> view.setBackgroundResource(R.drawable.bg_cell_hit)
            BattleCellState.MISS -> view.setBackgroundResource(R.drawable.bg_cell_miss)
        }
    }

    private fun renderPlayerCell(view: View, state: BattleCellState) {
        when (state) {
            BattleCellState.WATER -> view.setBackgroundResource(R.drawable.bg_cell_empty)
            BattleCellState.SHIP -> view.setBackgroundResource(R.drawable.bg_cell_ship)
            BattleCellState.HIT -> view.setBackgroundResource(R.drawable.bg_cell_hit)
            BattleCellState.MISS -> view.setBackgroundResource(R.drawable.bg_cell_miss)
        }
    }

    private fun hasShipsLeft(board: Array<Array<BattleCellState>>): Boolean {
        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                if (board[row][col] == BattleCellState.SHIP) {
                    return true
                }
            }
        }
        return false
    }

    private fun placeFleetRandomly(board: Array<Array<BattleCellState>>) {
        for (shipLength in fleet) {
            var placed = false
            var attempts = 0

            while (!placed && attempts < 5000) {
                attempts++

                val isHorizontal = Random.nextBoolean()
                val row = Random.nextInt(boardSize)
                val col = Random.nextInt(boardSize)

                if (canPlaceShip(board, row, col, shipLength, isHorizontal)) {
                    for (i in 0 until shipLength) {
                        val r = if (isHorizontal) row else row + i
                        val c = if (isHorizontal) col + i else col
                        board[r][c] = BattleCellState.SHIP
                    }
                    placed = true
                }
            }
        }
    }

    private fun canPlaceShip(
        board: Array<Array<BattleCellState>>,
        startRow: Int,
        startCol: Int,
        shipLength: Int,
        isHorizontal: Boolean
    ): Boolean {
        for (i in 0 until shipLength) {
            val row = if (isHorizontal) startRow else startRow + i
            val col = if (isHorizontal) startCol + i else startCol

            if (row !in 0 until boardSize || col !in 0 until boardSize) {
                return false
            }

            if (board[row][col] != BattleCellState.WATER) {
                return false
            }

            // проверка соседей, чтобы корабли не касались
            for (r in row - 1..row + 1) {
                for (c in col - 1..col + 1) {
                    if (r in 0 until boardSize && c in 0 until boardSize) {
                        if (board[r][c] == BattleCellState.SHIP) {
                            return false
                        }
                    }
                }
            }
        }

        return true
    }

    // проверяю, убит ли корабль целиком
    private fun isShipSunk(
        board: Array<Array<BattleCellState>>,
        row: Int,
        col: Int
    ): Boolean {
        val shipCells = collectShipCells(board, row, col)

        for ((r, c) in shipCells) {
            if (board[r][c] == BattleCellState.SHIP) {
                return false
            }
        }

        return true
    }

    // после убийства корабля помечаю всё вокруг как MISS
    private fun markAroundSunkShip(
        board: Array<Array<BattleCellState>>,
        row: Int,
        col: Int
    ) {
        val shipCells = collectShipCells(board, row, col)

        for ((r, c) in shipCells) {
            for (nr in r - 1..r + 1) {
                for (nc in c - 1..c + 1) {
                    if (nr in 0 until boardSize && nc in 0 until boardSize) {
                        if (board[nr][nc] == BattleCellState.WATER) {
                            board[nr][nc] = BattleCellState.MISS
                        }
                    }
                }
            }
        }
    }

    // собираю все клетки конкретного корабля через соседей
    private fun collectShipCells(
        board: Array<Array<BattleCellState>>,
        startRow: Int,
        startCol: Int
    ): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        val visited = Array(boardSize) { BooleanArray(boardSize) }
        val queue = ArrayDeque<Pair<Int, Int>>()

        queue.add(startRow to startCol)

        while (queue.isNotEmpty()) {
            val (row, col) = queue.removeFirst()

            if (row !in 0 until boardSize || col !in 0 until boardSize) continue
            if (visited[row][col]) continue

            val state = board[row][col]

            if (state != BattleCellState.HIT && state != BattleCellState.SHIP) continue

            visited[row][col] = true
            result.add(row to col)

            queue.add(row - 1 to col)
            queue.add(row + 1 to col)
            queue.add(row to col - 1)
            queue.add(row to col + 1)
        }

        return result
    }

    private val Int.dp: Int
        get() = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            this.toFloat(),
            resources.displayMetrics
        ).toInt()
}

enum class BattleCellState {
    WATER,
    SHIP,
    HIT,
    MISS
}