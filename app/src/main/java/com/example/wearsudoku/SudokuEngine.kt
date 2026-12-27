package com.example.wearsudoku

import kotlin.random.Random

enum class GridMode(
    val label: String,
    val size: Int,
    val boxRows: Int,
    val boxCols: Int
) {
    CLASSIC_9X9("9×9", 9, 3, 3),
    MINI_6X6("6×6", 6, 2, 3);

    val totalCells: Int get() = size * size
    val boxesPerRow: Int get() = size / boxCols
    val allDigitsMask: Int get() = (1 shl size) - 1

    fun boxIndex(row: Int, col: Int): Int = (row / boxRows) * boxesPerRow + (col / boxCols)
}

enum class Difficulty(val label: String, val clues9x9: Int, val clues6x6: Int) {
    EASY("Лёгкий", 40, 18),
    MEDIUM("Средний", 32, 14),
    HARD("Сложный", 26, 11);

    fun targetClues(mode: GridMode): Int = when (mode) {
        GridMode.CLASSIC_9X9 -> clues9x9
        GridMode.MINI_6X6 -> clues6x6
    }
}

data class SudokuPuzzle(
    val givens: List<Int>,
    val solution: List<Int>,
    val difficulty: Difficulty,
    val gridMode: GridMode,
    val isDaily: Boolean = false
)

object SudokuEngine {

    fun generate(
        difficulty: Difficulty,
        gridMode: GridMode = GridMode.CLASSIC_9X9,
        random: Random = Random.Default,
        isDaily: Boolean = false
    ): SudokuPuzzle {
        val solution = generateFullBoard(gridMode, random)
        val puzzle = solution.copyOf()
        val total = gridMode.totalCells
        val indices = (0 until total).shuffled(random)
        val targetRemovals = total - difficulty.targetClues(gridMode)
        var removed = 0

        for (index in indices) {
            if (removed >= targetRemovals) break
            val backup = puzzle[index]
            puzzle[index] = 0
            if (countSolutions(puzzle, gridMode, limit = 2) == 1) {
                removed++
            } else {
                puzzle[index] = backup
            }
        }

        return SudokuPuzzle(
            givens = puzzle.toList(),
            solution = solution.toList(),
            difficulty = difficulty,
            gridMode = gridMode,
            isDaily = isDaily
        )
    }

    fun findConflicts(values: List<Int>, mode: GridMode): Set<Int> {
        val n = mode.size
        val conflicts = HashSet<Int>()

        // Строки
        for (r in 0 until n) {
            val seen = IntArray(n + 1) { -1 }
            for (c in 0 until n) {
                val idx = r * n + c
                val v = values[idx]
                if (v in 1..n) {
                    val prev = seen[v]
                    if (prev != -1) {
                        conflicts.add(prev)
                        conflicts.add(idx)
                    } else {
                        seen[v] = idx
                    }
                }
            }
        }

        // Столбцы
        for (c in 0 until n) {
            val seen = IntArray(n + 1) { -1 }
            for (r in 0 until n) {
                val idx = r * n + c
                val v = values[idx]
                if (v in 1..n) {
                    val prev = seen[v]
                    if (prev != -1) {
                        conflicts.add(prev)
                        conflicts.add(idx)
                    } else {
                        seen[v] = idx
                    }
                }
            }
        }

        // Блоки (3×3 для 9×9 или 2×3 для 6×6)
        val boxRowsCount = n / mode.boxRows
        val boxColsCount = n / mode.boxCols
        for (br in 0 until boxRowsCount) {
            for (bc in 0 until boxColsCount) {
                val seen = IntArray(n + 1) { -1 }
                for (dr in 0 until mode.boxRows) {
                    for (dc in 0 until mode.boxCols) {
                        val r = br * mode.boxRows + dr
                        val c = bc * mode.boxCols + dc
                        val idx = r * n + c
                        val v = values[idx]
                        if (v in 1..n) {
                            val prev = seen[v]
                            if (prev != -1) {
                                conflicts.add(prev)
                                conflicts.add(idx)
                            } else {
                                seen[v] = idx
                            }
                        }
                    }
                }
            }
        }

        return conflicts
    }

    fun computeAutoNotes(values: List<Int>, mode: GridMode): List<Int> {
        val n = mode.size
        val rowMask = IntArray(n)
        val colMask = IntArray(n)
        val boxMask = IntArray(n)

        for (i in 0 until mode.totalCells) {
            val v = values[i]
            if (v in 1..n) {
                val r = i / n
                val c = i % n
                val b = mode.boxIndex(r, c)
                val bit = 1 shl (v - 1)
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
            }
        }

        return List(mode.totalCells) { idx ->
            if (values[idx] != 0) {
                0
            } else {
                val r = idx / n
                val c = idx % n
                val b = mode.boxIndex(r, c)
                val used = rowMask[r] or colMask[c] or boxMask[b]
                mode.allDigitsMask and used.inv()
            }
        }
    }

    private fun generateFullBoard(mode: GridMode, random: Random): IntArray {
        val n = mode.size
        val grid = IntArray(mode.totalCells)
        val rowMask = IntArray(n)
        val colMask = IntArray(n)
        val boxMask = IntArray(n)

        if (mode == GridMode.CLASSIC_9X9) {
            for (box in 0 until 3) {
                val digits = (1..9).shuffled(random)
                var dIdx = 0
                val startRow = box * 3
                val startCol = box * 3
                for (dr in 0 until 3) {
                    for (dc in 0 until 3) {
                        val r = startRow + dr
                        val c = startCol + dc
                        val d = digits[dIdx++]
                        val bit = 1 shl (d - 1)
                        grid[r * 9 + c] = d
                        rowMask[r] = rowMask[r] or bit
                        colMask[c] = colMask[c] or bit
                        boxMask[mode.boxIndex(r, c)] = boxMask[mode.boxIndex(r, c)] or bit
                    }
                }
            }
        }

        fillRemaining(grid, mode, rowMask, colMask, boxMask, random)
        return grid
    }

    private fun fillRemaining(
        grid: IntArray,
        mode: GridMode,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
        random: Random
    ): Boolean {
        val n = mode.size
        var bestIdx = -1
        var bestCandidates = 0
        var minCount = n + 1

        for (i in 0 until mode.totalCells) {
            if (grid[i] != 0) continue
            val r = i / n
            val c = i % n
            val b = mode.boxIndex(r, c)
            val used = rowMask[r] or colMask[c] or boxMask[b]
            val candidates = mode.allDigitsMask and used.inv()
            val count = Integer.bitCount(candidates)
            if (count == 0) return false
            if (count < minCount) {
                minCount = count
                bestIdx = i
                bestCandidates = candidates
                if (count == 1) break
            }
        }

        if (bestIdx == -1) return true

        val r = bestIdx / n
        val c = bestIdx % n
        val b = mode.boxIndex(r, c)

        val candidateList = ArrayList<Int>(minCount)
        for (d in 1..n) {
            if ((bestCandidates and (1 shl (d - 1))) != 0) {
                candidateList.add(d)
            }
        }
        candidateList.shuffle(random)

        for (d in candidateList) {
            val bit = 1 shl (d - 1)
            grid[bestIdx] = d
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit

            if (fillRemaining(grid, mode, rowMask, colMask, boxMask, random)) return true

            grid[bestIdx] = 0
            rowMask[r] = rowMask[r] xor bit
            colMask[c] = colMask[c] xor bit
            boxMask[b] = boxMask[b] xor bit
        }
        return false
    }

    private fun countSolutions(grid: IntArray, mode: GridMode, limit: Int): Int {
        val n = mode.size
        val work = grid.copyOf()
        val rowMask = IntArray(n)
        val colMask = IntArray(n)
        val boxMask = IntArray(n)

        for (i in 0 until mode.totalCells) {
            val v = work[i]
            if (v in 1..n) {
                val r = i / n
                val c = i % n
                val b = mode.boxIndex(r, c)
                val bit = 1 shl (v - 1)
                if ((rowMask[r] and bit) != 0 ||
                    (colMask[c] and bit) != 0 ||
                    (boxMask[b] and bit) != 0
                ) {
                    return 0
                }
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
            }
        }

        var solutions = 0

        fun dfs() {
            if (solutions >= limit) return

            var bestIdx = -1
            var bestCandidates = 0
            var minCount = n + 1

            for (i in 0 until mode.totalCells) {
                if (work[i] != 0) continue
                val r = i / n
                val c = i % n
                val b = mode.boxIndex(r, c)
                val used = rowMask[r] or colMask[c] or boxMask[b]
                val candidates = mode.allDigitsMask and used.inv()
                val count = Integer.bitCount(candidates)
                if (count == 0) return
                if (count < minCount) {
                    minCount = count
                    bestIdx = i
                    bestCandidates = candidates
                    if (count == 1) break
                }
            }

            if (bestIdx == -1) {
                solutions++
                return
            }

            val r = bestIdx / n
            val c = bestIdx % n
            val b = mode.boxIndex(r, c)

            var mask = bestCandidates
            while (mask != 0) {
                val bit = mask and -mask
                val digit = Integer.numberOfTrailingZeros(bit) + 1
                work[bestIdx] = digit
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit

                dfs()

                work[bestIdx] = 0
                rowMask[r] = rowMask[r] xor bit
                colMask[c] = colMask[c] xor bit
                boxMask[b] = boxMask[b] xor bit

                if (solutions >= limit) return
                mask = mask xor bit
            }
        }

        dfs()
        return solutions
    }
}
