package com.example.snakegame.model

data class Snake(
    val body: List<Point>,
    val direction: Direction,
    val nextDirection: Direction
) {
    val head: Point
        get() = body.last()

    val length: Int
        get() = body.size

    fun move(grow: Boolean): Snake {
        val newHead = head.move(nextDirection)
        val newBody = body.toMutableList()
        newBody.add(newHead)

        if (!grow) {
            newBody.removeAt(0)
        }

        return copy(
            body = newBody,
            direction = nextDirection,
            nextDirection = nextDirection
        )
    }

    fun setDirection(newDirection: Direction): Snake {
        return if (!direction.isOpposite(newDirection)) {
            copy(nextDirection = newDirection)
        } else {
            this
        }
    }

    fun contains(point: Point): Boolean = body.contains(point)

    companion object {
        fun createInitial(gridSize: Int): Snake {
            val center = gridSize / 2
            return Snake(
                body = listOf(
                    Point(center - 2, center),
                    Point(center - 1, center),
                    Point(center, center)
                ),
                direction = Direction.RIGHT,
                nextDirection = Direction.RIGHT
            )
        }
    }
}