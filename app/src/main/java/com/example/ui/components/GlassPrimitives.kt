package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalNoxGlass
import kotlinx.coroutines.delay

@Composable
fun FrostedGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalNoxGlass.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.background)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left warm feline amber ambient orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.ambientOrbPrimary, Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.14f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.16f, h * 0.14f),
                radius = w * 0.65f
            )

            // Bottom-right emerald hunting orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.ambientOrbSecondary, Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.78f),
                    radius = w * 0.68f
                ),
                center = Offset(w * 0.86f, h * 0.78f),
                radius = w * 0.68f
            )

            // Subtle mid cool depth sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (glass.isDark) Color(0x1E3B82F6) else Color(0x1A60A5FA),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.25f),
                    radius = w * 0.45f
                ),
                center = Offset(w * 0.82f, h * 0.25f),
                radius = w * 0.45f
            )
        }
        content()
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    tintOverride: Color? = null,
    borderOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalNoxGlass.current
    val fill = tintOverride ?: if (strong) glass.glassSurfaceStrong else glass.glassSurface
    val borderBrush = if (borderOverride != null) {
        Brush.linearGradient(listOf(borderOverride, borderOverride))
    } else {
        Brush.linearGradient(
            colors = listOf(
                glass.specularHighlight,
                glass.hairlineBorder,
                glass.hairlineBorder
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun GlassClickablePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    minTouchSize: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalNoxGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "pill_press_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(backgroundColor ?: glass.glassPill)
            .border(1.dp, borderColor ?: glass.hairlineBorder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .then(if (minTouchSize >= 48.dp) Modifier.minimumInteractiveComponentSize() else Modifier),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun FormattedMarkdownText(
    markdown: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val segments = remember(markdown) { splitMarkdownSegments(markdown) }
    val glass = LocalNoxGlass.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.CodeBlock -> {
                    CodeBlockCard(
                        language = segment.language,
                        code = segment.code,
                        bgColor = glass.codeBlockBg,
                        borderColor = glass.hairlineBorder,
                        accentColor = glass.accentEmerald,
                        textColor = textColor
                    )
                }
                is MarkdownSegment.RichParagraph -> {
                    SelectionContainer {
                        Text(
                            text = buildInlineAnnotatedString(
                                raw = segment.text,
                                baseColor = textColor,
                                codeBg = glass.codeBlockBg,
                                accentColor = glass.accentAmber
                            ),
                            style = MaterialTheme.typography.bodyLarge.copy(color = textColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    bgColor: Color,
    borderColor: Color,
    accentColor: Color,
    textColor: Color
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = language.ifBlank { "code" }.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(code))
                    copied = true
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    contentDescription = "Copy code",
                    tint = if (copied) accentColor else textColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(borderColor)
        )
        SelectionContainer {
            Text(
                text = code,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = textColor
                ),
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

private sealed interface MarkdownSegment {
    data class RichParagraph(val text: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

private fun splitMarkdownSegments(raw: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    val lines = raw.replace("\r\n", "\n").lines()
    val textBuf = StringBuilder()
    val codeBuf = StringBuilder()
    var inCode = false
    var codeLang = ""

    fun flushText() {
        val str = textBuf.toString().trim()
        if (str.isNotEmpty()) {
            result.add(MarkdownSegment.RichParagraph(str))
        }
        textBuf.clear()
    }

    for (line in lines) {
        val trimmed = line.trimStart()
        if (!inCode && trimmed.startsWith("```")) {
            flushText()
            inCode = true
            codeLang = trimmed.removePrefix("```").trim()
        } else if (inCode && trimmed.startsWith("```")) {
            result.add(MarkdownSegment.CodeBlock(codeLang, codeBuf.toString().trimEnd()))
            codeBuf.clear()
            codeLang = ""
            inCode = false
        } else if (inCode) {
            if (codeBuf.isNotEmpty()) codeBuf.append('\n')
            codeBuf.append(line)
        } else {
            if (textBuf.isNotEmpty()) textBuf.append('\n')
            textBuf.append(line)
        }
    }

    if (inCode && codeBuf.isNotEmpty()) {
        result.add(MarkdownSegment.CodeBlock(codeLang, codeBuf.toString().trimEnd()))
    } else {
        flushText()
    }
    return result
}

private fun buildInlineAnnotatedString(
    raw: String,
    baseColor: Color,
    codeBg: Color,
    accentColor: Color
): AnnotatedString = buildAnnotatedString {
    val lines = raw.lines()
    lines.forEachIndexed { lineIdx, rawLine ->
        var line = rawLine
        var isHeading = false
        if (line.trimStart().startsWith("### ")) {
            line = line.trimStart().removePrefix("### ")
            isHeading = true
        } else if (line.trimStart().startsWith("## ")) {
            line = line.trimStart().removePrefix("## ")
            isHeading = true
        } else if (line.trimStart().startsWith("# ")) {
            line = line.trimStart().removePrefix("# ")
            isHeading = true
        } else if (line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ")) {
            val indent = line.takeWhile { it == ' ' }
            line = "$indent• " + line.trimStart().drop(2)
        }

        if (isHeading) {
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = accentColor
                )
            ) {
                appendFormattedLine(line, baseColor, codeBg)
            }
        } else {
            appendFormattedLine(line, baseColor, codeBg)
        }
        if (lineIdx < lines.lastIndex) {
            append('\n')
        }
    }
}

private fun AnnotatedString.Builder.appendFormattedLine(
    line: String,
    baseColor: Color,
    codeBg: Color
) {
    var i = 0
    while (i < line.length) {
        when {
            line.startsWith("**", i) -> {
                val end = line.indexOf("**", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(line.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            line[i] == '`' -> {
                val end = line.indexOf('`', i + 1)
                if (end != -1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            background = codeBg,
                            color = baseColor
                        )
                    ) {
                        append(" ${line.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            line[i] == '*' && (i + 1 < line.length && line[i + 1] != ' ') -> {
                val end = line.indexOf('*', i + 1)
                if (end != -1 && end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(line.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }
            else -> {
                append(line[i])
                i++
            }
        }
    }
}
