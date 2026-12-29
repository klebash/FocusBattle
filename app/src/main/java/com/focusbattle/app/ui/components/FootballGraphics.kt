package com.focusbattle.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusbattle.app.ui.theme.StadiumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom vector shield crest styled for the club (no external images needed).
 */
@Composable
fun ClubCrest(
    primaryColor: Color,
    accentColor: Color,
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    locked: Boolean = false
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val shield = Path().apply {
                moveTo(w * 0.5f, h * 0.06f)
                lineTo(w * 0.88f, h * 0.20f)
                lineTo(w * 0.83f, h * 0.62f)
                quadraticTo(w * 0.74f, h * 0.84f, w * 0.5f, h * 0.95f)
                quadraticTo(w * 0.26f, h * 0.84f, w * 0.17f, h * 0.62f)
                lineTo(w * 0.12f, h * 0.20f)
                close()
            }

            val fillBrush = if (locked) {
                Brush.verticalGradient(listOf(Color(0xFFF3E6E8), Color(0xFFE7D3D6)))
            } else {
                Brush.verticalGradient(listOf(primaryColor, primaryColor.copy(alpha = 0.88f)))
            }
            drawPath(shield, brush = fillBrush)
            drawPath(
                shield,
                color = if (locked) Color(0xFFD5BEC2) else Color.White,
                style = Stroke(width = w * 0.06f)
            )
            // Subtle inner stripe
            if (!locked) {
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(w * 0.5f, h * 0.14f),
                    end = Offset(w * 0.5f, h * 0.87f),
                    strokeWidth = w * 0.025f
                )
            }
        }
        Text(
            text = if (locked) "?" else initials,
            color = if (locked) StadiumColors.TextMuted else Color.White,
            fontSize = (size.value * 0.24f).sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}

/**
 * Custom football shirt icon with squad number drawn via Canvas.
 */
@Composable
fun JerseyBadge(
    number: Int,
    kitColor: Color,
    trimColor: Color,
    unlocked: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            val shirt = Path().apply {
                // Collar
                moveTo(w * 0.35f, h * 0.10f)
                quadraticTo(w * 0.50f, h * 0.22f, w * 0.65f, h * 0.10f)
                // Right shoulder & sleeve
                lineTo(w * 0.94f, h * 0.26f)
                lineTo(w * 0.84f, h * 0.48f)
                lineTo(w * 0.72f, h * 0.41f)
                // Right torso
                lineTo(w * 0.72f, h * 0.90f)
                lineTo(w * 0.28f, h * 0.90f)
                // Left torso
                lineTo(w * 0.28f, h * 0.41f)
                // Left sleeve & shoulder
                lineTo(w * 0.16f, h * 0.48f)
                lineTo(w * 0.06f, h * 0.26f)
                close()
            }

            if (unlocked) {
                drawPath(
                    path = shirt,
                    brush = Brush.verticalGradient(
                        listOf(kitColor, kitColor.copy(alpha = 0.82f))
                    )
                )
                drawPath(
                    path = shirt,
                    color = trimColor,
                    style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
                )
            } else {
                drawPath(
                    path = shirt,
                    color = Color(0x660D1D16)
                )
                drawPath(
                    path = shirt,
                    color = Color(0x88FFFFFF),
                    style = Stroke(width = w * 0.03f)
                )
            }
        }
        Text(
            text = if (unlocked) number.toString() else "?",
            color = if (unlocked) Color.White else Color(0xBBFFFFFF),
            fontSize = (size.value * 0.30f).sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = size * 0.08f)
        )
    }
}

/**
 * Stylized chibi football player avatar (uses bespoke generated artwork, with a matching
 * illustrated Canvas fallback for players not yet generated).
 */
@Composable
fun PlayerAvatar(
    playerId: String,
    playerName: String,
    number: Int,
    kitColor: Color,
    accentColor: Color,
    unlocked: Boolean,
    size: Dp = 56.dp,
    redCarded: Boolean = false,
    saturation: Float = 1f, // 0f = grayscale silhouette, 1f = full vibrant color
    showLockOverlay: Boolean = !unlocked,
    modifier: Modifier = Modifier
) {
    val avatarRes = PlayerAvatarRegistry.avatarResFor(playerId)
    val effectiveSat = when {
        redCarded -> 0.12f
        !unlocked -> 0.08f
        else -> saturation.coerceIn(0f, 1f)
    }
    val colorMatrix = ColorMatrix().apply { setToSaturation(effectiveSat) }
    val borderColor = when {
        redCarded -> StadiumColors.RedCard
        unlocked -> accentColor
        else -> Color(0x66FFFFFF)
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Color(0xFF122B22))
                .border(
                    width = if (unlocked || redCarded) 2.5.dp else 1.5.dp,
                    color = borderColor,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (avatarRes != null) {
                Image(
                    painter = painterResource(id = avatarRes),
                    contentDescription = playerName,
                    contentScale = ContentScale.Crop,
                    colorFilter = if (effectiveSat < 0.99f) ColorFilter.colorMatrix(colorMatrix) else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (unlocked || redCarded) 1f else 0.42f)
                )
            } else {
                // Distinct procedural flat-shaded chibi portrait for each Liverpool legend
                LegendChibiAvatar(
                    playerId = playerId,
                    kitColor = kitColor,
                    accentColor = accentColor,
                    number = number,
                    alpha = if (unlocked || redCarded) 1f else 0.42f,
                    grayscale = effectiveSat < 0.5f
                )
            }

            if (redCarded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(StadiumColors.RedCard.copy(alpha = 0.28f))
                )
            } else if (showLockOverlay) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99081410)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "?",
                        color = Color(0xDDFFFFFF),
                        fontSize = (size.value * 0.38f).sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChibiAvatar(
    playerId: String,
    kitColor: Color,
    accentColor: Color,
    number: Int,
    alpha: Float,
    grayscale: Boolean
) {
    val hash = kotlin.math.abs(playerId.hashCode())

    // Player-specific traits for iconic Liverpool legends + deterministic fallback for the rest
    val skinTones = listOf(
        Color(0xFFF3CFAF), // fair
        Color(0xFFE5B891), // warm light
        Color(0xFFC99268), // olive/tan
        Color(0xFF9C6842), // medium brown
        Color(0xFF6D452D)  // rich dark brown
    )
    val hairColors = listOf(
        Color(0xFF1D1816), // black
        Color(0xFF3E291C), // dark brown
        Color(0xFF6B4423), // chestnut
        Color(0xFFB58A4F), // blonde/sandy
        Color(0xFF8C5327)  // auburn
    )

    val skinBase = when (playerId) {
        "liv_barnes", "liv_mane" -> Color(0xFF6D452D)
        "liv_suarez", "liv_firmino" -> Color(0xFFC99268)
        "liv_torres", "liv_hyypia" -> Color(0xFFF3CFAF)
        else -> skinTones[hash % 3]
    }
    val hairBase = when (playerId) {
        "liv_torres", "liv_hyypia", "liv_keegan" -> Color(0xFFB58A4F)
        "liv_rush", "liv_souness", "liv_grobbelaar", "liv_gerrard", "liv_barnes", "liv_mane" -> Color(0xFF1D1816)
        "liv_dalglish", "liv_fowler", "liv_hansen" -> Color(0xFF3E291C)
        else -> hairColors[(hash / 7) % hairColors.size]
    }
    val hairStyle = when (playerId) {
        "liv_keegan", "liv_mcmanaman", "liv_souness" -> 2 // fuller retro / wavy
        "liv_torres", "liv_dalglish", "liv_hansen" -> 1   // side-part swept
        "liv_barnes", "liv_mane" -> 0                     // short fade
        else -> (hash / 13) % 3
    }
    val hasMoustache = playerId in setOf("liv_rush", "liv_souness", "liv_grobbelaar", "liv_lawrenson")
    val hasBeard = playerId in setOf("liv_gerrard", "liv_suarez", "liv_mane") || (hash % 7 == 0 && !hasMoustache)

    val skin = if (grayscale) Color(0xFF8A8A8A) else skinBase
    val skinShadow = if (grayscale) Color(0xFF6E6E6E) else skinBase.copy(
        red = (skinBase.red * 0.85f).coerceIn(0f, 1f),
        green = (skinBase.green * 0.85f).coerceIn(0f, 1f),
        blue = (skinBase.blue * 0.85f).coerceIn(0f, 1f)
    )
    val hair = if (grayscale) Color(0xFF2B2B2B) else hairBase
    val jersey = if (grayscale) Color(0xFF555555) else kitColor
    val trim = if (grayscale) Color(0xFF9E9E9E) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(color = Color(0xFF1A0D10))

            // Subtle radial spotlight behind legend
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(jersey.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.5f, h * 0.45f)
            )

            // Shoulders & jersey
            val torso = Path().apply {
                moveTo(w * 0.14f, h * 1.02f)
                quadraticTo(w * 0.16f, h * 0.72f, w * 0.39f, h * 0.69f)
                lineTo(w * 0.61f, h * 0.69f)
                quadraticTo(w * 0.84f, h * 0.72f, w * 0.86f, h * 1.02f)
                close()
            }
            drawPath(torso, color = jersey)

            // White collar
            drawArc(
                color = trim,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.38f, h * 0.62f),
                size = Size(w * 0.24f, h * 0.14f),
                style = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
            )

            // Neck
            drawRoundRect(
                color = skinShadow,
                topLeft = Offset(w * 0.42f, h * 0.59f),
                size = Size(w * 0.16f, h * 0.13f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )

            // Ears
            drawCircle(color = skinShadow, radius = w * 0.065f, center = Offset(w * 0.25f, h * 0.44f))
            drawCircle(color = skinShadow, radius = w * 0.065f, center = Offset(w * 0.75f, h * 0.44f))

            // Head
            drawOval(
                color = skin,
                topLeft = Offset(w * 0.26f, h * 0.18f),
                size = Size(w * 0.48f, h * 0.48f)
            )

            // Hair style variations
            val hairPath = when (hairStyle) {
                0 -> Path().apply { // crisp short fade
                    moveTo(w * 0.26f, h * 0.36f)
                    quadraticTo(w * 0.24f, h * 0.17f, w * 0.50f, h * 0.16f)
                    quadraticTo(w * 0.76f, h * 0.17f, w * 0.74f, h * 0.36f)
                    quadraticTo(w * 0.68f, h * 0.27f, w * 0.50f, h * 0.27f)
                    quadraticTo(w * 0.32f, h * 0.27f, w * 0.26f, h * 0.36f)
                    close()
                }
                1 -> Path().apply { // classic side-part swept
                    moveTo(w * 0.24f, h * 0.40f)
                    quadraticTo(w * 0.20f, h * 0.15f, w * 0.52f, h * 0.14f)
                    quadraticTo(w * 0.78f, h * 0.16f, w * 0.76f, h * 0.38f)
                    quadraticTo(w * 0.68f, h * 0.24f, w * 0.44f, h * 0.26f)
                    quadraticTo(w * 0.30f, h * 0.28f, w * 0.24f, h * 0.40f)
                    close()
                }
                else -> Path().apply { // fuller retro / wavy 70s-80s
                    moveTo(w * 0.21f, h * 0.48f)
                    quadraticTo(w * 0.17f, h * 0.14f, w * 0.50f, h * 0.13f)
                    quadraticTo(w * 0.83f, h * 0.14f, w * 0.79f, h * 0.48f)
                    quadraticTo(w * 0.73f, h * 0.28f, w * 0.50f, h * 0.25f)
                    quadraticTo(w * 0.27f, h * 0.28f, w * 0.21f, h * 0.48f)
                    close()
                }
            }
            drawPath(hairPath, color = hair)

            // Eyebrows
            drawLine(
                color = hair,
                start = Offset(w * 0.34f, h * 0.37f),
                end = Offset(w * 0.44f, h * 0.36f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = hair,
                start = Offset(w * 0.56f, h * 0.36f),
                end = Offset(w * 0.66f, h * 0.37f),
                strokeWidth = w * 0.028f,
                cap = StrokeCap.Round
            )

            // Eyes
            drawCircle(color = Color.White, radius = w * 0.048f, center = Offset(w * 0.39f, h * 0.43f))
            drawCircle(color = Color.White, radius = w * 0.048f, center = Offset(w * 0.61f, h * 0.43f))
            drawCircle(color = Color(0xFF1F1612), radius = w * 0.028f, center = Offset(w * 0.39f, h * 0.43f))
            drawCircle(color = Color(0xFF1F1612), radius = w * 0.028f, center = Offset(w * 0.61f, h * 0.43f))
            drawCircle(color = Color.White, radius = w * 0.011f, center = Offset(w * 0.402f, h * 0.418f))
            drawCircle(color = Color.White, radius = w * 0.011f, center = Offset(w * 0.622f, h * 0.418f))

            // Beard / stubble
            if (hasBeard) {
                drawArc(
                    color = hair.copy(alpha = 0.85f),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.30f, h * 0.46f),
                    size = Size(w * 0.40f, h * 0.20f),
                    style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
                )
            }

            // Iconic moustache for Rush, Souness, Grobbelaar, Lawrenson
            if (hasMoustache) {
                drawRoundRect(
                    color = hair,
                    topLeft = Offset(w * 0.38f, h * 0.50f),
                    size = Size(w * 0.24f, h * 0.042f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
            }

            // Smile
            drawArc(
                color = Color.White,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = true,
                topLeft = Offset(w * 0.40f, h * 0.52f),
                size = Size(w * 0.20f, h * 0.07f)
            )
        }
        Text(
            text = number.toString(),
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.dp)
        )
    }
}

/**
 * Clean, minimal player avatar rendered on the 4-3-3 pitch (tap for full details).
 */
@Composable
fun PitchPlayerNode(
    playerId: String,
    playerName: String,
    shortName: String,
    number: Int,
    positionCode: String,
    minMinutesToScout: Int,
    stars: Int,
    unlocked: Boolean,
    isGoalKeeper: Boolean,
    kitColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val actualKit = if (isGoalKeeper) Color(0xFF1B5E20) else kitColor

    Column(
        modifier = modifier.width(74.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PlayerAvatar(
            playerId = playerId,
            playerName = playerName,
            number = number,
            kitColor = actualKit,
            accentColor = Color.White,
            unlocked = unlocked,
            size = 54.dp
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xE8FFFFFF))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shortName,
                color = StadiumColors.TextPrimary,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Football pitch background with mowed turf stripes and regulation white lines.
 */
@Composable
fun FootballPitchCanvas(
    pitchColor: Color = StadiumColors.PitchLight,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stripeCount = 10
        val stripeH = h / stripeCount
        val stripeDark = Color(
            red = (pitchColor.red * 0.86f).coerceIn(0f, 1f),
            green = (pitchColor.green * 0.86f).coerceIn(0f, 1f),
            blue = (pitchColor.blue * 0.86f).coerceIn(0f, 1f),
            alpha = 1f
        )

        for (i in 0 until stripeCount) {
            drawRect(
                color = if (i % 2 == 0) pitchColor else stripeDark,
                topLeft = Offset(0f, i * stripeH),
                size = Size(w, stripeH + 1f)
            )
        }

        val lineStroke = Stroke(width = 2.5.dp.toPx())
        val pad = 10.dp.toPx()
        val lineColor = StadiumColors.PitchLine

        // Outer touchlines
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2, h - pad * 2),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = lineStroke
        )

        // Halfway line
        val midY = h / 2f
        drawLine(
            color = lineColor,
            start = Offset(pad, midY),
            end = Offset(w - pad, midY),
            strokeWidth = 2.dp.toPx()
        )

        // Center circle & spot
        val centerR = w * 0.14f
        drawCircle(
            color = lineColor,
            radius = centerR,
            center = Offset(w / 2f, midY),
            style = lineStroke
        )
        drawCircle(
            color = lineColor,
            radius = 3.5.dp.toPx(),
            center = Offset(w / 2f, midY)
        )

        // Top penalty box (attacking end)
        val boxW = w * 0.56f
        val boxH = h * 0.16f
        drawRect(
            color = lineColor,
            topLeft = Offset((w - boxW) / 2f, pad),
            size = Size(boxW, boxH),
            style = lineStroke
        )
        val smallBoxW = w * 0.28f
        val smallBoxH = h * 0.065f
        drawRect(
            color = lineColor,
            topLeft = Offset((w - smallBoxW) / 2f, pad),
            size = Size(smallBoxW, smallBoxH),
            style = lineStroke
        )

        // Bottom penalty box (defending/GK end)
        drawRect(
            color = lineColor,
            topLeft = Offset((w - boxW) / 2f, h - pad - boxH),
            size = Size(boxW, boxH),
            style = lineStroke
        )
        drawRect(
            color = lineColor,
            topLeft = Offset((w - smallBoxW) / 2f, h - pad - smallBoxH),
            size = Size(smallBoxW, smallBoxH),
            style = lineStroke
        )

        // Penalty spots
        drawCircle(
            color = lineColor,
            radius = 3.dp.toPx(),
            center = Offset(w / 2f, pad + boxH * 0.68f)
        )
        drawCircle(
            color = lineColor,
            radius = 3.dp.toPx(),
            center = Offset(w / 2f, h - pad - boxH * 0.68f)
        )
    }
}

/**
 * Circular stadium countdown ring with tick marks and glowing arc.
 */
@Composable
fun FocusRingCanvas(
    progress: Float,
    accentColor: Color,
    isRunning: Boolean,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 14.dp.toPx()
        val diameter = size.minDimension - strokeWidth * 2
        val topLeft = Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f
        )
        val ringSize = Size(diameter, diameter)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = diameter / 2f

        // Soft white & pale blue inner circle matching fixed Blue & White theme
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFEAF1FA)),
                center = center,
                radius = radius - strokeWidth * 0.6f
            ),
            radius = radius - strokeWidth * 0.6f,
            center = center
        )

        // Subtle inner ring
        drawCircle(
            color = accentColor.copy(alpha = 0.14f),
            radius = radius - strokeWidth * 1.4f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Minute tick marks around the outside
        val tickOuter = radius + strokeWidth * 0.95f
        val tickInner = radius + strokeWidth * 0.68f
        for (i in 0 until 24) {
            val angle = (i * 15.0 - 90.0) * PI / 180.0
            val sx = center.x + (cos(angle) * tickInner).toFloat()
            val sy = center.y + (sin(angle) * tickInner).toFloat()
            val ex = center.x + (cos(angle) * tickOuter).toFloat()
            val ey = center.y + (sin(angle) * tickOuter).toFloat()
            drawLine(
                color = if (i % 6 == 0) accentColor.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.15f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = if (i % 6 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Background track
        drawArc(
            color = Color(0xFFD6E2F0),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Progress arc
        val activeColor = when {
            isWarning -> StadiumColors.RedCard
            else -> accentColor
        }
        val sweep = (progress.coerceIn(0f, 1f)) * 360f
        if (sweep > 0.5f) {
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = ringSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Simple minimalist bottom nav icons drawn with Canvas so we avoid missing icon packs.
 */
@Composable
fun NavMarketIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
        val bag = Path().apply {
            moveTo(w * 0.18f, h * 0.34f)
            lineTo(w * 0.82f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.86f)
            lineTo(w * 0.14f, h * 0.86f)
            close()
        }
        drawPath(bag, color = color, style = stroke)
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.32f, h * 0.14f),
            size = Size(w * 0.36f, h * 0.40f),
            style = stroke
        )
    }
}

@Composable
fun NavBackIcon(color: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(w * 0.62f, h * 0.22f)
            lineTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.78f)
        }
        drawPath(arrow, color = color, style = stroke)
    }
}

@Composable
fun NavSettingsIcon(color: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color = color, radius = w * 0.18f, center = center, style = stroke)
        for (i in 0 until 6) {
            val angle = (i * 60.0) * PI / 180.0
            val sx = center.x + (cos(angle) * w * 0.27f).toFloat()
            val sy = center.y + (sin(angle) * h * 0.27f).toFloat()
            val ex = center.x + (cos(angle) * w * 0.42f).toFloat()
            val ey = center.y + (sin(angle) * h * 0.42f).toFloat()
            drawLine(color = color, start = Offset(sx, sy), end = Offset(ex, ey), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
fun NavSearchIcon(color: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color = color, radius = w * 0.27f, center = Offset(w * 0.43f, h * 0.43f), style = stroke)
        drawLine(color = color, start = Offset(w * 0.63f, h * 0.63f), end = Offset(w * 0.85f, h * 0.85f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun NavHomeIcon(color: Color, modifier: Modifier = Modifier.size(16.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
        val roof = Path().apply {
            moveTo(w * 0.12f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.50f)
        }
        drawPath(roof, color = color, style = stroke)
        drawLine(color = color, start = Offset(w * 0.24f, h * 0.44f), end = Offset(w * 0.24f, h * 0.86f), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.76f, h * 0.44f), end = Offset(w * 0.76f, h * 0.86f), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.24f, h * 0.86f), end = Offset(w * 0.76f, h * 0.86f), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun NavTimerIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color = color, radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.55f), style = stroke)
        drawLine(color = color, start = Offset(w * 0.38f, h * 0.12f), end = Offset(w * 0.62f, h * 0.12f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.5f, h * 0.55f), end = Offset(w * 0.5f, h * 0.36f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(w * 0.5f, h * 0.55f), end = Offset(w * 0.65f, h * 0.62f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun NavPitchIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx())
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = Size(w * 0.76f, h * 0.72f),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = stroke
        )
        drawLine(color = color, start = Offset(w * 0.12f, h * 0.5f), end = Offset(w * 0.88f, h * 0.5f), strokeWidth = 1.7.dp.toPx())
        drawCircle(color = color, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
    }
}

@Composable
fun NavTrophyIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
        val cup = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            lineTo(w * 0.75f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.68f, w * 0.32f, h * 0.50f)
            close()
        }
        drawPath(cup, color = color, style = stroke)
        drawLine(color = color, start = Offset(w * 0.50f, h * 0.60f), end = Offset(w * 0.50f, h * 0.80f), strokeWidth = 2.dp.toPx())
        drawLine(color = color, start = Offset(w * 0.30f, h * 0.82f), end = Offset(w * 0.70f, h * 0.82f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun NavStatsIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.18f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.52f),
            size = Size(barW, h * 0.34f),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.41f, h * 0.28f),
            size = Size(barW, h * 0.58f),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.68f, h * 0.14f),
            size = Size(barW, h * 0.72f),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
    }
}
