package com.example.seabattle

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.GridLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.seabattle.databinding.ActivityStartGameBinding

class StartGameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStartGameBinding

    private lateinit var cells: Array<Array<View>>
    private lateinit var board: Array<Array<CellState>>

    // сюда сохраняю настройки, которые пришли с прошлого экрана
    private var currentSettings: GameSettings? = null

    private var boardSize: Int = 10
    private var selectedShipLength: Int? = 4
    private var currentOrientation: ShipOrientation = ShipOrientation.HORIZONTAL
    private var noMorePlacements = false

    private val shipsToPlace = mutableMapOf(
        4 to 1,
        3 to 2,
        2 to 3,
        1 to 4
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityStartGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val settings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("settings", GameSettings::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("settings")
        }

        currentSettings = settings

        settings?.let { gameSettings ->

            when (gameSettings.gameMode) {
                GameMode.CLASSIC -> binding.ivMode.setImageResource(R.drawable.classic_mode)
                GameMode.VS_AI -> binding.ivMode.setImageResource(R.drawable.vsai_mode)
                GameMode.TRAINING -> binding.ivMode.setImageResource(R.drawable.training_mode)
            }

            when (gameSettings.difficulty) {
                Difficulty.EASY -> binding.ivDifficulty.setImageResource(R.drawable.easy_difficulty)
                Difficulty.MEDIUM -> binding.ivDifficulty.setImageResource(R.drawable.medium_difficulty)
                Difficulty.HARD -> binding.ivDifficulty.setImageResource(R.drawable.hard_difficulty)
            }

            when (gameSettings.fieldSize.size) {
                10 -> binding.ivFieldSize.setImageResource(R.drawable.tenxten)
                8 -> binding.ivFieldSize.setImageResource(R.drawable.eightxeight)
            }

            boardSize = gameSettings.fieldSize.size
            setupBoard(boardSize)
            setupControls()

        } ?: run {
            Toast.makeText(this, "Settings were not received", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setupBoard(size: Int) {
        board = Array(size) { Array(size) { CellState.EMPTY } }

        cells = Array(size) { row ->
            Array(size) { col ->
                createCell(row, col)
            }
        }

        binding.gridBoard.removeAllViews()
        binding.gridBoard.rowCount = size
        binding.gridBoard.columnCount = size

        val cellSize = if (size == 8) 34.dp else 27.dp

        for (row in 0 until size) {
            for (col in 0 until size) {
                val cell = cells[row][col]

                val params = GridLayout.LayoutParams().apply {
                    width = cellSize
                    height = cellSize
                    setMargins(1.dp, 1.dp, 1.dp, 1.dp)
                    rowSpec = GridLayout.spec(row)
                    columnSpec = GridLayout.spec(col)
                }

                binding.gridBoard.addView(cell, params)
            }
        }
    }

    private fun createCell(row: Int, col: Int): View {
        return View(this).apply {
            setBackgroundResource(R.drawable.bg_cell_empty)

            setOnClickListener {
                placeShip(row, col)
            }
        }
    }

    private fun setupControls() {
        updateSelectedShipText()

        binding.btnRotate.setOnClickListener {
            if (selectedShipLength == null || noMorePlacements) {
                Toast.makeText(this, "Reset the board first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            currentOrientation =
                if (currentOrientation == ShipOrientation.HORIZONTAL) {
                    ShipOrientation.VERTICAL
                } else {
                    ShipOrientation.HORIZONTAL
                }

            Toast.makeText(
                this,
                if (currentOrientation == ShipOrientation.HORIZONTAL) "Horizontal" else "Vertical",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.btnReset.setOnClickListener {
            resetBoard()
        }

        binding.btnStartBattle.setOnClickListener {
            if (!allShipsPlaced()) {
                Toast.makeText(this, "Place all ships first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val settingsToSend = currentSettings
            if (settingsToSend == null) {
                Toast.makeText(this, "Settings are missing", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val intent = Intent(this, PlayGameActivity::class.java)
            intent.putExtra("settings", settingsToSend)
            startActivity(intent)
        }
    }

    private fun placeShip(startRow: Int, startCol: Int) {
        if (noMorePlacements) {
            Toast.makeText(this, "No available positions left. Reset the board.", Toast.LENGTH_SHORT).show()
            return
        }

        val currentLength = selectedShipLength ?: return
        val left = shipsToPlace[currentLength] ?: 0

        if (left <= 0) return

        if (!canPlaceShip(startRow, startCol, currentLength, currentOrientation)) {
            Toast.makeText(this, "You can't place a ship here", Toast.LENGTH_SHORT).show()
            return
        }

        val shipCells = mutableListOf<Pair<Int, Int>>()

        for (i in 0 until currentLength) {
            val row = if (currentOrientation == ShipOrientation.VERTICAL) startRow + i else startRow
            val col = if (currentOrientation == ShipOrientation.HORIZONTAL) startCol + i else startCol

            board[row][col] = CellState.SHIP
            shipCells.add(row to col)
        }

        blockAroundShip(shipCells)
        refreshBoardUI()

        shipsToPlace[currentLength] = left - 1

        selectNextShip()
        updateSelectedShipText()

        if (allShipsPlaced()) {
            updateSelectedShipText()
            return
        }

        val nextLength = selectedShipLength
        if (nextLength != null && !hasAvailablePlacement(nextLength)) {
            noMorePlacements = true
            binding.tvSelectedShip.text = "NO VALID POSITIONS\nRESET THE BOARD"
            binding.btnRotate.isEnabled = false
            binding.btnRotate.alpha = 0.5f

            Toast.makeText(
                this,
                "No more valid positions for the remaining ships",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun canPlaceShip(
        startRow: Int,
        startCol: Int,
        length: Int,
        orientation: ShipOrientation
    ): Boolean {
        val shipCells = mutableListOf<Pair<Int, Int>>()

        for (i in 0 until length) {
            val row = if (orientation == ShipOrientation.VERTICAL) startRow + i else startRow
            val col = if (orientation == ShipOrientation.HORIZONTAL) startCol + i else startCol

            if (row !in 0 until boardSize || col !in 0 until boardSize) {
                return false
            }

            if (board[row][col] != CellState.EMPTY) {
                return false
            }

            shipCells.add(row to col)
        }

        for ((row, col) in shipCells) {
            for (r in row - 1..row + 1) {
                for (c in col - 1..col + 1) {
                    if (r in 0 until boardSize && c in 0 until boardSize) {
                        if (board[r][c] == CellState.SHIP) {
                            return false
                        }
                    }
                }
            }
        }

        return true
    }

    private fun blockAroundShip(shipCells: List<Pair<Int, Int>>) {
        for ((row, col) in shipCells) {
            for (r in row - 1..row + 1) {
                for (c in col - 1..col + 1) {
                    if (r in 0 until boardSize && c in 0 until boardSize) {
                        if (board[r][c] == CellState.EMPTY) {
                            board[r][c] = CellState.BLOCKED
                        }
                    }
                }
            }
        }
    }

    private fun refreshBoardUI() {
        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                updateCellUI(row, col)
            }
        }
    }

    private fun hasAvailablePlacement(length: Int): Boolean {
        for (row in 0 until boardSize) {
            for (col in 0 until boardSize) {
                if (canPlaceShip(row, col, length, ShipOrientation.HORIZONTAL)) {
                    return true
                }
                if (canPlaceShip(row, col, length, ShipOrientation.VERTICAL)) {
                    return true
                }
            }
        }
        return false
    }

    private fun selectNextShip() {
        selectedShipLength = when {
            (shipsToPlace[4] ?: 0) > 0 -> 4
            (shipsToPlace[3] ?: 0) > 0 -> 3
            (shipsToPlace[2] ?: 0) > 0 -> 2
            (shipsToPlace[1] ?: 0) > 0 -> 1
            else -> null
        }
    }

    private fun allShipsPlaced(): Boolean {
        return shipsToPlace.values.all { it == 0 }
    }

    private fun resetBoard() {
        noMorePlacements = false
        selectedShipLength = 4
        currentOrientation = ShipOrientation.HORIZONTAL

        shipsToPlace.clear()
        shipsToPlace.putAll(
            mapOf(
                4 to 1,
                3 to 2,
                2 to 3,
                1 to 4
            )
        )

        setupBoard(boardSize)
        updateSelectedShipText()

        binding.btnRotate.isEnabled = true
        binding.btnRotate.alpha = 1f
    }

    private fun updateSelectedShipText() {
        if (noMorePlacements) {
            binding.tvSelectedShip.text = "NO VALID POSITIONS\nRESET THE BOARD"
            return
        }

        val currentLength = selectedShipLength

        if (currentLength == null) {
            binding.tvSelectedShip.text = "ALL SHIPS PLACED"
            binding.btnRotate.isEnabled = false
            binding.btnRotate.alpha = 0.5f
            return
        }

        binding.btnRotate.isEnabled = true
        binding.btnRotate.alpha = 1f

        binding.tvSelectedShip.text =
            "SHIP SIZE • $currentLength\nREMAINING • ${shipsToPlace[currentLength] ?: 0}"
    }

    private fun updateCellUI(row: Int, col: Int) {
        when (board[row][col]) {
            CellState.EMPTY -> cells[row][col].setBackgroundResource(R.drawable.bg_cell_empty)
            CellState.SHIP -> cells[row][col].setBackgroundResource(R.drawable.bg_cell_ship)
            CellState.BLOCKED -> cells[row][col].setBackgroundResource(R.drawable.bg_cell_empty)
        }
    }

    private val Int.dp: Int
        get() = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            this.toFloat(),
            resources.displayMetrics
        ).toInt()
}

enum class CellState {
    EMPTY,
    SHIP,
    BLOCKED
}

enum class ShipOrientation {
    HORIZONTAL,
    VERTICAL
}