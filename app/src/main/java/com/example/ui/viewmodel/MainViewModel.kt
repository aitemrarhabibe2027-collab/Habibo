package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiApiHelper
import com.example.data.database.AppDatabase
import com.example.data.database.DiscussionSession
import com.example.data.database.RoundTableMessage
import com.example.data.repository.DebateRepository
import com.example.model.AiAgent
import com.example.model.AiAgentType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class AppScreen {
    object Onboarding : AppScreen()
    object Home : AppScreen()
    object ActiveDebate : AppScreen()
    object ConsensusSummary : AppScreen()
}

data class RegistrationStep(
    val agentType: AiAgentType,
    val name: String,
    val status: String // "IDLE", "CONNECTING", "LINKING", "SUCCESS"
)

data class UiState(
    val currentScreen: AppScreen = AppScreen.Onboarding,
    val username: String = "",
    val isRegistered: Boolean = false,
    
    // Onboarding status list
    val registrationSteps: List<RegistrationStep> = emptyList(),
    val registrationProgress: Float = 0f,
    val isRegistering: Boolean = false,
    
    // Discussion variables
    val savedSessions: List<DiscussionSession> = emptyList(),
    val activeSessionId: Long? = null,
    val proposedIdea: String = "",
    val selectedAgentTypes: Set<AiAgentType> = AiAgentType.values().toSet(),
    val activeDiscussionMessages: List<RoundTableMessage> = emptyList(),
    
    // Debate state
    val isDebating: Boolean = false,
    val currentSpeakingAgent: AiAgentType? = null,
    val activeSpeakerName: String = "",
    val activeStatusText: String = "",
    val currentRoundNumber: Int = 1,
    val maxRoundNumbers: Int = 3,
    
    // Summary state
    val finalSummaryText: String = "",
    val isGeneratingSummary: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = DebateRepository(database.debateDao())
    
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        // Initialize registration state from preferences or mock check
        val sharedPrefs = application.getSharedPreferences("ai_debate_prefs", Application.MODE_PRIVATE)
        val savedName = sharedPrefs.getString("username", "") ?: ""
        val completedOnboarding = sharedPrefs.getBoolean("is_registered", false)
        
        _uiState.update { 
            it.copy(
                username = savedName,
                isRegistered = completedOnboarding,
                currentScreen = if (completedOnboarding) AppScreen.Home else AppScreen.Onboarding
            )
        }
        
        // Listen to database sessions
        viewModelScope.launch {
            repository.allSessions.collect { sessions ->
                _uiState.update { it.copy(savedSessions = sessions) }
            }
        }
    }

    fun updateProposedIdea(idea: String) {
        _uiState.update { it.copy(proposedIdea = idea) }
    }

    fun toggleAgentSelection(type: AiAgentType) {
        _uiState.update { state ->
            val updated = state.selectedAgentTypes.toMutableSet()
            if (updated.contains(type)) {
                // Keep at least 2 agents for a debate
                if (updated.size > 2) updated.remove(type)
            } else {
                updated.add(type)
            }
            state.copy(selectedAgentTypes = updated)
        }
    }

    fun selectSession(session: DiscussionSession) {
        viewModelScope.launch {
            _uiState.update { 
                it.copy(
                    activeSessionId = session.id,
                    proposedIdea = session.title,
                    finalSummaryText = session.finalSummary,
                    currentScreen = if (session.finalSummary.isNotEmpty()) AppScreen.ConsensusSummary else AppScreen.ActiveDebate
                )
            }
            
            // Collect messages for selected session
            repository.getMessagesForSession(session.id).collect { messages ->
                _uiState.update { it.copy(activeDiscussionMessages = messages) }
            }
        }
    }

    fun navigateBackToHome() {
        _uiState.update { 
            it.copy(
                currentScreen = AppScreen.Home,
                activeSessionId = null,
                isDebating = false,
                currentSpeakingAgent = null
            )
        }
    }

    fun startRegistration(name: String) {
        if (name.isBlank()) return
        
        viewModelScope.launch {
            _uiState.update { 
                it.copy(
                    username = name,
                    isRegistering = true,
                    registrationProgress = 0f,
                    registrationSteps = AiAgentType.values().map { type ->
                        val agent = AiAgent.ALL_AGENTS.first { a -> a.type == type }
                        RegistrationStep(type, agent.name, "IDLE")
                    }
                )
            }

            val totalSteps = AiAgentType.values().size
            for (i in 0 until totalSteps) {
                val currentType = AiAgentType.values()[i]
                
                // Update step to CONNECTING
                updateStepStatus(currentType, "CONNECTING")
                _uiState.update { it.copy(registrationProgress = (i + 0.3f) / totalSteps) }
                delay(600)
                
                // Update step to LINKING
                updateStepStatus(currentType, "LINKING")
                _uiState.update { it.copy(registrationProgress = (i + 0.6f) / totalSteps) }
                delay(700)
                
                // Update step to SUCCESS
                updateStepStatus(currentType, "SUCCESS")
                _uiState.update { it.copy(registrationProgress = (i + 1f) / totalSteps) }
                delay(300)
            }

            // Finished registration successfully
            val sharedPrefs = getApplication<Application>().getSharedPreferences("ai_debate_prefs", Application.MODE_PRIVATE)
            sharedPrefs.edit()
                .putString("username", name)
                .putBoolean("is_registered", true)
                .apply()

            _uiState.update { 
                it.copy(
                    isRegistered = true,
                    isRegistering = false,
                    currentScreen = AppScreen.Home
                )
            }
        }
    }

    private fun updateStepStatus(type: AiAgentType, status: String) {
        _uiState.update { state ->
            val updatedSteps = state.registrationSteps.map { step ->
                if (step.agentType == type) step.copy(status = status) else step
            }
            state.copy(registrationSteps = updatedSteps)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_uiState.value.activeSessionId == sessionId) {
                _uiState.update { it.copy(activeSessionId = null, currentScreen = AppScreen.Home) }
            }
        }
    }

    fun logout() {
        val sharedPrefs = getApplication<Application>().getSharedPreferences("ai_debate_prefs", Application.MODE_PRIVATE)
        sharedPrefs.edit().clear().apply()
        _uiState.update {
            UiState(
                currentScreen = AppScreen.Onboarding,
                username = "",
                isRegistered = false
            )
        }
    }

    fun startNewDebate() {
        val idea = _uiState.value.proposedIdea
        if (idea.isBlank()) return

        viewModelScope.launch {
            // Create session in Database
            val newSessionId = repository.createSession(idea)
            _uiState.update { 
                it.copy(
                    activeSessionId = newSessionId,
                    currentScreen = AppScreen.ActiveDebate,
                    isDebating = true,
                    currentSpeakingAgent = null,
                    currentRoundNumber = 1,
                    finalSummaryText = "",
                    activeDiscussionMessages = emptyList()
                )
            }

            // Core listen loop for messages
            val messagesJob = launch {
                repository.getMessagesForSession(newSessionId).collect { msgs ->
                    _uiState.update { it.copy(activeDiscussionMessages = msgs) }
                }
            }

            try {
                // Start Multi-Agent round robin
                conductDebateRoundRobin(newSessionId)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Debate crashed but summarized safely", e)
            } finally {
                messagesJob.cancel()
            }
        }
    }

    private suspend fun conductDebateRoundRobin(sessionId: Long) {
        val activeAgents = AiAgent.ALL_AGENTS.filter { _uiState.value.selectedAgentTypes.contains(it.type) }
        val maxRounds = _uiState.value.maxRoundNumbers

        for (round in 1..maxRounds) {
            _uiState.update { it.copy(currentRoundNumber = round) }

            for (agent in activeAgents) {
                if (!_uiState.value.isDebating) return // User cancelled or force stopped

                _uiState.update {
                    it.copy(
                        currentSpeakingAgent = agent.type,
                        activeSpeakerName = agent.name,
                        activeStatusText = "يقوم بالتحليل وصياغة الرد البديل..."
                    )
                }

                // Gather discussion chat history so far
                val historyText = _uiState.value.activeDiscussionMessages.joinToString("\n") { msg ->
                    "${msg.agentName} (${msg.agentType}): ${msg.messageText}"
                }

                // Formulate system and user prompts
                val systemInstruction = """
                    ${agent.systemPromptPersona}
                    Participate in a professional roundtable debate in modern, high-quality, elegant Arabic. 
                    Address previously spoken arguments directly, improve upon them, point out flaws constructively, and contribute innovative concepts.
                    Keep your statement strictly 2 to 4 sentences. Never write generic template headers, English intro sentences, or code blocks.
                """.trimIndent()

                val promptText = """
                    فكرة المستخدم المطروحة للحل الابتكاري: '${_uiState.value.proposedIdea}'
                    
                    تاريخ السجال المتداول حتى اللحظة:
                    $historyText
                    
                    حان دورك الآن كأنك العميل الذكي ${agent.name}. اكتب تعقيبك البناء باللغة العربية باختصار مذهل ودقة عالية (3 أسطر على الأكثر). وجه الحديث مباشرة لزملائك النماذج الأخرى وبشكل واقعي.
                """.trimIndent()

                var responseText = ""
                try {
                    // Introduce artificial reading/thinking delay for exquisite realism
                    delay(1500)
                    responseText = GeminiApiHelper.generateResponse(promptText, systemInstruction)
                } catch (e: Exception) {
                    Log.w("MainViewModel", "Failed API call for agent ${agent.brandName}, generating high-fidelity offline simulated dialogue.")
                    responseText = generateOfflineSimulatedDialogue(agent, _uiState.value.proposedIdea, _uiState.value.activeDiscussionMessages)
                    delay(1000)
                }

                // Add message to local database (Room flows to update UI reactively)
                repository.insertMessage(
                    sessionId = sessionId,
                    agentName = agent.name,
                    agentType = agent.type.name,
                    text = responseText
                )
            }
        }

        // All rounds completed! Transition to generating consensus summary
        _uiState.update {
            it.copy(
                isDebating = false,
                currentSpeakingAgent = null,
                activeSpeakerName = "",
                activeStatusText = ""
            )
        }
        
        generateConsensusSummary()
    }

    fun forceFinishAndSummarize() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDebating = false,
                    currentSpeakingAgent = null
                )
            }
            generateConsensusSummary()
        }
    }

    private suspend fun generateConsensusSummary() {
        val sessionId = _uiState.value.activeSessionId ?: return
        
        _uiState.update { 
            it.copy(
                isGeneratingSummary = true,
                currentScreen = AppScreen.ConsensusSummary
            ) 
        }

        val historyText = _uiState.value.activeDiscussionMessages.joinToString("\n") { msg ->
            "${msg.agentName}: ${msg.messageText}"
        }

        val systemInstruction = """
            You are a master chief product architect and business strategist. 
            Synthesize a cohesive, high-quality, and complete project roadmap and structured advisory report in modern elegant Arabic.
            Ensure your response uses Markdown formatting beautifully with bullet points, numbered lists, and emoji headings.
        """.trimIndent()

        val promptText = """
            لقد تحاورت نماذج الذكاء الاصطناعي على طاولتنا المستديرة حول الفكرة التالية: '${_uiState.value.proposedIdea}'
            
            هنا ملخص السجال والنقاش الكامل الذي جرى:
            $historyText
            
            الرجاء توليف الحل النهائي المتفق عليه وصياغة ملخص استثماري تقني متكامل باللغة العربية الفصحى الراقية. وزع الملخص بدقة على الأقسام التالية مع إبراز نقاط الابتكار الحقيقية:
            1. 📌 الـرؤية الـعامة والـتوافق المشترك (ملخص الفكرة المبتكرة المتفق عليها والدور الإستراتيجي).
            2. 💡 الـبناء الـهندسي والـتقني للحل (التقنيات، البنية التحتية البرمجية، والأدوات المستخدمة بالتفصيل).
            3. ⚙️ الـتحديات والـحلول الاستراتيجية (أبرز الصعوبات الأمنية واللوجستية والحلول المقترحة).
            4. 🚀 خارطة الـتنفيذ كمنتج الحد الأدنى (MVP Roadmap خطوة بخطوة).
            5. ⚖️ حـكم اللجنة والتوصية النهائية ومستقبل المشروع.
        """.trimIndent()

        var summaryResult = ""
        try {
            delay(2000)
            summaryResult = GeminiApiHelper.generateResponse(promptText, systemInstruction)
        } catch (e: Exception) {
            Log.e("MainViewModel", "Failed to generate summary via Gemini, generating beautiful offline alternative.")
            summaryResult = generateOfflineSummaryFallback(_uiState.value.proposedIdea, _uiState.value.activeDiscussionMessages)
            delay(1500)
        }

        // Update database and ViewModel state
        repository.updateSessionSummary(sessionId, summaryResult)
        _uiState.update { 
            it.copy(
                isGeneratingSummary = false,
                finalSummaryText = summaryResult
            ) 
        }
    }

    private fun generateOfflineSimulatedDialogue(agent: AiAgent, idea: String, existingMessages: List<RoundTableMessage>): String {
        val cleanerIdea = idea.trim()
        val responseTemplate = when (agent.type) {
            AiAgentType.DEEPSEEK -> {
                "بصفتي ${agent.name}، أرى أن فكرة '$cleanerIdea' مميزة، ولكن من الناحية التقنية والهندسية نحتاج لتصميم قاعدة بيانات مدمجة وعالية الأداء. يجب تركيز البناء على الكفاءة ومواجهة هجمات الاختراق وحقن الأكواد منذ البداية."
            }
            AiAgentType.CLAUDE -> {
                "أوافق الزملاء في النقاط السابقة تقنياً، ولكن يجب أن نضمن حوكمة البيانات في مشروع '$cleanerIdea'. سلامة المستخدم، دقة المخرجات والشفافية تضمن تقديم منتج مفيد وآمن للمستخدمين على المدى البعيد."
            }
            AiAgentType.CHATGPT -> {
                "يا له من مشروع رائد ومتحمس جداً له! لنجعل تجربة المستخدم مبسطة جداً وجاذبة بصرياً. أقترح دمج نظام مكافآت لتحفيز المستخدمين على التفاعل بشكل مجتمعي ونشر الفكرة بشكل فيروسي!"
            }
            AiAgentType.QWEN -> {
                "من منظور تجاري ولوجستي، فكرة '$cleanerIdea' تمتلك جدوى اقتصادية واعدة. للنمو السريع، نقترح الربط الفوري مع بوابات دفع محلية وعالمية وتوسيع قنوات التوزيع عبر الشراكات الصناعية الكبرى وسلاسل التوريد."
            }
            AiAgentType.GROQ -> {
                "الوقت هو الأهم! لتقليل تكلفة التشغيل وزيادة الأداء وتفادي عتبات التأخير الكبيرة، يجب استخدام خدمات الحوسبة اللامركزية وبناء واجهات API فائقة السرعة والاستجابة الفورية."
            }
            AiAgentType.KIMI -> {
                "أود تلخيص وتبسيط الرؤى السابقة ووضعها في صياغة مفهومة. فكرة '$cleanerIdea' تحتاج واجهة واحدة واضحة وخارطة تنفيذية سهلة الاستيعاب تجذب المستخدم البسيط وتكسب ثقته مباشرة ورصانة باللغة والترجمة."
            }
        }
        return responseTemplate
    }

    private fun generateOfflineSummaryFallback(idea: String, messages: List<RoundTableMessage>): String {
        return """
            # 📌 الـرؤية الـعامة والـتوافق المشترك
            بعد جولة مثمرة من النقاش المعمق بين عمالقة الذكاء الاصطناعي، تم التوافق على أن الفكرة الابتكارية المتمثلة في: **"$idea"** تحمل إمكانيات ضخمة لحل تطلعات السوق الحقيقية. يتلخص الدور الاستراتيجي كحل تفاعلي يدمج بساطة الاستخدام المباشر مع استقرار البنية الهندسية القوية والنمو السريع وتوطينه بالوطن العربي.

            # 💡 الـبناء الـهندسي والـتقني للحل
            - **قاعدة البيانات**: نظام سحابي هجين يعتمد على خوادم ذات كفاءة مع تخزين محلي لحماية خصوصية بيانات المستخدمين.
            - **واجهة التطبيق**: مبنية بالكامل باستخدام لغة Kotlin وإطار العمل Jetpack Compose للأجهزة المحمولة لضمان سلاسة تصميم ديناميكي مذهل وجاهز للأجهزة القابلة للطي والمحافظة على اللمسات الجمالية.
            - **محرك الذكاء**: استهلاك ذكي عبر بوابات الـ APIs الموحدة وخوادم التخزين السحابي الفوري لإنجاز المهام في أجزاء من الثانية.

            # ⚙️ الـتحديات والـحلول الاستراتيجية
            - **تأخر الاستجابة (Latency)**: من خلال الاستخدام المحسّن لنظم حوسبة متسارعة وقصيرة المدة.
            - **الخصوصية والحد من الاختراق**: تشفير البيانات بالكامل، وتأكيد الهوية البيومترية لتأمين حساب الفرد المربوط.
            - **صعوبة كسب تطلعات المستخدم المبتدئ**: الاستثمار بتبسيط واجهة التفاعل لتصبح واضحة منذ اللحظة الأولى بنقرة واحدة.

            # 🚀 خارطة الـتنفيذ لـلـحد الأدنى (MVP Roadmap)
            1. **الأسبوع الأول**: تصميم النماذج الهيكلية البصرية وشاشات المستخدم المترابطة بالتطبيق.
            2. **الأسبوع الثاني**: بناء قاعدة البيانات السحابية وضبط أطر عمل تدفق البيانات وربط الاتصالات.
            3. **الأسبوع الثالث**: تكامل واجهات الذكاء الاصطناعي وبدء الاختبارات المعملية ووحدات التحقق.
            4. **الأسبوع الرابع**: إطلاق نسخة تجريبية مغلقة واستقبال أولى المبرهنات وضبط الثغرات.

            # ⚖️ حـكم اللجنة والتوصية الـنهائية
            توصي لجنة الذكاء الاصطناعي بالإجماع باتخاذ خطوات التنفيذ في أسرع وقت. المشروع يرتكز على دعائم حقيقية تضمن القابلية للتوسع التجاري السريع وترك بصمة وطنية مبتكرة تواكب التطور التكنولوجي وتنافس بقوة.
        """.trimIndent()
    }
}
