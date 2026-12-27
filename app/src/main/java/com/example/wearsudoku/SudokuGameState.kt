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

data class CellPos(val row: Int, val col: Int) {
    val index: Int get() = row * 9 + col
    val box: Int get() = (row / 3) * 3 + (col / 3)
}

data class BoardSnapshot(
    val values: List<Int>,
    val notes: List<Int>
)

data class GameUiState(
    val givens: List<Int> = List(81) { 0 },
    val solution: List<Int> = List(81) { 0 },
    val values: List<Int> = List(81) { 0 },
    val notes: List<Int> = List(81) { 0 },
    val conflicts: Set<Int> = emptySet(),
    val digitCounts: List<Int> = List(10) { 0 },
    val selectedCell: CellPos? = null,
    val isNotesMode: Boolean = false,
    val isPickerOpen: Boolean = false,
    val isMenuOpen: Boolean = false,
    val isWon: Boolean = false,
    val isGenerating: Boolean = false,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val elapsedSeconds: Long = 0L,
    val canUndo: Boolean = false
)

class SudokuStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(state: GameUiState) {
        if (state.isGenerating || state.givens.size != 81) return
        prefs.edit()
            .putString(KEY_GIVENS, state.givens.joinToString(","))
            .putString(KEY_SOLUTION, state.solution.joinToString(","))
            .putString(KEY_VALUES, state.values.joinToString(","))
            .putString(KEY_NOTES, state.notes.joinToString(","))
            .putString(KEY_DIFFICULTY, state.difficulty.name)
            .putLong(KEY_ELAPSED, state.elapsedSeconds)
            .putBoolean(KEY_WON, state.isWon)
            .apply()
    }

    fun load(): GameUiState? {
        val givens = parseIntList(prefs.getString(KEY_GIVENS, null)) ?: return null
        val solution = parseIntList(prefs.getString(KEY_SOLUTION, null)) ?: return null
        val values = parseIntList(prefs.getString(KEY_VALUES, null)) ?: return null
        val notes = parseIntList(prefs.getString(KEY_NOTES, null)) ?: return null

        val difficultyName = prefs.getString(KEY_DIFFICULTY, Difficulty.MEDIUM.name)
        val difficulty = Difficulty.entries.firstOrNull { it.name == difficultyName }
            ?: Difficulty.MEDIUM
        val elapsed = prefs.getLong(KEY_ELAPSED, 0L).coerceAtLeast(0L)
        val isWon = prefs.getBoolean(KEY_WON, false)

        val conflicts = SudokuEngine.findConflicts(values)
        return GameUiState(
            givens = givens,
            solution = solution,
            values = values,
            notes = notes,
            conflicts = conflicts,
            digitCounts = computeDigitCounts(values),
            difficulty = difficulty,
            elapsedSeconds = elapsed,
            isWon = isWon
        )
    }

    private fun parseIntList(raw: String?): List<Int>? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(",")
        if (parts.size != 81) return null
        val result = ArrayList<Int>(81)
        for (p in parts) {
            val value = p.toIntOrNull() ?: return null
            result.add(value)
        }
        return result
    }

    companion object {
        private const val PREFS_NAME = "wear_sudoku_prefs"
        private const val KEY_GIVENS = "givens"
        private const val KEY_SOLUTION = "solution"
        private const val KEY_VALUES = "values"
        private const val KEY_NOTES = "notes"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_ELAPSED = "elapsed"
        private const val KEY_WON = "won"
    }
}

private fun computeDigitCounts(values: List<Int>): List<Int> {
    val counts = IntArray(10)
    for (v in values) {
        if (v in 1..9) counts[v]++
    }
    return counts.toList()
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
            uiState = restored
        } else {
            startNewGame(Difficulty.MEDIUM)
        }
    }

    fun startNewGame(difficulty: Difficulty) {
        undoStack.clear()
        uiState = uiState.copy(
            isGenerating = true,
            isMenuOpen = false,
            isPickerOpen = false,
            isWon = false,
            selectedCell = null,
            canUndo = false
        )
        scope.launch {
            val puzzle = withContext(Dispatchers.Default) {
                SudokuEngine.generate(difficulty)
            }
            val newState = GameUiState(
                givens = puzzle.givens,
                solution = puzzle.solution,
                values = puzzle.givens,
                notes = List(81) { 0 },
                conflicts = emptySet(),
                digitCounts = computeDigitCounts(puzzle.givens),
                selectedCell = null,
                isNotesMode = false,
                isPickerOpen = false,
                isMenuOpen = false,
                isWon = false,
                isGenerating = false,
                difficulty = puzzle.difficulty,
                elapsedSeconds = 0L,
                canUndo = false
            )
            uiState = newState
            storage.save(newState)
        }
    }

    fun hoverCell(cell: CellPos?) {
        if (uiState.isWon || uiState.isGenerating) return
        if (uiState.selectedCell != cell) {
            uiState = uiState.copy(selectedCell = cell)
        }
    }

    fun releaseOnCell(cell: CellPos) {
        if (uiState.isWon || uiState.isGenerating) return
        val isGiven = uiState.givens[cell.index] != 0
        uiState = uiState.copy(
            selectedCell = cell,
            isPickerOpen = !isGiven
        )
    }

    fun closePicker() {
        if (uiState.isPickerOpen) {
            uiState = uiState.copy(isPickerOpen = false)
        }
    }

    fun openMenu() {
        uiState = uiState.copy(isMenuOpen = true, isPickerOpen = false)
    }

    fun closeMenu() {
        uiState = uiState.copy(isMenuOpen = false)
    }

    fun toggleNotesMode() {
        uiState = uiState.copy(isNotesMode = !uiState.isNotesMode)
    }

    fun inputDigit(digit: Int) {
        if (digit !in 1..9) return
        val cell = uiState.selectedCell ?: return
        val idx = cell.index
        if (uiState.givens[idx] != 0 || uiState.isWon) return

        if (uiState.isNotesMode) {
            toggleNoteAt(idx, digit)
        } else {
            placeDigitAt(cell, digit)
        }
    }

    fun eraseSelectedCell() {
        val cell = uiState.selectedCell ?: return
        val idx = cell.index
        if (uiState.givens[idx] != 0 || uiState.isWon) return
        if (uiState.values[idx] == 0 && uiState.notes[idx] == 0) {
            uiState = uiState.copy(isPickerOpen = false)
            return
        }

        pushUndoSnapshot()
        val nextValues = uiState.values.toMutableList()
        val nextNotes = uiState.notes.toMutableList()
        nextValues[idx] = 0
        nextNotes[idx] = 0

        applyBoardUpdate(nextValues, nextNotes, closePicker = true)
    }

    fun undo() {
        if (undoStack.isEmpty() || uiState.isWon) return
        val prev = undoStack.removeLast()
        val conflicts = SudokuEngine.findConflicts(prev.values)
        val updated = uiState.copy(
            values = prev.values,
            notes = prev.notes,
            conflicts = conflicts,
            digitCounts = computeDigitCounts(prev.values),
            canUndo = undoStack.isNotEmpty(),
            isPickerOpen = false
        )
        uiState = updated
        storage.save(updated)
    }

    fun tickTimer() {
        val s = uiState
        if (s.isWon || s.isGenerating || s.isMenuOpen) return
        val nextSeconds = s.elapsedSeconds + 1L
        val updated = s.copy(elapsedSeconds = nextSeconds)
        uiState = updated
        if (nextSeconds % 10L == 0L) {
            storage.save(updated)
        }
    }

    fun persistNow() {
        storage.save(uiState)
    }

    private fun placeDigitAt(cell: CellPos, digit: Int) {
        val idx = cell.index
        val currentVal = uiState.values[idx]
        if (currentVal == digit && uiState.notes[idx] == 0) {
            uiState = uiState.copy(isPickerOpen = false)
            return
        }

        pushUndoSnapshot()
        val nextValues = uiState.values.toMutableList()
        val nextNotes = uiState.notes.toMutableList()

        nextValues[idx] = digit
        nextNotes[idx] = 0

        val clearMask = (1 shl (digit - 1)).inv()
        val row = cell.row
        val col = cell.col
        val boxStartRow = (row / 3) * 3
        val boxStartCol = (col / 3) * 3

        for (i in 0 until 9) {
            val rIdx = row * 9 + i
            nextNotes[rIdx] = nextNotes[rIdx] and clearMask

            val cIdx = i * 9 + col
            nextNotes[cIdx] = nextNotes[cIdx] and clearMask
        }
        for (dr in 0 until 3) {
            for (dc in 0 until 3) {
                val bIdx = (boxStartRow + dr) * 9 + (boxStartCol + dc)
                nextNotes[bIdx] = nextNotes[bIdx] and clearMask
            }
        }

        applyBoardUpdate(nextValues, nextNotes, closePicker = true)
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

        applyBoardUpdate(nextValues, nextNotes, closePicker = false)
    }

    private fun applyBoardUpdate(
        nextValues: List<Int>,
        nextNotes: List<Int>,
        closePicker: Boolean
    ) {
        val conflicts = SudokuEngine.findConflicts(nextValues)
        val isComplete = nextValues.all { it in 1..9 } && conflicts.isEmpty()
        val updated = uiState.copy(
            values = nextValues,
            notes = nextNotes,
            conflicts = conflicts,
            digitCounts = computeDigitCounts(nextValues),
            isWon = isComplete,
            isPickerOpen = if (closePicker || isComplete) false else uiState.isPickerOpen,
            canUndo = undoStack.isNotEmpty()
        )
        uiState = updated
        storage.save(updated)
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
