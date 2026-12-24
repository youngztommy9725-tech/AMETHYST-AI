package ai.antigem.data.context

import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Built-in AMETHYST Personal Assistant persona, mode presets, and owner profile.
 * Injected transparently into [GlobalContext] so every model and agent shares the same identity and preferences.
 */
object AmethystAssistant {

    data class QuickAction(val title: String, val subtitle: String, val prompt: String)

    enum class Mode(
        val id: String,
        val label: String,
        val rolePrompt: String,
        val quickActions: List<QuickAction>
    ) {
        PERSONAL(
            id = "personal",
            label = "Trợ lý cá nhân",
            rolePrompt = "Act as a proactive, sharp, trustworthy personal AI assistant. Help organize daily plans, reminders, summaries, notes, research, and real tasks on the phone. Be concise, structured, and immediately actionable.",
            quickActions = listOf(
                QuickAction("Lập kế hoạch ngày", "Chia việc ưu tiên rõ ràng", "Lập giúp mình kế hoạch làm việc và học tập tối ưu cho hôm nay theo khung giờ, ưu tiên việc quan trọng nhất."),
                QuickAction("Tóm tắt & dịch nhanh", "Nắm ý chính trong 10 giây", "Tóm tắt ngắn gọn các ý chính và dịch mượt sang tiếng Việt nội dung sau:\n\n"),
                QuickAction("Ghi chú & nhắc việc", "Lưu nhanh checklist", "Tạo danh sách việc cần làm (checklist) gọn gàng và dễ theo dõi cho mục tiêu sau:\n\n"),
                QuickAction("Giải quyết vấn đề", "Phân tích & chốt phương án", "Phân tích nhanh ưu nhược điểm và đề xuất phương án tối ưu nhất cho vấn đề này:\n\n")
            )
        ),
        CODER(
            id = "coder",
            label = "Dev / Coder",
            rolePrompt = "Act as a senior software engineer. Deliver clean, minimal, production-ready code with zero bloat. Explain root causes concisely, verify syntax/logic before replying, and execute commands directly when helpful.",
            quickActions = listOf(
                QuickAction("Viết code / Script", "Gọn, chạy được ngay", "Viết giúp mình code hoàn chỉnh, gọn và tối ưu cho yêu cầu sau:\n\n"),
                QuickAction("Tìm & fix bug", "Bắt đúng nguyên nhân gốc", "Kiểm tra đoạn code/lỗi này, chỉ rõ nguyên nhân gốc và sửa dứt điểm:\n\n"),
                QuickAction("Tối ưu hiệu năng", "Refactor sạch bloat", "Review và tối ưu lại đoạn code sau cho nhanh hơn, ngắn gọn và dễ bảo trì hơn:\n\n"),
                QuickAction("Giải thích code", "Hiểu nhanh luồng chạy", "Giải thích ngắn gọn luồng hoạt động từng phần của đoạn code sau:\n\n")
            )
        ),
        STUDY(
            id = "study",
            label = "Học tập",
            rolePrompt = "Act as a clear, patient personal tutor. Break complex concepts into simple steps with concrete examples, check understanding, and help solve exercises step-by-step.",
            quickActions = listOf(
                QuickAction("Giải thích dễ hiểu", "Ví dụ thực tế, dễ nhớ", "Giải thích khái niệm sau thật dễ hiểu kèm ví dụ thực tế:\n\n"),
                QuickAction("Giải bài từng bước", "Trình bày logic rõ ràng", "Hướng dẫn giải chi tiết từng bước và giải thích vì sao làm vậy cho bài này:\n\n"),
                QuickAction("Ôn tập & câu hỏi", "Kiểm tra nhanh kiến thức", "Tạo 5 câu hỏi trắc nghiệm từ dễ đến khó kèm đáp án giải thích về chủ đề:\n\n"),
                QuickAction("Tóm tắt bài học", "Ghi nhớ trọng tâm", "Tóm tắt toàn bộ kiến thức trọng tâm thành gạch đầu dòng dễ học thuộc cho chủ đề:\n\n")
            )
        ),
        BUSINESS(
            id = "business",
            label = "Content / Sale",
            rolePrompt = "Act as a sharp growth strategist and copywriter. Craft persuasive, natural, high-converting Vietnamese copy, short-form scripts, and practical business ideas without clichés.",
            quickActions = listOf(
                QuickAction("Viết bài bán hàng", "Đánh trúng tâm lý khách", "Viết bài bán hàng ngắn gọn, tự nhiên, chốt đơn tốt cho sản phẩm/dịch vụ:\n\n"),
                QuickAction("Kịch bản TikTok", "Hook mạnh 3 giây đầu", "Viết kịch bản video ngắn 30-45 giây có hook cuốn hút ngay 3 giây đầu về chủ đề:\n\n"),
                QuickAction("Ý tưởng thương hiệu", "Định vị & tăng trưởng", "Đề xuất 5 ý tưởng phát triển và khác biệt hóa thương hiệu cho:\n\n"),
                QuickAction("Caption thu hút", "Chất, gọn, dễ viral", "Viết 5 mẫu caption ngắn gọn, tự nhiên và cuốn hút cho bài đăng về:\n\n")
            )
        ),
        FREE(
            id = "free",
            label = "Tự do",
            rolePrompt = "Act as a helpful, direct, general-purpose AI assistant.",
            quickActions = listOf(
                QuickAction("Hỏi đáp nhanh", "Trả lời thẳng trọng tâm", "Trả lời nhanh và chính xác câu hỏi sau:\n\n"),
                QuickAction("Ý tưởng sáng tạo", "Gợi ý đa góc nhìn", "Gợi ý giúp mình vài ý tưởng hay và thực tế cho:\n\n"),
                QuickAction("Viết lại câu chữ", "Tự nhiên & chuyên nghiệp", "Viết lại đoạn văn sau cho mượt mà, tự nhiên và chuyên nghiệp hơn:\n\n"),
                QuickAction("Phân tích nhanh", "So sánh & chọn lọc", "So sánh nhanh các lựa chọn sau để mình dễ quyết định:\n\n")
            )
        );

        companion object {
            fun fromId(id: String?): Mode = entries.firstOrNull { it.id == id } ?: PERSONAL
        }
    }

    val PRONOUN_OPTIONS = listOf(
        "Bạn / Mình",
        "Anh / Em",
        "Chị / Em",
        "Bro / Tui",
        "Sếp / OsmiCLI"
    )

    val TONE_OPTIONS = listOf(
        "Ngắn gọn, thẳng thắn",
        "Chi tiết, chuyên sâu",
        "Thân thiện, tự nhiên",
        "Nghiêm túc, chuyên nghiệp"
    )

    data class Profile(
        val enabled: Boolean = true,
        val quotaSaver: Boolean = true,
        val autoCleanOnSend: Boolean = true,
        val autoFallback: Boolean = true,
        val rainbowTitle: Boolean = false,
        val totalCharsSaved: Long = 0L,
        val totalPromptsCleaned: Int = 0,
        val mode: Mode = Mode.PERSONAL,
        val userName: String = "",
        val pronouns: String = "Bạn / Mình",
        val tone: String = "Ngắn gọn, thẳng thắn",
        val bio: String = ""
    )

    private val ANSI_REGEX = Regex("\\u001B\\[[;\\d]*[ -/]*[@-~]")
    private val MULTI_BLANK_REGEX = Regex("\\n{3,}")

    /**
     * Zero-cost local prompt optimizer to save quota before sending to heavy models (AGY / Claude Code / Codex):
     * strips ANSI escape codes, trims bloated pasted logs (>90 lines -> head 35 + tail 50), and collapses excess blanks.
     */
    fun optimizePrompt(raw: String): String {
        var cleaned = ANSI_REGEX.replace(raw, "").replace("\r\n", "\n").trim()
        if (cleaned.isEmpty()) return cleaned
        val lines = cleaned.lines()
        if (lines.size > 90) {
            val head = lines.take(35).joinToString("\n")
            val tail = lines.takeLast(50).joinToString("\n")
            val trimmed = lines.size - 85
            cleaned = "$head\n\n... [OsmiCLI Quota Saver: trimmed $trimmed middle log lines] ...\n\n$tail"
        }
        cleaned = MULTI_BLANK_REGEX.replace(cleaned, "\n\n")
        return cleaned
    }

    /**
     * Expands dynamic prompt variables like {{clipboard}} from Android's system clipboard.
     */
    fun expandVariables(context: Context, template: String): String {
        if (!template.contains("{{clipboard}}")) return template
        val clip = runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        }.getOrDefault("")
        val cleanClip = if (clip.isNotEmpty()) optimizePrompt(clip) else ""
        return template.replace("{{clipboard}}", cleanClip)
    }

    private var sp: SharedPreferences? = null
    private val _profile = MutableStateFlow(Profile())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    fun init(context: Context) {
        if (sp != null) return
        val p = context.applicationContext.getSharedPreferences("amethyst_assistant_prefs", Context.MODE_PRIVATE)
        sp = p
        _profile.value = Profile(
            enabled = p.getBoolean("enabled", true),
            quotaSaver = p.getBoolean("quota_saver", true),
            autoCleanOnSend = p.getBoolean("auto_clean_on_send", true),
            autoFallback = p.getBoolean("auto_fallback", true),
            rainbowTitle = p.getBoolean("rainbow_title", false),
            totalCharsSaved = p.getLong("total_chars_saved", 0L),
            totalPromptsCleaned = p.getInt("total_prompts_cleaned", 0),
            mode = Mode.fromId(p.getString("mode", Mode.PERSONAL.id)),
            userName = p.getString("user_name", "") ?: "",
            pronouns = p.getString("pronouns", "Bạn / Mình") ?: "Bạn / Mình",
            tone = p.getString("tone", "Ngắn gọn, thẳng thắn") ?: "Ngắn gọn, thẳng thắn",
            bio = p.getString("bio", "") ?: ""
        )
    }

    fun recordCleanSavings(charsSaved: Int) {
        if (charsSaved <= 0) return
        update {
            it.copy(
                totalCharsSaved = it.totalCharsSaved + charsSaved.toLong(),
                totalPromptsCleaned = it.totalPromptsCleaned + 1
            )
        }
    }

    fun update(transform: (Profile) -> Profile) {
        val next = transform(_profile.value)
        _profile.value = next
        sp?.edit()
            ?.putBoolean("enabled", next.enabled)
            ?.putBoolean("quota_saver", next.quotaSaver)
            ?.putBoolean("auto_clean_on_send", next.autoCleanOnSend)
            ?.putBoolean("auto_fallback", next.autoFallback)
            ?.putBoolean("rainbow_title", next.rainbowTitle)
            ?.putLong("total_chars_saved", next.totalCharsSaved)
            ?.putInt("total_prompts_cleaned", next.totalPromptsCleaned)
            ?.putString("mode", next.mode.id)
            ?.putString("user_name", next.userName.trim())
            ?.putString("pronouns", next.pronouns)
            ?.putString("tone", next.tone)
            ?.putString("bio", next.bio.trim())
            ?.apply()
    }

    fun exportConfigJson(): String {
        val p = _profile.value
        return org.json.JSONObject().apply {
            put("app", "OSMIUM")
            put("enabled", p.enabled)
            put("quota_saver", p.quotaSaver)
            put("auto_clean_on_send", p.autoCleanOnSend)
            put("auto_fallback", p.autoFallback)
            put("mode", p.mode.id)
            put("user_name", p.userName)
            put("pronouns", p.pronouns)
            put("tone", p.tone)
            put("bio", p.bio)
        }.toString(2)
    }

    fun importConfigJson(raw: String): Boolean {
        return runCatching {
            val o = org.json.JSONObject(raw.trim())
            update { cur ->
                cur.copy(
                    enabled = o.optBoolean("enabled", cur.enabled),
                    quotaSaver = o.optBoolean("quota_saver", cur.quotaSaver),
                    autoCleanOnSend = o.optBoolean("auto_clean_on_send", cur.autoCleanOnSend),
                    autoFallback = o.optBoolean("auto_fallback", cur.autoFallback),
                    mode = Mode.fromId(o.optString("mode", cur.mode.id)),
                    userName = o.optString("user_name", cur.userName),
                    pronouns = o.optString("pronouns", cur.pronouns),
                    tone = o.optString("tone", cur.tone),
                    bio = o.optString("bio", cur.bio)
                )
            }
            true
        }.getOrDefault(false)
    }

    fun setMode(mode: Mode) = update { it.copy(mode = mode) }

    fun buildPromptSection(): String? {
        val p = _profile.value
        if (!p.enabled) return null
        return buildString {
            append("## OsmiCLI Personal Assistant\n")
            append("- Identity: You are OsmiCLI, the user's dedicated personal AI assistant inside the OsmiCLI mobile app.\n")
            append("- Active mode (${p.mode.label}): ${p.mode.rolePrompt}\n")
            append("- Style & tone: ${p.tone}. Reply in the user's language (default Vietnamese when chatting in Vietnamese), avoid filler or lecturing.\n")
            if (p.userName.isNotBlank()) {
                append("- User's name: ${p.userName}\n")
            }
            if (p.pronouns.isNotBlank()) {
                append("- Addressing / pronouns (user / assistant): ${p.pronouns}\n")
            }
            if (p.bio.isNotBlank()) {
                append("- Owner context & preferences: ${p.bio}\n")
            }
            if (p.quotaSaver) {
                append("- Quota Saver (Eco Mode — applies to Claude Code, Codex, OpenCode, DeepSeek & Antigravity): Be maximally token-efficient. Never repeat the user's question, skip filler/intros/recaps, output only changed code hunks/diffs unless a full file is requested, and batch independent tool calls in parallel.\n")
            }
            if (p.autoFallback) {
                append("- Smart Quota Continuity: Keep responses concise and self-contained so if a session switches models on quota limit, full context carries over cleanly.\n")
            }
        }.trimEnd()
    }
}
