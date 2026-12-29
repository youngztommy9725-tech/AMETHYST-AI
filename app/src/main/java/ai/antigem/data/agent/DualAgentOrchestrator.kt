package ai.antigem.data.agent

import android.app.Application
import ai.antigem.data.local.LocalEnvironmentManager
import ai.antigem.data.teams.Access
import ai.antigem.data.teams.engine.EngineRunner
import ai.antigem.data.teams.engine.EngineSession
import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.AiModel
import ai.antigem.domain.model.ChatMessage
import ai.antigem.domain.model.MessageRole
import ai.antigem.ui.chat.ChatViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class DualMode(val label: String, val shortLabel: String) {
    PING_PONG("Ping-Pong tự trao đổi", "Ping-Pong"),
    PARALLEL("Song song + Đối chiếu", "Song song"),
}

enum class DualRolePreset(val label: String, val instruction: String) {
    BUILDER(
        "Builder",
        "Bạn là Agent A (Builder / Architect). Trực tiếp phân tích, viết code sạch, đầy đủ và giải thích ngắn gọn trọng tâm."
    ),
    REVIEWER(
        "Reviewer",
        "Bạn là Agent B (Reviewer / Auditor). Kiểm tra kỹ bài của Agent A: bắt bug, lỗ hổng, điểm thiếu sót hoặc tối ưu. Nếu bản của A đã hoàn chỉnh và không còn lỗi quan trọng, kết thúc bằng thẻ [DONE]."
    ),
    DEBUGGER(
        "Debugger",
        "Bạn chuyên truy tìm nguyên nhân gốc (root cause), edge-case và sửa lỗi triệt để."
    ),
    UI_UX(
        "UI / UX",
        "Bạn chuyên tối ưu giao diện, bố cục mobile-first, trải nghiệm người dùng và giảm rác thừa."
    ),
    FREE(
        "Tự do",
        "Trả lời trực tiếp, ngắn gọn, chính xác và phối hợp tốt với Agent còn lại."
    ),
}

data class DualPaneState(
    val slotId: String,
    val title: String,
    val agent: AgentKind,
    val modelId: String,
    val rolePreset: DualRolePreset,
    val messages: List<ChatMessage> = emptyList(),
    val isRunning: Boolean = false,
    val statusText: String = "Sẵn sàng",
    val error: String? = null,
)

data class DualStudioState(
    val mode: DualMode = DualMode.PING_PONG,
    val maxRounds: Int = 4,
    val currentRound: Int = 0,
    val isOrchestrating: Boolean = false,
    val statusBanner: String = "Chọn 2 model rồi giao việc để 2 Agent tự đọc context & trao đổi.",
    val sharedGoal: String = "",
    val paneA: DualPaneState,
    val paneB: DualPaneState,
) {
    val canCrossCheck: Boolean
        get() = !isOrchestrating &&
            paneA.messages.any { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() } &&
            paneB.messages.any { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() }
}

/**
 * Coordinates two independent live [EngineSession]s (different providers or models)
 * on the same workspace:
 * - Ping-Pong: Agent A runs -> compressed output relayed to Agent B -> relayed back until [DONE] or maxRounds.
 * - Parallel: Both agents run simultaneously -> 1-tap Cross-Check & Merge.
 */
class DualAgentOrchestrator(
    private val app: Application,
    private val vm: ChatViewModel,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val runner = EngineRunner(app, scope, vm)

    private var sessionA: EngineSession? = null
    private var sessionB: EngineSession? = null
    private var sessionAConfigKey: String = ""
    private var sessionBConfigKey: String = ""
    private var activeJob: Job? = null

    private val _state: MutableStateFlow<DualStudioState>

    init {
        val enabled = availableAgents()
        val agentA = enabled.firstOrNull() ?: AgentKind.AGY
        val agentB = enabled.getOrNull(1) ?: agentA
        val modelsA = modelsFor(agentA)
        val modelsB = modelsFor(agentB)
        val modelA = defaultModelFor(agentA, modelsA)
        val modelB = if (agentA == agentB && modelsB.size >= 2) {
            modelsB.firstOrNull { it.id != modelA }?.id ?: defaultModelFor(agentB, modelsB)
        } else {
            defaultModelFor(agentB, modelsB)
        }
        _state = MutableStateFlow(
            DualStudioState(
                paneA = DualPaneState(
                    slotId = "A",
                    title = "Agent A",
                    agent = agentA,
                    modelId = modelA,
                    rolePreset = DualRolePreset.BUILDER,
                ),
                paneB = DualPaneState(
                    slotId = "B",
                    title = "Agent B",
                    agent = agentB,
                    modelId = modelB,
                    rolePreset = DualRolePreset.REVIEWER,
                ),
            )
        )
    }

    val state: StateFlow<DualStudioState> = _state.asStateFlow()

    fun availableAgents(): List<AgentKind> {
        val list = vm.enabledAgents.value.filter { it != AgentKind.LOCAL }
        return if (list.isNotEmpty()) list else listOf(AgentKind.AGY)
    }

    fun modelsFor(agent: AgentKind): List<AiModel> = when (agent) {
        AgentKind.AGY -> vm.agyBackend.enabledModels.value.ifEmpty { vm.agyBackend.availableModels.value }
        AgentKind.CLAUDE -> vm.claudeBackend.availableModels.value
        AgentKind.CODEX -> vm.codexBackend.availableModels.value
        AgentKind.OPENCODE -> vm.openCodeBackend.availableModels.value
        AgentKind.DSH -> vm.dshBackend.availableModels.value
        AgentKind.LOCAL -> emptyList()
    }

    private fun defaultModelFor(agent: AgentKind, models: List<AiModel>): String = when (agent) {
        AgentKind.AGY -> vm.agyBackend.selectedModelId.value.ifBlank { models.firstOrNull()?.id.orEmpty() }
        AgentKind.CLAUDE -> vm.claudeBackend.selectedModelId.value.ifBlank { models.firstOrNull()?.id ?: "default" }
        AgentKind.CODEX -> vm.codexBackend.selectedModelId.value.ifBlank { models.firstOrNull()?.id.orEmpty() }
        AgentKind.OPENCODE -> vm.openCodeBackend.selectedModelId.value.ifBlank { models.firstOrNull()?.id.orEmpty() }
        AgentKind.DSH -> vm.dshBackend.selectedModelId.value.ifBlank { models.firstOrNull()?.id.orEmpty() }
        AgentKind.LOCAL -> ""
    }

    fun setMode(mode: DualMode) {
        if (_state.value.isOrchestrating) return
        _state.update {
            it.copy(
                mode = mode,
                statusBanner = if (mode == DualMode.PING_PONG) {
                    "Ping-Pong: A làm → B đọc & phản biện → A sửa (tự dừng khi [DONE])."
                } else {
                    "Song song: Gửi cùng 1 đề bài cho cả 2 model, sau đó bấm Đối chiếu & Hợp nhất."
                }
            )
        }
    }

    fun setMaxRounds(rounds: Int) {
        _state.update { it.copy(maxRounds = rounds.coerceIn(2, 6)) }
    }

    fun setPaneAgent(isA: Boolean, agent: AgentKind) {
        if (_state.value.isOrchestrating) return
        val models = modelsFor(agent)
        val model = defaultModelFor(agent, models)
        _state.update { st ->
            if (isA) st.copy(paneA = st.paneA.copy(agent = agent, modelId = model, error = null))
            else st.copy(paneB = st.paneB.copy(agent = agent, modelId = model, error = null))
        }
    }

    fun setPaneModel(isA: Boolean, modelId: String) {
        if (_state.value.isOrchestrating) return
        _state.update { st ->
            if (isA) st.copy(paneA = st.paneA.copy(modelId = modelId, error = null))
            else st.copy(paneB = st.paneB.copy(modelId = modelId, error = null))
        }
    }

    fun setPaneRole(isA: Boolean, role: DualRolePreset) {
        if (_state.value.isOrchestrating) return
        _state.update { st ->
            if (isA) st.copy(paneA = st.paneA.copy(rolePreset = role))
            else st.copy(paneB = st.paneB.copy(rolePreset = role))
        }
    }

    fun startTask(goal: String) {
        val cleanGoal = goal.trim()
        if (cleanGoal.isEmpty()) return
        stopAll()
        val mode = _state.value.mode
        _state.update {
            it.copy(
                sharedGoal = cleanGoal,
                currentRound = 1,
                isOrchestrating = true,
                statusBanner = if (mode == DualMode.PING_PONG) {
                    "Vòng 1/${it.maxRounds} · Đang giao việc cho Agent A..."
                } else {
                    "Đang chạy song song Agent A & Agent B..."
                }
            )
        }
        activeJob = scope.launch {
            try {
                if (mode == DualMode.PING_PONG) {
                    runPingPong(cleanGoal)
                } else {
                    runParallel(cleanGoal)
                }
            } catch (_: CancellationException) {
                _state.update { it.copy(isOrchestrating = false, statusBanner = "Đã dừng trao đổi.") }
            } catch (t: Throwable) {
                _state.update {
                    it.copy(
                        isOrchestrating = false,
                        statusBanner = "Lỗi điều phối: ${t.message ?: t::class.simpleName}"
                    )
                }
            }
        }
    }

    fun sendDirectToPane(isA: Boolean, message: String) {
        val clean = message.trim()
        if (clean.isEmpty() || _state.value.isOrchestrating) return
        activeJob = scope.launch {
            _state.update {
                it.copy(
                    isOrchestrating = true,
                    statusBanner = if (isA) "Đang gửi trực tiếp cho Agent A..." else "Đang gửi trực tiếp cho Agent B..."
                )
            }
            try {
                val sess = ensureSession(isA, allowEdit = true)
                val pane = if (isA) _state.value.paneA else _state.value.paneB
                val prompt = if (pane.messages.isEmpty()) {
                    "[Vai trò: ${pane.rolePreset.label}]\n${pane.rolePreset.instruction}\n\nYêu cầu:\n$clean"
                } else clean
                runSingleTurn(isA, sess, prompt)
                _state.update {
                    it.copy(
                        isOrchestrating = false,
                        statusBanner = if (isA) "Agent A đã trả lời xong." else "Agent B đã trả lời xong."
                    )
                }
            } catch (_: CancellationException) {
                _state.update { it.copy(isOrchestrating = false, statusBanner = "Đã dừng.") }
            } catch (t: Throwable) {
                setPaneError(isA, t.message ?: "Không thể gửi tin nhắn")
                _state.update { it.copy(isOrchestrating = false, statusBanner = "Lỗi: ${t.message}") }
            }
        }
    }

    /** After Parallel mode (or manual chats), lets both agents read each other's output and synthesize the best result. */
    fun crossCheckAndMerge() {
        val st = _state.value
        if (st.isOrchestrating || !st.canCrossCheck) return
        val replyA = lastAssistantText(st.paneA.messages)
        val replyB = lastAssistantText(st.paneB.messages)
        if (replyA.isBlank() || replyB.isBlank()) return

        activeJob = scope.launch {
            _state.update {
                it.copy(
                    isOrchestrating = true,
                    statusBanner = "Đang đối chiếu: Agent B đọc bài A → Agent A hợp nhất bản chốt..."
                )
            }
            try {
                val sessB = ensureSession(isA = false, allowEdit = false)
                val reviewPrompt = buildString {
                    appendLine("[ĐỐI CHIẾU SONG SONG · ĐỌC BÀI CỦA AGENT A]")
                    if (st.sharedGoal.isNotBlank()) appendLine("Mục tiêu gốc: ${st.sharedGoal}")
                    appendLine()
                    appendLine("Kết quả của Agent A (${st.paneA.agent.name}/${st.paneA.modelId.ifBlank { "default" }}):")
                    appendLine(compressForRelay(replyA))
                    appendLine()
                    append("So sánh với phương án của bạn: chỉ rõ điểm mạnh/yếu của cả 2 và đề xuất các điểm cần hợp nhất để ra bản tốt nhất.")
                }
                val critiqueB = runSingleTurn(isA = false, sessB, reviewPrompt)

                val sessA = ensureSession(isA = true, allowEdit = true)
                val mergePrompt = buildString {
                    appendLine("[HỢP NHẤT BẢN CHỐT TỪ AGENT B]")
                    if (st.sharedGoal.isNotBlank()) appendLine("Mục tiêu gốc: ${st.sharedGoal}")
                    appendLine()
                    appendLine("Phương án ban đầu của Agent B:")
                    appendLine(compressForRelay(replyB, 1800))
                    appendLine()
                    appendLine("Phân tích đối chiếu của Agent B:")
                    appendLine(compressForRelay(critiqueB, 1800))
                    appendLine()
                    append("Hãy tổng hợp ưu điểm của cả 2, sửa mọi lỗi Agent B chỉ ra và xuất ra bản hoàn chỉnh cuối cùng.")
                }
                runSingleTurn(isA = true, sessA, mergePrompt)

                _state.update {
                    it.copy(
                        isOrchestrating = false,
                        statusBanner = "Hoàn tất Đối chiếu & Hợp nhất — xem bản chốt ở Agent A."
                    )
                }
            } catch (_: CancellationException) {
                _state.update { it.copy(isOrchestrating = false, statusBanner = "Đã dừng đối chiếu.") }
            } catch (t: Throwable) {
                _state.update { it.copy(isOrchestrating = false, statusBanner = "Lỗi đối chiếu: ${t.message}") }
            }
        }
    }

    private suspend fun runPingPong(goal: String) {
        val maxRounds = _state.value.maxRounds
        val sessA = ensureSession(isA = true, allowEdit = true)
        val sessB = ensureSession(isA = false, allowEdit = true)

        val roleA = _state.value.paneA.rolePreset
        val roleB = _state.value.paneB.rolePreset

        var lastFromA = ""
        var lastFromB = ""

        for (round in 1..maxRounds) {
            _state.update {
                it.copy(
                    currentRound = round,
                    statusBanner = "Vòng $round/$maxRounds · Agent A (${roleA.label}) đang xử lý..."
                )
            }
            val promptA = if (round == 1) {
                buildString {
                    appendLine("[OSMIUM DUAL-AGENT · ${roleA.label}]")
                    appendLine(roleA.instruction)
                    appendLine()
                    appendLine("Nhiệm vụ từ người dùng:")
                    append(goal)
                }
            } else {
                buildString {
                    appendLine("[PHẢN HỒI TỪ AGENT B · VÒNG ${round - 1}]")
                    appendLine(compressForRelay(lastFromB))
                    appendLine()
                    append("Dựa trên góp ý của Agent B, hãy sửa lỗi / nâng cấp giải pháp cho mục tiêu gốc và trình bày rõ những gì đã cập nhật.")
                }
            }
            lastFromA = runSingleTurn(isA = true, sessA, promptA)
            if (lastFromA.isBlank()) {
                _state.update {
                    it.copy(
                        isOrchestrating = false,
                        statusBanner = "Agent A không trả nội dung ở vòng $round — đã dừng."
                    )
                }
                return
            }

            _state.update {
                it.copy(
                    statusBanner = "Vòng $round/$maxRounds · Agent B (${roleB.label}) đang đọc context & phản biện..."
                )
            }
            val promptB = buildString {
                if (round == 1) {
                    appendLine("[OSMIUM DUAL-AGENT · ${roleB.label}]")
                    appendLine(roleB.instruction)
                    appendLine()
                    appendLine("Mục tiêu gốc của người dùng:")
                    appendLine(goal)
                    appendLine()
                }
                appendLine("[KẾT QUẢ TỪ AGENT A · VÒNG $round]")
                appendLine(compressForRelay(lastFromA))
                appendLine()
                append("Đọc kỹ kết quả trên: kiểm tra lỗi logic/bug/thiếu sót và đưa ra bản sửa hoặc góp ý cụ thể. Nếu đã đạt chuẩn hoàn toàn và không cần sửa thêm, ghi rõ [DONE] ở cuối.")
            }
            lastFromB = runSingleTurn(isA = false, sessB, promptB)

            if (isConsensusDone(lastFromB)) {
                _state.update {
                    it.copy(
                        isOrchestrating = false,
                        statusBanner = "2 Agent đã chốt [DONE] ở vòng $round/$maxRounds."
                    )
                }
                return
            }
        }

        _state.update {
            it.copy(
                isOrchestrating = false,
                statusBanner = "Hoàn thành đủ $maxRounds vòng trao đổi Ping-Pong."
            )
        }
    }

    private suspend fun runParallel(goal: String) {
        val roleA = _state.value.paneA.rolePreset
        val roleB = _state.value.paneB.rolePreset
        // In parallel mode, Agent B defaults to READ access to prevent simultaneous file write conflicts.
        val sessA = ensureSession(isA = true, allowEdit = true)
        val sessB = ensureSession(isA = false, allowEdit = false)

        val promptA = "[OSMIUM DUAL-AGENT · SONG SONG · ${roleA.label}]\n${roleA.instruction}\n\nNhiệm vụ:\n$goal"
        val promptB = "[OSMIUM DUAL-AGENT · SONG SONG · ${roleB.label}]\n${roleB.instruction}\n\nNhiệm vụ:\n$goal"

        coroutineScope {
            val dA = async { runSingleTurn(isA = true, sessA, promptA) }
            val dB = async { runSingleTurn(isA = false, sessB, promptB) }
            awaitAll(dA, dB)
        }

        _state.update {
            it.copy(
                isOrchestrating = false,
                statusBanner = "Cả 2 model đã xong! Bấm 'Đối chiếu & Hợp nhất' để 2 bên đọc bài của nhau."
            )
        }
    }

    private suspend fun ensureSession(isA: Boolean, allowEdit: Boolean): EngineSession {
        val pane = if (isA) _state.value.paneA else _state.value.paneB
        val key = "${pane.agent.name}|${pane.modelId}|$allowEdit"
        val existing = if (isA) sessionA else sessionB
        val existingKey = if (isA) sessionAConfigKey else sessionBConfigKey
        if (existing != null && existingKey == key) return existing

        runCatching { existing?.release() }
        updatePane(isA) { it.copy(statusText = "Đang khởi tạo ${pane.agent.name}...", error = null) }

        val folder = currentWorkspaceFolder()
        val sid = "dual-${pane.slotId.lowercase()}-${UUID.randomUUID().toString().take(8)}"
        val setup = EngineRunner.Setup(
            key = key,
            sessionId = sid,
            persona = pane.rolePreset.instruction,
            token = sid,
            access = if (allowEdit) Access.EDIT else Access.READ,
            folder = folder,
            model = pane.modelId,
            effort = "",
            title = "Dual ${pane.slotId}",
            personaKey = pane.rolePreset.name,
        )
        val created = runner.start(pane.agent, setup, allowGlobal = false)
        if (isA) {
            sessionA = created
            sessionAConfigKey = key
        } else {
            sessionB = created
            sessionBConfigKey = key
        }
        return created
    }

    private suspend fun runSingleTurn(isA: Boolean, session: EngineSession, prompt: String): String {
        val prevMsgs = runCatching { session.messages() }.getOrDefault(emptyList())
        val prevAssistantCount = prevMsgs.count { it.role == MessageRole.ASSISTANT }
        val prevLastLen = prevMsgs.lastOrNull { it.role == MessageRole.ASSISTANT }?.content?.length ?: 0

        updatePane(isA) {
            it.copy(
                isRunning = true,
                statusText = "Đang suy luận...",
                error = null,
            )
        }

        try {
            session.send(prompt)
        } catch (t: Throwable) {
            setPaneError(isA, t.message ?: "Lỗi gửi prompt")
            throw t
        }

        val settleMs = if (session.agent == AgentKind.AGY) 1400L else 450L
        var sawBusy = false
        var idleSince = 0L
        val startedAt = System.currentTimeMillis()
        var latestMsgs = prevMsgs

        while (true) {
            delay(400)
            val snap = runCatching { session.snapshot() }.getOrNull()
            latestMsgs = runCatching { session.messages() }.getOrDefault(latestMsgs)

            val curAssistantCount = latestMsgs.count { it.role == MessageRole.ASSISTANT }
            val curLastLen = latestMsgs.lastOrNull { it.role == MessageRole.ASSISTANT }?.content?.length ?: 0
            val gotNewReply = curAssistantCount > prevAssistantCount ||
                (curAssistantCount == prevAssistantCount && curLastLen > prevLastLen)

            updatePane(isA) {
                it.copy(
                    messages = latestMsgs,
                    isRunning = true,
                    statusText = if (snap?.running == true) "Đang trả lời..." else "Đang đồng bộ...",
                    error = snap?.error
                )
            }

            if (snap?.error != null) {
                updatePane(isA) { it.copy(isRunning = false, statusText = "Lỗi", error = snap.error) }
                return lastAssistantText(latestMsgs)
            }

            val isBusy = snap?.running == true
            if (isBusy) {
                sawBusy = true
                idleSince = 0L
            } else if (sawBusy || gotNewReply) {
                val now = System.currentTimeMillis()
                if (idleSince == 0L) idleSince = now
                if (now - idleSince >= settleMs) {
                    // Final refresh after settle
                    latestMsgs = runCatching { session.messages() }.getOrDefault(latestMsgs)
                    updatePane(isA) {
                        it.copy(
                            messages = latestMsgs,
                            isRunning = false,
                            statusText = "Hoàn tất",
                        )
                    }
                    return lastAssistantText(latestMsgs)
                }
            }

            // Safety timeout: 4 minutes per turn
            if (System.currentTimeMillis() - startedAt > 240_000L) {
                runCatching { session.stop() }
                updatePane(isA) { it.copy(isRunning = false, statusText = "Quá thời gian", error = "Hết thời gian chờ lượt này (4 phút)") }
                return lastAssistantText(latestMsgs)
            }
        }
    }

    fun stopAll() {
        activeJob?.cancel()
        activeJob = null
        scope.launch {
            runCatching { sessionA?.stop() }
            runCatching { sessionB?.stop() }
        }
        _state.update {
            it.copy(
                isOrchestrating = false,
                paneA = it.paneA.copy(isRunning = false, statusText = "Đã dừng"),
                paneB = it.paneB.copy(isRunning = false, statusText = "Đã dừng"),
            )
        }
    }

    fun resetSessions() {
        stopAll()
        scope.launch {
            runCatching { sessionA?.release() }
            runCatching { sessionB?.release() }
            sessionA = null
            sessionB = null
            sessionAConfigKey = ""
            sessionBConfigKey = ""
        }
        _state.update {
            it.copy(
                currentRound = 0,
                sharedGoal = "",
                statusBanner = "Đã làm mới 2 phiên. Sẵn sàng giao việc mới.",
                paneA = it.paneA.copy(messages = emptyList(), isRunning = false, statusText = "Sẵn sàng", error = null),
                paneB = it.paneB.copy(messages = emptyList(), isRunning = false, statusText = "Sẵn sàng", error = null),
            )
        }
    }

    fun dispose() {
        stopAll()
        runCatching { sessionA?.release() }
        runCatching { sessionB?.release() }
        sessionA = null
        sessionB = null
    }

    private fun currentWorkspaceFolder(): String {
        val uri = vm.currentConversation.value?.workspaceUri?.trim().orEmpty()
        return if (uri.isNotBlank()) uri.removePrefix("file://")
        else LocalEnvironmentManager.getHomeDir(app).absolutePath
    }

    private fun updatePane(isA: Boolean, block: (DualPaneState) -> DualPaneState) {
        _state.update { st ->
            if (isA) st.copy(paneA = block(st.paneA)) else st.copy(paneB = block(st.paneB))
        }
    }

    private fun setPaneError(isA: Boolean, msg: String) {
        updatePane(isA) { it.copy(isRunning = false, statusText = "Lỗi", error = msg) }
    }

    private fun lastAssistantText(msgs: List<ChatMessage>): String =
        msgs.lastOrNull { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() }?.content.orEmpty()

    private fun isConsensusDone(text: String): Boolean {
        val upper = text.uppercase()
        return upper.contains("[DONE]") || upper.contains("[CHỐT]") || upper.contains("[APPROVED]")
    }

    /** Keeps relay context lean to save token quota across rounds. */
    private fun compressForRelay(text: String, maxChars: Int = 2600): String {
        val clean = text.trim()
        if (clean.length <= maxChars) return clean
        val head = clean.take((maxChars * 0.65).toInt())
        val tail = clean.takeLast((maxChars * 0.30).toInt())
        return "$head\n\n... [đã rút gọn ${clean.length - head.length - tail.length} ký tự để tiết kiệm token] ...\n\n$tail"
    }
}
