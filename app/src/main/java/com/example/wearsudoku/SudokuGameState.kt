package com.example.wearsudoku

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random

enum class BoardTheme(val label: String) {
    WHITE("Белые квадраты"),
    AMOLED("Тёмный AMOLED")
}

data class CellPos(val row: Int, val col: Int) {
    fun index(size: Int): Int = row * size + col
}

data class BoardSnapshot(
    val values: List<Int>,
    val notes: List<Int>
)

data class GameUiState(
    val gridMode: GridMode = GridMode.CLASSIC_9X9,
    val givens: List<Int> = List(81) { 0 },
    val solution: List<Int> = List(81) { 0 },
    val values: List<Int> = List(81) { 0 },
    val notes: List<Int> = List(81) { 0 },
    val conflicts: Set<Int> = emptySet(),
    val wrongCells: Set<Int> = emptySet(), // Неверные клетки (в режиме с жизнями)
    val completedDigits: Set<Int> = emptySet(),
    val digitCounts: List<Int> = List(10) { 0 },
    val selectedCell: CellPos? = null,
    val hoveredCell: CellPos? = null,
    val activeDigit: Int? = 1,
    val isEraseBrush: Boolean = false,
    val isNotesMode: Boolean = false,
    val isLivesMode: Boolean = true,
    val mistakes: Int = 0,
    val maxMistakes: Int = 3,
    val isGameOver: Boolean = false,
    val keepScreenOn: Boolean = true,
    val isDailyPuzzle: Boolean = false,
    val dailyCompletedToday: Boolean = false,
    val dailyStreak: Int = 0,
    val isMenuOpen: Boolean = false,
    val isWon: Boolean = false,
    val isNewRecord: Boolean = false,
    val isGenerating: Boolean = false,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val boardTheme: BoardTheme = BoardTheme.WHITE,
    val elapsedSeconds: Long = 0L,
    val bestTimeSeconds: Long? = null,
    val canUndo: Boolean = false
)

class SudokuStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(state: GameUiState, undoStack: List<BoardSnapshot>) {
        if (state.isGenerating || state.givens.size != state.gridMode.totalCells) return
        val undoSerialized = undoStack.takeLast(MAX_PERSISTED_UNDO).joinToString(";") { snap ->
            snap.values.joinToString(",") + "|" + snap.notes.joinToString(",")
        }
        prefs.edit()
            .putString(KEY_GRID_MODE, state.gridMode.name)
            .putString(KEY_GIVENS, state.givens.joinToString(","))
            .putString(KEY_SOLUTION, state.solution.joinToString(","))
            .putString(KEY_VALUES, state.values.joinToString(","))
            .putString(KEY_NOTES, state.notes.joinToString(","))
            .putString(KEY_DIFFICULTY, state.difficulty.name)
            .putString(KEY_THEME, state.boardTheme.name)
            .putLong(KEY_ELAPSED, state.elapsedSeconds)
            .putBoolean(KEY_WON, state.isWon)
            .putBoolean(KEY_NOTES_MODE, state.isNotesMode)
            .putBoolean(KEY_LIVES_MODE, state.isLivesMode)
            .putInt(KEY_MISTAKES, state.mistakes)
            .putBoolean(KEY_GAME_OVER, state.isGameOver)
            .putBoolean(KEY_KEEP_SCREEN_ON, state.keepScreenOn)
            .putBoolean(KEY_IS_DAILY, state.isDailyPuzzle)
            .putInt(KEY_ACTIVE_DIGIT, state.activeDigit ?: 0)
            .putString(KEY_UNDO, undoSerialized)
            .apply()
    }

    fun savePrefsOnly(theme: BoardTheme, livesMode: Boolean, keepScreenOn: Boolean) {
        prefs.edit()
            .putString(KEY_THEME, theme.name)
            .putBoolean(KEY_LIVES_MODE, livesMode)
            .putBoolean(KEY_KEEP_SCREEN_ON, keepScreenOn)
            .apply()
    }

    fun getBestTime(mode: GridMode, difficulty: Difficulty): Long? {
        val v = prefs.getLong(bestKey(mode, difficulty), -1L)
        return if (v >= 0L) v else null
    }

    fun saveBestTimeIfImproved(mode: GridMode, difficulty: Difficulty, seconds: Long): Boolean {
        val current = getBestTime(mode, difficulty)
        if (current == null || seconds < current) {
            prefs.edit().putLong(bestKey(mode, difficulty), seconds).apply()
            return true
        }
        return false
    }

    fun getDailyStatus(): Pair<Boolean, Int> {
        val today = LocalDate.now().toEpochDay()
        val lastDay = prefs.getLong(KEY_DAILY_LAST_DAY, -1L)
        val savedStreak = prefs.getInt(KEY_DAILY_STREAK, 0)
        val completedToday = lastDay == today
        val effectiveStreak = when {
            lastDay == today || lastDay == today - 1L -> savedStreak
            else -> 0
        }
        return completedToday to effectiveStreak
    }

    fun recordDailyWin(): Int {
        val today = LocalDate.now().toEpochDay()
        val lastDay = prefs.getLong(KEY_DAILY_LAST_DAY, -1L)
        val savedStreak = prefs.getInt(KEY_DAILY_STREAK, 0)
        val newStreak = when {
            lastDay == today -> savedStreak.coerceAtLeast(1)
            lastDay == today - 1L -> savedStreak + 1
            else -> 1
        }
        prefs.edit()
            .putLong(KEY_DAILY_LAST_DAY, today)
            .putInt(KEY_DAILY_STREAK, newStreak)
            .apply()
        return newStreak
    }

    fun load(): Pair<GameUiState, List<BoardSnapshot>>? {
        val modeName = prefs.getString(KEY_GRID_MODE, GridMode.CLASSIC_9X9.name)
        val mode = GridMode.entries.firstOrNull { it.name == modeName } ?: GridMode.CLASSIC_9X9
        val expected = mode.totalCells

        val givens = parseIntList(prefs.getString(KEY_GIVENS, null), expected) ?: return null
        val solution = parseIntList(prefs.getString(KEY_SOLUTION, null), expected) ?: return null
        val values = parseIntList(prefs.getString(KEY_VALUES, null), expected) ?: return null
        val notes = parseIntList(prefs.getString(KEY_NOTES, null), expected) ?: return null

        val difficultyName = prefs.getString(KEY_DIFFICULTY, Difficulty.MEDIUM.name)
        val difficulty = Difficulty.entries.firstOrNull { it.name == difficultyName } ?: Difficulty.MEDIUM

        val themeName = prefs.getString(KEY_THEME, BoardTheme.WHITE.name)
        val theme = BoardTheme.entries.firstOrNull { it.name == themeName } ?: BoardTheme.WHITE

        val elapsed = prefs.getLong(KEY_ELAPSED, 0L).coerceAtLeast(0L)
        val isWon = prefs.getBoolean(KEY_WON, false)
        val isNotesMode = prefs.getBoolean(KEY_NOTES_MODE, false)
        val isLivesMode = prefs.getBoolean(KEY_LIVES_MODE, true)
        val mistakes = prefs.getInt(KEY_MISTAKES, 0).coerceIn(0, 3)
        val isGameOver = prefs.getBoolean(KEY_GAME_OVER, false) && isLivesMode
        val keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        val isDaily = prefs.getBoolean(KEY_IS_DAILY, false)
        val activeDigitRaw = prefs.getInt(KEY_ACTIVE_DIGIT, 1)
        val activeDigit = if (activeDigitRaw in 1..mode.size) activeDigitRaw else null

        val undoList = parseUndoStack(prefs.getString(KEY_UNDO, null), expected)
        val conflicts = SudokuEngine.findConflicts(values, mode)
        val wrongCells = computeWrongCells(values, solution, isLivesMode)
        val counts = computeDigitCounts(values, mode.size)
        val completed = computeCompletedDigits(values, conflicts + wrongCells, mode.size)
        val (dailyDone, streak) = getDailyStatus()

        val state = GameUiState(
            gridMode = mode,
            givens = givens,
            solution = solution,
            values = values,
            notes = notes,
            conflicts = conflicts,
            wrongCells = wrongCells,
            digitCounts = counts,
            completedDigits = completed,
            activeDigit = activeDigit,
            isNotesMode = isNotesMode,
            isLivesMode = isLivesMode,
            mistakes = mistakes,
            isGameOver = isGameOver,
            keepScreenOn = keepScreenOn,
            isDailyPuzzle = isDaily,
            dailyCompletedToday = dailyDone,
            dailyStreak = streak,
            difficulty = difficulty,
            boardTheme = theme,
            elapsedSeconds = elapsed,
            bestTimeSeconds = getBestTime(mode, difficulty),
            isWon = isWon,
            canUndo = undoList.isNotEmpty()
        )
        return state to undoList
    }

    fun loadDefaults(): Triple<BoardTheme, Boolean, Boolean> {
        val themeName = prefs.getString(KEY_THEME, BoardTheme.WHITE.name)
        val theme = BoardTheme.entries.firstOrNull { it.name == themeName } ?: BoardTheme.WHITE
        val lives = prefs.getBoolean(KEY_LIVES_MODE, true)
        val keepAwake = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        return Triple(theme, lives, keepAwake)
    }

    private fun bestKey(mode: GridMode, difficulty: Difficulty) =
        "${KEY_BEST_PREFIX}${mode.name}_${difficulty.name}"

    private fun parseUndoStack(raw: String?, expectedSize: Int): List<BoardSnapshot> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = ArrayList<BoardSnapshot>()
        for (entry in raw.split(";")) {
            val parts = entry.split("|")
            if (parts.size != 2) continue
            val v = parseIntList(parts[0], expectedSize) ?: continue
            val n = parseIntList(parts[1], expectedSize) ?: continue
            result.add(BoardSnapshot(values = v, notes = n))
        }
        return result
    }

    private fun parseIntList(raw: String?, expectedSize: Int): List<Int>? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(",")
        if (parts.size != expectedSize) return null
        val result = ArrayList<Int>(expectedSize)
        for (p in parts) {
            val value = p.toIntOrNull() ?: return null
            result.add(value)
        }
        return result
    }

    companion object {
        private const val PREFS_NAME = "wear_sudoku_prefs"
        private const val MAX_PERSISTED_UNDO = 30
        private const val KEY_GRID_MODE = "grid_mode"
        private const val KEY_GIVENS = "givens"
        private const val KEY_SOLUTION = "solution"
        private const val KEY_VALUES = "values"
        private const val KEY_NOTES = "notes"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_THEME = "board_theme"
        private const val KEY_ELAPSED = "elapsed"
        private const val KEY_WON = "won"
        private const val KEY_NOTES_MODE = "notes_mode"
        private const val KEY_LIVES_MODE = "lives_mode"
        private const val KEY_MISTAKES = "mistakes"
        private const val KEY_GAME_OVER = "game_over"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_IS_DAILY = "is_daily"
        private const val KEY_ACTIVE_DIGIT = "active_digit"
        private const val KEY_UNDO = "undo_stack"
        private const val KEY_BEST_PREFIX = "best_time_"
        private const val KEY_DAILY_LAST_DAY = "daily_last_day"
        private const val KEY_DAILY_STREAK = "daily_streak"
    }
}

private fun computeDigitCounts(values: List<Int>, maxDigit: Int): List<Int> {
    val counts = IntArray(10)
    for (v in values) {
        if (v in 1..maxDigit) counts[v]++
    }
    return counts.toList()
}

private fun computeWrongCells(values: List<Int>, solution: List<Int>, isLivesMode: Boolean): Set<Int> {
    if (!isLivesMode) return emptySet()
    val wrong = HashSet<Int>()
    for (i in values.indices) {
        val v = values[i]
        if (v != 0 && i < solution.size && v != solution[i]) {
            wrong.add(i)
        }
    }
    return wrong
}

private fun computeCompletedDigits(values: List<Int>, badCells: Set<Int>, maxDigit: Int): Set<Int> {
    val counts = IntArray(10)
    val hasError = BooleanArray(10)
    for (i in values.indices) {
        val v = values[i]
        if (v in 1..maxDigit) {
            counts[v]++
            if (i in badCells) hasError[v] = true
        }
    }
    val completed = HashSet<Int>()
    for (d in 1..maxDigit) {
        if (counts[d] == maxDigit && !hasError[d]) {
            completed.add(d)
        }
    }
    return completed
}

class SudokuController(
    private val storage: SudokuStorage,
    private val scope: CoroutineScope
) {
    private val undoStack = ArrayDeque<BoardSnapshot>()
    private val maxUndoDepth = 100

    var uiState by mutableStateOf(GameUiState(isGenerating = true))
        private set

    init {
        val restored = storage.load()
        if (restored != null) {
            uiState = restored.first
            undoStack.clear()
            undoStack.addAll(restored.second)
        } else {
            val (theme, lives, keepAwake) = storage.loadDefaults()
            val (dailyDone, streak) = storage.getDailyStatus()
            uiState = uiState.copy(
                boardTheme = theme,
                isLivesMode = lives,
                keepScreenOn = keepAwake,
                dailyCompletedToday = dailyDone,
                dailyStreak = streak
            )
            startNewGame(Difficulty.MEDIUM, GridMode.CLASSIC_9X9)
        }
    }

    fun startNewGame(
        difficulty: Difficulty,
        gridMode: GridMode = uiState.gridMode,
        isDaily: Boolean = false
    ) {
        val theme = uiState.boardTheme
        val livesMode = uiState.isLivesMode
        val keepAwake = uiState.keepScreenOn
        val (dailyDone, streak) = storage.getDailyStatus()
        undoStack.clear()

        uiState = uiState.copy(
            isGenerating = true,
            isMenuOpen = false,
            isWon = false,
            isGameOver = false,
            isNewRecord = false,
            selectedCell = null,
            hoveredCell = null,
            canUndo = false
        )

        scope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                val rng = if (isDaily) {
                    val today = LocalDate.now()
                    val seed = today.year * 10000L + today.monthValue * 100L + today.dayOfMonth
                    Random(seed)
                } else {
                    Random.Default
                }
                SudokuEngine.generate(
                    difficulty = difficulty,
                    gridMode = gridMode,
                    random = rng,
                    isDaily = isDaily
                )
            }

            val counts = computeDigitCounts(puzzle.givens, gridMode.size)
            val completed = computeCompletedDigits(puzzle.givens, emptySet(), gridMode.size)
            val initialDigit = (1..gridMode.size).firstOrNull { it !in completed } ?: 1

            val newState = GameUiState(
                gridMode = gridMode,
                givens = puzzle.givens,
                solution = puzzle.solution,
                values = puzzle.givens,
                notes = List(gridMode.totalCells) { 0 },
                conflicts = emptySet(),
                wrongCells = emptySet(),
                digitCounts = counts,
                completedDigits = completed,
                selectedCell = null,
                hoveredCell = null,
                activeDigit = initialDigit,
                isEraseBrush = false,
                isNotesMode = false,
                isLivesMode = livesMode,
                mistakes = 0,
                isGameOver = false,
                keepScreenOn = keepAwake,
                isDailyPuzzle = isDaily,
                dailyCompletedToday = dailyDone,
                dailyStreak = streak,
                isMenuOpen = false,
                isWon = false,
                isNewRecord = false,
                isGenerating = false,
                difficulty = puzzle.difficulty,
                boardTheme = theme,
                elapsedSeconds = 0L,
                bestTimeSeconds = storage.getBestTime(gridMode, puzzle.difficulty),
                canUndo = false
            )
            uiState = newState
            persistNow()
        }
    }

    fun startDailyPuzzle() {
        startNewGame(Difficulty.MEDIUM, GridMode.CLASSIC_9X9, isDaily = true)
    }

    fun toggleTheme() {
        val next = if (uiState.boardTheme == BoardTheme.WHITE) BoardTheme.AMOLED else BoardTheme.WHITE
        uiState = uiState.copy(boardTheme = next)
        storage.savePrefsOnly(next, uiState.isLivesMode, uiState.keepScreenOn)
    }

    fun toggleLivesMode() {
        val next = !uiState.isLivesMode
        val wrong = computeWrongCells(uiState.values, uiState.solution, next)
        val completed = computeCompletedDigits(uiState.values, uiState.conflicts + wrong, uiState.gridMode.size)
        uiState = uiState.copy(
            isLivesMode = next,
            wrongCells = wrong,
            completedDigits = completed,
            isGameOver = if (!next) false else uiState.mistakes >= uiState.maxMistakes
        )
        storage.savePrefsOnly(uiState.boardTheme, next, uiState.keepScreenOn)
        persistNow()
    }

    fun continueWithoutLives() {
        uiState = uiState.copy(
            isLivesMode = false,
            isGameOver = false,
            wrongCells = emptySet()
        )
        storage.savePrefsOnly(uiState.boardTheme, false, uiState.keepScreenOn)
        persistNow()
    }

    fun toggleKeepScreenOn() {
        val next = !uiState.keepScreenOn
        uiState = uiState.copy(keepScreenOn = next)
        storage.savePrefsOnly(uiState.boardTheme, uiState.isLivesMode, next)
    }

    fun fillAutoNotes() {
        if (uiState.isWon || uiState.isGameOver || uiState.isGenerating) return
        pushUndoSnapshot()
        val autoNotes = SudokuEngine.computeAutoNotes(uiState.values, uiState.gridMode)
        uiState = uiState.copy(
            notes = autoNotes,
            isMenuOpen = false,
            canUndo = undoStack.isNotEmpty()
        )
        persistNow()
    }

    fun openMenu() {
        uiState = uiState.copy(isMenuOpen = true, hoveredCell = null)
    }

    fun closeMenu() {
        uiState = uiState.copy(isMenuOpen = false)
    }

    fun toggleNotesMode() {
        val next = !uiState.isNotesMode
        uiState = uiState.copy(isNotesMode = next, isEraseBrush = false)
        persistNow()
    }

    fun onDigitButtonClick(digit: Int) {
        val maxD = uiState.gridMode.size
        if (digit !in 1..maxD || uiState.isWon || uiState.isGameOver || uiState.isGenerating) return

        val sel = uiState.selectedCell
        if (uiState.activeDigit == null && !uiState.isEraseBrush && sel != null) {
            val idx = sel.index(maxD)
            if (uiState.givens[idx] == 0) {
                applyDigitToCell(sel, digit)
                return
            }
        }

        val nextActive = if (uiState.activeDigit == digit && !uiState.isEraseBrush) null else digit
        uiState = uiState.copy(
            activeDigit = nextActive,
            isEraseBrush = false
        )
        persistNow()
    }

    fun stepActiveDigit(delta: Int) {
        if (uiState.isWon || uiState.isGameOver || uiState.isGenerating || uiState.isMenuOpen) return
        val maxD = uiState.gridMode.size
        val current = uiState.activeDigit ?: if (delta > 0) 0 else maxD + 1
        val next = ((current - 1 + delta).mod(maxD)) + 1
        uiState = uiState.copy(
            activeDigit = next,
            isEraseBrush = false
        )
    }

    fun onEraseButtonClick() {
        if (uiState.isWon || uiState.isGameOver || uiState.isGenerating) return
        val maxD = uiState.gridMode.size
        val sel = uiState.selectedCell
        if (sel != null && !uiState.isEraseBrush) {
            val idx = sel.index(maxD)
            if (uiState.givens[idx] == 0 && (uiState.values[idx] != 0 || uiState.notes[idx] != 0)) {
                eraseCell(sel)
                return
            }
        }
        val nextErase = !uiState.isEraseBrush
        uiState = uiState.copy(
            isEraseBrush = nextErase,
            activeDigit = if (nextErase) null else uiState.activeDigit
        )
    }

    fun hoverCell(cell: CellPos?) {
        if (uiState.isWon || uiState.isGameOver || uiState.isGenerating) return
        if (uiState.hoveredCell != cell) {
            uiState = uiState.copy(hoveredCell = cell)
        }
    }

    fun releaseOnCell(cell: CellPos) {
        if (uiState.isWon || uiState.isGameOver || uiState.isGenerating) return
        val n = uiState.gridMode.size
        val idx = cell.index(n)
        val isGiven = uiState.givens[idx] != 0

        if (isGiven) {
            val givenDigit = uiState.givens[idx]
            uiState = uiState.copy(
                selectedCell = cell,
                hoveredCell = null,
                activeDigit = givenDigit,
                isEraseBrush = false
            )
            return
        }

        if (uiState.isEraseBrush) {
            uiState = uiState.copy(selectedCell = cell, hoveredCell = null)
            eraseCell(cell)
            return
        }

        val brushDigit = uiState.activeDigit
        if (brushDigit != null) {
            uiState = uiState.copy(selectedCell = cell, hoveredCell = null)
            applyDigitToCell(cell, brushDigit)
            return
        }

        uiState = uiState.copy(selectedCell = cell, hoveredCell = null)
    }

    fun applyHint() {
        if (uiState.isWon || uiState.isGameOver || uiState.isGenerating) return
        val s = uiState
        val n = s.gridMode.size
        val targetIndex = when {
            s.selectedCell != null &&
                s.givens[s.selectedCell.index(n)] == 0 &&
                s.values[s.selectedCell.index(n)] != s.solution[s.selectedCell.index(n)] ->
                s.selectedCell.index(n)
            else -> {
                val wrongOrEmpty = (0 until s.gridMode.totalCells).filter {
                    s.givens[it] == 0 && s.values[it] != s.solution[it]
                }
                wrongOrEmpty.randomOrNull()
            }
        } ?: return

        val cell = CellPos(targetIndex / n, targetIndex % n)
        val correctDigit = s.solution[targetIndex]
        uiState = uiState.copy(
            selectedCell = cell,
            isMenuOpen = false,
            isEraseBrush = false,
            activeDigit = correctDigit
        )
        placeDigitAt(cell, correctDigit, toggleOffIfSame = false, countMistake = false)
    }

    fun undo() {
        if (undoStack.isEmpty() || uiState.isWon || uiState.isGameOver) return
        val prev = undoStack.removeLast()
        val mode = uiState.gridMode
        val conflicts = SudokuEngine.findConflicts(prev.values, mode)
        val wrongCells = computeWrongCells(prev.values, uiState.solution, uiState.isLivesMode)
        val updated = uiState.copy(
            values = prev.values,
            notes = prev.notes,
            conflicts = conflicts,
            wrongCells = wrongCells,
            digitCounts = computeDigitCounts(prev.values, mode.size),
            completedDigits = computeCompletedDigits(prev.values, conflicts + wrongCells, mode.size),
            canUndo = undoStack.isNotEmpty()
        )
        uiState = updated
        persistNow()
    }

    fun tickTimer() {
        val s = uiState
        if (s.isWon || s.isGameOver || s.isGenerating || s.isMenuOpen) return
        val nextSeconds = s.elapsedSeconds + 1L
        val updated = s.copy(elapsedSeconds = nextSeconds)
        uiState = updated
        if (nextSeconds % 10L == 0L) {
            persistNow()
        }
    }

    fun persistNow() {
        storage.save(uiState, undoStack.toList())
    }

    private fun applyDigitToCell(cell: CellPos, digit: Int) {
        if (uiState.isNotesMode) {
            toggleNoteAt(cell.index(uiState.gridMode.size), digit)
        } else {
            placeDigitAt(cell, digit, toggleOffIfSame = true, countMistake = true)
        }
    }

    private fun placeDigitAt(
        cell: CellPos,
        digit: Int,
        toggleOffIfSame: Boolean,
        countMistake: Boolean
    ) {
        val mode = uiState.gridMode
        val n = mode.size
        val idx = cell.index(n)
        val currentVal = uiState.values[idx]

        if (toggleOffIfSame && currentVal == digit) {
            eraseCell(cell)
            return
        }

        pushUndoSnapshot()
        val nextValues = uiState.values.toMutableList()
        val nextNotes = uiState.notes.toMutableList()

        nextValues[idx] = digit
        nextNotes[idx] = 0

        // Очищаем заметки с этой цифрой по строке, столбцу и блоку (если ход не ошибочный в режиме жизней)
        val isMistake = countMistake && uiState.isLivesMode && digit != uiState.solution[idx]
        if (!isMistake) {
            val clearMask = (1 shl (digit - 1)).inv()
            val row = cell.row
            val col = cell.col
            val boxStartRow = (row / mode.boxRows) * mode.boxRows
            val boxStartCol = (col / mode.boxCols) * mode.boxCols

            for (i in 0 until n) {
                val rIdx = row * n + i
                nextNotes[rIdx] = nextNotes[rIdx] and clearMask

                val cIdx = i * n + col
                nextNotes[cIdx] = nextNotes[cIdx] and clearMask
            }
            for (dr in 0 until mode.boxRows) {
                for (dc in 0 until mode.boxCols) {
                    val bIdx = (boxStartRow + dr) * n + (boxStartCol + dc)
                    nextNotes[bIdx] = nextNotes[bIdx] and clearMask
                }
            }
        }

        val nextMistakes = if (isMistake) (uiState.mistakes + 1).coerceAtMost(uiState.maxMistakes) else uiState.mistakes
        applyBoardUpdate(nextValues, nextNotes, nextMistakes)
    }

    private fun toggleNoteAt(idx: Int, digit: Int) {
        pushUndoSnapshot()
        val nextValues = uiState.values.toMutableList()
        val nextNotes = uiState.notes.toMutableList()

        if (nextValues[idx] != 0) {
            nextValues[idx] = 0
        }
        val bit = 1 shl (digit - 1)
        nextNotes[idx] = nextNotes[idx] xor bit

        applyBoardUpdate(nextValues, nextNotes, uiState.mistakes)
    }

    private fun eraseCell(cell: CellPos) {
        val n = uiState.gridMode.size
        val idx = cell.index(n)
        if (uiState.givens[idx] != 0 || uiState.isWon || uiState.isGameOver) return
        if (uiState.values[idx] == 0 && uiState.notes[idx] == 0) return

        pushUndoSnapshot()
        val nextValues = uiState.values.toMutableList()
        val nextNotes = uiState.notes.toMutableList()
        nextValues[idx] = 0
        nextNotes[idx] = 0

        applyBoardUpdate(nextValues, nextNotes, uiState.mistakes)
    }

    private fun applyBoardUpdate(
        nextValues: List<Int>,
        nextNotes: List<Int>,
        nextMistakes: Int
    ) {
        val mode = uiState.gridMode
        val n = mode.size
        val conflicts = SudokuEngine.findConflicts(nextValues, mode)
        val wrongCells = computeWrongCells(nextValues, uiState.solution, uiState.isLivesMode)
        val counts = computeDigitCounts(nextValues, n)
        val completed = computeCompletedDigits(nextValues, conflicts + wrongCells, n)
        val isComplete = nextValues.all { it in 1..n } && conflicts.isEmpty() && wrongCells.isEmpty()
        val isGameOver = uiState.isLivesMode && nextMistakes >= uiState.maxMistakes && !isComplete

        var isNewRecord = uiState.isNewRecord
        var bestTime = uiState.bestTimeSeconds
        var dailyDone = uiState.dailyCompletedToday
        var streak = uiState.dailyStreak

        if (isComplete && !uiState.isWon) {
            isNewRecord = storage.saveBestTimeIfImproved(mode, uiState.difficulty, uiState.elapsedSeconds)
            bestTime = storage.getBestTime(mode, uiState.difficulty)
            if (uiState.isDailyPuzzle) {
                streak = storage.recordDailyWin()
                dailyDone = true
            }
        }

        val updated = uiState.copy(
            values = nextValues,
            notes = nextNotes,
            conflicts = conflicts,
            wrongCells = wrongCells,
            digitCounts = counts,
            completedDigits = completed,
            mistakes = nextMistakes,
            isGameOver = isGameOver,
            isWon = isComplete,
            isNewRecord = isNewRecord,
            bestTimeSeconds = bestTime,
            dailyCompletedToday = dailyDone,
            dailyStreak = streak,
            canUndo = undoStack.isNotEmpty()
        )
        uiState = updated
        persistNow()
    }

    private fun pushUndoSnapshot() {
        if (undoStack.size >= maxUndoDepth) {
            undoStack.removeFirst()
        }
        undoStack.addLast(
            BoardSnapshot(
                values = uiState.values,
                notes = uiState.notes
            )
        )
    }
}
