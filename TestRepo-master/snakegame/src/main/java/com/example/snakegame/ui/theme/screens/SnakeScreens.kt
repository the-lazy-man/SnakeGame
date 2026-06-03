package com.example.snakegame.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.snakegame.model.Direction
import com.example.snakegame.ui.components.ControlPanel
import com.example.snakegame.utils.GameConstants
import com.example.snakegame.viewmodel.SnakeGameViewModel

private val BoardBackground = Color(0xFF101024)
private val BoardBorder = Color(0xFF4CAF50)
private val GridLine = Color(0x1FFFFFFF)
private val SnakeHead = Color(0xFF8BC34A)
private val SnakeBody = Color(0xFF4CAF50)
private val SnakeBodyAlt = Color(0xFF388E3C)
private val FoodColor = Color(0xFFE53935)
private val FoodHighlight = Color(0xFFFF8A80)
private val ScreenBackground = Color(0xFF1A1A2E)
private val CardBackground = Color(0xFF2C2C3E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnakeGameScreen(
    viewModel: SnakeGameViewModel = viewModel(),
) {
    val gameState = viewModel.gameState
    var showGrid by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize().background(ScreenBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScoreCard(score = gameState.score)

            GameBoard(
                snakeBody = gameState.snake.body,
                snakeDirection = gameState.snake.direction,
                food = gameState.food,
                gridSize = gameState.gridSize,
                showGrid = showGrid,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, BoardBorder, RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { _, dragAmount ->
                            val (dx, dy) = dragAmount
                            if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                                if (dx > 0) viewModel.setDirection(Direction.RIGHT)
                                else viewModel.setDirection(Direction.LEFT)
                            } else {
                                if (dy > 0) viewModel.setDirection(Direction.DOWN)
                                else viewModel.setDirection(Direction.UP)
                            }
                        }
                    },
            )

            ControlPanel(
                onDirectionClick = viewModel::setDirection,
                onPauseClick = viewModel::togglePause,
                onRestartClick = viewModel::restartGame,
                onSettingsClick = viewModel::toggleSettings,
                isPaused = gameState.isPaused,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!gameState.isGameRunning) {
            GameOverOverlay(
                isWin = gameState.isWin,
                score = gameState.score,
                onTap = viewModel::restartGame,
            )
        }

        if (gameState.isPaused && gameState.isGameRunning) {
            PauseOverlay(onTap = viewModel::togglePause)
        }

        if (viewModel.showSettings) {
            SettingsDialog(
                currentSpeed = viewModel.getCurrentSpeed(),
                showGrid = showGrid,
                onShowGridChange = { showGrid = it },
                onApply = { newSpeed ->
                    viewModel.setSpeed(newSpeed)
                    viewModel.toggleSettings()
                },
                onDismiss = viewModel::toggleSettings,
            )
        }
    }
}

@Composable
private fun ScoreCard(score: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Score: $score",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Best: $score",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 20.sp,
            )
        }
    }
}

@Composable
private fun GameBoard(
    snakeBody: List<com.example.snakegame.model.Point>,
    snakeDirection: Direction,
    food: com.example.snakegame.model.Point,
    gridSize: Int,
    showGrid: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cellSize = minOf(size.width, size.height) / gridSize

        drawRect(color = BoardBackground)

        if (showGrid) {
            for (i in 0..gridSize) {
                drawLine(
                    color = GridLine,
                    start = Offset(i * cellSize, 0f),
                    end = Offset(i * cellSize, size.height),
                    strokeWidth = 1f,
                )
                drawLine(
                    color = GridLine,
                    start = Offset(0f, i * cellSize),
                    end = Offset(size.width, i * cellSize),
                    strokeWidth = 1f,
                )
            }
        }

        // Food: circle with a small highlight dot — looks like an apple
        val foodCx = food.x * cellSize + cellSize / 2f
        val foodCy = food.y * cellSize + cellSize / 2f
        drawCircle(color = FoodColor, radius = cellSize * 0.4f, center = Offset(foodCx, foodCy))
        drawCircle(
            color = FoodHighlight,
            radius = cellSize * 0.12f,
            center = Offset(foodCx - cellSize * 0.12f, foodCy - cellSize * 0.12f),
        )

        // Snake: rounded segments with internal padding (so growth and segment count are visible).
        val pad = cellSize * 0.08f
        val cornerR = CornerRadius(cellSize * 0.25f)
        val lastIndex = snakeBody.lastIndex
        for ((index, segment) in snakeBody.withIndex()) {
            val isHead = index == lastIndex
            val color = when {
                isHead -> SnakeHead
                index % 2 == 0 -> SnakeBody
                else -> SnakeBodyAlt
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(segment.x * cellSize + pad, segment.y * cellSize + pad),
                size = Size(cellSize - 2 * pad, cellSize - 2 * pad),
                cornerRadius = cornerR,
            )
            if (isHead) {
                val (eye1, eye2) = eyePositions(segment.x, segment.y, cellSize, snakeDirection)
                val eyeR = cellSize * 0.09f
                drawCircle(color = Color.White, radius = eyeR, center = eye1)
                drawCircle(color = Color.White, radius = eyeR, center = eye2)
                drawCircle(color = Color.Black, radius = eyeR * 0.55f, center = eye1)
                drawCircle(color = Color.Black, radius = eyeR * 0.55f, center = eye2)
            }
        }
    }
}

private fun eyePositions(
    cellX: Int,
    cellY: Int,
    cellSize: Float,
    direction: Direction,
): Pair<Offset, Offset> {
    val x = cellX * cellSize
    val y = cellY * cellSize
    val s = cellSize
    return when (direction) {
        Direction.UP -> Offset(x + s * 0.3f, y + s * 0.3f) to Offset(x + s * 0.7f, y + s * 0.3f)
        Direction.DOWN -> Offset(x + s * 0.3f, y + s * 0.7f) to Offset(x + s * 0.7f, y + s * 0.7f)
        Direction.LEFT -> Offset(x + s * 0.3f, y + s * 0.3f) to Offset(x + s * 0.3f, y + s * 0.7f)
        Direction.RIGHT -> Offset(x + s * 0.7f, y + s * 0.3f) to Offset(x + s * 0.7f, y + s * 0.7f)
    }
}

@Composable
private fun GameOverOverlay(isWin: Boolean, score: Int, onTap: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTap)
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isWin) "🏆 YOU WIN! 🏆" else "💀 GAME OVER 💀",
                color = if (isWin) Color(0xFF8BC34A) else Color(0xFFEF5350),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Final Score: $score", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "Tap anywhere to restart", color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
        }
    }
}

@Composable
private fun PauseOverlay(onTap: () -> Unit) {
    // clickable on the overlay = single-tap to resume.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTap)
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "❚❚  PAUSED", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = onTap) {
                Text(text = "▶  Resume", fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "or tap anywhere",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun SettingsDialog(
    currentSpeed: Long,
    showGrid: Boolean,
    onShowGridChange: (Boolean) -> Unit,
    onApply: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var speed by remember { mutableStateOf(currentSpeed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Game Settings", fontWeight = FontWeight.Bold, fontSize = 24.sp)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Speed: " + when (speed) {
                        GameConstants.MIN_SPEED_MS -> "Fast"
                        GameConstants.DEFAULT_SPEED_MS -> "Normal"
                        GameConstants.MAX_SPEED_MS -> "Slow"
                        else -> "Custom"
                    },
                    fontSize = 18.sp,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Slider(
                    value = speed.toFloat(),
                    onValueChange = { speed = it.toLong() },
                    valueRange = GameConstants.MIN_SPEED_MS.toFloat()..GameConstants.MAX_SPEED_MS.toFloat(),
                    steps = GameConstants.SPEED_STEPS,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Show Grid Lines", fontSize = 16.sp)
                    Switch(checked = showGrid, onCheckedChange = onShowGridChange)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(speed) }) { Text("Apply") }
        },
        dismissButton = {
            Button(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
