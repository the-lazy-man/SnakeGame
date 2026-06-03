package com.example.snakegame.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.snakegame.model.Direction

@Composable
private fun DirectionButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.size(64.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF3A3A52),
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(text = label, fontSize = 26.sp)
    }
}

@Composable
private fun ActionButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.size(52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2C2C3E),
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(text = label, fontSize = 20.sp)
    }
}

/**
 * D-pad layout:
 *
 *          [ ↑ ]
 *   [ ← ]        [ → ]
 *          [ ↓ ]
 *
 * plus an action row underneath: settings | pause/resume | restart.
 */
@Composable
fun ControlPanel(
    onDirectionClick: (Direction) -> Unit,
    onPauseClick: () -> Unit,
    onRestartClick: () -> Unit,
    onSettingsClick: () -> Unit,
    isPaused: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DirectionButton(label = "↑") { onDirectionClick(Direction.UP) }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            DirectionButton(label = "←") { onDirectionClick(Direction.LEFT) }
            // Empty center of the D-pad
            Spacer(modifier = Modifier.width(64.dp))
            DirectionButton(label = "→") { onDirectionClick(Direction.RIGHT) }
        }

        DirectionButton(label = "↓") { onDirectionClick(Direction.DOWN) }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionButton(label = "⚙", onClick = onSettingsClick)
            ActionButton(
                label = if (isPaused) "▶" else "❚❚",
                onClick = onPauseClick,
            )
            ActionButton(label = "↻", onClick = onRestartClick)
        }
    }
}
