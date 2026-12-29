package ai.antigem.ui.components

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ai.antigem.MainActivity
import ai.antigem.data.agent.DualAgentOrchestrator
import ai.antigem.data.agent.DualMode
import ai.antigem.data.agent.DualPaneState
import ai.antigem.data.agent.DualRolePreset
import ai.antigem.domain.model.AgentKind
import ai.antigem.domain.model.AiModel
import ai.antigem.domain.model.ChatMessage
import ai.antigem.domain.model.MessageRole
import ai.antigem.ui.chat.ChatViewModel

private enum class DualLayoutView(val label: String) {
    SPLIT("Chia đôi"),
    ONLY_A("Chỉ A"),
    ONLY_B("Chỉ B"),
}

private enum class DualSendTarget(val label: String) {
    BOTH("Cả 2 (Auto)"),
    ONLY_A("Chỉ A"),
    ONLY_B("Chỉ B"),
}

@Composable
fun DualAgentStudioDialog(
    viewModel: ChatViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val tick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }

    val orchestrator = remember(viewModel) {
        DualAgentOrchestrator(context.applicationContext as Application, viewModel)
    }
    DisposableEffect(orchestrator) {
        onDispose { orchestrator.dispose() }
    }

    val state by orchestrator.state.collectAsState()
    var layoutView by remember { mutableStateOf(DualLayoutView.SPLIT) }
    var sendTarget by remember { mutableStateOf(DualSendTarget.BOTH) }
    var inputText by remember { mutableStateOf("") }

    val bg = Color(0xFF06080C)
    val surface = Color(0xFF0E131B)
    val border = Color(0xFFFFFFFF).copy(alpha = 0.09f)
    val cyan = Color(0xFF67E8F9)
    val indigo = Color(0xFF818CF8)
    val textPrimary = Color(0xFFF8FAFC)
    val textMuted = Color(0xFF94A3B8)

    Dialog(
        onDismissRequest = {
            if (state.isOrchestrating) orchestrator.stopAll()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = bg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cyan.copy(alpha = 0.14f))
                                .border(0.75.dp, cyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SyncAlt,
                                contentDescription = null,
                                tint = cyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text(
                                text = "Dual-Agent Studio",
                                color = textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (state.mode == DualMode.PING_PONG) {
                                    "Ping-Pong · Vòng ${state.currentRound}/${state.maxRounds}"
                                } else {
                                    "Song song · 2 Model độc lập"
                                },
                                color = textMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { tick(); orchestrator.resetSessions() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Làm mới",
                                tint = textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                tick()
                                if (state.isOrchestrating) orchestrator.stopAll()
                                onDismiss()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Đóng",
                                tint = textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Controls Strip: Mode + Rounds + Split/Focus View
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .background(Color(0xFF0A0E15))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DualMode.entries.forEach { m ->
                        val active = state.mode == m
                        DualChip(
                            label = m.shortLabel,
                            selected = active,
                            accent = cyan,
                            onClick = { tick(); orchestrator.setMode(m) }
                        )
                    }

                    if (state.mode == DualMode.PING_PONG) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(border)
                        )
                        listOf(2, 4, 6).forEach { r ->
                            DualChip(
                                label = "${r}v",
                                selected = state.maxRounds == r,
                                accent = indigo,
                                onClick = { tick(); orchestrator.setMaxRounds(r) }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(border)
                    )

                    DualLayoutView.entries.forEach { lv ->
                        DualChip(
                            label = lv.label,
                            selected = layoutView == lv,
                            accent = Color(0xFF38BDF8),
                            onClick = { tick(); layoutView = lv }
                        )
                    }
                }

                // Live Orchestrator Status Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0D1420))
                        .border(0.5.dp, border)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (state.isOrchestrating) cyan else Color(0xFF22C55E))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.statusBanner,
                            color = textPrimary.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.isOrchestrating) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Dừng",
                            color = Color(0xFFFCA5A5),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.16f))
                                .clickable { tick(); orchestrator.stopAll() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // 2 Chat Panes Area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val agents = orchestrator.availableAgents()
                    if (layoutView == DualLayoutView.SPLIT || layoutView == DualLayoutView.ONLY_A) {
                        DualAgentPaneCard(
                            pane = state.paneA,
                            accent = cyan,
                            availableAgents = agents,
                            availableModels = orchestrator.modelsFor(state.paneA.agent),
                            enabledControls = !state.isOrchestrating,
                            onSelectAgent = { orchestrator.setPaneAgent(true, it) },
                            onSelectModel = { orchestrator.setPaneModel(true, it) },
                            onSelectRole = { orchestrator.setPaneRole(true, it) },
                            onCopyText = { copyToClipboard(context, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                    if (layoutView == DualLayoutView.SPLIT || layoutView == DualLayoutView.ONLY_B) {
                        DualAgentPaneCard(
                            pane = state.paneB,
                            accent = indigo,
                            availableAgents = agents,
                            availableModels = orchestrator.modelsFor(state.paneB.agent),
                            enabledControls = !state.isOrchestrating,
                            onSelectAgent = { orchestrator.setPaneAgent(false, it) },
                            onSelectModel = { orchestrator.setPaneModel(false, it) },
                            onSelectRole = { orchestrator.setPaneRole(false, it) },
                            onCopyText = { copyToClipboard(context, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }

                // Cross-Check & Merge Action Pill (available whenever both panes have replied)
                if (state.canCrossCheck) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(cyan.copy(alpha = 0.14f))
                                .border(0.85.dp, cyan.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                .clickable { tick(); orchestrator.crossCheckAndMerge() }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CompareArrows,
                                contentDescription = null,
                                tint = cyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Đối chiếu & Hợp nhất bản tối ưu",
                                color = cyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Bottom Composer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(surface)
                        .border(0.5.dp, border)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gửi tới:", color = textMuted, fontSize = 11.sp)
                        DualSendTarget.entries.forEach { t ->
                            DualChip(
                                label = t.label,
                                selected = sendTarget == t,
                                accent = if (t == DualSendTarget.ONLY_B) indigo else cyan,
                                onClick = { tick(); sendTarget = t }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = when (sendTarget) {
                                        DualSendTarget.BOTH -> "Giao việc chung cho 2 Agent..."
                                        DualSendTarget.ONLY_A -> "Nhắn riêng cho Agent A..."
                                        DualSendTarget.ONLY_B -> "Nhắn riêng cho Agent B..."
                                    },
                                    color = textMuted,
                                    fontSize = 13.sp
                                )
                            },
                            maxLines = 4,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedBorderColor = cyan.copy(alpha = 0.6f),
                                unfocusedBorderColor = border,
                                focusedContainerColor = Color(0xFF070A10),
                                unfocusedContainerColor = Color(0xFF070A10),
                            )
                        )

                        val isBusy = state.isOrchestrating
                        IconButton(
                            onClick = {
                                tick()
                                if (isBusy) {
                                    orchestrator.stopAll()
                                } else {
                                    val msg = inputText.trim()
                                    if (msg.isNotEmpty()) {
                                        inputText = ""
                                        when (sendTarget) {
                                            DualSendTarget.BOTH -> orchestrator.startTask(msg)
                                            DualSendTarget.ONLY_A -> orchestrator.sendDirectToPane(true, msg)
                                            DualSendTarget.ONLY_B -> orchestrator.sendDirectToPane(false, msg)
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isBusy) Color(0xFFEF4444) else cyan)
                        ) {
                            Icon(
                                imageVector = if (isBusy) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.Send,
                                contentDescription = if (isBusy) "Dừng" else "Gửi",
                                tint = if (isBusy) Color.White else Color(0xFF06080C),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DualAgentPaneCard(
    pane: DualPaneState,
    accent: Color,
    availableAgents: List<AgentKind>,
    availableModels: List<AiModel>,
    enabledControls: Boolean,
    onSelectAgent: (AgentKind) -> Unit,
    onSelectModel: (String) -> Unit,
    onSelectRole: (DualRolePreset) -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAgentMenu by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showRoleMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(pane.messages.size, pane.messages.lastOrNull()?.content?.length) {
        if (pane.messages.isNotEmpty()) {
            listState.animateScrollToItem(pane.messages.lastIndex)
        }
    }

    val modelLabel = remember(pane.modelId, availableModels) {
        availableModels.firstOrNull { it.id == pane.modelId }?.displayName
            ?: pane.modelId.ifBlank { "Mặc định" }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B1018))
            .border(
                width = if (pane.isRunning) 1.2.dp else 0.75.dp,
                color = if (pane.isRunning) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        // Pane Header: Slot + Agent Picker + Model Picker + Role Picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF101723))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Slot badge
                Text(
                    text = pane.slotId,
                    color = Color(0xFF06080C),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )

                // Agent dropdown
                Box {
                    DualSelectorPill(
                        label = pane.agent.name,
                        accent = accent,
                        enabled = enabledControls,
                        onClick = { showAgentMenu = true }
                    )
                    DropdownMenu(expanded = showAgentMenu, onDismissRequest = { showAgentMenu = false }) {
                        availableAgents.forEach { ag ->
                            DropdownMenuItem(
                                text = { Text(ag.name, fontSize = 13.sp) },
                                onClick = {
                                    showAgentMenu = false
                                    onSelectAgent(ag)
                                }
                            )
                        }
                    }
                }

                // Model dropdown
                Box {
                    DualSelectorPill(
                        label = modelLabel.take(22),
                        accent = Color(0xFFE2E8F0),
                        enabled = enabledControls && availableModels.isNotEmpty(),
                        onClick = { showModelMenu = true }
                    )
                    DropdownMenu(expanded = showModelMenu, onDismissRequest = { showModelMenu = false }) {
                        availableModels.forEach { m ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(m.displayName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        if (m.id != m.displayName) {
                                            Text(m.id, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                },
                                onClick = {
                                    showModelMenu = false
                                    onSelectModel(m.id)
                                }
                            )
                        }
                    }
                }

                // Role dropdown
                Box {
                    DualSelectorPill(
                        label = pane.rolePreset.label,
                        accent = Color(0xFF94A3B8),
                        enabled = enabledControls,
                        onClick = { showRoleMenu = true }
                    )
                    DropdownMenu(expanded = showRoleMenu, onDismissRequest = { showRoleMenu = false }) {
                        DualRolePreset.entries.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.label, fontSize = 13.sp) },
                                onClick = {
                                    showRoleMenu = false
                                    onSelectRole(r)
                                }
                            )
                        }
                    }
                }
            }

            if (pane.isRunning) {
                Spacer(Modifier.width(6.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = accent
                )
            }
        }

        // Error line if any
        if (!pane.error.isNullOrBlank()) {
            Text(
                text = pane.error,
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Messages list
        if (pane.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${pane.title} (${pane.rolePreset.label}) · ${pane.statusText}",
                    color = Color(0xFF64748B),
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(pane.messages, key = { it.id }) { msg ->
                    DualMessageBubble(msg = msg, accent = accent, onCopy = { onCopyText(msg.content) })
                }
            }
        }
    }
}

@Composable
private fun DualMessageBubble(
    msg: ChatMessage,
    accent: Color,
    onCopy: () -> Unit,
) {
    val isUser = msg.role == MessageRole.USER
    val bgColor = if (isUser) accent.copy(alpha = 0.12f) else Color(0xFF131B28)
    val borderColor = if (isUser) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.06f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(0.6.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isUser) "Prompt / Relay" else "Phản hồi",
                color = if (isUser) accent else Color(0xFF94A3B8),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (msg.toolCalls.isNotEmpty()) {
                    Text(
                        text = "${msg.toolCalls.size} tools",
                        color = Color(0xFF67E8F9),
                        fontSize = 10.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                if (!isUser && msg.content.isNotBlank()) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onCopy() }
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = msg.content.ifBlank { if (msg.toolCalls.isNotEmpty()) "[Đang thực thi công cụ...]" else "..." },
            color = Color(0xFFE2E8F0),
            fontSize = 12.5.sp,
            lineHeight = 17.5.sp
        )
    }
}

@Composable
private fun DualChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) Color(0xFF06080C) else Color(0xFFCBD5E1),
        fontSize = 11.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent else Color.White.copy(alpha = 0.06f))
            .border(
                width = 0.6.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

@Composable
private fun DualSelectorPill(
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.6.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = accent.copy(alpha = 0.7f),
            modifier = Modifier.size(13.dp)
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("OSMIUM Dual Agent", text))
    MainActivity.showToast("Đã sao chép phản hồi")
}
