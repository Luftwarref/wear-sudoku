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
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import kotlinx.coroutines.launch
import kotlin.math.floor

private data class SudokuPalette(
    val outerBg: Color,
    val boardFrame: Color,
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
    val chromeKeySurface: Color,
    val chromeBorder: Color,
    val chromeAccent: Color,
    val chromeText: Color,
    val chromeMuted: Color,
    val pencilAmber: Color,
    val dangerRed: Color,
    val gold: Color,
    val emerald: Color
)

private val WhiteBoardPalette = SudokuPalette(
    outerBg = Color(0xFF000000),
    boardFrame = Color(0xFF475569),
    cellBgLight = Color(0xFFFFFFFF),
    cellBgAltBox = Color(0xFFE2E8F0), // Чёткий контрастный шахматный блок 3×3
    peerHighlight = Color(0xFFDBEAFE),
    sameDigitHighlight = Color(0xFFBFDBFE),
    selectedCell = Color(0xFF93C5FD),
    selectedBorder = Color(0xFF1D4ED8),
    conflictBg = Color(0xFFFECACA),
    thinGridLine = Color(0xFF94A3B8), // Плотные чёткие внутренние линии
    thickGridLine = Color(0xFF0F172A), // Почти чёрные резкие границы блоков
    givenText = Color(0xFF0F172A),
    playerText = Color(0xFF1D4ED8),
    conflictText = Color(0xFFDC2626),
    noteText = Color(0xFF475569),
    chromeSurface = Color(0xFF1E2530),
    chromeKeySurface = Color(0xFF252E3B),
    chromeBorder = Color(0xFF3B4758),
    chromeAccent = Color(0xFF3B82F6),
    chromeText = Color(0xFFF8FAFC),
    chromeMuted = Color(0xFF94A3B8),
    pencilAmber = Color(0xFFF59E0B),
    dangerRed = Color(0xFFF87171),
    gold = Color(0xFFFBBF24),
    emerald = Color(0xFF10B981)
)

private val AmoledDarkPalette = SudokuPalette(
    outerBg = Color(0xFF000000),
    boardFrame = Color(0xFF64748B),
    cellBgLight = Color(0xFF070A0F),
    cellBgAltBox = Color(0xFF131B26),
    peerHighlight = Color(0xFF1A293B),
    sameDigitHighlight = Color(0xFF233D5A),
    selectedCell = Color(0xFF2C5282),
    selectedBorder = Color(0xFF60A5FA),
    conflictBg = Color(0xFF3F151B),
    thinGridLine = Color(0xFF334155),
    thickGridLine = Color(0xFF94A3B8),
    givenText = Color(0xFFF1F5F9),
    playerText = Color(0xFF60A5FA),
    conflictText = Color(0xFFFF6B6B),
    noteText = Color(0xFF94A3B8),
    chromeSurface = Color(0xFF1B222C),
    chromeKeySurface = Color(0xFF232C38),
    chromeBorder = Color(0xFF384454),
    chromeAccent = Color(0xFF60A5FA),
    chromeText = Color(0xFFF1F5F9),
    chromeMuted = Color(0xFF94A3B8),
    pencilAmber = Color(0xFFFBBF24),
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

    val digitStripScroll = rememberScrollState()
    val menuScrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.gridMode) {
        digitStripScroll.scrollTo(0)
    }

    LaunchedEffect(state.isMenuOpen, state.isWon, state.isGameOver) {
        if (!state.isWon && !state.isGameOver) {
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
                // В меню безель/коронка прокручивает пункты меню, в игре — ленту цифр
                scope.launch {
                    if (state.isMenuOpen) {
                        menuScrollState.scrollBy(event.verticalScrollPixels)
                    } else {
                        digitStripScroll.scrollBy(event.verticalScrollPixels)
                    }
                }
                true
            }
            .focusable()
    ) {
        val d = min(maxWidth, maxHeight)

        // Крупное поле 62.5% диаметра + 1 крупная прокручиваемая лента цифр снизу
        val boardSize = d * 0.625f
        val boardOffsetY = -d * 0.020f
        val topBarOffsetY = -d * 0.398f
        val bottomStripOffsetY = d * 0.365f
        val stripWidth = d * 0.56f
        val stripHeight = d * 0.112f
        val keySize = d * 0.100f

        // 1. Верхняя дуга: Undo | Таймер + Сердечки + Меню | Карандаш (ярко-янтарный при включении)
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
                onNotesToggle = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controller.toggleNotesMode()
                }
            )
        }

        // 2. Крупное, бритвенно-чёткое поле в скруглённой рамке
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = boardOffsetY)
                .size(boardSize)
                .clip(RoundedCornerShape(10.dp))
                .border(1.8.dp, palette.boardFrame, RoundedCornerShape(10.dp))
                .background(palette.cellBgLight),
            contentAlignment = Alignment.Center
        ) {
            if (state.isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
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

        // 3. Одна крупная прокручиваемая лента цифр снизу (1..9 + Ластик)
        val hasEditableSelection = state.selectedCell?.let {
            state.givens.getOrElse(it.index(state.gridMode.size)) { 1 } == 0
        } ?: false

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = bottomStripOffsetY)
                .width(stripWidth)
                .height(stripHeight)
                .clip(RoundedCornerShape(50))
                .background(
                    if (state.isNotesMode) palette.pencilAmber.copy(alpha = 0.16f)
                    else palette.chromeSurface.copy(alpha = 0.92f)
                )
                .border(
                    width = if (state.isNotesMode) 1.2.dp else 0.8.dp,
                    color = if (state.isNotesMode) palette.pencilAmber else palette.chromeBorder,
                    shape = RoundedCornerShape(50)
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(digitStripScroll)
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (digit in 1..state.gridMode.size) {
                        val isCompleted = digit in state.completedDigits
                        DigitKeyButton(
                            digit = digit,
                            isCompleted = isCompleted,
                            isNotesMode = state.isNotesMode,
                            enabled = hasEditableSelection,
                            palette = palette,
                            size = keySize,
                            onClick = {
                                val isWrong = controller.onDigitClick(digit)
                                haptic.performHapticFeedback(
                                    if (isWrong) HapticFeedbackType.LongPress
                                    else HapticFeedbackType.TextHandleMove
                                )
                            }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .width(1.dp)
                        .height(keySize * 0.65f)
                        .background(palette.chromeBorder)
                )
                EraseKeyButton(
                    enabled = hasEditableSelection,
                    palette = palette,
                    size = keySize,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        controller.onEraseClick()
                    }
                )
            }
        }

        // 4. Меню с настоящими тумблерами
        if (state.isMenuOpen) {
            MenuOverlay(
                state = state,
                palette = palette,
                scrollState = menuScrollState,
                onStartDaily = controller::startDailyPuzzle,
                onSelectDifficulty = { diff -> controller.startNewGame(diff, state.gridMode) },
                onSwitchGridMode = { mode -> controller.startNewGame(state.difficulty, mode) },
                onToggleLives = controller::toggleLivesMode,
                onToggleTheme = controller::toggleTheme,
                onToggleKeepAwake = controller::toggleKeepScreenOn,
                onHintClick = controller::applyHint,
                onClose = controller::closeMenu
            )
        }

        // 5. Экран поражения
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
    // Живой индикатор при ведении пальца по клеткам («умный тап»)
    val hover = state.hoveredCell
    if (hover != null) {
        Box(
            modifier = Modifier
                .height(buttonSize)
                .clip(RoundedCornerShape(50))
                .background(palette.chromeSurface)
                .border(1.2.dp, palette.chromeAccent, RoundedCornerShape(50))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Клетка ${hover.row + 1} · ${hover.col + 1}",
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
            activeBg = null,
            enabled = state.canUndo && !state.isWon && !state.isGameOver && !state.isGenerating,
            palette = palette,
            onClick = onUndoClick
        )

        Column(
            modifier = Modifier
                .height(buttonSize)
                .clip(RoundedCornerShape(50))
                .background(palette.chromeSurface)
                .border(1.dp, palette.chromeBorder, RoundedCornerShape(50))
                .clickable(onClick = onMenuClick)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = formatTime(state.elapsedSeconds),
                    color = palette.chromeText,
                    style = TextStyle(
                        fontSize = if (state.isLivesMode) 9.sp else 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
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

        // Кнопка карандаша: ярко-янтарная, когда режим заметок ВКЛЮЧЕН
        RoundIconButton(
            iconRes = R.drawable.ic_notes,
            contentDescription = "Заметки",
            size = buttonSize,
            activeBg = if (state.isNotesMode) palette.pencilAmber else null,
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
    activeBg: Color?,
    enabled: Boolean,
    palette: SudokuPalette,
    onClick: () -> Unit
) {
    val bgColor = activeBg ?: palette.chromeSurface
    val borderColor = activeBg ?: palette.chromeBorder
    val tint = when {
        !enabled -> palette.chromeMuted.copy(alpha = 0.3f)
        activeBg != null -> Color(0xFF0F172A)
        else -> palette.chromeText
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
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
    isCompleted: Boolean,
    isNotesMode: Boolean,
    enabled: Boolean,
    palette: SudokuPalette,
    size: Dp,
    onClick: () -> Unit
) {
    val borderColor = if (isNotesMode) palette.pencilAmber else palette.chromeBorder
    val textColor = if (isNotesMode) palette.pencilAmber else palette.chromeText
    val alpha = when {
        isCompleted -> 0.24f
        !enabled -> 0.55f
        else -> 1f
    }

    Box(
        modifier = Modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(palette.chromeKeySurface)
            .border(if (isNotesMode) 1.2.dp else 0.9.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit.toString(),
            fontSize = if (isNotesMode) 11.5.sp else 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun EraseKeyButton(
    enabled: Boolean,
    palette: SudokuPalette,
    size: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(palette.dangerRed.copy(alpha = 0.16f))
            .border(1.dp, palette.dangerRed.copy(alpha = 0.7f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_backspace),
            contentDescription = "Стереть",
            tint = palette.dangerRed,
            modifier = Modifier.size(size * 0.52f)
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
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val playerPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val conflictPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }
    val notePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()

                var lastCell: CellPos? = offsetToCellClamped(down.position, size, latestGridSize)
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

        // Привязка к ЦЕЛЫМ физическим пикселям — убирает размытие линий сетки!
        val cellPx = floor(size.minDimension / n.toFloat())
        val gridPx = cellPx * n
        val originX = floor((size.width - gridPx) / 2f)
        val originY = floor((size.height - gridPx) / 2f)

        val focusCell = state.hoveredCell ?: state.selectedCell
        val highlightDigit = focusCell?.let { state.values.getOrNull(it.index(n)) }?.takeIf { it in 1..n }

        // 1. Фон клеток + чёткие подсветки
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
                    topLeft = Offset(originX + c * cellPx, originY + r * cellPx),
                    size = Size(cellPx, cellPx)
                )
            }
        }

        // 2. Бритвенно-резкие линии сетки строго по пикселям
        val thinStroke = 1f.coerceAtLeast(floor(0.8.dp.toPx()))
        val thickStroke = 2f.coerceAtLeast(floor(1.8.dp.toPx()))

        for (i in 1 until n) {
            val x = originX + i * cellPx
            val y = originY + i * cellPx
            if (i % mode.boxCols != 0) {
                drawLine(
                    color = palette.thinGridLine,
                    start = Offset(x, originY),
                    end = Offset(x, originY + gridPx),
                    strokeWidth = thinStroke,
                    cap = StrokeCap.Square
                )
            }
            if (i % mode.boxRows != 0) {
                drawLine(
                    color = palette.thinGridLine,
                    start = Offset(originX, y),
                    end = Offset(originX + gridPx, y),
                    strokeWidth = thinStroke,
                    cap = StrokeCap.Square
                )
            }
        }

        for (i in 1 until n) {
            val x = originX + i * cellPx
            val y = originY + i * cellPx
            if (i % mode.boxCols == 0) {
                drawLine(
                    color = palette.thickGridLine,
                    start = Offset(x, originY),
                    end = Offset(x, originY + gridPx),
                    strokeWidth = thickStroke,
                    cap = StrokeCap.Square
                )
            }
            if (i % mode.boxRows == 0) {
                drawLine(
                    color = palette.thickGridLine,
                    start = Offset(originX, y),
                    end = Offset(originX + gridPx, y),
                    strokeWidth = thickStroke,
                    cap = StrokeCap.Square
                )
            }
        }

        // Выделенная клетка — чёткая контрастная рамка
        if (focusCell != null) {
            val selStroke = 2f.coerceAtLeast(floor(1.6.dp.toPx()))
            val half = selStroke / 2f
            drawRect(
                color = palette.selectedBorder,
                topLeft = Offset(
                    originX + focusCell.col * cellPx + half,
                    originY + focusCell.row * cellPx + half
                ),
                size = Size(cellPx - selStroke, cellPx - selStroke),
                style = Stroke(width = selStroke)
            )
        }

        // 3. Крупные контрастные цифры и заметки
        givenPaint.color = palette.givenText.toArgb()
        playerPaint.color = palette.playerText.toArgb()
        conflictPaint.color = palette.conflictText.toArgb()
        notePaint.color = palette.noteText.toArgb()

        val mainTextSize = cellPx * 0.72f
        val noteTextSize = cellPx * (if (mode == GridMode.MINI_6X6) 0.30f else 0.31f)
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
                    val left = originX + c * cellPx
                    val top = originY + r * cellPx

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
    val minDim = minOf(size.width, size.height).toFloat()
    val cellPx = floor(minDim / gridSize.toFloat()).coerceAtLeast(1f)
    val gridPx = cellPx * gridSize
    val originX = floor((size.width - gridPx) / 2f)
    val originY = floor((size.height - gridPx) / 2f)
    val col = ((offset.x - originX) / cellPx).toInt().coerceIn(0, gridSize - 1)
    val row = ((offset.y - originY) / cellPx).toInt().coerceIn(0, gridSize - 1)
    return CellPos(row = row, col = col)
}

@Composable
private fun MenuOverlay(
    state: GameUiState,
    palette: SudokuPalette,
    scrollState: ScrollState,
    onStartDaily: () -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSwitchGridMode: (GridMode) -> Unit,
    onToggleLives: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleKeepAwake: () -> Unit,
    onHintClick: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.80f)
                .verticalScroll(scrollState)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Игра",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.chromeMuted
            )

            // Судоку дня
            val dailyLabel = when {
                state.dailyCompletedToday -> "Судоку дня ✓ (${state.dailyStreak} дн.)"
                state.dailyStreak > 0 -> "Судоку дня • ${state.dailyStreak} дн."
                else -> "Судоку дня (9×9)"
            }
            MenuActionButton(
                text = dailyLabel,
                palette = palette,
                borderColor = if (state.dailyCompletedToday) palette.emerald else palette.gold,
                textColor = if (state.dailyCompletedToday) palette.emerald else palette.gold,
                onClick = onStartDaily
            )

            if (!state.isWon && !state.isGameOver && !state.isGenerating) {
                MenuActionButton(
                    text = "Подсказка (открыть клетку)",
                    palette = palette,
                    borderColor = palette.chromeBorder,
                    textColor = palette.chromeText,
                    onClick = onHintClick
                )
            }

            // Выбор размера поля 9×9 / 6×6
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GridMode.entries.forEach { mode ->
                    val selected = mode == state.gridMode
                    Box(modifier = Modifier.weight(1f)) {
                        MenuActionButton(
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

            // Выбор сложности для новой игры (полные названия без сокращений)
            Text(
                text = "Новая игра (${state.gridMode.label})",
                fontSize = 10.sp,
                color = palette.chromeMuted
            )
            Difficulty.entries.forEach { diff ->
                val selected = diff == state.difficulty && !state.isDailyPuzzle
                MenuActionButton(
                    text = diff.label,
                    palette = palette,
                    filled = selected,
                    borderColor = if (selected) palette.chromeAccent else palette.chromeBorder,
                    textColor = if (selected) Color.White else palette.chromeText,
                    onClick = { onSelectDifficulty(diff) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Настройки",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.chromeMuted
            )

            // Настоящие визуальные переключатели ВКЛ / ВЫКЛ
            MenuToggleRow(
                label = "3 жизни",
                checked = state.isLivesMode,
                activeColor = palette.dangerRed,
                palette = palette,
                onToggle = onToggleLives
            )

            MenuToggleRow(
                label = "Белые квадраты",
                checked = state.boardTheme == BoardTheme.WHITE,
                activeColor = palette.chromeAccent,
                palette = palette,
                onToggle = onToggleTheme
            )

            MenuToggleRow(
                label = "Не гасить экран",
                checked = state.keepScreenOn,
                activeColor = palette.emerald,
                palette = palette,
                onToggle = onToggleKeepAwake
            )

            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.chromeSurface)
                    .clickable(onClick = onClose)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Вернуться в игру",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.chromeText
                )
            }
            Text(
                text = "v3.1",
                fontSize = 9.sp,
                color = palette.chromeMuted.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun MenuActionButton(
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
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (filled) palette.chromeAccent else palette.chromeSurface)
            .border(1.dp, borderColor, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MenuToggleRow(
    label: String,
    checked: Boolean,
    activeColor: Color,
    palette: SudokuPalette,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.chromeSurface)
            .border(
                width = 1.dp,
                color = if (checked) activeColor.copy(alpha = 0.65f) else palette.chromeBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = palette.chromeText
        )
        // Визуальный тумблер ON / OFF
        Box(
            modifier = Modifier
                .width(30.dp)
                .height(17.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (checked) activeColor else Color(0xFF334155))
                .padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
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
            .background(Color.Black.copy(alpha = 0.92f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.chromeSurface)
                .border(1.2.dp, palette.dangerRed.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_heart),
                contentDescription = null,
                tint = palette.dangerRed,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "Жизни закончились",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.chromeText,
                textAlign = TextAlign.Center
            )
            MenuActionButton(
                text = "Продолжить без жизней",
                palette = palette,
                filled = true,
                borderColor = palette.chromeAccent,
                textColor = Color.White,
                onClick = onContinueNoLives
            )
            MenuActionButton(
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
            .background(Color.Black.copy(alpha = 0.90f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .clip(RoundedCornerShape(20.dp))
                .background(palette.chromeSurface)
                .border(1.2.dp, palette.chromeBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_trophy),
                contentDescription = "Победа",
                tint = palette.gold,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = when {
                    state.isDailyPuzzle -> "Судоку дня решено!"
                    state.isNewRecord -> "Новый рекорд!"
                    else -> "Судоку решено!"
                },
                fontSize = 13.5.sp,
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
            MenuActionButton(
                text = "Новая игра",
                palette = palette,
                filled = true,
                borderColor = palette.chromeAccent,
                textColor = Color.White,
                onClick = onNewGameClick
            )
        }
    }
}

private fun formatTime(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
