package com.makmirza.car.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class AiPhase {
    IDLE,
    CONNECTING,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

data class AiUiState(
    val phase: AiPhase = AiPhase.IDLE,
    val hudVisible: Boolean = false,
    val userCaption: String? = null,
    val aiCaption: String? = null,
    val activeTool: String? = null,
    val errorMessage: String? = null
) {
    val isActive: Boolean get() = phase != AiPhase.IDLE && phase != AiPhase.ERROR
}

class AiCopilotController(
    context: Context,
    private val secretStore: AiSecretStore,
    private val actions: CockpitActions
) {
    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState

    private val geminiLive = GeminiLiveAgent(context, actions) { phase, user, ai, extra ->
        updateState(phase, user, ai, extra)
    }

    private val openAiCompat = OpenAiCompatAgent(context, actions) { phase, user, ai, extra ->
        updateState(phase, user, ai, extra)
    }

    private fun updateState(phase: AiPhase, user: String?, ai: String?, extra: String?) {
        val cur = _uiState.value
        _uiState.value = when (phase) {
            AiPhase.ERROR -> cur.copy(
                phase = AiPhase.ERROR,
                hudVisible = true,
                errorMessage = extra ?: "AI Error",
                activeTool = null
            )
            AiPhase.THINKING -> cur.copy(
                phase = AiPhase.THINKING,
                hudVisible = true,
                userCaption = user ?: cur.userCaption,
                activeTool = extra,
                errorMessage = null
            )
            AiPhase.IDLE -> AiUiState(
                phase = AiPhase.IDLE,
                hudVisible = false
            )
            else -> cur.copy(
                phase = phase,
                hudVisible = true,
                userCaption = user ?: cur.userCaption,
                aiCaption = ai ?: cur.aiCaption,
                activeTool = null,
                errorMessage = null
            )
        }
    }

    fun startOrToggle() {
        if (_uiState.value.isActive) {
            stopAndClose()
            return
        }
        val prefs = actions.getSnapshot().prefs
        _uiState.value = AiUiState(phase = AiPhase.CONNECTING, hudVisible = true)

        if (prefs.aiProvider == "OPENAI_COMPAT") {
            val key = secretStore.loadCustomKey()
            if (key.isBlank()) {
                _uiState.value = AiUiState(
                    phase = AiPhase.ERROR,
                    hudVisible = true,
                    errorMessage = if (prefs.isArabic) "يرجى إضافة مفتاح API في الإعدادات ← الذكاء الاصطناعي" else "Add your API key in Settings → AI Co-Pilot"
                )
                return
            }
            openAiCompat.startVoice(key, prefs.aiCustomBaseUrl, prefs.aiCustomModel, prefs.isArabic)
        } else {
            val key = secretStore.loadGeminiKey()
            if (key.isBlank()) {
                _uiState.value = AiUiState(
                    phase = AiPhase.ERROR,
                    hudVisible = true,
                    errorMessage = if (prefs.isArabic) "يرجى إضافة مفتاح Gemini API في الإعدادات ← الذكاء الاصطناعي" else "Add your Gemini API key in Settings → AI Co-Pilot"
                )
                return
            }
            geminiLive.start(key, prefs.aiGeminiModel, prefs.aiVoiceName)
        }
    }

    fun sendTextCommand(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val prefs = actions.getSnapshot().prefs
        if (prefs.aiProvider == "OPENAI_COMPAT") {
            openAiCompat.sendText(clean, secretStore.loadCustomKey(), prefs.aiCustomBaseUrl, prefs.aiCustomModel)
        } else {
            if (_uiState.value.isActive) {
                geminiLive.sendText(clean)
            } else {
                val key = secretStore.loadGeminiKey()
                if (key.isBlank()) {
                    _uiState.value = AiUiState(
                        phase = AiPhase.ERROR,
                        hudVisible = true,
                        errorMessage = if (prefs.isArabic) "يرجى إضافة مفتاح Gemini API أولاً" else "Add your Gemini API key first"
                    )
                } else {
                    geminiLive.start(key, prefs.aiGeminiModel, prefs.aiVoiceName)
                }
            }
        }
    }

    fun stopAndClose() {
        geminiLive.stop()
        openAiCompat.stop()
        _uiState.value = AiUiState(phase = AiPhase.IDLE, hudVisible = false)
    }

    fun shutdown() {
        geminiLive.stop()
        openAiCompat.shutdown()
    }
}
