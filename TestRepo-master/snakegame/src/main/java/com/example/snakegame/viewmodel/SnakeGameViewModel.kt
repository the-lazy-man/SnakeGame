package com.example.snakegame.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.snakegame.model.*
import com.example.snakegame.utils.GameConstants
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

class SnakeGameViewModel : ViewModel() {

    private var gameJob: Job? = null
    private var speedMs by mutableStateOf(GameConstants.DEFAULT_SPEED_MS)

    var gameState by mutableStateOf(GameState.createInitial(GameConstants.DEFAULT_GRID_SIZE))
        private set

    var showSettings by mutableStateOf(false)
        private set

    init {
        startGameLoop()
    }

    private fun startGameLoop() {
        gameJob?.cancel()
        gameJob = viewModelScope.launch {
            while (true) {
                delay(speedMs)
                if (gameState.isGameRunning && !gameState.isPaused) {
                    updateGame()
                }
            }
        }
    }

    private fun updateGame() {
        var newState = gameState

        // Check if food needs to be regenerated (initial or invalid position)
        if (newState.snake.contains(newState.food)) {
            newState = newState.copy(food = generateRandomFood(newState))
        }

        // Move snake. Predictive collision: will the *next* head position be on food?
        // (Checking the current head — which is one step behind — would delay growth by a tick.)
        val nextHead = newState.snake.head.move(newState.snake.nextDirection)
        val willEat = nextHead == newState.food
        val newSnake = newState.snake.move(willEat)
        newState = newState.copy(snake = newSnake)

        // Handle food consumption
        if (willEat) {
            val newScore = newState.score + 1
            val newFood = generateRandomFood(newState.copy(score = newScore))
            newState = newState.copy(
                score = newScore,
                food = newFood
            )
        }

        // Check game over conditions
        val hasCollision = newState.hasCollision
        val isWin = newState.isWin

        newState = if (hasCollision || isWin) {
            newState.copy(isGameRunning = false)
        } else {
            newState
        }

        gameState = newState
    }

    private fun generateRandomFood(state: GameState): Point {
        val occupiedPositions = state.snake.body.toSet()
        val allFreePositions = mutableListOf<Point>()

        for (x in 0 until state.gridSize) {
            for (y in 0 until state.gridSize) {
                val point = Point(x, y)
                if (!occupiedPositions.contains(point)) {
                    allFreePositions.add(point)
                }
            }
        }

        return if (allFreePositions.isNotEmpty()) {
            allFreePositions[Random.nextInt(allFreePositions.size)]
        } else {
            Point(-1, -1) // Game win - no free spaces
        }
    }

    fun setDirection(direction: Direction) {
        if (gameState.isGameRunning && !gameState.isPaused) {
            gameState = gameState.copy(snake = gameState.snake.setDirection(direction))
        }
    }

    fun togglePause() {
        if (gameState.isGameRunning) {
            gameState = gameState.copy(isPaused = !gameState.isPaused)
        }
    }

    fun restartGame() {
        gameState = GameState.createInitial(gameState.gridSize)
        // Ensure food is valid
        if (gameState.snake.contains(gameState.food)) {
            gameState = gameState.copy(food = generateRandomFood(gameState))
        }
    }

    fun setSpeed(newSpeedMs: Long) {
        speedMs = newSpeedMs.coerceIn(
            GameConstants.MIN_SPEED_MS,
            GameConstants.MAX_SPEED_MS
        )
        // Restart game loop with new speed
        startGameLoop()
    }

    fun getCurrentSpeed(): Long = speedMs

    fun toggleSettings() {
        showSettings = !showSettings
    }

    override fun onCleared() {
        super.onCleared()
        gameJob?.cancel()
    }
}