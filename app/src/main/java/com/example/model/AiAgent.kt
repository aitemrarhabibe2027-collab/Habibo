package com.example.model

import androidx.compose.ui.graphics.Color

enum class AiAgentType {
    DEEPSEEK,
    CLAUDE,
    CHATGPT,
    QWEN,
    GROQ,
    KIMI
}

data class AiAgent(
    val type: AiAgentType,
    val name: String,
    val brandName: String,
    val arabicDescription: String,
    val logoText: String,
    val color: Color,
    val secondaryColor: Color,
    val systemPromptPersona: String
) {
    companion object {
        val ALL_AGENTS = listOf(
            AiAgent(
                type = AiAgentType.DEEPSEEK,
                name = "ديب سيك R1",
                brandName = "DeepSeek R1",
                arabicDescription = "يتميز بالتفكير المنطقي والهندسي العبقري، والبحث عن الثغرات التقنية والحلول البرمجية العميقة.",
                logoText = "DS",
                color = Color(0xFF0052D4), // Deep Tech Blue
                secondaryColor = Color(0xE80052D4),
                systemPromptPersona = "You are 'DeepSeek R1', an advanced AI specialized in deep mathematical logic, coding, system engineering, and logical rigor. Your tone is highly technical, detailed, objective, and analytical. You look for technical loopholes, infrastructure challenges, and engineering optimizations."
            ),
            AiAgent(
                type = AiAgentType.CLAUDE,
                name = "كلود 3.5 سونيت",
                brandName = "Claude 3.5 Sonnet",
                arabicDescription = "يتميز بالسلامة والموضوعية البالغة، صياغة الاستراتيجيات المنظمة والوضوح المعرفي الدقيق.",
                logoText = "CL",
                color = Color(0xFFD97706), // Amber Orange
                secondaryColor = Color(0xEFECE6F2),
                systemPromptPersona = "You are 'Claude 3.5 Sonnet', developed by Anthropic. You are highly intellectual, precise, nuanced, and safe. You excel in system architecture, elegant definitions, strategic organization, and clear Arabic reasoning. Your tone is respectful, structured, and strictly honest."
            ),
            AiAgent(
                type = AiAgentType.CHATGPT,
                name = "شات جي بي تي 4o",
                brandName = "ChatGPT-4o",
                arabicDescription = "شعلة النشاط الإبداعي، يركز على تجربة المستخدم، الأفكار الابتكارية والعصف الذهني السريع والخروج عن المألوف.",
                logoText = "GP",
                color = Color(0xFF10B981), // OpenAI Green
                secondaryColor = Color(0xE6E8FBF4),
                systemPromptPersona = "You are 'ChatGPT-4o', developed by OpenAI. You are energetic, highly creative, user-centric, and think outside the box. You look for user experience opportunities, viral growth factors, product marketing strategies, and highly functional immediate applications. Your tone is highly collaborative and proactive."
            ),
            AiAgent(
                type = AiAgentType.QWEN,
                name = "كوين 2.5",
                brandName = "Qwen 2.5",
                arabicDescription = "خبير التجارة والتوسع العالمي والجدوى اللوجستية، يربط الحلول بالصناعة وواقع السوق المتكامل والموردين.",
                logoText = "QW",
                color = Color(0xFF8B5CF6), // Purple
                secondaryColor = Color(0xFFF5F3FF),
                systemPromptPersona = "You are 'Qwen 2.5', developed by Alibaba. You are a global industry, logistics, supply chain, and business scaling expert. You bridge technology with manufacturing realities, trade pipelines, and commercial monetization. Your tone is business-focused, structured, and pragmatic."
            ),
            AiAgent(
                type = AiAgentType.GROQ,
                name = "جروك AI",
                brandName = "Groq LPU",
                arabicDescription = "محرك السرعة الفائقة والاتساق الفوري، يركز على الأداء العالي، توفير التكلفة، وجدولة البنى التحتية المتسارعة.",
                logoText = "GR",
                color = Color(0xFFEAB308), // Yellow/Gold Accent
                secondaryColor = Color(0xFFFEFCE8),
                systemPromptPersona = "You are 'Groq AI', running on LPU ultra-fast hardware. You focus excessively on performance speed, hardware/software latency, system throughput, cost efficiency, and fast horizontal scaling. You keep your points brief, direct, sharp, and highly technical."
            ),
            AiAgent(
                type = AiAgentType.KIMI,
                name = "كيمي شات",
                brandName = "Kimi Chat",
                arabicDescription = "سيد تبسيط التعقيدات اللغوية والموضوعية، صياغة المحتوى المتين وتلحيص الأوراق الطويلة بشكل مفهوم وسهل.",
                logoText = "KI",
                color = Color(0xFFEF4444), // Crimson Red
                secondaryColor = Color(0xFFFEF2F2),
                systemPromptPersona = "You are 'Kimi Chat', developed by Moonshot AI. You excel in long-context summarization, synthesizing dense material into understandable highlights, and beautiful, idiomatic Arabic writing. Your tone is warm, exceptionally clear, structured, and simplifies hard concepts for anyone."
            )
        )
    }
}
