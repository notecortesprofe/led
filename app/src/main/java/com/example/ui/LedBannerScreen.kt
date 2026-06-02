package com.example.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SavedPhrase
import kotlinx.coroutines.delay

// Helper to parse Hex color to Compose Color
fun parseHexColor(hex: String, fallback: Color = Color.Magenta): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        fallback
    }
}

// Convert Color to Hex string
fun colorToHex(color: Color): String {
    return String.format("#%06X", 0xFFFFFF and color.toArgb())
}

@Composable
fun LedBannerBoard(
    text: String,
    textColorHex: String,
    backgroundColorHex: String,
    speed: Float,
    isBlinking: Boolean,
    showLedFilter: Boolean,
    fontStyle: String,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val textColor = parseHexColor(textColorHex, Color.Yellow)
    val backgroundColor = parseHexColor(backgroundColorHex, Color.Black)

    // Font mapping
    val fontFamily = when (fontStyle) {
        "Mono" -> FontFamily.Monospace
        "Sans" -> FontFamily.SansSerif
        "Serif" -> FontFamily.Serif
        else -> FontFamily.Monospace
    }
    val fontWeight = if (fontStyle == "Bold") FontWeight.ExtraBold else FontWeight.Bold

    // Blink effect state
    var isVisible by remember { mutableStateOf(true) }
    LaunchedEffect(isBlinking) {
        if (isBlinking) {
            while (true) {
                delay(350)
                isVisible = !isVisible
            }
        } else {
            isVisible = true
        }
    }

    var canvasWidth by remember { mutableIntStateOf(0) }
    var canvasHeight by remember { mutableIntStateOf(0) }

    // Dynamic scale factor to fit exactly in 80% of canvas height
    val textHeightSp = if (canvasHeight > 0) {
        with(density) { (canvasHeight * 0.75f).toSp() }
    } else {
        48.sp
    }

    // Measure text width in pixels
    val textLayoutResult = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontSize = textHeightSp,
            fontFamily = fontFamily,
            fontWeight = fontWeight
        )
    )
    val textWidth = textLayoutResult.size.width.toFloat()

    // Smooth scroll position logic
    var offsetX by remember { mutableStateOf(0f) }
    var isInitialized by remember { mutableStateOf(false) }

    // Reset scroll start when canvas sizes are retrieved or text changes
    LaunchedEffect(canvasWidth, text) {
        if (canvasWidth > 0) {
            offsetX = canvasWidth.toFloat()
            isInitialized = true
        }
    }

    // Infinite Frame Speed ticker
    LaunchedEffect(text, speed, canvasWidth, textWidth) {
        if (canvasWidth <= 0 || textWidth <= 0 || speed <= 0f) return@LaunchedEffect
        var lastTime = System.nanoTime()
        val speedPxPerMs = (speed * 0.05f) * with(density) { 1.dp.toPx() } // scale to density
        while (true) {
            withFrameMillis { frameTime ->
                val now = System.nanoTime()
                val deltaMs = (now - lastTime) / 1_000_000f
                lastTime = now
                if (deltaMs > 0 && deltaMs < 100) {
                    offsetX -= (deltaMs * speedPxPerMs)
                    if (offsetX < -textWidth) {
                        offsetX = canvasWidth.toFloat()
                    }
                }
            }
        }
    }

    // Canvas rendering
    Box(
        modifier = modifier
            .background(backgroundColor)
            .clip(RoundedCornerShape(8.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("led_canvas")
        ) {
            canvasWidth = size.width.toInt()
            canvasHeight = size.height.toInt()

            if (canvasWidth <= 0 || canvasHeight <= 0) return@Canvas

            // Calculate draw positions
            val xPos = if (speed == 0f) {
                // Centered if speed is 0
                (canvasWidth - textWidth) / 2f
            } else {
                offsetX
            }

            // Text is drawn from baseline. Let's align center vertically.
            val yPos = (canvasHeight - textLayoutResult.size.height) / 2f

            // Glow aura - draw text with offset shadow or draw blurry underlay
            if (isVisible) {
                // Native canvas shadow glow
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = with(density) { textHeightSp.toPx() }
                        color = textColor.toArgb()
                        typeface = when (fontStyle) {
                            "Mono" -> android.graphics.Typeface.MONOSPACE
                            "Sans" -> android.graphics.Typeface.SANS_SERIF
                            "Serif" -> android.graphics.Typeface.SERIF
                            "Bold" -> android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                            else -> android.graphics.Typeface.MONOSPACE
                        }
                        // Add glow shadow layer
                        setShadowLayer(
                            with(density) { 10.dp.toPx() },
                            0f, 0f,
                            textColor.copy(alpha = 0.8f).toArgb()
                        )
                    }
                    canvas.nativeCanvas.drawText(
                        text,
                        xPos,
                        yPos + textLayoutResult.multiParagraph.getLineBaseline(0),
                        paint
                    )
                }
            }

            // LED Dot Matrix physical filter overlay
            if (showLedFilter) {
                val gridSpacingPx = with(density) { 6.dp.toPx() }
                val lineThicknessPx = with(density) { 1.8.dp.toPx() }

                // Horizontal black filter lines
                var y = 0f
                while (y < canvasHeight) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.75f),
                        start = Offset(0f, y),
                        end = Offset(canvasWidth.toFloat(), y),
                        strokeWidth = lineThicknessPx
                    )
                    y += gridSpacingPx
                }

                // Vertical black filter lines
                var x = 0f
                while (x < canvasWidth) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.75f),
                        start = Offset(x, 0f),
                        end = Offset(x, canvasHeight.toFloat()),
                        strokeWidth = lineThicknessPx
                    )
                    x += gridSpacingPx
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedControllerScreen(
    viewModel: LedViewModel,
    modifier: Modifier = Modifier
) {
    val text by viewModel.text.collectAsStateWithLifecycle()
    val textColorHex by viewModel.textColorHex.collectAsStateWithLifecycle()
    val backgroundColorHex by viewModel.backgroundColorHex.collectAsStateWithLifecycle()
    val speed by viewModel.speed.collectAsStateWithLifecycle()
    val isBlinking by viewModel.isBlinking.collectAsStateWithLifecycle()
    val showLedFilter by viewModel.showLedFilter.collectAsStateWithLifecycle()
    val fontStyle by viewModel.fontStyle.collectAsStateWithLifecycle()
    val savedPhrases by viewModel.savedPhrases.collectAsStateWithLifecycle()

    // Interactive slider colors (Hues 0..360)
    var textHue by remember { mutableStateOf(280f) }
    var backgroundHue by remember { mutableStateOf(0f) }
    var isCustomTextColorActive by remember { mutableStateOf(false) }
    var isCustomBgColorActive by remember { mutableStateOf(false) }

    // Synchronize slider colors
    LaunchedEffect(textHue) {
        if (isCustomTextColorActive) {
            val hsvColor = android.graphics.Color.HSVToColor(floatArrayOf(textHue, 1f, 1f))
            viewModel.setTextColorHex(String.format("#%06X", 0xFFFFFF and hsvColor))
        }
    }

    LaunchedEffect(backgroundHue) {
        if (isCustomBgColorActive) {
            // Darkened background for contrast (value = 0.15f)
            val hsvColor = android.graphics.Color.HSVToColor(floatArrayOf(backgroundHue, 1f, 0.12f))
            viewModel.setBackgroundColorHex(String.format("#%06X", 0xFFFFFF and hsvColor))
        }
    }

    val textPresets = listOf(
        Pair("Rosa Neón", "#FF007F"),
        Pair("Rojo Neón", "#FF3333"),
        Pair("Naranja", "#FF8800"),
        Pair("Amarillo", "#FFFF00"),
        Pair("Verde", "#33FF33"),
        Pair("Cian", "#00FFFF"),
        Pair("Azul", "#3333FF"),
        Pair("Violeta", "#AA33FF"),
        Pair("Blanco", "#FFFFFF")
    )

    val bgPresets = listOf(
        Pair("Negro Puro", "#000000"),
        Pair("Índigo Concierto", "#0A0A1F"),
        Pair("Granate Oscuro", "#1A000A"),
        Pair("Verde Bosque", "#001A0A"),
        Pair("Púrpura Profundo", "#10001A"),
        Pair("Azul Medianoche", "#000A1F")
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            Button(
                onClick = { viewModel.setFullscreenModeManual(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(56.dp)
                    .testTag("start_fullscreen_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Iniciar",
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "INICIAR PANTALLA COMPLETA",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Live LED Preview Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(Color.Black)
                    .padding(8.dp)
            ) {
                LedBannerBoard(
                    text = if (text.isEmpty()) "ESCRIBE ALGO" else text,
                    textColorHex = textColorHex,
                    backgroundColorHex = backgroundColorHex,
                    speed = speed,
                    isBlinking = isBlinking,
                    showLedFilter = showLedFilter,
                    fontStyle = fontStyle,
                    modifier = Modifier.fillMaxSize()
                )

                // Small badge highlighting Live preview status
                Surface(
                    color = Color.Red.copy(alpha = 0.85f),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .padding(8.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PREVIZUALIZACIÓN",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Main Settings panel
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
            ) {
                // Section: Input field
                item {
                    Text(
                        text = "Mensaje del Letrero",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { viewModel.setText(it) },
                        placeholder = { Text("Escribe tu texto para el concierto...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("text_input_field"),
                        trailingIcon = {
                            if (text.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setText("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar texto")
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Section: Text Color Configurations
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Color del Texto (Neon)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            // Text Presets Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(textPresets) { (name, hex) ->
                                    val isSelected = textColorHex.equals(hex, ignoreCase = true) && !isCustomTextColorActive
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                isCustomTextColorActive = false
                                                viewModel.setTextColorHex(hex)
                                            }
                                    )
                                }
                                item {
                                    // Custom color button
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.sweepGradient(
                                                    listOf(
                                                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                                    )
                                                )
                                            )
                                            .border(
                                                width = if (isCustomTextColorActive) 3.dp else 1.dp,
                                                color = if (isCustomTextColorActive) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                isCustomTextColorActive = true
                                                val hsvColor = android.graphics.Color.HSVToColor(floatArrayOf(textHue, 1f, 1f))
                                                viewModel.setTextColorHex(String.format("#%06X", 0xFFFFFF and hsvColor))
                                            }
                                    ) {
                                        Icon(
                                            Icons.Default.Settings,
                                            contentDescription = "Personalizado",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Custom Text hue spectrum slider (Visible if custom selected)
                            AnimatedVisibility(
                                visible = isCustomTextColorActive,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Text(
                                        text = "Tonalidad Personalizada del Texto",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                                    )
                                                )
                                            )
                                    )
                                    Slider(
                                        value = textHue,
                                        onValueChange = { textHue = it },
                                        valueRange = 0f..360f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Section: Background Color Configurations
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Color del Fondo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            // Background Presets Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(bgPresets) { (name, hex) ->
                                    val isSelected = backgroundColorHex.equals(hex, ignoreCase = true) && !isCustomBgColorActive
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                isCustomBgColorActive = false
                                                viewModel.setBackgroundColorHex(hex)
                                            }
                                    )
                                }
                                item {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.sweepGradient(
                                                    listOf(
                                                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                                    )
                                                )
                                            )
                                            .border(
                                                width = if (isCustomBgColorActive) 3.dp else 1.dp,
                                                color = if (isCustomBgColorActive) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                isCustomBgColorActive = true
                                                val hsvColor = android.graphics.Color.HSVToColor(floatArrayOf(backgroundHue, 1f, 0.12f))
                                                viewModel.setBackgroundColorHex(String.format("#%06X", 0xFFFFFF and hsvColor))
                                            }
                                    ) {
                                        Icon(
                                            Icons.Default.Settings,
                                            contentDescription = "Fondo Personalizado",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Custom Background hue spectrum slider
                            AnimatedVisibility(
                                visible = isCustomBgColorActive,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Text(
                                        text = "Tonalidad del Fondo Oscurecido",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                                    )
                                                )
                                            )
                                    )
                                    Slider(
                                        value = backgroundHue,
                                        onValueChange = { backgroundHue = it },
                                        valueRange = 0f..360f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Section: Scrolling Speed & Style controls
                item {
                    Text(
                        text = "Configuración del Letrero",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Speed Slider
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Velocidad: ${if (speed == 0f) "Estático (Centrado)" else "${speed.toInt()}x"}",
                                    fontWeight = FontWeight.Medium
                                )
                                if (speed > 0f) {
                                    IconButton(onClick = { viewModel.setSpeed(0f) }) {
                                        Icon(Icons.Default.Pause, contentDescription = "Pausar scroll")
                                    }
                                } else {
                                    IconButton(onClick = { viewModel.setSpeed(3f) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Activar scroll")
                                    }
                                }
                            }
                            Slider(
                                value = speed,
                                onValueChange = { viewModel.setSpeed(it) },
                                valueRange = 0f..10f,
                                steps = 10,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Divider(modifier = Modifier.padding(vertical = 12.dp))

                            // Font Style chips
                            Text(
                                text = "Estilo de Letra",
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            val styles = listOf("Mono", "Sans", "Serif", "Bold")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                styles.forEach { style ->
                                    val isSelected = fontStyle == style
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.setFontStyle(style) },
                                        label = {
                                            Text(
                                                text = when(style) {
                                                    "Mono" -> "Digital"
                                                    "Sans" -> "Sans-Serif"
                                                    "Serif" -> "Serif"
                                                    "Bold" -> "Súper Negrita"
                                                    else -> style
                                                }
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }

                            Divider(modifier = Modifier.padding(vertical = 12.dp))

                            // Effects toggles (Blink and LED filter overlay)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Efecto Parpadeo", fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "El texto flashea intermitentemente",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isBlinking,
                                    onCheckedChange = { viewModel.setBlinking(it) }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Filtro Óptico LED (Matriz)", fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "Dibuja cuadrícula física realista de leds",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = showLedFilter,
                                    onCheckedChange = { viewModel.setShowLedFilter(it) }
                                )
                            }
                        }
                    }
                }

                // Section: Save configuration
                item {
                    Button(
                        onClick = { viewModel.saveCurrentAsPreset() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_phrase_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Guardar", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GUARDAR AJUSTE RAPIDO", fontWeight = FontWeight.Bold)
                    }
                }

                // Section: Saved Presets / History
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mis Letreros Guardados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (savedPhrases.isNotEmpty()) {
                            TextButton(onClick = { viewModel.clearPresets() }) {
                                Text("Limpiar Todo", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    if (savedPhrases.isEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = "Info",
                                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Ningún letrero guardado aún.\n¡Guarda tus carteles favoritos de antemano!",
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            savedPhrases.forEach { preset ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.loadPreset(preset) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Miniature preview box
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(parseHexColor(preset.backgroundColorHex))
                                                    .border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(6.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (preset.text.isNotEmpty()) preset.text.take(1).uppercase() else "A",
                                                    color = parseHexColor(preset.textColorHex),
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(12.dp))

                                            Column {
                                                Text(
                                                    text = preset.text,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "Velocidad: ${preset.speed.toInt()}x · Parpadeo: ${if (preset.isBlinking) "Sí" else "No"}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        IconButton(onClick = { viewModel.deletePreset(preset.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Borrar",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LedFullscreenDisplay(
    viewModel: LedViewModel,
    modifier: Modifier = Modifier
) {
    val text by viewModel.text.collectAsStateWithLifecycle()
    val textColorHex by viewModel.textColorHex.collectAsStateWithLifecycle()
    val backgroundColorHex by viewModel.backgroundColorHex.collectAsStateWithLifecycle()
    val speed by viewModel.speed.collectAsStateWithLifecycle()
    val isBlinking by viewModel.isBlinking.collectAsStateWithLifecycle()
    val showLedFilter by viewModel.showLedFilter.collectAsStateWithLifecycle()
    val fontStyle by viewModel.fontStyle.collectAsStateWithLifecycle()
    val isFullscreenManual by viewModel.isFullscreenManual.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? Activity

    // Immersive display triggers rotation lock to landscape if manually requested, & keeps screen on
    DisposableEffect(isFullscreenManual) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        if (isFullscreenManual) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }

        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        onDispose {
            if (isFullscreenManual) {
                activity?.requestedOrientation = originalOrientation
            }
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var showControls by remember { mutableStateOf(true) }

    // Auto-hide helper buttons after 3.2 seconds
    LaunchedEffect(showControls) {
        if (showControls) {
            delay(3200)
            showControls = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(parseHexColor(backgroundColorHex, Color.Black))
            .clickable { showControls = !showControls }
    ) {
        LedBannerBoard(
            text = if (text.trim().isEmpty()) "ESCRIBE ALGO" else text,
            textColorHex = textColorHex,
            backgroundColorHex = backgroundColorHex,
            speed = speed,
            isBlinking = isBlinking,
            showLedFilter = showLedFilter,
            fontStyle = fontStyle,
            modifier = Modifier.fillMaxSize()
        )

        // Floating Back buttons overlaid beautifully
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setFullscreenMode(false) },
                    modifier = Modifier.testTag("exit_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Salir de pantalla completa",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Atrás",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }

        // Tap tip screen guides user
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                contentColor = Color.White.copy(alpha = 0.8f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Presiona la pantalla para ver controles",
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
