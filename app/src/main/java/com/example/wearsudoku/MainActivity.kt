package com.example.wearsudoku

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import kotlinx.coroutines.delay

private object SudokuColors {
    val Background = Color(0xFF000000)
    val SurfaceCard = Color(0xFF12161C)
    val SurfaceButton = Color(0xFF1B222C)
    val SurfaceButtonActive = Color(0xFF213C59)
    val CardBorder = Color(0xFF2C3542)

    val ThinGridLine = Color(0xFF262A30)
    val ThickGridLine = Color(0xFF5D6875)

    val PeerHighlight = Color(0xFF131A22)
    val SameDigitHighlight = Color(0xFF1D3147)
    val SelectedCell = Color(0xFF254160)
    val SelectedBorder = Color(0xFF7AB8FF)
    val ConflictBg = Color(0xFF2E1418)

    val GivenText = Color(0xFFE8EAED)
    val PlayerText = Color(0xFF7AB8FF)
    val ConflictText = Color(0xFFFF6B6B)
    val NoteText = Color(0xFF8C97A6)
    val MutedText = Color(0xFF9AA4B2)
    val AccentGold = Color(0xFFFFD166)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                SudokuWearApp()
            }
        }
    }
}

@Composable
fun SudokuWearApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember {
        SudokuController(
            storage = SudokuStorage(context),
            scope = scope
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isForeground = false
                    controller.persistNow()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.persistNow()
        }
    }

    val state = controller.uiState

    LaunchedEffect(isForeground, state.isWon, state.isGenerating, state.isMenuOpen) {
        while (isForeground && !state.isWon && !state.isGenerating && !state.isMenuOpen) {
            delay(1000L)
            controller.tickTimer()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SudokuColors.Background)
    ) {
        val screenDiameter = min(maxWidth, maxHeight)
        val boardSize = screenDiameter * 0.675f
        val arcHeight = (screenDiameter - boardSize) / 2f

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .height(arcHeight)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            TopArcBar(
                elapsedSeconds = state.elapsedSeconds,
                onMenuClick = controller::openMenu
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(boardSize),
            contentAlignment = Alignment.Center
        ) {
            if (state.isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    indicatorColor = SudokuColors.PlayerText,
                    trackColor = SudokuColors.ThinGridLine,
                    strokeWidth = 2.5.dp
                )
            } else {
                SudokuBoard(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                    onCellHover = controller::hoverCell,
                    onCellRelease = controller::releaseOnCell
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .height(arcHeight)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BottomArcBar(
                canUndo = state.canUndo && !state.isWon && !state.isGenerating,
                isNotesMode = state.isNotesMode,
                onUndoClick = controller::undo,
                onNotesToggle = controller::toggleNotesMode
            )
        }

        if (state.isPickerOpen && !state.isWon && !state.isMenuOpen) {
            NumberPickerOverlay(
                isNotesMode = state.isNotesMode,
                digitCounts = state.digitCounts,
                onDigitClick = controller::inputDigit,
                onToggleNotes = controller::toggleNotesMode,
                onEraseClick = controller::eraseSelectedCell,
                onCloseClick = controller::closePicker
            )
        }

        if (state.isMenuOpen) {
            MenuOverlay(
                currentDifficulty = state.difficulty,
                onSelectDifficulty = controller::startNewGame,
                onClose = controller::closeMenu
            )
        }

        if (state.isWon && !state.isMenuOpen) {
            VictoryOverlay(
                elapsedSeconds = state.elapsedSeconds,
                difficulty = state.difficulty,
                onNewGameClick = controller::openMenu
            )
        }
    }
}

@Composable
private fun TopArcBar(
    elapsedSeconds: Long,
    onMenuClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Text(
            text = formatTime(elapsedSeconds),
            color = SudokuColors.MutedText,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            )
        )
        CompactArcIconButton(
            icon = Icons.Rounded.Menu,
            contentDescription = "Меню",
            active = false,
            enabled = true,
            onClick = onMenuClick
        )
    }
}

@Composable
private fun BottomArcBar(
    canUndo: Boolean,
    isNotesMode: Boolean,
    onUndoClick: () -> Unit,
    onNotesToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(bottom = 4.dp)
    ) {
        CompactArcIconButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            contentDescription = "Отменить ход",
            active = false,
            enabled = canUndo,
            onClick = onUndoClick
        )
        CompactArcIconButton(
            icon = Icons.Rounded.Edit,
            contentDescription = "Заметки",
            active = isNotesMode,
            enabled = true,
            onClick = onNotesToggle
        )
    }
}

@Composable
private fun CompactArcIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (active) SudokuColors.SurfaceButtonActive else SudokuColors.SurfaceButton
    val iconColor = when {
        !enabled -> SudokuColors.MutedText.copy(alpha = 0.3f)
        active -> SudokuColors.PlayerText
        else -> SudokuColors.GivenText
    }
    val borderColor = if (active) SudokuColors.PlayerText else SudokuColors.CardBorder

    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun SudokuBoard(
    state: GameUiState,
    modifier: Modifier = Modifier,
    onCellHover: (CellPos?) -> Unit,
    onCellRelease: (CellPos) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val latestOnHover by rememberUpdatedState(onCellHover)
    val latestOnRelease by rememberUpdatedState(onCellRelease)

    val givenPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = SudokuColors.GivenText.toArgb()
        }
    }
    val playerPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            color = SudokuColors.PlayerText.toArgb()
        }
    }
    val conflictPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = SudokuColors.ConflictText.toArgb()
        }
    }
    val notePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            color = SudokuColors.NoteText.toArgb()
        }
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()

                var lastCell: CellPos? = offsetToCellClamped(down.position, size)
                var cancelled = false
                latestOnHover(lastCell)

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    change.consume()

                    val pos = change.position
                    val cancelMargin = 24.dp.toPx()
                    val isFarOutside = pos.x < -cancelMargin ||
                        pos.y < -cancelMargin ||
                        pos.x > size.width + cancelMargin ||
                        pos.y > size.height + cancelMargin

                    if (isFarOutside) {
                        if (!cancelled) {
                            cancelled = true
                            lastCell = null
                            latestOnHover(null)
                        }
                    } else {
                        cancelled = false
                        val hovered = offsetToCellClamped(pos, size)
                        if (hovered != lastCell) {
                            lastCell = hovered
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnHover(hovered)
                        }
                    }
                }

                val target = lastCell
                if (!cancelled && target != null) {
                    latestOnRelease(target)
                }
            }
        }
    ) {
        val boardPx = size.minDimension
        val cellPx = boardPx / 9f
        val selected = state.selectedCell
        val selectedDigit = selected?.let { state.values[it.index] } ?: 0

        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val idx = r * 9 + c
                val value = state.values[idx]
                val isSelected = selected != null && selected.row == r && selected.col == c
                val isConflict = idx in state.conflicts
                val isSameDigit = selectedDigit in 1..9 && value == selectedDigit && !isSelected
                val isPeer = selected != null && !isSelected && (
                    selected.row == r ||
                        selected.col == c ||
                        selected.box == (r / 3) * 3 + (c / 3)
                    )

                val fillColor = when {
                    isSelected -> SudokuColors.SelectedCell
                    isConflict -> SudokuColors.ConflictBg
                    isSameDigit -> SudokuColors.SameDigitHighlight
                    isPeer -> SudokuColors.PeerHighlight
                    else -> null
                }

                if (fillColor != null) {
                    drawRect(
                        color = fillColor,
                        topLeft = Offset(c * cellPx, r * cellPx),
                        size = Size(cellPx, cellPx)
                    )
                }
            }
        }

        val thinStroke = 0.7.dp.toPx()
        val thickStroke = 1.4.dp.toPx()

        for (i in 1 until 9) {
            if (i % 3 == 0) continue
            val pos = i * cellPx
            drawLine(
                color = SudokuColors.ThinGridLine,
                start = Offset(pos, 0f),
                end = Offset(pos, boardPx),
                strokeWidth = thinStroke
            )
            drawLine(
                color = SudokuColors.ThinGridLine,
                start = Offset(0f, pos),
                end = Offset(boardPx, pos),
                strokeWidth = thinStroke
            )
        }

        for (i in 3..6 step 3) {
            val pos = i * cellPx
            drawLine(
                color = SudokuColors.ThickGridLine,
                start = Offset(pos, 0f),
                end = Offset(pos, boardPx),
                strokeWidth = thickStroke
            )
            drawLine(
                color = SudokuColors.ThickGridLine,
                start = Offset(0f, pos),
                end = Offset(boardPx, pos),
                strokeWidth = thickStroke
            )
        }

        drawRect(
            color = SudokuColors.ThickGridLine,
            topLeft = Offset(thickStroke / 2f, thickStroke / 2f),
            size = Size(boardPx - thickStroke, boardPx - thickStroke),
            style = Stroke(width = thickStroke)
        )

        if (selected != null) {
            val stroke = 1.2.dp.toPx()
            drawRect(
                color = SudokuColors.SelectedBorder,
                topLeft = Offset(selected.col * cellPx + stroke / 2f, selected.row * cellPx + stroke / 2f),
                size = Size(cellPx - stroke, cellPx - stroke),
                style = Stroke(width = stroke)
            )
        }

        val mainTextSize = cellPx * 0.66f
        val noteTextSize = cellPx * 0.28f
        givenPaint.textSize = mainTextSize
        playerPaint.textSize = mainTextSize
        conflictPaint.textSize = mainTextSize
        notePaint.textSize = noteTextSize

        val mainBaselineOffset = -(givenPaint.fontMetrics.ascent + givenPaint.fontMetrics.descent) / 2f
        val noteBaselineOffset = -(notePaint.fontMetrics.ascent + notePaint.fontMetrics.descent) / 2f
        val subCell = cellPx / 3f

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            for (r in 0 until 9) {
                for (c in 0 until 9) {
                    val idx = r * 9 + c
                    val value = state.values[idx]
                    val left = c * cellPx
                    val top = r * cellPx

                    if (value in 1..9) {
                        val paint = when {
                            idx in state.conflicts -> conflictPaint
                            state.givens[idx] != 0 -> givenPaint
                            else -> playerPaint
                        }
                        native.drawText(
                            value.toString(),
                            left + cellPx / 2f,
                            top + cellPx / 2f + mainBaselineOffset,
                            paint
                        )
                    } else {
                        val mask = state.notes[idx]
                        if (mask != 0) {
                            for (d in 1..9) {
                                if ((mask and (1 shl (d - 1))) != 0) {
                                    val nr = (d - 1) / 3
                                    val nc = (d - 1) % 3
                                    val cx = left + nc * subCell + subCell / 2f
                                    val cy = top + nr * subCell + subCell / 2f + noteBaselineOffset
                                    native.drawText(d.toString(), cx, cy, notePaint)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun offsetToCellClamped(offset: Offset, size: IntSize): CellPos {
    val cellW = (size.width / 9f).coerceAtLeast(1f)
    val cellH = (size.height / 9f).coerceAtLeast(1f)
    val col = (offset.x / cellW).toInt().coerceIn(0, 8)
    val row = (offset.y / cellH).toInt().coerceIn(0, 8)
    return CellPos(row = row, col = col)
}

@Composable
private fun NumberPickerOverlay(
    isNotesMode: Boolean,
    digitCounts: List<Int>,
    onDigitClick: (Int) -> Unit,
    onToggleNotes: () -> Unit,
    onEraseClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCloseClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(SudokuColors.SurfaceCard.copy(alpha = 0.96f))
                .border(1.dp, SudokuColors.CardBorder, RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isNotesMode) SudokuColors.SurfaceButtonActive
                        else SudokuColors.SurfaceButton
                    )
                    .clickable(onClick = onToggleNotes)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isNotesMode) "Заметки: ВКЛ" else "Ввод цифры",
                    fontSize = 10.sp,
                    color = if (isNotesMode) SudokuColors.PlayerText else SudokuColors.MutedText,
                    fontWeight = FontWeight.Medium
                )
            }

            for (row in 0 until 3) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (col in 0 until 3) {
                        val digit = row * 3 + col + 1
                        val isCompleted = digitCounts.getOrElse(digit) { 0 } >= 9
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .alpha(if (isCompleted) 0.28f else 1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(SudokuColors.SurfaceButton)
                                .border(
                                    width = 0.8.dp,
                                    color = SudokuColors.CardBorder,
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable { onDigitClick(digit) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = digit.toString(),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isNotesMode) SudokuColors.NoteText else SudokuColors.PlayerText
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                PickerActionButton(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    label = "Стереть",
                    tint = SudokuColors.ConflictText,
                    onClick = onEraseClick
                )
                PickerActionButton(
                    icon = Icons.Rounded.Close,
                    label = "Закрыть",
                    tint = SudokuColors.MutedText,
                    onClick = onCloseClick
                )
            }
        }
    }
}

@Composable
private fun PickerActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(SudokuColors.SurfaceButton)
            .border(0.8.dp, SudokuColors.CardBorder, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = SudokuColors.GivenText
        )
    }
}

@Composable
private fun MenuOverlay(
    currentDifficulty: Difficulty,
    onSelectDifficulty: (Difficulty) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Новая игра",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = SudokuColors.GivenText
            )

            Difficulty.entries.forEach { diff ->
                val isCurrent = diff == currentDifficulty
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (isCurrent) SudokuColors.SurfaceButtonActive
                            else SudokuColors.SurfaceButton
                        )
                        .border(
                            width = 1.dp,
                            color = if (isCurrent) SudokuColors.PlayerText else SudokuColors.CardBorder,
                            shape = RoundedCornerShape(15.dp)
                        )
                        .clickable { onSelectDifficulty(diff) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = diff.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isCurrent) SudokuColors.PlayerText else SudokuColors.GivenText
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Продолжить",
                    fontSize = 11.sp,
                    color = SudokuColors.MutedText
                )
            }
        }
    }
}

@Composable
private fun VictoryOverlay(
    elapsedSeconds: Long,
    difficulty: Difficulty,
    onNewGameClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(20.dp))
                .background(SudokuColors.SurfaceCard)
                .border(1.dp, SudokuColors.CardBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "Победа",
                tint = SudokuColors.AccentGold,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = "Судоку решено!",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SudokuColors.GivenText,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${difficulty.label} • ${formatTime(elapsedSeconds)}",
                fontSize = 12.sp,
                color = SudokuColors.PlayerText,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SudokuColors.SurfaceButtonActive)
                    .border(1.dp, SudokuColors.PlayerText, RoundedCornerShape(16.dp))
                    .clickable(onClick = onNewGameClick)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = SudokuColors.PlayerText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Новая игра",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SudokuColors.GivenText
                )
            }
        }
    }
}

private fun formatTime(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
