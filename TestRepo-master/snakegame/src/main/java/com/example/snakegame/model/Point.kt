package com.example.snakegame.model

data class Point(val x: Int, val y: Int) {
    fun move(direction: Direction): Point {
        return when (direction) {
            Direction.UP -> Point(x, y - 1)
            Direction.DOWN -> Point(x, y + 1)
            Direction.LEFT -> Point(x - 1, y)
            Direction.RIGHT -> Point(x + 1, y)
        }
    }
}