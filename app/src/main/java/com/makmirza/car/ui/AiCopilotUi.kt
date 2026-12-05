package com.makmirza.car.ui

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.ai.AiPhase
import com.makmirza.car.ai.AiSecretStore
import com.makmirza.car.ai.AiUiState
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.data.UserPrefsRepository
import kotlinx.coroutines.launch

private val GEMINI_VOICES = listOf(
    "Aoede" to ("Aoede ♀" to "Aoede (♀)"),
    "Kore" to ("Kore ♀" to "Kore (♀)"),
    "Leda" to ("Leda ♀" to "Leda (♀)"),
    "Puck" to ("Puck ♂" to "Puck (♂)"),
    "Charon" to ("Charon ♂" to "Charon (♂)")
)

private val ARABIC_DIALECTS = listOf(
    Triple("SAUDI", "اللهجة السعودية", "Saudi Dialect"),
    Triple("GULF", "اللهجة الخليجية", "Gulf Dialect"),
    Triple("LEVANTINE", "اللهجة الشامية", "Levantine Dialect")
)

@Composable
fun AiCopilotHud(
    state: AiUiState,
    isArabic: Boolean,
    accent: Color,
    onToggleVoice: () -> Unit,
    onSendText: (String) -> Unit,
    onOpenAiSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var textCmd by remember { mutableStateOf("") }
    val inf = rememberInfiniteTransition(label = "aiOrb")
    val pulse by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "aiPulse"
    )

    val phaseColor = when (state.phase) {
        AiPhase.CONNECTING -> CockpitColors.Sky
        AiPhase.LISTENING -> CockpitColors.Emerald
        AiPhase.THINKING -> accent
        AiPhase.SPEAKING -> Color(0xFFA78BFA)
        AiPhase.ERROR -> CockpitColors.Crimson
        AiPhase.IDLE -> CockpitColors.TextSecondary
    }

    val statusText = when (state.phase) {
        AiPhase.CONNECTING -> if (isArabic) "جاري الاتصال بـ Gemini Live..." else "Connecting to Gemini Live..."
        AiPhase.LISTENING -> if (isArabic) "أستمع إليك الآن... تحدث بالعربية أو الإنجليزية" else "Listening... Speak in Arabic or English"
        AiPhase.THINKING -> if (state.activeTool != null) {
            if (isArabic) "جاري التنفيذ: ${state.activeTool}" else "Executing: ${state.activeTool}"
        } else {
            if (isArabic) "جاري التفكير..." else "Thinking..."
        }
        AiPhase.SPEAKING -> if (isArabic) "المساعد يتحدث — يمكنك المقاطعة بالصوت" else "Speaking — interrupt anytime"
        AiPhase.ERROR -> state.errorMessage ?: (if (isArabic) "حدث خطأ في الاتصال" else "Connection error")
        AiPhase.IDLE -> if (isArabic) "المساعد جاهز" else "Co-Pilot ready"
    }

    Column(
        modifier = modifier
            .fillMaxWidth(0.68f)
            .glassCard(22.dp, 0.92f, phaseColor.copy(alpha = if (state.isActive) pulse else 0.55f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(phaseColor.copy(alpha = if (state.isActive) pulse else 0.45f), Color(0xFF0D1320))
                        )
                    )
                    .border(2.dp, phaseColor, CircleShape)
                    .clickable(onClick = onToggleVoice),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusText,
                    color = phaseColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!state.userCaption.isNullOrBlank()) {
                    Text(
                        text = "“${state.userCaption}”",
                        color = CockpitColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!state.aiCaption.isNullOrBlank()) {
                    Text(
                        text = state.aiCaption,
                        color = CockpitColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state.phase == AiPhase.ERROR) {
                OutlinedButton(onClick = onOpenAiSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isArabic) "الإعدادات" else "Setup", color = accent, fontSize = 12.sp)
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0x26FFFFFF))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextPrimary, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textCmd,
                onValueChange = { textCmd = it },
                placeholder = {
                    Text(
                        text = if (isArabic) "أو اكتب أمراً هنا (مثال: كم باقي على المغرب؟ / اجعل حد السرعة 129)" else "Or type a command (e.g., set speed limit to 129 / open Qibla)...",
                        fontSize = 12.sp
                    )
                },
                singleLine = true,
                colors = cockpitTextFieldColors(phaseColor),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (textCmd.isNotBlank()) {
                        onSendText(textCmd)
                        textCmd = ""
                    }
                }),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable {
                        if (textCmd.isNotBlank()) {
                            onSendText(textCmd)
                            textCmd = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun AiSettingsPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    secretStore: AiSecretStore,
    accent: Color
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(accent)

    var provider by remember(prefs.aiProvider) { mutableStateOf(prefs.aiProvider) }
    var geminiModel by remember(prefs.aiGeminiModel) { mutableStateOf(prefs.aiGeminiModel) }
    var voiceName by remember(prefs.aiVoiceName) { mutableStateOf(prefs.aiVoiceName) }
    var useDialects by remember(prefs.aiArabicStyle) { mutableStateOf(prefs.aiArabicStyle != "FUSHA") }
    var selectedDialect by remember(prefs.aiArabicStyle) {
        mutableStateOf(
            if (prefs.aiArabicStyle in listOf("SAUDI", "GULF", "LEVANTINE")) prefs.aiArabicStyle else "SAUDI"
        )
    }
    var customBaseUrl by remember(prefs.aiCustomBaseUrl) { mutableStateOf(prefs.aiCustomBaseUrl) }
    var customModel by remember(prefs.aiCustomModel) { mutableStateOf(prefs.aiCustomModel) }

    var geminiKey by remember { mutableStateOf(secretStore.loadGeminiKey()) }
    var customKey by remember { mutableStateOf(secretStore.loadCustomKey()) }
    var revealKey by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Text(
            text = if (isAr) "مساعد الذكاء الاصطناعي (يعمل عند الطلب)" else "On-Demand AI Co-Pilot (BYOK)",
            color = accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Text(
        text = if (isAr) {
            "يعمل المساعد فقط عند الضغط على زر الذكاء الاصطناعي أو زر الصوت بالمقود. يُحفظ المفتاح مشفراً محلياً عبر Android Keystore ولا يُصدَّر في النسخ الاحتياطي."
        } else {
            "Activates strictly on demand via the dock orb or steering-wheel voice button. API keys are encrypted locally with Android Keystore and excluded from JSON backups."
        },
        color = CockpitColors.TextSecondary,
        fontSize = 12.5.sp
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        AiChoiceChip(
            label = if (isAr) "Gemini Live (صوت مباشر عربي/إنجليزي)" else "Gemini Live (Native Voice)",
            selected = provider == "GEMINI_LIVE",
            accent = accent,
            modifier = Modifier.weight(1f)
        ) { provider = "GEMINI_LIVE" }

        AiChoiceChip(
            label = if (isAr) "منصة أخرى (OpenAI / Groq / مخصص)" else "Universal OpenAI-Compatible",
            selected = provider == "OPENAI_COMPAT",
            accent = accent,
            modifier = Modifier.weight(1f)
        ) { provider = "OPENAI_COMPAT" }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))

    if (provider == "GEMINI_LIVE") {
        Text(
            text = if (isAr) {
                "احصل على مفتاح مجاني أو استخدم رصيد اشتراك Gemini Pro (10$ شهرياً) من: aistudio.google.com"
            } else {
                "Get a free API key or claim your Google AI Pro ($10/mo) credits at: aistudio.google.com"
            },
            color = CockpitColors.Sky,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )

        OutlinedTextField(
            value = geminiKey,
            onValueChange = { geminiKey = it },
            label = { Text(if (isAr) "مفتاح Gemini API Key" else "Gemini API Key (AI Studio)") },
            singleLine = true,
            colors = tfColors,
            visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                Icon(
                    imageVector = if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = CockpitColors.TextSecondary,
                    modifier = Modifier.clickable { revealKey = !revealKey }
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = geminiModel,
            onValueChange = { geminiModel = it },
            label = { Text(if (isAr) "موديل Gemini Live" else "Gemini Live Model") },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = if (isAr) "نبرة صوت المساعد (الافتراضي نسائي: Aoede):" else "Assistant Voice (Default Female: Aoede):",
            color = CockpitColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GEMINI_VOICES.forEach { (id, labels) ->
                AiChoiceChip(
                    label = if (isAr) labels.first else labels.second,
                    selected = voiceName == id,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                ) { voiceName = id }
            }
        }
    } else {
        Text(
            text = if (isAr) {
                "متوافق مع OpenAI و Groq و OpenRouter و DeepSeek أو أي خادم محلي متوافق مع OpenAI API."
            } else {
                "Works with OpenAI, Groq, OpenRouter, DeepSeek, or any OpenAI-compatible local server."
            },
            color = CockpitColors.Sky,
            fontSize = 12.5.sp
        )

        OutlinedTextField(
            value = customKey,
            onValueChange = { customKey = it },
            label = { Text(if (isAr) "مفتاح API Key" else "Provider API Key") },
            singleLine = true,
            colors = tfColors,
            visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                Icon(
                    imageVector = if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = CockpitColors.TextSecondary,
                    modifier = Modifier.clickable { revealKey = !revealKey }
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = customBaseUrl,
                onValueChange = { customBaseUrl = it },
                label = { Text("Base URL") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.weight(1.3f)
            )
            OutlinedTextField(
                value = customModel,
                onValueChange = { customModel = it },
                label = { Text(if (isAr) "اسم الموديل" else "Model Name") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.weight(0.7f)
            )
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAr) "استخدم اللهجات" else "Use Regional Arabic Dialects",
                    color = CockpitColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (!useDialects) {
                        if (isAr) "الوضع الحالي: العربية الفصحى السليمة (الافتراضي بدون لهجة)" else "Active: Literary Arabic / Fusha (Default, no accent)"
                    } else {
                        if (isAr) "اختر اللهجة المفضلة للمحادثة العربية:" else "Choose your preferred Arabic dialect:"
                    },
                    color = if (!useDialects) CockpitColors.Emerald else CockpitColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = useDialects,
                onCheckedChange = { useDialects = it },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
            )
        }

        if (useDialects) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ARABIC_DIALECTS.forEach { (id, arLabel, enLabel) ->
                    AiChoiceChip(
                        label = if (isAr) arLabel else enLabel,
                        selected = selectedDialect == id,
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    ) { selectedDialect = id }
                }
            }
        }
    }

    Spacer(Modifier.height(4.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = {
                secretStore.saveGeminiKey(geminiKey)
                secretStore.saveCustomKey(customKey)
                val finalArabicStyle = if (useDialects) selectedDialect else "FUSHA"
                scope.launch {
                    repo.setAiConfig(provider, geminiModel, voiceName, finalArabicStyle, customBaseUrl, customModel)
                    Toast.makeText(
                        ctx,
                        if (isAr) "تم حفظ إعدادات ومفتاح الذكاء الاصطناعي بأمان" else "AI Co-Pilot settings & encrypted key saved",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
        ) {
            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "حفظ الإعدادات والمفتاح" else "Save Encrypted Key & Settings", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(onClick = {
            if (provider == "GEMINI_LIVE") {
                geminiKey = ""
                secretStore.saveGeminiKey("")
            } else {
                customKey = ""
                secretStore.saveCustomKey("")
            }
            Toast.makeText(ctx, if (isAr) "تم مسح المفتاح" else "API key cleared", Toast.LENGTH_SHORT).show()
        }) {
            Text(if (isAr) "مسح المفتاح" else "Clear Key", color = CockpitColors.Crimson)
        }
    }
}

@Composable
private fun AiChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else Color(0x1EFFFFFF))
            .border(1.dp, if (selected) accent else Color(0x38FFFFFF), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else CockpitColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
