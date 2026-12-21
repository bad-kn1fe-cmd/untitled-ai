package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun GeminiTutorialDialog(
    initialStep: Int = 0, // 0 = Welcome offer, 1..3 = Tutorial steps, 4 = Enter API key
    defaultModel: String = "gemini-3.5-flash-lite",
    onDismiss: () -> Unit,
    onCompleteWithApiKey: (apiKey: String, model: String) -> Unit
) {
    var currentStep by rememberSaveable { mutableIntStateOf(initialStep) }
    var apiKeyInput by rememberSaveable { mutableStateOf("") }
    var selectedModel by rememberSaveable { mutableStateOf(defaultModel.ifBlank { "gemini-3.5-flash-lite" }) }
    var isKeyVisible by rememberSaveable { mutableStateOf(false) }
    var keyError by remember { mutableStateOf<String?>(null) }

    val isEn = com.example.util.LocalAppLanguage.current.equals("en", ignoreCase = true)
    val uriHandler = LocalUriHandler.current
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val cs = MaterialTheme.colorScheme
    val isLight = cs.background.luminance() > 0.5f
    val cardBg = if (isLight) Color.White else cs.surface
    val elevatedBg = if (isLight) Color(0xFFE5E5EA).copy(alpha = 0.72f) else cs.surfaceVariant.copy(alpha = 0.55f)
    val hairlineBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val primaryLabel = if (isLight) Color(0xFF111827) else cs.onBackground
    val secondaryLabel = if (isLight) Color(0xFF4B5563) else Color(0xFF9CA3AF)
    val rawPrimary = cs.primary
    val accentText = if (isLight && rawPrimary.luminance() > 0.34f) lerp(rawPrimary, Color(0xFF09090B), 0.60f) else rawPrimary
    val accentFill = if (isLight && rawPrimary.luminance() > 0.38f) lerp(rawPrimary, Color(0xFF18181B), 0.54f) else rawPrimary
    val onAccentFill = if (accentFill.luminance() > 0.42f) Color(0xFF09090B) else Color.White

    val openUrlSafely: (String) -> Unit = { url ->
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            Toast.makeText(context, if (isEn) "Failed to open URL" else "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
            border = BorderStroke(1.dp, hairlineBorder),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .testTag("gemini_tutorial_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (currentStep == 0) {
                                if (isEn) "Connect Google Gemini" else "Подключить Google Gemini"
                            } else {
                                if (isEn) "Gemini Setup" else "Настройка Gemini"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryLabel
                        )
                        Text(
                            text = when (currentStep) {
                                0 -> if (isEn) "Free API key in 1 minute" else "Бесплатный API-ключ за 1 минуту"
                                1 -> if (isEn) "Step 1 of 4 · Sign in" else "Шаг 1 из 4 · Вход в AI Studio"
                                2 -> if (isEn) "Step 2 of 4 · Create key" else "Шаг 2 из 4 · Создание ключа"
                                3 -> if (isEn) "Step 3 of 4 · Copy key" else "Шаг 3 из 4 · Копирование"
                                else -> if (isEn) "Step 4 of 4 · Paste key" else "Шаг 4 из 4 · Ввод ключа"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryLabel
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(elevatedBg)
                            .clickable { onDismiss() }
                            .testTag("gemini_tutorial_close_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isEn) "Close" else "Закрыть",
                            tint = secondaryLabel,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Step progress bar for steps 1..4
                if (currentStep > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (stepIdx in 1..4) {
                            val isActive = stepIdx <= currentStep
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) accentFill else elevatedBg)
                                    .clickable { currentStep = stepIdx }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main Scrollable Content
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    label = "gemini_tutorial_step"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (step) {
                            0 -> {
                                WebsitePreviewCardWelcome()

                                Text(
                                    text = if (isEn) {
                                        "Characters need an API key to reply. This short guide shows how to get a free Google Gemini key and activate it automatically."
                                    } else {
                                        "Чтобы персонажи отвечали, нужен API-ключ. Короткий гайд покажет, где взять бесплатный ключ Google Gemini и сразу подключит его."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryLabel,
                                    lineHeight = 18.sp
                                )

                                Button(
                                    onClick = { currentStep = 1 },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentFill,
                                        contentColor = onAccentFill
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("start_gemini_tutorial_btn")
                                ) {
                                    Text(
                                        text = if (isEn) "Start guide (1 min)" else "Открыть гайд (1 мин)",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { currentStep = 4 },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, hairlineBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("skip_to_gemini_key_btn")
                                ) {
                                    Text(
                                        text = if (isEn) "I already have a key" else "У меня уже есть ключ",
                                        color = primaryLabel
                                    )
                                }

                                TextButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("dismiss_gemini_tutorial_btn")
                                ) {
                                    Text(
                                        text = if (isEn) "Skip for now" else "Пропустить (можно открыть в Провайдерах)",
                                        fontSize = 12.sp,
                                        color = secondaryLabel
                                    )
                                }
                            }

                            1 -> {
                                WebsiteMockupStep1(
                                    onOpenSite = { openUrlSafely("https://aistudio.google.com/app/apikey") }
                                )

                                Text(
                                    text = if (isEn) "1. Open Google AI Studio" else "1. Открой Google AI Studio",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryLabel
                                )

                                Text(
                                    text = if (isEn) {
                                        "Sign in with your Google account on aistudio.google.com and accept the Terms of Service on first visit."
                                    } else {
                                        "Перейди на aistudio.google.com, войди в обычный аккаунт Google и при первом входе прими условия использования."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryLabel,
                                    lineHeight = 18.sp
                                )

                                Button(
                                    onClick = { openUrlSafely("https://aistudio.google.com/app/apikey") },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentFill,
                                        contentColor = onAccentFill
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Open aistudio.google.com" else "Открыть aistudio.google.com",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            2 -> {
                                WebsiteMockupStep2(
                                    onOpenApiKeyPage = { openUrlSafely("https://aistudio.google.com/app/apikey") }
                                )

                                Text(
                                    text = if (isEn) "2. Tap «Create API key»" else "2. Нажми «Create API key»",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryLabel
                                )

                                Text(
                                    text = if (isEn) {
                                        "In the API keys section, tap «Create API key» and choose «Create API key in new project»."
                                    } else {
                                        "В разделе API keys нажми «Create API key» и выбери «Create API key in new project» — ключ создастся за пару секунд."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryLabel,
                                    lineHeight = 18.sp
                                )

                                OutlinedButton(
                                    onClick = { openUrlSafely("https://aistudio.google.com/app/apikey") },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, hairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentText)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Open API keys page" else "Открыть страницу ключей",
                                        fontSize = 13.sp,
                                        color = primaryLabel
                                    )
                                }
                            }

                            3 -> {
                                WebsiteMockupStep3()

                                Text(
                                    text = if (isEn) "3. Copy the generated key" else "3. Скопируй ключ",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryLabel
                                )

                                Text(
                                    text = if (isEn) {
                                        "Tap «Copy» next to the generated «AIzaSy...» string and move to the last step."
                                    } else {
                                        "Нажми «Copy» рядом со строкой вида «AIzaSy...», чтобы ключ попал в буфер обмена, и переходи дальше."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryLabel,
                                    lineHeight = 18.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { openUrlSafely("https://aistudio.google.com/app/apikey") },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, hairlineBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (isEn) "My Keys" else "Мои ключи", fontSize = 12.sp, color = primaryLabel)
                                    }
                                    OutlinedButton(
                                        onClick = { openUrlSafely("https://ai.google.dev/gemini-api/docs/rate-limits") },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, hairlineBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (isEn) "Rate Limits" else "Лимиты Free", fontSize = 12.sp, color = primaryLabel)
                                    }
                                }
                            }

                            4 -> {
                                OutlinedTextField(
                                    value = apiKeyInput,
                                    onValueChange = {
                                        apiKeyInput = it
                                        keyError = null
                                    },
                                    label = { Text(if (isEn) "Google Gemini API Key" else "API-ключ Google Gemini") },
                                    placeholder = { Text("AIzaSy...") },
                                    singleLine = true,
                                    visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { isKeyVisible = !isKeyVisible }) {
                                            Icon(
                                                imageVector = if (isKeyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("gemini_tutorial_apikey_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
                                            if (clipText.isNotBlank()) {
                                                apiKeyInput = clipText
                                                keyError = null
                                                Toast.makeText(context, if (isEn) "Key pasted" else "Ключ вставлен", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, if (isEn) "Clipboard is empty" else "Буфер обмена пуст", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, hairlineBorder),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp), tint = accentText)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isEn) "Paste" else "Вставить", fontSize = 12.sp, color = primaryLabel)
                                    }

                                    TextButton(
                                        onClick = { openUrlSafely("https://aistudio.google.com/app/apikey") }
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = accentText)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isEn) "Open AI Studio" else "Открыть AI Studio", fontSize = 12.sp, color = accentText)
                                    }
                                }

                                Text(
                                    text = if (isEn) "Model" else "Модель",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = secondaryLabel,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val geminiModels = listOf(
                                    "gemini-3.5-flash-lite" to "gemini-3.5-flash-lite",
                                    "gemini-2.5-flash" to "gemini-2.5-flash",
                                    "gemini-2.5-pro" to "gemini-2.5-pro",
                                    "gemini-2.0-flash" to "gemini-2.0-flash"
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(geminiModels) { (modelId, label) ->
                                        val selected = selectedModel == modelId
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) accentFill else elevatedBg,
                                            border = if (selected) null else BorderStroke(1.dp, hairlineBorder),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { selectedModel = modelId }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) onAccentFill else primaryLabel,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                if (keyError != null) {
                                    Text(
                                        text = keyError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.error
                                    )
                                }

                                Button(
                                    onClick = {
                                        val cleanKey = apiKeyInput.trim()
                                        if (cleanKey.length < 10) {
                                            keyError = if (isEn) "Enter a valid Gemini API key (starts with AIzaSy...)" else "Введи корректный ключ Gemini (обычно начинается с AIzaSy...)"
                                            return@Button
                                        }
                                        onCompleteWithApiKey(cleanKey, selectedModel.trim().ifBlank { "gemini-3.5-flash-lite" })
                                    },
                                    enabled = apiKeyInput.isNotBlank(),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentFill,
                                        contentColor = onAccentFill
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("gemini_tutorial_save_key_btn")
                                ) {
                                    Text(
                                        text = if (isEn) "Connect Gemini" else "Подключить Gemini",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Step Navigation Bar for Steps 1..4
                if (currentStep > 0) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = hairlineBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (currentStep > 0) currentStep -= 1 },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, hairlineBorder)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp), tint = primaryLabel)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEn) "Back" else "Назад", color = primaryLabel)
                        }

                        if (currentStep < 4) {
                            Button(
                                onClick = { currentStep += 1 },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentFill,
                                    contentColor = onAccentFill
                                ),
                                modifier = Modifier.testTag("gemini_tutorial_next_btn")
                            ) {
                                Text(
                                    text = if (currentStep == 3) (if (isEn) "Enter key" else "Ввести ключ") else (if (isEn) "Next" else "Далее"),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            TextButton(onClick = onDismiss) {
                                Text(if (isEn) "Close" else "Закрыть", color = secondaryLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebsitePreviewCardWelcome() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0F141C),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFF5F56)))
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFFBD2E)))
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF27C93F)))
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1E2633)
                ) {
                    Text(
                        text = "aistudio.google.com/app/apikey",
                        color = Color(0xFF9AA0A6),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Google AI Studio",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "gemini-3.5-flash-lite",
                        color = Color(0xFF9AA0A6),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1A73E8)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Get API key", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WebsiteMockupStep1(onOpenSite: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0E131A),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSite() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1C2430))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF81C995), modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "https://aistudio.google.com/app/apikey",
                    color = Color(0xFFE8EAED),
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(120.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF161D27))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Google AI Studio", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1A73E8).copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, Color(0xFF8AB4F8))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Get API key", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Chat Prompt", color = Color(0xFF9AA0A6), fontSize = 9.sp)
                    Text("Dashboard", color = Color(0xFF9AA0A6), fontSize = 9.sp)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF161D27))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Google Account", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Меню слева → «Get API key»",
                        color = Color(0xFFBDC1C6),
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun WebsiteMockupStep2(onOpenApiKeyPage: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0E131A),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApiKeyPage() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("API keys", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Quickly test the Gemini API", color = Color(0xFF9AA0A6), fontSize = 10.sp)
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1A73E8)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create API key", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1A73E8).copy(alpha = 0.24f),
                border = BorderStroke(1.dp, Color(0xFF8AB4F8)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Create API key in new project",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun WebsiteMockupStep3() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0E131A),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(
                    text = "API key generated",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = "Your API key is ready to use:",
                    color = Color(0xFF9AA0A6),
                    fontSize = 10.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A222D))
                    .border(1.dp, Color(0xFF3C4043), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "AIzaSyD9xK2mN8pQ4vR7...wXz9L",
                    color = Color(0xFF81C995),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                )

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1A73E8)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
