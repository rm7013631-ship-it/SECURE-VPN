package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberPro
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSky
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletNeon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// 48x20 compact dot-matrix world map ('.' = ocean, '#' = land)
private val WORLD_MAP_GRID = arrayOf(
    "....#####..........###.....####.................",
    "..###########....######..##########.............",
    ".##############.#######.################........",
    ".#############....####.####################.....",
    "..###########.....########################......",
    "...########......##########################.....",
    "....######........########################......",
    ".....####.........#######################.......",
    "......###..##......####################.........",
    "........#######.....########..#######...........",
    "........########....########...#####............",
    ".........########...#########...###.............",
    ".........#######.....#######..........###.......",
    "..........######......#####..........#####......",
    "..........#####.......#####..........######.....",
    "...........###.........###............####......",
    "...........##...........#.......................",
    "................................................"
)

@Composable
fun DottedWorldMapAndAurora(
    isConnected: Boolean,
    isConnecting: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Ambient aurora glow behind world map
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isConnected) EmeraldNeon else ElectricBlue).copy(alpha = 0.22f * pulse),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.5f, h * 0.45f)
        )

        // Flowing aurora ribbons at lower edges (matching mockup)
        val leftWave = Path().apply {
            moveTo(-w * 0.05f, h * 0.72f)
            cubicTo(w * 0.18f, h * 0.58f, w * 0.35f, h * 0.85f, w * 0.62f, h * 0.76f)
            cubicTo(w * 0.82f, h * 0.70f, w * 0.95f, h * 0.60f, w * 1.05f, h * 0.66f)
        }
        drawPath(
            path = leftWave,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    ElectricBlue.copy(alpha = 0.38f),
                    CyanNeon.copy(alpha = 0.28f),
                    EmeraldNeon.copy(alpha = 0.38f)
                )
            ),
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
        )

        val secondaryWave = Path().apply {
            moveTo(-w * 0.05f, h * 0.80f)
            cubicTo(w * 0.25f, h * 0.72f, w * 0.55f, h * 0.92f, w * 1.05f, h * 0.74f)
        }
        drawPath(
            path = secondaryWave,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    CyanSky.copy(alpha = 0.22f),
                    EmeraldNeon.copy(alpha = 0.30f),
                    CyanNeon.copy(alpha = 0.20f)
                )
            ),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
        )

        // Dotted world map matrix
        val rows = WORLD_MAP_GRID.size
        val cols = WORLD_MAP_GRID[0].length
        val mapWidth = w * 0.92f
        val mapHeight = h * 0.72f
        val startX = (w - mapWidth) / 2f
        val startY = h * 0.06f
        val stepX = mapWidth / cols
        val stepY = mapHeight / rows
        val dotRadius = (stepX * 0.28f).coerceIn(1.2.dp.toPx(), 2.4.dp.toPx())

        for (r in 0 until rows) {
            val rowStr = WORLD_MAP_GRID[r]
            for (c in 0 until cols) {
                if (rowStr[c] == '#') {
                    val cx = startX + c * stepX + stepX * 0.5f
                    val cy = startY + r * stepY + stepY * 0.5f
                    val distFromCenter = kotlin.math.abs(cx - w * 0.5f) / (w * 0.5f)
                    val dotAlpha = (0.85f - distFromCenter * 0.35f).coerceIn(0.25f, 0.85f)
                    val dotColor = when {
                        isConnected -> EmeraldNeon.copy(alpha = dotAlpha * 0.78f)
                        isConnecting -> CyanNeon.copy(alpha = dotAlpha * 0.80f)
                        else -> Color(0xFF1E88E5).copy(alpha = dotAlpha)
                    }
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

@Composable
fun HeroShieldEmblem(
    isConnected: Boolean,
    isConnecting: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "shield_glow")
    val ringPulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    val glowColor = when {
        isConnected -> EmeraldNeon
        isConnecting -> CyanNeon
        else -> EmeraldNeon
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerRadius = (size.minDimension / 2f) * 0.92f

        // Outer ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = if (isConnected) 0.42f else 0.28f),
                    glowColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = outerRadius * ringPulse
            ),
            radius = outerRadius * ringPulse,
            center = Offset(cx, cy)
        )

        // Luminous circular ring
        drawCircle(
            color = glowColor.copy(alpha = if (isConnected) 0.55f else 0.30f),
            radius = outerRadius * 0.80f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5.dp.toPx())
        )

        if (isConnecting) {
            val arcRadius = outerRadius * 0.86f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, CyanNeon, EmeraldNeon)
                ),
                startAngle = sweepAngle,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - arcRadius, cy - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Shield shape
        val sw = size.minDimension * 0.44f
        val sh = size.minDimension * 0.52f
        val top = cy - sh * 0.50f
        val left = cx - sw * 0.50f
        val right = cx + sw * 0.50f
        val bottom = cy + sh * 0.52f

        val shieldPath = Path().apply {
            moveTo(cx, top)
            lineTo(right, top + sh * 0.16f)
            cubicTo(
                right, top + sh * 0.58f,
                cx + sw * 0.28f, bottom - sh * 0.12f,
                cx, bottom
            )
            cubicTo(
                cx - sw * 0.28f, bottom - sh * 0.12f,
                left, top + sh * 0.58f,
                left, top + sh * 0.16f
            )
            close()
        }

        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0A2A2D),
                    Color(0xFF061B29)
                )
            )
        )
        drawPath(
            path = shieldPath,
            brush = Brush.linearGradient(
                colors = listOf(CyanNeon, EmeraldNeon, EmeraldDeep)
            ),
            style = Stroke(width = 3.5.dp.toPx(), join = StrokeJoin.Round)
        )

        // Padlock shackle inside shield
        val lockW = sw * 0.42f
        val lockH = sh * 0.26f
        val lockLeft = cx - lockW / 2f
        val lockTop = cy - lockH * 0.15f
        val shackleRadius = lockW * 0.34f

        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - shackleRadius, lockTop - shackleRadius * 1.15f),
            size = Size(shackleRadius * 2f, shackleRadius * 2.1f),
            style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
        )

        // Padlock body
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(lockLeft, lockTop),
            size = Size(lockW, lockH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Keyhole
        val holeColor = Color(0xFF082230)
        drawCircle(
            color = holeColor,
            radius = lockW * 0.11f,
            center = Offset(cx, lockTop + lockH * 0.42f)
        )
        drawRoundRect(
            color = holeColor,
            topLeft = Offset(cx - lockW * 0.055f, lockTop + lockH * 0.45f),
            size = Size(lockW * 0.11f, lockH * 0.30f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}

@Composable
fun MiniShieldLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val sw = size.minDimension * 0.78f
        val sh = size.minDimension * 0.88f
        val top = cy - sh * 0.48f
        val left = cx - sw * 0.50f
        val right = cx + sw * 0.50f
        val bottom = cy + sh * 0.50f

        val shieldPath = Path().apply {
            moveTo(cx, top)
            lineTo(right, top + sh * 0.16f)
            cubicTo(
                right, top + sh * 0.58f,
                cx + sw * 0.28f, bottom - sh * 0.12f,
                cx, bottom
            )
            cubicTo(
                cx - sw * 0.28f, bottom - sh * 0.12f,
                left, top + sh * 0.58f,
                left, top + sh * 0.16f
            )
            close()
        }

        drawPath(
            path = shieldPath,
            brush = Brush.verticalGradient(listOf(Color(0xFF0A2E2B), Color(0xFF071B2E)))
        )
        drawPath(
            path = shieldPath,
            brush = Brush.linearGradient(listOf(EmeraldNeon, CyanNeon)),
            style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round)
        )

        val lockW = sw * 0.40f
        val lockH = sh * 0.26f
        val lockTop = cy - lockH * 0.15f
        val shackleR = lockW * 0.32f
        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - shackleR, lockTop - shackleR * 1.1f),
            size = Size(shackleR * 2f, shackleR * 2f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(cx - lockW / 2f, lockTop),
            size = Size(lockW, lockH),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}

@Composable
fun CountryFlagBadge(
    countryCode: String,
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 30.dp
) {
    val code = countryCode.uppercase()
    Box(
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(7.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (code) {
            "IN" -> Canvas(Modifier.fillMaxSize()) {
                val h3 = size.height / 3f
                drawRect(Color(0xFFFF9933), Offset.Zero, Size(size.width, h3))
                drawRect(Color.White, Offset(0f, h3), Size(size.width, h3))
                drawRect(Color(0xFF138808), Offset(0f, h3 * 2f), Size(size.width, h3))
                drawCircle(
                    color = Color(0xFF000080),
                    radius = h3 * 0.36f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            "JP" -> Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.White)
                drawCircle(
                    color = Color(0xFFBC002D),
                    radius = size.height * 0.28f,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }
            "US" -> Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.White)
                val stripeH = size.height / 7f
                for (i in 0 until 7 step 2) {
                    drawRect(Color(0xFFB22234), Offset(0f, i * stripeH), Size(size.width, stripeH))
                }
                drawRect(Color(0xFF3C3B6E), Offset.Zero, Size(size.width * 0.45f, size.height * 0.54f))
            }
            "KR" -> Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.White)
                val r = size.height * 0.25f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawArc(
                    color = Color(0xFFCD2E3A),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f)
                )
                drawArc(
                    color = Color(0xFF0047A0),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f)
                )
            }
            "DE" -> Canvas(Modifier.fillMaxSize()) {
                val h3 = size.height / 3f
                drawRect(Color(0xFF111111), Offset.Zero, Size(size.width, h3))
                drawRect(Color(0xFFDD0000), Offset(0f, h3), Size(size.width, h3))
                drawRect(Color(0xFFFFCE00), Offset(0f, h3 * 2f), Size(size.width, h3))
            }
            "FR" -> Canvas(Modifier.fillMaxSize()) {
                val w3 = size.width / 3f
                drawRect(Color(0xFF0055A4), Offset.Zero, Size(w3, size.height))
                drawRect(Color.White, Offset(w3, 0f), Size(w3, size.height))
                drawRect(Color(0xFFEF4135), Offset(w3 * 2f, 0f), Size(w3, size.height))
            }
            "NL" -> Canvas(Modifier.fillMaxSize()) {
                val h3 = size.height / 3f
                drawRect(Color(0xFFAE1C28), Offset.Zero, Size(size.width, h3))
                drawRect(Color.White, Offset(0f, h3), Size(size.width, h3))
                drawRect(Color(0xFF21468B), Offset(0f, h3 * 2f), Size(size.width, h3))
            }
            "SG" -> Canvas(Modifier.fillMaxSize()) {
                val h2 = size.height / 2f
                drawRect(Color(0xFFEF3340), Offset.Zero, Size(size.width, h2))
                drawRect(Color.White, Offset(0f, h2), Size(size.width, h2))
                drawCircle(
                    color = Color.White,
                    radius = h2 * 0.34f,
                    center = Offset(size.width * 0.24f, h2 * 0.5f)
                )
                drawCircle(
                    color = Color(0xFFEF3340),
                    radius = h2 * 0.28f,
                    center = Offset(size.width * 0.28f, h2 * 0.5f)
                )
            }
            "GB", "UK" -> Canvas(Modifier.fillMaxSize()) {
                drawRect(Color(0xFF012169))
                drawLine(Color.White, Offset.Zero, Offset(size.width, size.height), strokeWidth = 3.5.dp.toPx())
                drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = 3.5.dp.toPx())
                drawRect(Color.White, Offset(size.width * 0.41f, 0f), Size(size.width * 0.18f, size.height))
                drawRect(Color.White, Offset(0f, size.height * 0.38f), Size(size.width, size.height * 0.24f))
                drawRect(Color(0xFFC8102E), Offset(size.width * 0.45f, 0f), Size(size.width * 0.10f, size.height))
                drawRect(Color(0xFFC8102E), Offset(0f, size.height * 0.42f), Size(size.width, size.height * 0.16f))
            }
            "OVPN" -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(EmeraldDeep, ElectricBlue))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "OVPN",
                    color = TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskFontFamily
                )
            }
            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(listOf(CardSurfaceElevated, Color(0xFF1A3660)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = code.take(3).ifBlank { "VPN" },
                    color = CyanSky,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskFontFamily
                )
            }
        }
    }
}

@Composable
fun SignalBarsIndicator(
    bars: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom
    ) {
        val activeColor = when {
            bars >= 3 -> EmeraldNeon
            bars == 2 -> AmberPro
            else -> Color(0xFFFF6B6B)
        }
        for (i in 1..4) {
            val h = (6 + i * 3.5f).dp
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i <= bars) activeColor else Color(0xFF223654))
            )
            if (i < 4) Spacer(Modifier.width(2.5.dp))
        }
    }
}

@Composable
fun FeatureGlyphIcon(
    type: FeatureGlyph,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (type) {
            FeatureGlyph.BOLT -> {
                val p = Path().apply {
                    moveTo(cx + w * 0.08f, h * 0.08f)
                    lineTo(w * 0.22f, h * 0.54f)
                    lineTo(cx, h * 0.54f)
                    lineTo(cx - w * 0.08f, h * 0.92f)
                    lineTo(w * 0.78f, h * 0.44f)
                    lineTo(cx, h * 0.44f)
                    close()
                }
                drawPath(p, color = tint)
            }
            FeatureGlyph.SHIELD_CHECK -> {
                val p = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.86f, h * 0.22f)
                    cubicTo(w * 0.86f, h * 0.62f, w * 0.66f, h * 0.82f, cx, h * 0.92f)
                    cubicTo(w * 0.34f, h * 0.82f, w * 0.14f, h * 0.62f, w * 0.14f, h * 0.22f)
                    close()
                }
                drawPath(p, color = tint.copy(alpha = 0.22f))
                drawPath(p, color = tint, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
                val check = Path().apply {
                    moveTo(w * 0.34f, h * 0.50f)
                    lineTo(w * 0.46f, h * 0.62f)
                    lineTo(w * 0.68f, h * 0.38f)
                }
                drawPath(check, color = tint, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            FeatureGlyph.EYE_OFF -> {
                val eye = Path().apply {
                    moveTo(w * 0.10f, cy)
                    quadraticTo(cx, h * 0.20f, w * 0.90f, cy)
                    quadraticTo(cx, h * 0.80f, w * 0.10f, cy)
                }
                drawPath(eye, color = tint, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(color = tint, radius = w * 0.12f, center = Offset(cx, cy))
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.82f),
                    end = Offset(w * 0.84f, h * 0.18f),
                    strokeWidth = 2.3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            FeatureGlyph.INFINITY -> {
                val r = w * 0.19f
                drawCircle(
                    color = tint,
                    radius = r,
                    center = Offset(cx - r * 1.05f, cy),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawCircle(
                    color = tint,
                    radius = r,
                    center = Offset(cx + r * 1.05f, cy),
                    style = Stroke(width = 2.4.dp.toPx())
                )
            }
            FeatureGlyph.CROWN -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.72f)
                    lineTo(w * 0.10f, h * 0.32f)
                    lineTo(w * 0.34f, h * 0.50f)
                    lineTo(cx, h * 0.22f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.90f, h * 0.32f)
                    lineTo(w * 0.86f, h * 0.72f)
                    close()
                }
                drawPath(p, color = tint)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.77f),
                    size = Size(w * 0.72f, h * 0.10f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
            FeatureGlyph.GLOBE -> {
                val r = w * 0.40f
                drawCircle(tint, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.8.dp.toPx()))
                drawOval(
                    tint,
                    topLeft = Offset(cx - r * 0.48f, cy - r),
                    size = Size(r * 0.96f, r * 2f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawLine(tint, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 1.5.dp.toPx())
            }
            FeatureGlyph.STATS_BARS -> {
                val barW = w * 0.16f
                drawRoundRect(tint, Offset(w * 0.16f, h * 0.50f), Size(barW, h * 0.34f), CornerRadius(3f, 3f))
                drawRoundRect(tint, Offset(w * 0.42f, h * 0.24f), Size(barW, h * 0.60f), CornerRadius(3f, 3f))
                drawRoundRect(tint, Offset(w * 0.68f, h * 0.38f), Size(barW, h * 0.46f), CornerRadius(3f, 3f))
            }
            FeatureGlyph.HELP_CIRCLE -> {
                val r = w * 0.40f
                drawCircle(tint, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.8.dp.toPx()))
                drawArc(
                    tint,
                    startAngle = 200f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.13f, cy - h * 0.20f),
                    size = Size(w * 0.26f, h * 0.24f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(tint, radius = 1.8.dp.toPx(), center = Offset(cx, cy + h * 0.20f))
            }
            FeatureGlyph.ARROW_DOWN -> {
                drawLine(tint, Offset(cx, h * 0.18f), Offset(cx, h * 0.78f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - w * 0.22f, h * 0.56f), Offset(cx, h * 0.80f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + w * 0.22f, h * 0.56f), Offset(cx, h * 0.80f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
            FeatureGlyph.ARROW_UP -> {
                drawLine(tint, Offset(cx, h * 0.22f), Offset(cx, h * 0.82f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(cx - w * 0.22f, h * 0.44f), Offset(cx, h * 0.20f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + w * 0.22f, h * 0.44f), Offset(cx, h * 0.20f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
            FeatureGlyph.CLOCK -> {
                val r = w * 0.38f
                drawCircle(tint, radius = r, center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                drawLine(tint, Offset(cx, cy), Offset(cx, cy - r * 0.55f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(tint, Offset(cx, cy), Offset(cx + r * 0.45f, cy + r * 0.20f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            FeatureGlyph.SETTINGS_GEAR -> {
                val rOuter = w * 0.36f
                val rInner = w * 0.16f
                for (i in 0 until 8) {
                    val angle = (i * 45.0) * PI / 180.0
                    val x1 = cx + (rOuter * 0.78f * cos(angle)).toFloat()
                    val y1 = cy + (rOuter * 0.78f * sin(angle)).toFloat()
                    val x2 = cx + (rOuter * 1.12f * cos(angle)).toFloat()
                    val y2 = cy + (rOuter * 1.12f * sin(angle)).toFloat()
                    drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                }
                drawCircle(tint, radius = rOuter * 0.76f, center = Offset(cx, cy), style = Stroke(width = 2.2.dp.toPx()))
                drawCircle(tint, radius = rInner, center = Offset(cx, cy), style = Stroke(width = 1.8.dp.toPx()))
            }
        }
    }
}

enum class FeatureGlyph {
    BOLT,
    SHIELD_CHECK,
    EYE_OFF,
    INFINITY,
    CROWN,
    GLOBE,
    STATS_BARS,
    HELP_CIRCLE,
    ARROW_DOWN,
    ARROW_UP,
    CLOCK,
    SETTINGS_GEAR
}
