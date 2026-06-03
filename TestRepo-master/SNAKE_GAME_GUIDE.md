# Snake Game — Code Walkthrough

A reading guide for the `snakegame` module. Designed so you can explain the codebase to someone else end-to-end. Read top-to-bottom; each section builds on the last.

---

## 1. The 30-second summary

- **What**: A classic Snake game as an Android app.
- **How it's built**: 100% Jetpack Compose (no XML layouts), Kotlin, MVVM pattern.
- **Why it has so few files**: Compose lets you describe UI as functions. There's no `XML + Activity + Adapter + Fragment` ceremony — just data classes, a ViewModel, and `@Composable` functions.

---

## 2. Architecture at a glance

```
┌─────────────────────────────────────────────────────────────┐
│  View (Compose UI)                                          │
│  - MainActivity hosts the composition                       │
│  - SnakeGameScreen reads state, draws board, owns overlays  │
│  - ControlPanel renders D-pad + action buttons              │
└─────────────────────────────────────────────────────────────┘
              ▲                            │
              │ observes                   │ calls
              │ viewModel.gameState        │ setDirection / togglePause / …
              │                            ▼
┌─────────────────────────────────────────────────────────────┐
│  ViewModel (SnakeGameViewModel)                             │
│  - Owns gameState (a mutableStateOf<GameState>)             │
│  - Runs the game loop in a coroutine (viewModelScope)       │
│  - Exposes intent functions (setDirection, restartGame, …)  │
└─────────────────────────────────────────────────────────────┘
              ▲
              │ produces / replaces with .copy(…)
              ▼
┌─────────────────────────────────────────────────────────────┐
│  Model (immutable data classes)                             │
│  GameState ──┬── Snake ── List<Point>, Direction            │
│              ├── Point (x, y)                               │
│              └── score / isPaused / isGameRunning / gridSize│
└─────────────────────────────────────────────────────────────┘
```

The pattern is **MVVM**, and every Model object is **immutable** — updates happen by producing a new `GameState` via `.copy(…)` and reassigning `viewModel.gameState`. Compose notices the change and recomposes only the parts that read what changed.

---

## 3. File tour

The module lives at `snakegame/src/main/java/com/example/snakegame/`. Folders below are relative to that.

### 3.1 Models — `model/`

Pure data. No Android dependencies. Could be unit-tested in isolation.

| File | What it is |
|---|---|
| `Point.kt` | `data class Point(val x: Int, val y: Int)` with `move(dir)` returning a new Point. |
| `Directions.kt` | `enum class Direction { UP, DOWN, LEFT, RIGHT }` with `isOpposite(other)` so we can reject 180° turns (a snake can't go from RIGHT straight to LEFT in one tick). |
| `Snake.kt` | A list of points (`body`), a current `direction`, and a buffered `nextDirection`. `head` is the last element of `body`. `move(grow)` adds a new head and conditionally drops the tail. |
| `GameState.kt` | Container: snake + food + score + flags + gridSize. Has computed `hasCollision` (wall or self) and `isWin` (snake fills the grid). `companion object` exposes `createInitial(gridSize)`. |

**Why immutable?** Two reasons:
1. Compose recomposition is triggered by *reference change* on `mutableStateOf`. If we mutated the existing GameState in place, Compose wouldn't notice.
2. It makes the game loop easy to reason about: each tick is "old state → new state", no hidden side effects.

### 3.2 ViewModel — `viewmodel/SnakeGameViewModel.kt`

Where the game actually runs.

```kotlin
var gameState by mutableStateOf(GameState.createInitial(...))
    private set
```

- `mutableStateOf` from Compose is the observable holder. Any Composable that reads `gameState` subscribes automatically; when we reassign it, those Composables recompose.
- `private set` means only the ViewModel can write — the UI gets read-only access.

**The game loop** (`startGameLoop`) is a coroutine launched in `viewModelScope`:

```kotlin
while (true) {
    delay(speedMs)
    if (gameState.isGameRunning && !gameState.isPaused) {
        updateGame()
    }
}
```

`viewModelScope` is provided by `androidx.lifecycle.viewmodel`. When the ViewModel is cleared (the screen is finally destroyed), the scope cancels and the loop dies — no leak. `onCleared()` also explicitly cancels the job for good measure.

**`updateGame()` — one tick of the game**, in plain English:
1. If the current food happens to sit on the snake (initial spawn or just-eaten), pick a new random free cell.
2. Look at whether the snake's *next* step would land on the food (`willEat`).
3. Move the snake: add a new head; drop the tail unless `willEat` (eating = grow).
4. If it ate, bump the score and spawn new food.
5. If the new head is out of bounds or on the snake's own body → game over. If it fills the grid → win. Either way, flip `isGameRunning = false`.
6. Reassign `gameState = newState`. Compose recomposes.

**Intent functions** (called by the UI):

| Function | Effect |
|---|---|
| `setDirection(d)` | Updates `snake.nextDirection`, rejected if it would be a 180° turn. Ignored when game over or paused. |
| `togglePause()` | Flips `isPaused`. The game loop just sits idle while paused. |
| `restartGame()` | Replaces `gameState` with a fresh `createInitial`. |
| `setSpeed(newSpeedMs)` | Clamps the new speed and restarts the loop. |
| `getCurrentSpeed()` | Returns the private `speedMs`. |
| `toggleSettings()` | Flips a flag the UI reads to show/hide the settings dialog. |

> **Naming note**: the private property is `speedMs` rather than `currentSpeed` because Kotlin auto-generates a JVM getter `getCurrentSpeed()` for a property named `currentSpeed`, which would clash with the explicit `fun getCurrentSpeed()`. Rename one or the other.

### 3.3 View — `ui/`

- `MainActivity.kt` — A `ComponentActivity` whose only job is `setContent { SnakeGameTheme { Surface { SnakeGameScreen() } } }`. No layout XML at all.
- `ui/theme/` — `Color.kt`, `Theme.kt`, `Type.kt` are the standard Material 3 theme scaffolding generated by Android Studio. `SnakeGameTheme` picks between dark/light color schemes based on system setting.
- `ui/theme/screens/SnakeScreens.kt` (logical package: `ui.screens`) — the top-level screen.
- `ui/theme/components/GameControls.kt` (logical package: `ui.components`) — the D-pad and action buttons.

> **Heads-up**: the on-disk folder `ui/theme/screens` and `ui/theme/components` don't match the declared packages (`ui.screens`, `ui.components`). Kotlin compiles fine either way, but it's confusing — consider moving the files up out of `theme/` later.

### 3.4 `SnakeScreens.kt` in detail

The top-level Composable `SnakeGameScreen(viewModel = viewModel())`:

```kotlin
val gameState = viewModel.gameState
```

> Plain `=`, not `by remember { … }`. `viewModel.gameState` is *already* observable (it's delegated by `mutableStateOf`). Wrapping in `remember` breaks type inference.

The screen is a `Box` (so overlays can stack on top) with:
1. **Main column** — score card, game board (Canvas), control panel.
2. **Game-over overlay** — only when `!isGameRunning`. `clickable { restartGame() }`.
3. **Pause overlay** — only when `isPaused && isGameRunning`. `clickable { togglePause() }` so a tap anywhere resumes.
4. **Settings dialog** — only when `viewModel.showSettings`.

The **board** is a single `Canvas` Composable. We compute `cellSize = canvas.minDim / gridSize` once per frame, then issue `drawRect` calls for background, food, each snake segment, and optional grid lines. The board also has a `pointerInput { detectDragGestures { … } }` modifier — a swipe in any direction calls `viewModel.setDirection(...)`. So users can swipe on the board *or* tap the D-pad — both work.

### 3.5 `GameControls.kt` in detail

Just three Composables:
- `DirectionButton(label, onClick)` — circular button with an arrow glyph.
- `ActionButton(label, onClick)` — slightly smaller circle for ⚙ ⏸ ↻.
- `ControlPanel(...)` — composes them into a D-pad (Up on top, Left/Right side-by-side, Down on bottom) plus an action row underneath.

The control panel doesn't know anything about the ViewModel; it just emits events through lambdas. This makes it trivially previewable and testable.

### 3.6 Constants — `utils/GameConstants.kt`

```kotlin
const val DEFAULT_GRID_SIZE = 20      // 20x20 grid
const val DEFAULT_SPEED_MS = 200L     // ms between ticks
const val MIN_SPEED_MS = 100L         // fastest
const val MAX_SPEED_MS = 500L         // slowest
const val SPEED_STEPS = 4             // discrete slider steps
```

Tweak these to change the game's feel without touching logic.

---

## 4. Data flow for one user interaction

Concrete example: **user taps the Up arrow**.

```
DirectionButton "↑" onClick fires
  → ControlPanel's onDirectionClick(Direction.UP)
    → SnakeGameScreen passes it to viewModel.setDirection(Direction.UP)
      → ViewModel checks: game running? not paused? next dir not opposite of current?
        → If yes: gameState = gameState.copy(snake = snake.setDirection(UP))
          → mutableStateOf detects new reference
            → Compose recomposes every reader of gameState
              → On the next tick of the coroutine loop, updateGame() reads
                snake.nextDirection = UP and moves accordingly
```

The UI does **not** directly mutate the snake. It just signals intent; the ViewModel decides; the loop applies the change. Classic unidirectional data flow.

---

## 5. The game loop, visualized

```
┌──────────────┐  every speedMs       ┌──────────────────┐
│ coroutine    │ ───────────────────► │ updateGame()     │
│ in scope     │                      │   maybe new food │
└──────────────┘                      │   move snake     │
       ▲                              │   maybe eat      │
       │ cancelled                    │   check collide  │
       │ on onCleared()               │   reassign state │
       │                              └──────────────────┘
       │                                       │
       │                                       ▼
       │                              ┌──────────────────┐
       └──────────────────────────────│ Compose          │
                                      │ recomposes UI    │
                                      └──────────────────┘
```

The loop never stops while the ViewModel is alive — it just no-ops when `!isGameRunning || isPaused`. This is simpler than starting/stopping coroutines, at the cost of a small idle CPU tick.

---

## 6. State management — why no LiveData or StateFlow?

The ViewModel exposes `mutableStateOf<GameState>` directly. Trade-offs:

| Pros | Cons |
|---|---|
| Zero boilerplate (no `.value`, no `collectAsState()`) | Couples the ViewModel to the Compose runtime (it now imports `androidx.compose.runtime.*`) |
| Reads are automatic Compose subscriptions | Slightly harder to consume from non-Compose code (e.g. a Fragment) |
| Atomic per-property granularity is easy | Snapshot model is Compose-specific; less portable |

For a single-screen, Compose-only app, this is fine. For an app with multiple front-ends or that needs to survive process death cleanly, prefer `StateFlow<GameState>` + `collectAsStateWithLifecycle()`.

---

## 7. Things to change first

| Want | Change |
|---|---|
| Faster default speed | `GameConstants.DEFAULT_SPEED_MS` |
| Bigger board | `GameConstants.DEFAULT_GRID_SIZE` |
| Snake / food colors | `SnakeScreens.kt` — the `drawRect` calls inside `Canvas` |
| Theme colors / Material palette | `ui/theme/Color.kt` and `Theme.kt` |
| Add a "high score" that survives restart | Inject a `SharedPreferences` (or DataStore) into the ViewModel, read on init, persist on game over. |
| Add a Start screen | Add a Composable that swaps `SnakeGameScreen` for a "Start" Composable. Use a top-level `var screen by remember { mutableStateOf(Screen.START) }`. |

---

## 8. What's intentionally simple

- **No persistence** — score resets on each app launch.
- **No sound / haptics** — would need `MediaPlayer` or `SoundPool`, plus a vibrator API call.
- **No difficulty levels** — just a speed slider in settings.
- **No leaderboard / network** — purely offline.
- **No tests** — `androidx.test.*` deps are wired up but no test classes exist yet. The pure data classes (`Snake`, `Point`, `GameState`) would be the easiest place to start.
