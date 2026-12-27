package com.example.wearsudoku

import android.app.Activity
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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

private data class SudokuPalette(
    val outerBg: Color,
    val cellBgLight: Color,
    val cellBgAltBox: Color,
    val peerHighlight: Color,
    val sameDigitHighlight: Color,
    val selectedCell: Color,
    val selectedBorder: Color,
    val conflictBg: Color,
    val thinGridLine: Color,
    val thickGridLine: Color,
    val givenText: Color,
    val playerText: Color,
    val conflictText: Color,
    val noteText: Color,
    val chromeSurface: Color,
    val chromeActive: Color,
    val chromeBorder: Color,
    val chromeAccent: Color,
    val chromeText: Color,
    val chromeMuted: Color,
    val dangerRed: Color,
    val gold: Color,
    val emerald: Color
)

private val WhiteBoardPalette = SudokuPalette(
    outerBg = Color(0xFF000000),
    cellBgLight = Color(0xFFFFFFFF),
    cellBgAltBox = Color(0xFFF1F5F9),
    peerHighlight = Color(0xFFE0F2FE),
    sameDigitHighlight = Color(0xFFBAE6FD),
    selectedCell = Color(0xFF93C5FD),
    selectedBorder = Color(0xFF1D4ED8),
    conflictBg = Color(0xFFFEE2E2),
    thinGridLine = Color(0xFFCBD5E1),
    thickGridLine = Color(0xFF334155),
    givenText = Color(0xFF0F172A),
    playerText = Color(0xFF1D4ED8),
    conflictText = Color(0xFFDC2626),
    noteText = Color(0xFF64748B),
    chromeSurface = Color(0xFF171C24),
    chromeActive = Color(0xFF1D4ED8),
    chromeBorder = Color(0xFF2D3748),
    chromeAccent = Color(0xFF60A5FA),
    chromeText = Color(0xFFF8FAFC),
    chromeMuted = Color(0xFF94A3B8),
    dangerRed = Color(0xFFF87171),
    gold = Color(0xFFFBBF24),
    emerald = Color(0xFF34D399)
)

private val AmoledDarkPalette = SudokuPalette(
    outerBg = Color(0xFF000000),
    cellBgLight = Color(0xFF05070A),
    cellBgAltBox = Color(0xFF0E131B),
    peerHighlight = Color(0xFF15202E),
    sameDigitHighlight = Color(0xFF1F3854),
    selectedCell = Color(0xFF27496D),
    selectedBorder = Color(0xFF7AB8FF),
    conflictBg = Color(0xFF331419),
    thinGridLine = Color(0xFF252C36),
    thickGridLine = Color(0xFF64748B),
    givenText = Color(0xFFE8EAED),
    playerText = Color(0xFF7AB8FF),
    conflictText = Color(0xFFFF6B6B),
    noteText = Color(0xFF8C97A6),
    chromeSurface = Color(0xFF161B22),
    chromeActive = Color(0xFF214266),
    chromeBorder = Color(0xFF2C3542),
    chromeAccent = Color(0xFF7AB8FF),
    chromeText = Color(0xFFE8EAED),
    chromeMuted = Color(0xFF94A3B8),
    dangerRed = Color(0xFFFF6B6B),
    gold = Color(0xFFFFD166),
    emerald = Color(0xFF34D399)
)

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
    val haptic = LocalHapticFeedback.current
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
    val palette = if (state.boardTheme == BoardTheme.WHITE) WhiteBoardPalette else AmoledDarkPalette

    // Не гасить экран часов во время активной партии
    DisposableEffect(state.keepScreenOn, isForeground, state.isWon, state.isGameOver, state.isMenuOpen) {
        val window = (context as? Activity)?.window
        val shouldKeepAwake = state.keepScreenOn && isForeground && !state.isWon && !state.isGameOver && !state.isMenuOpen
        if (shouldKeepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val focusRequester = remember { FocusRequester() }
    var rotaryAccumulator by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.isMenuOpen, state.isWon, state.isGameOver) {
        if (!state.isMenuOpen && !state.isWon && !state.isGameOver) {
            focusRequester.requestFocus()
        }
    }

    LaunchedEffect(isForeground, state.isWon, state.isGameOver, state.isGenerating, state.isMenuOpen) {
        while (isForeground && !state.isWon && !state.isGameOver && !state.isGenerating && !state.isMenuOpen) {
            delay(1000L)
            controller.tickTimer()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.outerBg)
            .focusRequester(focusRequester)
            .onRotaryScrollEvent { event ->
                rotaryAccumulator += event.verticalScrollPixels
                val threshold = 48f
                if (rotaryAccumulator >= threshold) {
                    rotaryAccumulator = 0f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controller.stepActiveDigit(+1)
                } else if (rotaryAccumulator <= -threshold) {
                    rotaryAccumulator = 0f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controller.stepActiveDigit(-1)
                }
                true
            }
            .focusable()
    ) {
        val d = min(maxWidth, maxHeight)
        val boardSize = d * 0.565f
        val boardOffsetY = -d * 0.052f
        val topBarOffsetY = -d * 0.392f
        val row1OffsetY = d * 0.286f
        val row2OffsetY = d * 0.386f
        val digitBtnWidth = d * 0.098f
        val digitBtnHeight = d * 0.088f
        val maxDigit = state.gridMode.size

        // 1. Верхняя дуга: Undo | Таймер + Жизни + Меню | Заметки
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = topBarOffsetY),
            contentAlignment = Alignment.Center
        ) {
            TopArcBar(
                state = state,
                palette = palette,
                buttonSize = d * 0.096f,
                onUndoClick = controller::undo,
                onMenuClick = controller::openMenu,
                onNotesToggle = controller::toggleNotesMode
            )
        }

        // 2. Поле (9×9 или 6×6)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = boardOffsetY)
                .size(boardSize),
            contentAlignment = Alignment.Center
        ) {
            if (state.isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    indicatorColor = palette.chromeAccent,
                    trackColor = palette.chromeBorder,
                    strokeWidth = 2.5.dp
                )
            } else {
                SudokuBoard(
                    state = state,
                    palette = palette,
                    modifier = Modifier.fillMaxSize(),
                    onCellHover = controller::hoverCell,
                    onCellRelease = controller::releaseOnCell
                )
            }
        }

        // 3. Нижняя постоянная панель цифр со счётчиком оставшихся копий
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = row1OffsetY),
            horizontalArrangement = Arrangement.spacedBy(d * 0.011f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (digit in 1..6) {
                val remaining = (maxDigit - state.digitCounts.getOrElse(digit) { 0 }).coerceAtLeast(0)
                DigitKeyButton(
                    digit = digit,
                    remaining = remaining,
                    isActive = state.activeDigit == digit && !state.isEraseBrush,
                    isCompleted = digit in state.completedDigits,
                    isNotesMode = state.isNotesMode,
                    palette = palette,
                    width = digitBtnWidth,
                    height = digitBtnHeight,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        controller.onDigitButtonClick(digit)
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = row2OffsetY),
            horizontalArrangement = Arrangement.spacedBy(d * 0.013f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.gridMode == GridMode.CLASSIC_9X9) {
                for (digit in 7..9) {
                    val remaining = (maxDigit - state.digitCounts.getOrElse(digit) { 0 }).coerceAtLeast(0)
                    DigitKeyButton(
                        digit = digit,
                        remaining = remaining,
                        isActive = state.activeDigit == digit && !state.isEraseBrush,
                        isCompleted = digit in state.completedDigits,
                        isNotesMode = state.isNotesMode,
                        palette = palette,
                        width = digitBtnWidth,
                        height = digitBtnHeight,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            controller.onDigitButtonClick(digit)
                        }
                    )
                }
            }
            EraseKeyButton(
                isActive = state.isEraseBrush,
                palette = palette,
                width = if (state.gridMode == GridMode.MINI_6X6) digitBtnWidth * 2.2f else digitBtnWidth,
                height = digitBtnHeight,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controller.onEraseButtonClick()
                }
            )
        }

        // 4. Меню
        if (state.isMenuOpen) {
            MenuOverlay(
                state = state,
                palette = palette,
                onStartDaily = controller::startDailyPuzzle,
                onSelectDifficulty = { diff -> controller.startNewGame(diff, state.gridMode) },
                onSwitchGridMode = { mode -> controller.startNewGame(state.difficulty, mode) },
                onToggleLives = controller::toggleLivesMode,
                onToggleTheme = controller::toggleTheme,
                onToggleKeepAwake = controller::toggleKeepScreenOn,
                onAutoNotes = controller::fillAutoNotes,
                onHintClick = controller::applyHint,
                onClose = controller::closeMenu
            )
        }

        // 5. Экран поражения (при 3 ошибках в режиме с жизнями)
        if (state.isGameOver && !state.isMenuOpen) {
            GameOverOverlay(
                palette = palette,
                onContinueNoLives = controller::continueWithoutLives,
                onNewGameClick = controller::openMenu
            )
        }

        // 6. Экран победы
        if (state.isWon && !state.isMenuOpen) {
            VictoryOverlay(
                state = state,
                palette = palette,
                onNewGameClick = controller::openMenu
            )
        }
    }
}

@Composable
private fun TopArcBar(
    state: GameUiState,
    palette: SudokuPalette,
    buttonSize: Dp,
    onUndoClick: () -> Unit,
    onMenuClick: () -> Unit,
    onNotesToggle: () -> Unit
) {
    val hover = state.hoveredCell
    if (hover != null) {
        val idx = hover.index(state.gridMode.size)
        val hoverText = when {
            state.givens[idx] != 0 -> "Цифра ${state.givens[idx]}"
            state.isEraseBrush -> "Стереть"
            state.activeDigit != null && state.isNotesMode -> "Заметка ${state.activeDigit}"
            state.activeDigit != null && state.values[idx] == state.activeDigit -> "Убрать ${state.activeDigit}"
            state.activeDigit != null -> "Ставим ${state.activeDigit}"
            else -> "Клетка ${hover.row + 1}:${hover.col + 1}"
        }
        Box(
            modifier = Modifier
                .height(buttonSize)
                .clip(RoundedCornerShape(50))
                .background(palette.chromeSurface)
                .border(1.dp, palette.chromeAccent, RoundedCornerShape(50))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = hoverText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.chromeText
            )
        }
        return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        RoundIconButton(
            iconRes = R.drawable.ic_undo,
            contentDescription = "Отменить ход",
            size = buttonSize,
            active = false,
            enabled = state.canUndo && !state.isWon && !state.isGameOver && !state.isGenerating,
            palette = palette,
            onClick = onUndoClick
        )

        // Капсула: таймер + (сердечки жизней) + иконка меню
        Column(
            modifier = Modifier
                .height(buttonSize)
                .clip(RoundedCornerShape(50))
                .background(palette.chromeSurface)
                .border(0.9.dp, palette.chromeBorder, RoundedCornerShape(50))
                .clickable(onClick = onMenuClick)
                .padding(horizontal = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = formatTime(state.elapsedSeconds),
                    color = palette.chromeText,
                    style = TextStyle(
                        fontSize = if (state.isLivesMode) 9.sp else 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    )
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_menu),
                    contentDescription = "Меню",
                    tint = palette.chromeMuted,
                    modifier = Modifier.size(9.5.dp)
                )
            }
            if (state.isLivesMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val livesLeft = (state.maxMistakes - state.mistakes).coerceAtLeast(0)
                    for (i in 0 until state.maxMistakes) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_heart),
                            contentDescription = null,
                            tint = if (i < livesLeft) palette.dangerRed else palette.chromeMuted.copy(alpha = 0.25f),
                            modifier = Modifier.size(6.5.dp)
                        )
                    }
                }
            }
        }

        RoundIconButton(
            iconRes = R.drawable.ic_notes,
            contentDescription = "Заметки",
            size = buttonSize,
            active = state.isNotesMode,
            enabled = !state.isWon && !state.isGameOver && !state.isGenerating,
            palette = palette,
            onClick = onNotesToggle
        )
    }
}

@Composable
private fun RoundIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    size: Dp,
    active: Boolean,
    enabled: Boolean,
    palette: SudokuPalette,
    onClick: () -> Unit
) {
    val bgColor = if (active) palette.chromeActive else palette.chromeSurface
    val borderColor = if (active) palette.chromeAccent else palette.chromeBorder
    val tint = when {
        !enabled -> palette.chromeMuted.copy(alpha = 0.3f)
        active -> Color.White
        else -> palette.chromeText
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(0.9.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
private fun DigitKeyButton(
    digit: Int,
    remaining: Int,
    isActive: Boolean,
    isCompleted: Boolean,
    isNotesMode: Boolean,
    palette: SudokuPalette,
    width: Dp,
    height: Dp,
    onClick: () -> Unit
) {
    val bgColor = if (isActive) palette.chromeActive else palette.chromeSurface
    val borderColor = if (isActive) palette.chromeAccent else palette.chromeBorder
    val textColor = when {
        isActive -> Color.White
        isNotesMode -> palette.chromeMuted
        else -> palette.chromeText
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .alpha(if (isCompleted && !isActive) 0.26f else 1f)
            .clip(RoundedCornerShape(7.dp))
            .background(bgColor)
            .border(
                width = if (isActive) 1.3.dp else 0.8.dp,
                color = borderColor,
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = digit.toString(),
            fontSize = if (isNotesMode) 10.5.sp else 12.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            modifier = Modifier.align(Alignment.Center)
        )
        if (!isCompleted && remaining > 0) {
            Text(
                text = remaining.toString(),
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (isActive) Color.White.copy(alpha = 0.8f) else palette.chromeMuted,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
            )
        }
    }
}

@Composable
private fun EraseKeyButton(
    isActive: Boolean,
    palette: SudokuPalette,
    width: Dp,
    height: Dp,
    onClick: () -> Unit
) {
    val bgColor = if (isActive) palette.dangerRed.copy(alpha = 0.25f) else palette.chromeSurface
    val borderColor = if (isActive) palette.dangerRed else palette.chromeBorder

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(7.dp))
            .background(bgColor)
            .border(
                width = if (isActive) 1.3.dp else 0.8.dp,
                color = borderColor,
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_backspace),
            contentDescription = "Стереть",
            tint = palette.dangerRed,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun SudokuBoard(
    state: GameUiState,
    palette: SudokuPalette,
    modifier: Modifier = Modifier,
    onCellHover: (CellPos?) -> Unit,
    onCellRelease: (CellPos) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val latestOnHover by rememberUpdatedState(onCellHover)
    val latestOnRelease by rememberUpdatedState(onCellRelease)
    val latestGridSize by rememberUpdatedState(state.gridMode.size)

    val givenPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val playerPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val conflictPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val notePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val n = latestGridSize
                    var lastCell: CellPos? = offsetToCellClamped(down.position, size, n)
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
                        val cancelMargin = 20.dp.toPx()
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
                            val hovered = offsetToCellClamped(pos, size, latestGridSize)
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
                    } else {
                        latestOnHover(null)
                    }
                }
            }
    ) {
        val mode = state.gridMode
        val n = mode.size
        val boardPx = size.minDimension
        val cellPx = boardPx / n.toFloat()
        val focusCell = state.hoveredCell ?: state.selectedCell
        val highlightDigit = state.activeDigit
            ?: focusCell?.let { state.values.getOrNull(it.index(n)) }?.takeIf { it in 1..n }

        // 1. Фон клеток (белые квадраты + шахматная тонировка блоков)
        for (r in 0 until n) {
            for (c in 0 until n) {
                val idx = r * n + c
                val value = state.values.getOrElse(idx) { 0 }
                val isAltBox = ((r / mode.boxRows) + (c / mode.boxCols)) % 2 == 1
                val isFocused = focusCell != null && focusCell.row == r && focusCell.col == c
                val isBad = idx in state.conflicts || idx in state.wrongCells
                val isSameDigit = highlightDigit != null && value == highlightDigit && !isFocused
                val isPeer = focusCell != null && !isFocused && (
                    focusCell.row == r ||
                        focusCell.col == c ||
                        mode.boxIndex(focusCell.row, focusCell.col) == mode.boxIndex(r, c)
                    )

                val fillColor = when {
                    isFocused -> palette.selectedCell
                    isBad -> palette.conflictBg
                    isSameDigit -> palette.sameDigitHighlight
                    isPeer -> palette.peerHighlight
                    isAltBox -> palette.cellBgAltBox
                    else -> palette.cellBgLight
                }

                drawRect(
                    color = fillColor,
                    topLeft = Offset(c * cellPx, r * cellPx),
                    size = Size(cellPx, cellPx)
                )
            }
        }

        // 2. Линии сетки (тонкие внутри блоков, жирные между блоками)
        val thinStroke = 0.65.dp.toPx()
        val thickStroke = 1.4.dp.toPx()

        for (i in 1 until n) {
            val pos = i * cellPx
            // Вертикальные линии (граница блока каждые boxCols)
            if (i % mode.boxCols != 0) {
                drawLine(palette.thinGridLine, Offset(pos, 0f), Offset(pos, boardPx), thinStroke)
            }
            // Горизонтальные линии (граница блока каждые boxRows)
            if (i % mode.boxRows != 0) {
                drawLine(palette.thinGridLine, Offset(0f, pos), Offset(boardPx, pos), thinStroke)
            }
        }

        for (i in 1 until n) {
            val pos = i * cellPx
            if (i % mode.boxCols == 0) {
                drawLine(palette.thickGridLine, Offset(pos, 0f), Offset(pos, boardPx), thickStroke)
            }
            if (i % mode.boxRows == 0) {
                drawLine(palette.thickGridLine, Offset(0f, pos), Offset(boardPx, pos), thickStroke)
            }
        }

        drawRect(
            color = palette.thickGridLine,
            topLeft = Offset(thickStroke / 2f, thickStroke / 2f),
            size = Size(boardPx - thickStroke, boardPx - thickStroke),
            style = Stroke(width = thickStroke)
        )

        if (focusCell != null) {
            val stroke = 1.3.dp.toPx()
            drawRect(
                color = palette.selectedBorder,
                topLeft = Offset(
                    focusCell.col * cellPx + stroke / 2f,
                    focusCell.row * cellPx + stroke / 2f
                ),
                size = Size(cellPx - stroke, cellPx - stroke),
                style = Stroke(width = stroke)
            )
        }

        // 3. Цифры и заметки
        givenPaint.color = palette.givenText.toArgb()
        playerPaint.color = palette.playerText.toArgb()
        conflictPaint.color = palette.conflictText.toArgb()
        notePaint.color = palette.noteText.toArgb()

        val mainTextSize = cellPx * 0.66f
        val noteTextSize = cellPx * (if (mode == GridMode.MINI_6X6) 0.28f else 0.30f)
        givenPaint.textSize = mainTextSize
        playerPaint.textSize = mainTextSize
        conflictPaint.textSize = mainTextSize
        notePaint.textSize = noteTextSize

        val mainBaselineOffset = -(givenPaint.fontMetrics.ascent + givenPaint.fontMetrics.descent) / 2f
        val noteBaselineOffset = -(notePaint.fontMetrics.ascent + notePaint.fontMetrics.descent) / 2f
        val noteCols = 3
        val noteRows = if (mode == GridMode.MINI_6X6) 2 else 3
        val subCellW = cellPx / noteCols
        val subCellH = cellPx / noteRows

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val idx = r * n + c
                    val value = state.values.getOrElse(idx) { 0 }
                    val left = c * cellPx
                    val top = r * cellPx

                    if (value in 1..n) {
                        val isBad = idx in state.conflicts || idx in state.wrongCells
                        val paint = when {
                            isBad -> conflictPaint
                            state.givens.getOrElse(idx) { 0 } != 0 -> givenPaint
                            else -> playerPaint
                        }
                        native.drawText(
                            value.toString(),
                            left + cellPx / 2f,
                            top + cellPx / 2f + mainBaselineOffset,
                            paint
                        )
                    } else {
                        val mask = state.notes.getOrElse(idx) { 0 }
                        if (mask != 0) {
                            for (d in 1..n) {
                                if ((mask and (1 shl (d - 1))) != 0) {
                                    val nr = (d - 1) / noteCols
                                    val nc = (d - 1) % noteCols
                                    val cx = left + nc * subCellW + subCellW / 2f
                                    val cy = top + nr * subCellH + subCellH / 2f + noteBaselineOffset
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

private fun offsetToCellClamped(offset: Offset, size: IntSize, gridSize: Int): CellPos {
    val cellW = (size.width / gridSize.toFloat()).coerceAtLeast(1f)
    val cellH = (size.height / gridSize.toFloat()).coerceAtLeast(1f)
    val col = (offset.x / cellW).toInt().coerceIn(0, gridSize - 1)
    val row = (offset.y / cellH).toInt().coerceIn(0, gridSize - 1)
    return CellPos(row = row, col = col)
}

@Composable
private fun MenuOverlay(
    state: GameUiState,
    palette: SudokuPalette,
    onStartDaily: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSwitchGridMode: (GridMode) -> Unit,
    onToggleLives: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleKeepAwake: () -> Unit,
    onAutoNotes: () -> Unit,
    onHintClick: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .verticalScroll(rememberScrollState())
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "Меню",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.chromeText
            )

            // Судоку дня + серия
            val dailyLabel = if (state.dailyCompletedToday) {
                "Судоку дня ✓ (${state.dailyStreak} дн.)"
            } else if (state.dailyStreak > 0) {
                "Судоку дня • ${state.dailyStreak} дн."
            } else {
                "Судоку дня (9×9)"
            }
            MenuPillButton(
                text = dailyLabel,
                palette = palette,
                borderColor = if (state.dailyCompletedToday) palette.emerald else palette.gold,
                textColor = if (state.dailyCompletedToday) palette.emerald else palette.gold,
                onClick = onStartDaily
            )

            // Инструменты для текущей партии
            if (!state.isWon && !state.isGameOver && !state.isGenerating) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        MenuPillButton(
                            text = "Подсказка",
                            palette = palette,
                            borderColor = palette.chromeBorder,
                            textColor = palette.chromeText,
                            onClick = onHintClick
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        MenuPillButton(
                            text = "Автозаметки",
                            palette = palette,
                            borderColor = palette.chromeBorder,
                            textColor = palette.chromeAccent,
                            onClick = onAutoNotes
                        )
                    }
                }
            }

            // Переключатель 9×9 / 6×6
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                GridMode.entries.forEach { mode ->
                    val selected = mode == state.gridMode
                    Box(modifier = Modifier.weight(1f)) {
                        MenuPillButton(
                            text = "Поле ${mode.label}",
                            palette = palette,
                            filled = selected,
                            borderColor = if (selected) palette.chromeAccent else palette.chromeBorder,
                            textColor = if (selected) Color.White else palette.chromeText,
                            onClick = { onSwitchGridMode(mode) }
                        )
                    }
                }
            }

            // Настройки: Жизни, Тема, Экран
            MenuPillButton(
                text = if (state.isLivesMode) "Режим: 3 жизни" else "Режим: Без жизней",
                palette = palette,
                borderColor = if (state.isLivesMode) palette.dangerRed.copy(alpha = 0.7f) else palette.chromeBorder,
                textColor = if (state.isLivesMode) palette.dangerRed else palette.chromeText,
                onClick = onToggleLives
            )

            MenuPillButton(
                text = "Стиль: ${state.boardTheme.label}",
                palette = palette,
                borderColor = palette.chromeBorder,
                textColor = palette.chromeAccent,
                onClick = onToggleTheme
            )

            MenuPillButton(
                text = if (state.keepScreenOn) "Не гасить экран: ВКЛ" else "Не гасить экран: ВЫКЛ",
                palette = palette,
                borderColor = palette.chromeBorder,
                textColor = palette.chromeMuted,
                onClick = onToggleKeepAwake
            )

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Новая игра (${state.gridMode.label})",
                fontSize = 10.sp,
                color = palette.chromeMuted
            )

            Difficulty.entries.forEach { diff ->
                val isCurrent = diff == state.difficulty && !state.isDailyPuzzle
                MenuPillButton(
                    text = diff.label,
                    palette = palette,
                    filled = isCurrent,
                    borderColor = if (isCurrent) palette.chromeAccent else palette.chromeBorder,
                    textColor = if (isCurrent) Color.White else palette.chromeText,
                    onClick = { onSelectDifficulty(diff) }
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Продолжить",
                    fontSize = 11.sp,
                    color = palette.chromeMuted
                )
            }
        }
    }
}

@Composable
private fun MenuPillButton(
    text: String,
    palette: SudokuPalette,
    filled: Boolean = false,
    borderColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(27.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) palette.chromeActive else palette.chromeSurface)
            .border(0.9.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun GameOverOverlay(
    palette: SudokuPalette,
    onContinueNoLives: () -> Unit,
    onNewGameClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.chromeSurface)
                .border(1.dp, palette.dangerRed.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_heart),
                contentDescription = null,
                tint = palette.dangerRed,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Жизни закончились",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.chromeText,
                textAlign = TextAlign.Center
            )
            MenuPillButton(
                text = "Продолжить без жизней",
                palette = palette,
                filled = true,
                borderColor = palette.chromeAccent,
                textColor = Color.White,
                onClick = onContinueNoLives
            )
            MenuPillButton(
                text = "Новая игра",
                palette = palette,
                borderColor = palette.chromeBorder,
                textColor = palette.chromeMuted,
                onClick = onNewGameClick
            )
        }
    }
}

@Composable
private fun VictoryOverlay(
    state: GameUiState,
    palette: SudokuPalette,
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
                .background(palette.chromeSurface)
                .border(1.dp, palette.chromeBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_trophy),
                contentDescription = "Победа",
                tint = palette.gold,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = when {
                    state.isDailyPuzzle -> "Судоку дня решено!"
                    state.isNewRecord -> "Новый рекорд!"
                    else -> "Судоку решено!"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.chromeText,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${state.gridMode.label} • ${state.difficulty.label} • ${formatTime(state.elapsedSeconds)}",
                fontSize = 10.5.sp,
                color = palette.chromeAccent,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            if (state.isDailyPuzzle && state.dailyStreak > 0) {
                Text(
                    text = "Серия дней: ${state.dailyStreak}",
                    fontSize = 10.sp,
                    color = palette.gold
                )
            } else if (state.bestTimeSeconds != null) {
                Text(
                    text = "Лучшее: ${formatTime(state.bestTimeSeconds)}",
                    fontSize = 10.sp,
                    color = palette.chromeMuted,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.chromeActive)
                    .border(1.dp, palette.chromeAccent, RoundedCornerShape(14.dp))
                    .clickable(onClick = onNewGameClick)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Новая игра",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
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
