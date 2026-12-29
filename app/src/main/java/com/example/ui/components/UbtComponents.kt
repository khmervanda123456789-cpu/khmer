package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GraphData
import com.example.data.QuestionMedia
import com.example.ui.theme.ChartBackground
import com.example.ui.theme.ChartGridLine
import com.example.ui.theme.ChartInk
import com.example.ui.theme.LocalUbtPalette
import com.example.ui.theme.SplashAccentSky
import com.example.ui.theme.SplashBlueBottom
import com.example.ui.theme.SplashBlueTop
import com.example.ui.theme.SplashLogoBlue
import com.example.ui.theme.SplashRing1
import com.example.ui.theme.SplashRing2
import com.example.ui.theme.SplashRing3
import com.example.ui.theme.SplashRing4
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

data class DropletEvent(
    val id: Long,
    val center: Offset
)

class DropletFeedbackController(
    private val onPlayClickSound: () -> Unit
) {
    private var nextId = 0L
    val droplets = mutableStateListOf<DropletEvent>()

    fun trigger(rootCenter: Offset) {
        onPlayClickSound()
        val id = ++nextId
        droplets.add(DropletEvent(id = id, center = rootCenter))
    }

    fun remove(id: Long) {
        droplets.removeAll { it.id == id }
    }
}

val LocalDropletController = staticCompositionLocalOf {
    DropletFeedbackController {}
}

@Composable
fun DropletOverlayHost(
    controller: DropletFeedbackController,
    content: @Composable BoxScope.() -> Unit
) {
    CompositionLocalProvider(LocalDropletController provides controller) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            controller.droplets.toList().forEach { droplet ->
                AnimatedDroplet(
                    droplet = droplet,
                    onFinished = { controller.remove(droplet.id) }
                )
            }
        }
    }
}

@Composable
private fun AnimatedDroplet(
    droplet: DropletEvent,
    onFinished: () -> Unit
) {
    val progress = remember(droplet.id) { Animatable(0f) }
    LaunchedEffect(droplet.id) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing))
        onFinished()
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.value
        val baseRadius = 45.dp.toPx()
        val scaleX: Float
        val scaleY: Float
        val alpha: Float
        when {
            p < 0.45f -> {
                val t = p / 0.45f
                scaleX = 0.2f + (1.15f - 0.2f) * t
                scaleY = 0.2f + (0.9f - 0.2f) * t
                alpha = 1f
            }
            p < 0.70f -> {
                val t = (p - 0.45f) / 0.25f
                scaleX = 1.15f + (1.2f - 1.15f) * t
                scaleY = 0.9f + (1.3f - 0.9f) * t
                alpha = 1f - 0.2f * t
            }
            else -> {
                val t = (p - 0.70f) / 0.30f
                scaleX = 1.2f + (1.7f - 1.2f) * t
                scaleY = 1.3f + (1.7f - 1.3f) * t
                alpha = 0.8f * (1f - t)
            }
        }
        val r = baseRadius * ((scaleX + scaleY) / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.75f * alpha),
                    Color(0xFF8CC8FF).copy(alpha = 0.22f * alpha),
                    Color.White.copy(alpha = 0.55f * alpha)
                ),
                center = Offset(droplet.center.x - r * 0.25f, droplet.center.y - r * 0.25f),
                radius = r.coerceAtLeast(1f)
            ),
            radius = r,
            center = droplet.center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f * alpha),
            radius = r,
            center = droplet.center,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 1.5.dp,
    cornerRadius: Dp = 8.dp,
    glowShadow: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalUbtPalette.current
    val dropletController = LocalDropletController.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var centerInRoot by remember { mutableStateOf(Offset.Zero) }

    val resolvedBg = containerColor ?: if (isPrimary) palette.blue else palette.card
    val resolvedFg = contentColor ?: if (isPrimary) palette.onBlue else palette.ink
    val resolvedBorder = borderColor ?: when {
        containerColor != null -> Color.Transparent
        isPrimary -> palette.blue
        else -> palette.line
    }

    val shape = RoundedCornerShape(cornerRadius)
    val glassBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (enabled) 0.30f else 0.10f),
            Color.Transparent,
            Color.White.copy(alpha = if (enabled) 0.14f else 0.05f)
        )
    )

    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = taggedModifier
            .heightIn(min = 48.dp)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                centerInRoot = Offset(
                    pos.x + coords.size.width / 2f,
                    pos.y + coords.size.height / 2f
                )
            }
            .graphicsLayer {
                val scale = if (pressed && enabled) 1.04f else 1f
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .then(
                if (glowShadow && enabled) {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = shape,
                        ambientColor = resolvedBg,
                        spotColor = resolvedBg
                    )
                } else {
                    Modifier.shadow(
                        elevation = if (enabled) 3.dp else 0.dp,
                        shape = shape,
                        ambientColor = Color(0x2E001E5A),
                        spotColor = Color(0x2E001E5A)
                    )
                }
            )
            .clip(shape)
            .background(resolvedBg)
            .background(glassBrush)
            .then(
                if (resolvedBorder != Color.Transparent) {
                    Modifier.border(borderWidth, resolvedBorder, shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = resolvedFg.copy(alpha = 0.25f))
            ) {
                dropletController.trigger(centerInRoot)
                onClick()
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedFg) {
            content()
        }
    }
}

@Composable
fun UbtBox(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalUbtPalette.current
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(borderWidth, borderColor ?: palette.line, shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun UbtDoubleUnderlineHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalUbtPalette.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.ink,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(palette.blue)
        )
        Spacer(modifier = Modifier.height(2.5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(palette.blue)
        )
    }
}

@Composable
fun SplashGradientShell(
    modifier: Modifier = Modifier,
    pulseStartOverlay: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "logo_pulse")
    val logoScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(SplashBlueTop, SplashBlueBottom),
                    center = Offset(0.5f, 0.4f),
                    radius = 1600f
                )
            )
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Layered circular pulsing UBT badge matching CSS .logo
            Box(
                modifier = Modifier
                    .padding(top = 24.dp, bottom = 44.dp)
                    .size(228.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(228.dp)
                        .clip(CircleShape)
                        .background(SplashRing3)
                        .border(1.dp, SplashRing4, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(166.dp)
                        .clip(CircleShape)
                        .background(SplashRing1)
                        .border(2.dp, SplashRing2, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(SplashLogoBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = "UBT",
                            color = SplashBlueTop,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Title: EPS TOPIK UBT
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                        append("EPS TOPIK ")
                    }
                    withStyle(SpanStyle(color = SplashAccentSky, fontWeight = FontWeight.ExtraBold)) {
                        append("UBT")
                    }
                },
                fontFamily = FontFamily.SansSerif,
                fontSize = 34.sp,
                lineHeight = 42.sp,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            content()

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.splash_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun QuestionMediaView(
    media: QuestionMedia,
    animateBars: Boolean = false,
    animationKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    when (media) {
        QuestionMedia.None -> Unit
        is QuestionMedia.Emoji -> {
            Text(
                text = media.symbol,
                fontSize = 86.sp,
                lineHeight = 112.sp,
                textAlign = TextAlign.Center,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
        is QuestionMedia.DrawableImage -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = media.resId),
                    contentDescription = "그림",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                )
            }
        }
        is QuestionMedia.FileImage -> {
            val file = remember(media.path) { File(media.path) }
            if (file.exists()) {
                Box(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = file,
                        contentDescription = "그림",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                    )
                }
            }
        }
        is QuestionMedia.BarGraph -> {
            KoreanBarGraphCard(
                graph = media.graph,
                animateBars = animateBars,
                animationKey = animationKey,
                modifier = modifier
            )
        }
    }
}

@Composable
fun KoreanBarGraphCard(
    graph: GraphData,
    animateBars: Boolean,
    animationKey: Any,
    modifier: Modifier = Modifier
) {
    val barProgress = remember(animationKey, animateBars) { Animatable(if (animateBars) 0f else 1f) }
    LaunchedEffect(animationKey, animateBars) {
        if (animateBars) {
            barProgress.snapTo(0f)
            barProgress.animateTo(1f, tween(durationMillis = 800, easing = FastOutSlowInEasing))
        } else {
            barProgress.snapTo(1f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .background(ChartBackground)
            .border(1.dp, ChartInk)
            .padding(start = 8.dp, top = 12.dp, end = 18.dp, bottom = 8.dp)
    ) {
        Text(
            text = graph.title,
            color = ChartInk,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        graph.items.forEach { item ->
            val ratio = (item.value.toFloat() / graph.maxValue.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f) * barProgress.value
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.label,
                    color = ChartInk,
                    fontSize = 13.sp,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .width(68.dp)
                        .padding(end = 8.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .drawBehind {
                            val strokeW = 1.dp.toPx()
                            for (step in 0..4) {
                                val x = size.width * (step / 4f)
                                drawLine(
                                    color = ChartGridLine,
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = strokeW
                                )
                            }
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .height(14.dp)
                            .background(ChartInk)
                    )
                }
            }
        }

        // Axis ticks row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(68.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (i in 0..4) {
                    val value = graph.maxValue * i / 4.0
                    val label = if (value % 1.0 == 0.0) value.roundToInt().toString() else value.toString()
                    Text(
                        text = label,
                        color = ChartInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Text(
            text = "(단위: ${graph.unit})",
            color = ChartInk,
            fontSize = 12.sp,
            textAlign = TextAlign.End,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}

@Composable
fun SimpleMarkdownText(
    markdown: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val lines = remember(markdown) { markdown.lines() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        lines.forEach { rawLine ->
            val trimmed = rawLine.trimEnd()
            when {
                trimmed.startsWith("### ") -> Text(
                    text = parseInlineBold(trimmed.removePrefix("### ")),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 24.sp
                )
                trimmed.startsWith("## ") -> Text(
                    text = parseInlineBold(trimmed.removePrefix("## ")),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 26.sp
                )
                trimmed.startsWith("# ") -> Text(
                    text = parseInlineBold(trimmed.removePrefix("# ")),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 28.sp
                )
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> Text(
                    text = parseInlineBold("• " + trimmed.drop(2)),
                    color = color,
                    fontSize = 14.sp,
                    lineHeight = 24.sp
                )
                trimmed.isEmpty() -> Spacer(modifier = Modifier.height(4.dp))
                else -> Text(
                    text = parseInlineBold(trimmed),
                    color = color,
                    fontSize = 14.sp,
                    lineHeight = 24.sp
                )
            }
        }
    }
}

private fun parseInlineBold(text: String) = buildAnnotatedString {
    var idx = 0
    while (idx < text.length) {
        val start = text.indexOf("**", idx)
        if (start == -1) {
            append(text.substring(idx))
            break
        }
        val end = text.indexOf("**", start + 2)
        if (end == -1) {
            append(text.substring(idx))
            break
        }
        append(text.substring(idx, start))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(text.substring(start + 2, end))
        }
        idx = end + 2
    }
}

fun formatClock(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}
