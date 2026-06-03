package com.example.snakegame.model

data class GameState(
    val snake: Snake,
    val food: Point,
    val score: Int,
    val isGameRunning: Boolean,
    val isPaused: Boolean,
    val gridSize: Int
) {
    val hasCollision: Boolean
        get() {
            val head = snake.head
            // Wall collision
            if (head.x < 0 || head.x >= gridSize || head.y < 0 || head.y >= gridSize) {
                return true
            }
            // Self collision
            return snake.body.dropLast(1).contains(head)
        }

    val isWin: Boolean
        get() = snake.length == gridSize * gridSize

    fun checkFoodCollision(): Boolean = snake.head == food

    companion object {
        fun createInitial(gridSize: Int): GameState {
            val snake = Snake.createInitial(gridSize)
            return GameState(
                snake = snake,
                food = Point(gridSize - 5, gridSize / 2),
                score = 0,
                isGameRunning = true,
                isPaused = false,
                gridSize = gridSize
            )
        }
    }
}