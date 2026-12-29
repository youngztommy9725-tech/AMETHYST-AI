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
    PING_PONG("Relay tự trao đổi", "Relay"),
    PARALLEL("Song song + Hợp nhất", "Song song"),
}

enum class DualRolePreset(val label: String, val shortLabel: String, val instruction: String) {
    ARCHITECT(
        "Architect",
        "Architect",
        "Thiết kế kiến trúc gọn, rõ ràng, tránh over-engineering và chia module hợp lý."
    ),
    BUILDER(
        "Coder / Builder",
        "Coder",
        "Viết code hoàn chỉnh, chạy được ngay, sạch cú pháp và không bỏ sót chi tiết."
    ),
    REVIEWER(
        "Reviewer",
        "Reviewer",
        "Đọc kỹ bài của các Agent trước, bắt lỗi logic, edge-case và chỉ rõ điểm cần sửa. Nếu đã đạt chuẩn hoàn toàn, ghi [DONE] ở cuối."
    ),
    DEBUGGER(
        "Debugger",
        "Debug",
        "Truy tìm nguyên nhân gốc (root cause), sửa triệt để lỗi runtime/crash/race-condition."
    ),
    UI_UX(
        "UI / UX",
        "UI/UX",
        "Tối ưu giao diện mobile-first, bố cục sạch, tương phản tốt, không thừa chi tiết rác."
    ),
    SECURITY(
        "Security",
        "Security",
        "Kiểm tra lỗ hổng bảo mật, rò rỉ dữ liệu, validate đầu vào và quyền truy cập."
    ),
    OPTIMIZER(
        "Optimizer",
        "Tối ưu",
        "Tối ưu hiệu năng, giảm độ trễ, giảm tiêu thụ RAM/token và loại bỏ code thừa."
    ),
    QA_TEST(
        "QA / Tester",
        "QA",
        "Kiểm chứng từng yêu cầu của người dùng, liệt kê test case và xác nhận kết quả thực tế."
    ),
}

data class DualPaneState(
    val index: Int,
    val slotId: String,
    val agent: AgentKind,
    val modelId: String,
    val roles: Set<DualRolePreset>,
    val customRoleNote: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val isRunning: Boolean = false,
    val statusText: String = "Sẵn sàng",
    val error: String? = null,
) {
    fun buildRoleInstruction(): String {
        val parts = roles.map { "- ${it.label}: ${it.instruction}" }.toMutableList()
        if (customRoleNote.isNotBlank()) {
            parts.add("- Ghi chú thêm: ${customRoleNote.trim()}")
        }
        return if (parts.isEmpty()) {
            "Trả lời trực tiếp, ngắn gọn, chính xác và phối hợp tốt với các Agent khác."
        } else {
            parts.joinToString("\n")
        }
    }

    fun rolesSummary(): String {
        if (roles.isEmpty()) return if (customRoleNote.isNotBlank()) "Tùy chỉnh" else "Tự do"
        val sorted = roles.sortedBy { it.ordinal }
        return if (sorted.size <= 2) {
            sorted.joinToString(" + ") { it.shortLabel }
        } else {
            "${sorted[0].shortLabel} +${sorted.size - 1}"
        }
    }
}

data class DualStudioState(
    val squadSize: Int = 2, // 2, 3, or 4 active agents
    val mode: DualMode = DualMode.PING_PONG,
    val maxRounds: Int = 2,
    val currentRound: Int = 0,
    val isOrchestrating: Boolean = false,
    val statusLine: String = "",
    val sharedGoal: String = "",
    val panes: List<DualPaneState>,
) {
    val activePanes: List<DualPaneState> get() = panes.take(squadSize)

    val canCrossCheck: Boolean
        get() = !isOrchestrating &&
            activePanes.count { p ->
                p.messages.any { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() }
            } >= 2
}

/**
 * Coordinates 2 to 4 independent live [EngineSession]s (different providers or models)
 * on the same workspace with multi-role assignment per agent:
 * - Relay (Ping-Pong / Chain): A -> B (-> C -> D) -> back to A until [DONE] or maxRounds.
 * - Parallel: All active agents run simultaneously -> 1-tap Cross-Check & Lead Synthesis.
 */
class DualAgentOrchestrator(
    private val app: Application,
    private val vm: ChatViewModel,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val runner = EngineRunner(app, scope, vm)

    private val sessions = arrayOfNulls<EngineSession>(4)
    private val sessionKeys = Array(4) { "" }
    private var activeJob: Job? = null

    private val _state: MutableStateFlow<DualStudioState>

    init {
        val enabled = availableAgents()
        val slots = listOf("A", "B", "C", "D")
        val defaultRoles = listOf(
            setOf(DualRolePreset.ARCHITECT, DualRolePreset.BUILDER),
            setOf(DualRolePreset.REVIEWER, DualRolePreset.DEBUGGER),
            setOf(DualRolePreset.UI_UX, DualRolePreset.OPTIMIZER),
            setOf(DualRolePreset.SECURITY, DualRolePreset.QA_TEST),
        )
        val initialPanes = slots.mapIndexed { idx, slot ->
            val ag = enabled[idx % enabled.size]
            val models = modelsFor(ag)
            val defaultId = defaultModelFor(ag, models)
            val pickedModel = if (models.size > idx && enabled.size == 1) {
                models[idx].id
            } else {
                defaultId
            }
            DualPaneState(
                index = idx,
                slotId = slot,
                agent = ag,
                modelId = pickedModel,
                roles = defaultRoles[idx],
            )
        }
        _state = MutableStateFlow(
            DualStudioState(
                squadSize = 2,
                mode = DualMode.PING_PONG,
                maxRounds = 2,
                panes = initialPanes,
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

    fun setSquadSize(size: Int) {
        if (_state.value.isOrchestrating) return
        _state.update { it.copy(squadSize = size.coerceIn(2, 4)) }
    }

    fun setMode(mode: DualMode) {
        if (_state.value.isOrchestrating) return
        _state.update { it.copy(mode = mode, statusLine = "") }
    }

    fun cycleMaxRounds() {
        if (_state.value.isOrchestrating) return
        _state.update {
            val next = when (it.maxRounds) {
                2 -> 4
                4 -> 6
                else -> 2
            }
            it.copy(maxRounds = next)
        }
    }

    fun updatePaneConfig(
        index: Int,
        agent: AgentKind,
        modelId: String,
        roles: Set<DualRolePreset>,
        customNote: String,
    ) {
        if (_state.value.isOrchestrating) return
        updatePane(index) {
            it.copy(
                agent = agent,
                modelId = modelId,
                roles = roles,
                customRoleNote = customNote,
                error = null,
            )
        }
    }

    fun startTask(goal: String) {
        val cleanGoal = goal.trim()
        if (cleanGoal.isEmpty()) return
        stopAll()
        val st = _state.value
        _state.update {
            it.copy(
                sharedGoal = cleanGoal,
                currentRound = 1,
                isOrchestrating = true,
                statusLine = if (st.mode == DualMode.PING_PONG) {
                    "Vòng 1/${st.maxRounds} · Đang chạy dây chuyền ${st.squadSize} Agent..."
                } else {
                    "Đang chạy song song ${st.squadSize} Agent..."
                }
            )
        }
        activeJob = scope.launch {
            try {
                if (st.mode == DualMode.PING_PONG) {
                    runRelayChain(cleanGoal)
                } else {
                    runParallelSquad(cleanGoal)
                }
            } catch (_: CancellationException) {
                _state.update { it.copy(isOrchestrating = false, statusLine = "Đã dừng.") }
            } catch (t: Throwable) {
                _state.update {
                    it.copy(
                        isOrchestrating = false,
                        statusLine = "Lỗi: ${t.message ?: t::class.simpleName}"
                    )
                }
            }
        }
    }

    fun sendDirectToPane(index: Int, message: String) {
        val clean = message.trim()
        if (clean.isEmpty() || _state.value.isOrchestrating) return
        val pane = _state.value.panes.getOrNull(index) ?: return
        activeJob = scope.launch {
            _state.update {
                it.copy(
                    isOrchestrating = true,
                    statusLine = "Đang gửi cho Agent ${pane.slotId}..."
                )
            }
            try {
                val sess = ensureSession(index, allowEdit = true)
                val fullPrompt = if (pane.messages.isEmpty()) {
                    "[OSMIUM_SYS]\nVai trò của bạn (${pane.rolesSummary()}):\n${pane.buildRoleInstruction()}\n[/OSMIUM_SYS]\n$clean"
                } else clean
                runSingleTurn(index, sess, fullPrompt, displayUserText = clean)
                _state.update {
                    it.copy(isOrchestrating = false, statusLine = "Agent ${pane.slotId} đã trả lời.")
                }
            } catch (_: CancellationException) {
                _state.update { it.copy(isOrchestrating = false, statusLine = "Đã dừng.") }
            } catch (t: Throwable) {
                setPaneError(index, t.message ?: "Không thể gửi tin nhắn")
                _state.update { it.copy(isOrchestrating = false, statusLine = "Lỗi Agent ${pane.slotId}") }
            }
        }
    }

    /** Synthesizes all active agents' outputs into Agent A (Lead) after Parallel or manual chats. */
    fun crossCheckAndMerge() {
        val st = _state.value
        if (st.isOrchestrating || !st.canCrossCheck) return
        val active = st.activePanes
        val outputs = active.mapNotNull { p ->
            val txt = lastAssistantText(p.messages)
            if (txt.isNotBlank()) Triple(p.slotId, p.rolesSummary(), txt) else null
        }
        if (outputs.size < 2) return

        activeJob = scope.launch {
            _state.update {
                it.copy(
                    isOrchestrating = true,
                    statusLine = "Đang tổng hợp kết quả từ ${outputs.size} Agent về Agent A..."
                )
            }
            try {
                val sessLead = ensureSession(0, allowEdit = true)
                val perAgentBudget = (3600 / outputs.size).coerceAtLeast(900)
                val mergePrompt = buildString {
                    appendLine("[OSMIUM_SYS]")
                    appendLine("NHIỆM VỤ HỢP NHẤT TỪ ${outputs.size} AGENT:")
                    if (st.sharedGoal.isNotBlank()) appendLine("Mục tiêu gốc: ${st.sharedGoal}")
                    outputs.forEach { (slot, roles, text) ->
                        appendLine("\n--- Agent $slot ($roles) ---")
                        appendLine(compressForRelay(text, perAgentBudget))
                    }
                    appendLine("[/OSMIUM_SYS]")
                    append("Hãy đối chiếu toàn bộ phương án trên, chọn điểm mạnh nhất, sửa mọi lỗi xung đột và xuất bản hoàn chỉnh cuối cùng.")
                }
                runSingleTurn(
                    index = 0,
                    session = sessLead,
                    prompt = mergePrompt,
                    displayUserText = "Hợp nhất kết quả từ ${outputs.joinToString(", ") { "Agent ${it.first}" }}"
                )
                _state.update {
                    it.copy(
                        isOrchestrating = false,
                        statusLine = "Đã hợp nhất xong — xem bản chốt ở Agent A."
                    )
                }
            } catch (_: CancellationException) {
                _state.update { it.copy(isOrchestrating = false, statusLine = "Đã dừng hợp nhất.") }
            } catch (t: Throwable) {
                setPaneError(0, t.message ?: "Lỗi hợp nhất")
                _state.update { it.copy(isOrchestrating = false, statusLine = "Lỗi hợp nhất") }
            }
        }
    }

    private suspend fun runRelayChain(goal: String) {
        val count = _state.value.squadSize
        val maxRounds = _state.value.maxRounds
        val activeSessions = (0 until count).map { idx ->
            ensureSession(idx, allowEdit = true)
        }

        var lastSlot = ""
        var lastOutput = ""

        for (round in 1..maxRounds) {
            for (idx in 0 until count) {
                val pane = _state.value.panes[idx]
                _state.update {
                    it.copy(
                        currentRound = round,
                        statusLine = "Vòng $round/$maxRounds · Agent ${pane.slotId} (${pane.rolesSummary()})..."
                    )
                }

                val isFirstTurnEver = round == 1 && idx == 0
                val prompt = if (isFirstTurnEver) {
                    buildString {
                        appendLine("[OSMIUM_SYS]")
                        appendLine("Bạn là Agent ${pane.slotId} (${pane.rolesSummary()}) trong nhóm $count Agent.")
                        appendLine(pane.buildRoleInstruction())
                        appendLine("[/OSMIUM_SYS]")
                        append(goal)
                    }
                } else {
                    buildString {
                        appendLine("[OSMIUM_SYS]")
                        if (round == 1) {
                            appendLine("Bạn là Agent ${pane.slotId} (${pane.rolesSummary()}) trong nhóm $count Agent.")
                            appendLine(pane.buildRoleInstruction())
                            appendLine("Mục tiêu gốc của người dùng: $goal")
                        }
                        appendLine("Kết quả vừa hoàn thành từ Agent $lastSlot:")
                        appendLine(compressForRelay(lastOutput, 2400))
                        appendLine("[/OSMIUM_SYS]")
                        if (idx == count - 1) {
                            append("Đọc kỹ phần của Agent $lastSlot, kiểm tra/bổ sung theo vai trò của bạn. Nếu toàn bộ đã hoàn chỉnh không cần sửa thêm, ghi [DONE] ở cuối.")
                        } else {
                            append("Đọc kỹ phần của Agent $lastSlot và tiếp tục nâng cấp / xử lý theo vai trò của bạn.")
                        }
                    }
                }

                val displayLabel = if (isFirstTurnEver) goal else "Relay từ Agent $lastSlot (Vòng $round)"
                val reply = runSingleTurn(idx, activeSessions[idx], prompt, displayUserText = displayLabel)
                if (reply.isBlank()) {
                    _state.update {
                        it.copy(
                            isOrchestrating = false,
                            statusLine = "Agent ${pane.slotId} không phản hồi ở vòng $round."
                        )
                    }
                    return
                }

                lastSlot = pane.slotId
                lastOutput = reply

                // Stop early if the final reviewer/validator in the chain approves with [DONE]
                if (idx == count - 1 && isConsensusDone(reply)) {
                    _state.update {
                        it.copy(
                            isOrchestrating = false,
                            statusLine = "Nhóm $count Agent đã chốt [DONE] ở vòng $round/$maxRounds."
                        )
                    }
                    return
                }
            }
        }

        _state.update {
            it.copy(
                isOrchestrating = false,
                statusLine = "Hoàn tất $maxRounds vòng Relay ($count Agent)."
            )
        }
    }

    private suspend fun runParallelSquad(goal: String) {
        val count = _state.value.squadSize
        // Only Agent A gets EDIT permission in parallel to avoid simultaneous file write corruption.
        val activeSessions = (0 until count).map { idx ->
            ensureSession(idx, allowEdit = idx == 0)
        }

        coroutineScope {
            (0 until count).map { idx ->
                async {
                    val pane = _state.value.panes[idx]
                    val prompt = buildString {
                        appendLine("[OSMIUM_SYS]")
                        appendLine("Bạn là Agent ${pane.slotId} (${pane.rolesSummary()}) chạy song song trong nhóm $count Agent.")
                        appendLine(pane.buildRoleInstruction())
                        appendLine("[/OSMIUM_SYS]")
                        append(goal)
                    }
                    runSingleTurn(idx, activeSessions[idx], prompt, displayUserText = goal)
                }
            }.awaitAll()
        }

        _state.update {
            it.copy(
                isOrchestrating = false,
                statusLine = "Cả $count Agent đã xong · Bấm 'Hợp nhất' để chốt bản tối ưu."
            )
        }
    }

    private suspend fun ensureSession(index: Int, allowEdit: Boolean): EngineSession {
        val pane = _state.value.panes[index]
        val persona = pane.buildRoleInstruction()
        val key = "${pane.agent.name}|${pane.modelId}|$allowEdit|${persona.hashCode()}"
        val existing = sessions[index]
        if (existing != null && sessionKeys[index] == key) return existing

        runCatching { existing?.release() }
        updatePane(index) { it.copy(statusText = "Đang kết nối ${pane.agent.name}...", error = null) }

        val folder = currentWorkspaceFolder()
        val sid = "squad-${pane.slotId.lowercase()}-${UUID.randomUUID().toString().take(8)}"
        val setup = EngineRunner.Setup(
            key = key,
            sessionId = sid,
            persona = persona,
            token = sid,
            access = if (allowEdit) Access.EDIT else Access.READ,
            folder = folder,
            model = pane.modelId,
            effort = "",
            title = "Squad ${pane.slotId}",
            personaKey = "${pane.roles.hashCode()}-${pane.customRoleNote.hashCode()}",
        )
        val created = try {
            runner.start(pane.agent, setup, allowGlobal = false)
        } catch (t: Throwable) {
            setPaneError(index, "Không khởi tạo được ${pane.agent.name}: ${t.message ?: "kiểm tra đăng nhập/bridge"}")
            throw t
        }
        sessions[index] = created
        sessionKeys[index] = key
        return created
    }

    private suspend fun runSingleTurn(
        index: Int,
        session: EngineSession,
        prompt: String,
        displayUserText: String,
    ): String {
        val prevMsgs = runCatching { session.messages() }.getOrDefault(emptyList())
        val prevAssistantCount = prevMsgs.count { it.role == MessageRole.ASSISTANT }
        val prevLastLen = prevMsgs.lastOrNull { it.role == MessageRole.ASSISTANT }?.content?.length ?: 0

        // Optimistic user bubble so UI responds instantly
        val optimisticMsg = ChatMessage(
            id = "local-u-${UUID.randomUUID()}",
            conversationId = session.currentNativeId,
            role = MessageRole.USER,
            content = displayUserText,
        )
        updatePane(index) {
            it.copy(
                messages = it.messages + optimisticMsg,
                isRunning = true,
                statusText = "Đang suy luận...",
                error = null,
            )
        }

        try {
            session.send(prompt)
        } catch (t: Throwable) {
            setPaneError(index, t.message ?: "Lỗi gửi prompt")
            throw t
        }

        val settleMs = if (session.agent == AgentKind.AGY) 1300L else 450L
        var sawBusy = false
        var idleSince = 0L
        var lastGrowthAt = System.currentTimeMillis()
        var lastLenSeen = prevLastLen
        val startedAt = System.currentTimeMillis()
        var lastAgySync = startedAt
        var latestMsgs = prevMsgs

        while (true) {
            delay(380)
            val now = System.currentTimeMillis()
            if (session.agent == AgentKind.AGY && !sawBusy && now - lastAgySync > 2000L) {
                lastAgySync = now
                runCatching { vm.agyBackend.syncAgyConversations(force = true) }
            }

            val snap = runCatching { session.snapshot() }.getOrNull()
            val fetched = runCatching { session.messages() }.getOrNull()
            if (!fetched.isNullOrEmpty()) {
                latestMsgs = fetched
            }

            val curAssistantCount = latestMsgs.count { it.role == MessageRole.ASSISTANT }
            val curLastAssistant = latestMsgs.lastOrNull { it.role == MessageRole.ASSISTANT }
            val curLastLen = curLastAssistant?.content?.length ?: 0
            val gotNewReply = curAssistantCount > prevAssistantCount ||
                (curAssistantCount == prevAssistantCount && curLastLen > prevLastLen)

            if (curLastLen != lastLenSeen) {
                lastLenSeen = curLastLen
                lastGrowthAt = now
            }

            if (latestMsgs.isNotEmpty()) {
                updatePane(index) {
                    it.copy(
                        messages = sanitizeMessagesForUi(latestMsgs),
                        isRunning = true,
                        statusText = if (snap?.running == true || gotNewReply) "Đang viết..." else "Đang chờ model...",
                        error = snap?.error
                    )
                }
            }

            if (snap?.error != null) {
                updatePane(index) { it.copy(isRunning = false, statusText = "Lỗi", error = snap.error) }
                return lastAssistantText(latestMsgs)
            }

            val isBusy = snap?.running == true
            if (isBusy) {
                sawBusy = true
                idleSince = 0L
            } else if (sawBusy || (gotNewReply && now - lastGrowthAt >= settleMs)) {
                if (idleSince == 0L) idleSince = now
                if (now - idleSince >= settleMs) {
                    val finalMsgs = runCatching { session.messages() }.getOrDefault(latestMsgs)
                    updatePane(index) {
                        it.copy(
                            messages = sanitizeMessagesForUi(finalMsgs),
                            isRunning = false,
                            statusText = "Xong",
                        )
                    }
                    return lastAssistantText(finalMsgs)
                }
            }

            if (now - startedAt > 240_000L) {
                runCatching { session.stop() }
                updatePane(index) {
                    it.copy(isRunning = false, statusText = "Timeout", error = "Quá thời gian chờ (4 phút)")
                }
                return lastAssistantText(latestMsgs)
            }
        }
    }

    fun stopAll() {
        activeJob?.cancel()
        activeJob = null
        scope.launch {
            sessions.forEach { s -> runCatching { s?.stop() } }
        }
        _state.update { st ->
            st.copy(
                isOrchestrating = false,
                panes = st.panes.map { it.copy(isRunning = false, statusText = if (it.isRunning) "Đã dừng" else it.statusText) }
            )
        }
    }

    fun resetSessions() {
        stopAll()
        scope.launch {
            for (i in sessions.indices) {
                runCatching { sessions[i]?.release() }
                sessions[i] = null
                sessionKeys[i] = ""
            }
        }
        _state.update { st ->
            st.copy(
                currentRound = 0,
                sharedGoal = "",
                statusLine = "",
                panes = st.panes.map {
                    it.copy(messages = emptyList(), isRunning = false, statusText = "Sẵn sàng", error = null)
                }
            )
        }
    }

    fun dispose() {
        stopAll()
        for (i in sessions.indices) {
            runCatching { sessions[i]?.release() }
            sessions[i] = null
        }
    }

    private fun currentWorkspaceFolder(): String {
        val uri = vm.currentConversation.value?.workspaceUri?.trim().orEmpty()
        return if (uri.isNotBlank()) uri.removePrefix("file://")
        else LocalEnvironmentManager.getHomeDir(app).absolutePath
    }

    private fun updatePane(index: Int, block: (DualPaneState) -> DualPaneState) {
        _state.update { st ->
            val updated = st.panes.toMutableList()
            if (index in updated.indices) {
                updated[index] = block(updated[index])
            }
            st.copy(panes = updated)
        }
    }

    private fun setPaneError(index: Int, msg: String) {
        updatePane(index) { it.copy(isRunning = false, statusText = "Lỗi", error = msg) }
    }

    private fun lastAssistantText(msgs: List<ChatMessage>): String =
        msgs.lastOrNull { it.role == MessageRole.ASSISTANT && it.content.isNotBlank() }?.content.orEmpty()

    private fun isConsensusDone(text: String): Boolean {
        val upper = text.uppercase()
        return upper.contains("[DONE]") || upper.contains("[CHỐT]") || upper.contains("[APPROVED]")
    }

    /** Strips internal [OSMIUM_SYS]...[/OSMIUM_SYS] wrappers from user bubbles so chat looks clean. */
    private fun sanitizeMessagesForUi(msgs: List<ChatMessage>): List<ChatMessage> {
        val sysRegex = Regex("\\[OSMIUM_SYS][\\s\\S]*?\\[/OSMIUM_SYS]\\s*")
        return msgs.map { m ->
            if (m.role == MessageRole.USER && m.content.contains("[OSMIUM_SYS]")) {
                val cleaned = m.content.replace(sysRegex, "").trim()
                m.copy(content = cleaned.ifBlank { "Relay context" })
            } else m
        }
    }

    private fun compressForRelay(text: String, maxChars: Int = 2400): String {
        val clean = text.trim()
        if (clean.length <= maxChars) return clean
        val head = clean.take((maxChars * 0.65).toInt())
        val tail = clean.takeLast((maxChars * 0.30).toInt())
        return "$head\n\n... [rút gọn ${clean.length - head.length - tail.length} ký tự] ...\n\n$tail"
    }
}
