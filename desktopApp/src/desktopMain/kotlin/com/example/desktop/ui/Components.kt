package com.example.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.DesktopImageStorage
import com.example.desktop.resources.Res
import com.example.desktop.resources.boykisser_classic
import com.example.desktop.resources.pochita_classic
import com.example.desktop.resources.untitled_logo_default
import com.example.desktop.resources.untitled_logo_winter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.skia.Image as SkiaImage

private val imageMemoryCache = mutableMapOf<String, ImageBitmap>()

@Composable
fun DesktopAvatar(
    source: String,
    name: String,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier
) {
    val clean = source.trim()
    when {
        clean.contains("untitled_logo_winter") -> {
            Image(
                painter = painterResource(Res.drawable.untitled_logo_winter),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = modifier.size(size).clip(shape)
            )
        }
        clean.contains("untitled_logo") || clean.contains("app_logo") -> {
            Image(
                painter = painterResource(Res.drawable.untitled_logo_default),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = modifier.size(size).clip(shape)
            )
        }
        clean.contains("boykisser") -> {
            Image(
                painter = painterResource(Res.drawable.boykisser_classic),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = modifier.size(size).clip(shape)
            )
        }
        clean.contains("pochita") -> {
            Image(
                painter = painterResource(Res.drawable.pochita_classic),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = modifier.size(size).clip(shape)
            )
        }
        clean.isBlank() || clean.startsWith("drawable://") -> {
            InitialsAvatar(name, size, shape, modifier)
        }
        else -> {
            var bitmap by remember(clean) { mutableStateOf(imageMemoryCache[clean]) }
            LaunchedEffect(clean) {
                if (bitmap == null) {
                    val loaded = withContext(Dispatchers.IO) {
                        val bytes = DesktopImageStorage.loadBytesForDisplay(clean) ?: return@withContext null
                        try {
                            SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
                        } catch (_: Exception) {
                            null
                        }
                    }
                    if (loaded != null) {
                        imageMemoryCache[clean] = loaded
                        bitmap = loaded
                    }
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = modifier.size(size).clip(shape)
                )
            } else {
                InitialsAvatar(name, size, shape, modifier)
            }
        }
    }
}

@Composable
private fun InitialsAvatar(
    name: String,
    size: Dp,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    val initials = name.trim().split(Regex("\\s+")).take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "?" }
    val palette = listOf(
        Color(0xFF5B4B8A), Color(0xFF3E6B89), Color(0xFF4F7A5A),
        Color(0xFF8A5067), Color(0xFF7B6342), Color(0xFF4B558A)
    )
    val bg = palette[(name.hashCode().let { if (it < 0) -it else it }) % palette.size]
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size).clip(shape).background(bg)
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.36f).sp,
            maxLines = 1
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
fun RoleplayMarkdownText(
    text: String,
    fontSize: TextUnit = 15.sp,
    lineHeight: TextUnit = 22.sp,
    baseColor: Color = MaterialTheme.colorScheme.onSurface,
    actionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    dialogueColor: Color = MaterialTheme.colorScheme.primary,
    codeBgColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    modifier: Modifier = Modifier
) {
    val parsed = remember(text, baseColor, actionColor, dialogueColor, codeBgColor) {
        buildRoleplayAnnotatedString(text, baseColor, actionColor, dialogueColor, codeBgColor)
    }
    Text(
        text = parsed,
        fontSize = fontSize,
        lineHeight = lineHeight,
        color = baseColor,
        modifier = modifier
    )
}

private fun buildRoleplayAnnotatedString(
    input: String,
    baseColor: Color,
    actionColor: Color,
    dialogueColor: Color,
    codeBgColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    val len = input.length
    while (i < len) {
        // Code block ```...```
        if (input.startsWith("```", i)) {
            val end = input.indexOf("```", i + 3)
            if (end != -1) {
                val rawBlock = input.substring(i + 3, end)
                val body = if (rawBlock.contains('\n')) rawBlock.substringAfter('\n') else rawBlock
                val startIdx = length
                append(body.trimEnd('\r', '\n'))
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        color = baseColor
                    ),
                    startIdx,
                    length
                )
                i = end + 3
                continue
            }
        }
        // Inline code `...`
        if (input[i] == '`') {
            val end = input.indexOf('`', i + 1)
            if (end != -1 && end > i + 1) {
                val startIdx = length
                append(input.substring(i + 1, end))
                addStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBgColor), startIdx, length)
                i = end + 1
                continue
            }
        }
        // Bold **...**
        if (input.startsWith("**", i)) {
            val end = input.indexOf("**", i + 2)
            if (end != -1 && end > i + 2) {
                val startIdx = length
                append(input.substring(i + 2, end))
                addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor), startIdx, length)
                i = end + 2
                continue
            }
        }
        // Italic / action *...*
        if (input[i] == '*') {
            val end = input.indexOf('*', i + 1)
            if (end != -1 && end > i + 1 && input[i + 1] != ' ') {
                val startIdx = length
                append(input.substring(i + 1, end))
                addStyle(SpanStyle(fontStyle = FontStyle.Italic, color = actionColor), startIdx, length)
                i = end + 1
                continue
            }
        }
        // Quoted dialogue "..." or «...»
        if (input[i] == '"' || input[i] == '«') {
            val closeChar = if (input[i] == '«') '»' else '"'
            val end = input.indexOf(closeChar, i + 1)
            if (end != -1 && end > i + 1 && !input.substring(i + 1, end).contains("\n\n")) {
                val startIdx = length
                append(input.substring(i, end + 1))
                addStyle(SpanStyle(color = dialogueColor), startIdx, length)
                i = end + 1
                continue
            }
        }
        append(input[i])
        i++
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EmptyPlaceholder(
    title: String,
    subtitle: String = "",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
