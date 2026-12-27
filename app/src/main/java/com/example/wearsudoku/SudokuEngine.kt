package com.example.wearsudoku

import kotlin.random.Random

enum class Difficulty(val label: String, val targetClues: Int) {
    EASY("Лёгкий", 40),
    MEDIUM("Средний", 32),
    HARD("Сложный", 26)
}

data class SudokuPuzzle(
    val givens: List<Int>,
    val solution: List<Int>,
    val difficulty: Difficulty
)

object SudokuEngine {

    private const val ALL_DIGITS_MASK = 0x1FF

    fun generate(difficulty: Difficulty, random: Random = Random.Default): SudokuPuzzle {
        val solution = generateFullBoard(random)
        val puzzle = solution.copyOf()
        val indices = (0 until 81).shuffled(random)
        val targetRemovals = 81 - difficulty.targetClues
        var removed = 0

        for (index in indices) {
            if (removed >= targetRemovals) break
            val backup = puzzle[index]
            puzzle[index] = 0
            if (countSolutions(puzzle, limit = 2) == 1) {
                removed++
            } else {
                puzzle[index] = backup
            }
        }

        return SudokuPuzzle(
            givens = puzzle.toList(),
            solution = solution.toList(),
            difficulty = difficulty
        )
    }

    fun findConflicts(values: List<Int>): Set<Int> {
        val conflicts = HashSet<Int>()

        for (r in 0 until 9) {
            val seen = IntArray(10) { -1 }
            for (c in 0 until 9) {
                val idx = r * 9 + c
                val v = values[idx]
                if (v in 1..9) {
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

        for (c in 0 until 9) {
            val seen = IntArray(10) { -1 }
            for (r in 0 until 9) {
                val idx = r * 9 + c
                val v = values[idx]
                if (v in 1..9) {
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

        for (boxRow in 0 until 3) {
            for (boxCol in 0 until 3) {
                val seen = IntArray(10) { -1 }
                for (dr in 0 until 3) {
                    for (dc in 0 until 3) {
                        val r = boxRow * 3 + dr
                        val c = boxCol * 3 + dc
                        val idx = r * 9 + c
                        val v = values[idx]
                        if (v in 1..9) {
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

    private fun generateFullBoard(random: Random): IntArray {
        val grid = IntArray(81)
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)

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
                    boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] or bit
                }
            }
        }

        fillRemaining(grid, rowMask, colMask, boxMask, random)
        return grid
    }

    private fun fillRemaining(
        grid: IntArray,
        rowMask: IntArray,
        colMask: IntArray,
        boxMask: IntArray,
        random: Random
    ): Boolean {
        var bestIdx = -1
        var bestCandidates = 0
        var minCount = 10

        for (i in 0 until 81) {
            if (grid[i] != 0) continue
            val r = i / 9
            val c = i % 9
            val b = boxIndex(r, c)
            val used = rowMask[r] or colMask[c] or boxMask[b]
            val candidates = ALL_DIGITS_MASK and used.inv()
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

        val r = bestIdx / 9
        val c = bestIdx % 9
        val b = boxIndex(r, c)

        val candidateList = ArrayList<Int>(minCount)
        for (d in 1..9) {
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

            if (fillRemaining(grid, rowMask, colMask, boxMask, random)) return true

            grid[bestIdx] = 0
            rowMask[r] = rowMask[r] xor bit
            colMask[c] = colMask[c] xor bit
            boxMask[b] = boxMask[b] xor bit
        }
        return false
    }

    private fun countSolutions(grid: IntArray, limit: Int): Int {
        val work = grid.copyOf()
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)

        for (i in 0 until 81) {
            val v = work[i]
            if (v in 1..9) {
                val r = i / 9
                val c = i % 9
                val b = boxIndex(r, c)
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
            var minCount = 10

            for (i in 0 until 81) {
                if (work[i] != 0) continue
                val r = i / 9
                val c = i % 9
                val b = boxIndex(r, c)
                val used = rowMask[r] or colMask[c] or boxMask[b]
                val candidates = ALL_DIGITS_MASK and used.inv()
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

            val r = bestIdx / 9
            val c = bestIdx % 9
            val b = boxIndex(r, c)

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

    private fun boxIndex(row: Int, col: Int): Int = (row / 3) * 3 + (col / 3)
}
