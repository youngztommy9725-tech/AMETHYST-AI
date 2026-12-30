package ai.antigem.ui.components

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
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

private val SquadAccents = listOf(
    Color(0xFF67E8F9), // A - Cyan
    Color(0xFF818CF8), // B - Indigo
    Color(0xFF34D399), // C - Emerald
    Color(0xFFFBBF24), // D - Amber
)

private val BgDeep = Color(0xFF06080C)
private val BgBar = Color(0xFF0B0F16)
private val BgSurface = Color(0xFF101622)
private val Hairline = Color(0xFFFFFFFF).copy(alpha = 0.08f)
private val InkPrimary = Color(0xFFF8FAFC)
private val InkMuted = Color(0xFF94A3B8)

@OptIn(ExperimentalMaterial3Api::class)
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

    // Two visible split slots (for 2 agents: 0 & 1; for 3-4 agents: user can tap any two in the squad bar)
    var topIdx by remember { mutableStateOf(0) }
    var bottomIdx by remember { mutableStateOf(1) }
    var focusedIdx by remember { mutableStateOf<Int?>(null) } // null = split 2 halves

    // Target index: -1 = Squad Auto, 0..3 = direct message to specific agent
    var targetIdx by remember { mutableStateOf(-1) }
    var inputText by remember { mutableStateOf("") }
    var editingPaneIdx by remember { mutableStateOf<Int?>(null) }

    // Keep indices valid when squadSize changes
    LaunchedEffect(state.squadSize) {
        if (topIdx >= state.squadSize) topIdx = 0
        if (bottomIdx >= state.squadSize || bottomIdx == topIdx) {
            bottomIdx = if (topIdx == 0) 1 else 0
        }
        if (focusedIdx != null && focusedIdx!! >= state.squadSize) focusedIdx = null
        if (targetIdx >= state.squadSize) targetIdx = -1
    }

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgDeep)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1) Ultra-slim 44dp Top Bar (zero wasted height)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(BgBar)
                        .padding(horizontal = 10.dp),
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
                        // Squad size selector: 2 / 3 / 4
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(0.6.dp, Hairline, RoundedCornerShape(8.dp))
                                .padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(2, 3, 4).forEach { sz ->
                                val active = state.squadSize == sz
                                Text(
                                    text = "${sz}A",
                                    color = if (active) BgDeep else InkMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) SquadAccents[0] else Color.Transparent)
                                        .clickable(enabled = !state.isOrchestrating) {
                                            tick(); orchestrator.setSquadSize(sz)
                                        }
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Mode toggle: Relay / Song song
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(0.6.dp, Hairline, RoundedCornerShape(8.dp))
                                .padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DualMode.entries.forEach { m ->
                                val active = state.mode == m
                                Text(
                                    text = m.shortLabel,
                                    color = if (active) InkPrimary else InkMuted,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                        .clickable(enabled = !state.isOrchestrating) {
                                            tick(); orchestrator.setMode(m)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Rounds pill (Relay only)
                        if (state.mode == DualMode.PING_PONG) {
                            Text(
                                text = if (state.isOrchestrating) "V${state.currentRound}/${state.maxRounds}" else "${state.maxRounds} vòng",
                                color = SquadAccents[1],
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SquadAccents[1].copy(alpha = 0.12f))
                                    .clickable(enabled = !state.isOrchestrating) {
                                        tick(); orchestrator.cycleMaxRounds()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { tick(); orchestrator.resetSessions() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, "Làm mới", tint = InkMuted, modifier = Modifier.size(17.dp))
                        }
                        IconButton(
                            onClick = {
                                tick()
                                if (state.isOrchestrating) orchestrator.stopAll()
                                onDismiss()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Outlined.Close, "Đóng", tint = InkPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = Hairline)

                // 2) For 3-4 Agents: slim 32dp live Squad Strip to pick which 2 panes are visible
                if (state.squadSize > 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(Color(0xFF080B11))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.activePanes.forEach { p ->
                            val acc = SquadAccents[p.index]
                            val shown = if (focusedIdx != null) focusedIdx == p.index else (p.index == topIdx || p.index == bottomIdx)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (shown) acc.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f))
                                    .border(
                                        0.7.dp,
                                        if (shown) acc.copy(alpha = 0.55f) else Hairline,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        tick()
                                        if (focusedIdx != null) {
                                            focusedIdx = p.index
                                        } else if (p.index != topIdx && p.index != bottomIdx) {
                                            bottomIdx = p.index
                                        }
                                    }
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (p.isRunning) acc else acc.copy(alpha = 0.45f))
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${p.slotId} · ${p.rolesSummary()}",
                                    color = if (shown) InkPrimary else InkMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (shown) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = Hairline)
                }

                // 3) Main Split Chat Area (~85% of screen height — native chat feel)
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val activeFocus = focusedIdx
                    if (activeFocus != null && activeFocus < state.squadSize) {
                        val pane = state.panes[activeFocus]
                        SplitChatHalf(
                            pane = pane,
                            accent = SquadAccents[pane.index],
                            modelDisplayName = resolveModelDisplayName(orchestrator.modelsFor(pane.agent), pane.modelId),
                            isFocused = true,
                            onOpenConfig = { if (!state.isOrchestrating) editingPaneIdx = pane.index },
                            onToggleFocus = { tick(); focusedIdx = null },
                            onCopy = { copyToClipboard(context, it) },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    } else {
                        val paneTop = state.panes[topIdx]
                        val paneBottom = state.panes[bottomIdx]

                        SplitChatHalf(
                            pane = paneTop,
                            accent = SquadAccents[paneTop.index],
                            modelDisplayName = resolveModelDisplayName(orchestrator.modelsFor(paneTop.agent), paneTop.modelId),
                            isFocused = false,
                            onOpenConfig = { if (!state.isOrchestrating) editingPaneIdx = paneTop.index },
                            onToggleFocus = { tick(); focusedIdx = paneTop.index },
                            onCopy = { copyToClipboard(context, it) },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )

                        // Glowing hairline split divider
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    if (state.isOrchestrating) SquadAccents[0].copy(alpha = 0.45f)
                                    else Color.White.copy(alpha = 0.12f)
                                )
                        )

                        SplitChatHalf(
                            pane = paneBottom,
                            accent = SquadAccents[paneBottom.index],
                            modelDisplayName = resolveModelDisplayName(orchestrator.modelsFor(paneBottom.agent), paneBottom.modelId),
                            isFocused = false,
                            onOpenConfig = { if (!state.isOrchestrating) editingPaneIdx = paneBottom.index },
                            onToggleFocus = { tick(); focusedIdx = paneBottom.index },
                            onCopy = { copyToClipboard(context, it) },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                }

                // Optional floating 1-line status / Cross-Check bar
                if (state.statusLine.isNotBlank() || state.canCrossCheck) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A0F18))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.statusLine.ifBlank { "Sẵn sàng đối chiếu kết quả." },
                            color = InkMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.canCrossCheck) {
                            Spacer(Modifier.width(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SquadAccents[0].copy(alpha = 0.16f))
                                    .border(0.7.dp, SquadAccents[0].copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                    .clickable { tick(); orchestrator.crossCheckAndMerge() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.CompareArrows, null, tint = SquadAccents[0], modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hợp nhất", color = SquadAccents[0], fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = Hairline)

                // 4) Clean Native Bottom Composer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BgBar)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TargetPill(
                            label = "Nhóm ${state.squadSize}A",
                            selected = targetIdx == -1,
                            accent = SquadAccents[0],
                            onClick = { tick(); targetIdx = -1 }
                        )
                        state.activePanes.forEach { p ->
                            TargetPill(
                                label = "Chỉ ${p.slotId}",
                                selected = targetIdx == p.index,
                                accent = SquadAccents[p.index],
                                onClick = { tick(); targetIdx = p.index }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(BgSurface)
                            .border(0.7.dp, Hairline, RoundedCornerShape(16.dp))
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = if (targetIdx == -1) "Giao việc cho ${state.squadSize} Agent..." else "Nhắn riêng Agent ${state.panes[targetIdx].slotId}...",
                                    color = InkMuted,
                                    fontSize = 13.5.sp
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                textStyle = TextStyle(color = InkPrimary, fontSize = 13.5.sp, lineHeight = 19.sp),
                                maxLines = 4,
                                cursorBrush = SolidColor(SquadAccents[0]),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        val isBusy = state.isOrchestrating
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isBusy) Color(0xFFEF4444) else SquadAccents[0])
                                .clickable {
                                    tick()
                                    if (isBusy) {
                                        orchestrator.stopAll()
                                    } else {
                                        val msg = inputText.trim()
                                        if (msg.isNotEmpty()) {
                                            inputText = ""
                                            if (targetIdx == -1) orchestrator.startTask(msg)
                                            else orchestrator.sendDirectToPane(targetIdx, msg)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBusy) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.Send,
                                contentDescription = if (isBusy) "Dừng" else "Gửi",
                                tint = if (isBusy) Color.White else BgDeep,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Sleek ModalBottomSheet for Agent + Model (no MODEL_PLACEHOLDER) + Multi-Role Picker
            val editIdx = editingPaneIdx
            if (editIdx != null && editIdx < state.panes.size) {
                AgentConfigBottomSheet(
                    pane = state.panes[editIdx],
                    accent = SquadAccents[editIdx],
                    availableAgents = orchestrator.availableAgents(),
                    modelsProvider = { orchestrator.modelsFor(it) },
                    onDismiss = { editingPaneIdx = null },
                    onSave = { ag, modelId, roles, note ->
                        orchestrator.updatePaneConfig(editIdx, ag, modelId, roles, note)
                        editingPaneIdx = null
                    }
                )
            }
        }
    }
}

@Composable
private fun SplitChatHalf(
    pane: DualPaneState,
    accent: Color,
    modelDisplayName: String,
    isFocused: Boolean,
    onOpenConfig: () -> Unit,
    onToggleFocus: () -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(pane.messages.size, pane.messages.lastOrNull()?.content?.length) {
        if (pane.messages.isNotEmpty()) {
            listState.animateScrollToItem(pane.messages.lastIndex)
        }
    }

    Column(modifier = modifier.background(BgDeep)) {
        // Slim 34dp native pane header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Color(0xFF0A0E16))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenConfig() }
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(pane.slotId, color = BgDeep, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    text = modelDisplayName,
                    color = InkPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = InkMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = pane.rolesSummary(),
                    color = accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pane.isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 1.8.dp,
                        color = accent
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Icon(
                    imageVector = if (isFocused) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                    contentDescription = null,
                    tint = InkMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onToggleFocus() }
                )
            }
        }

        if (!pane.error.isNullOrBlank()) {
            Text(
                text = pane.error,
                color = Color(0xFFFCA5A5),
                fontSize = 11.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFEF4444).copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        // Chat Feed
        if (pane.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onOpenConfig() }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${pane.agent.name} · $modelDisplayName",
                        color = InkPrimary.copy(alpha = 0.72f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Vai trò: ${pane.rolesSummary()} · Chạm để đổi Model / Role",
                        color = InkMuted.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pane.messages, key = { it.id }) { msg ->
                    NativeChatBubble(msg = msg, accent = accent, onCopy = onCopy)
                }
            }
        }
    }
}

@Composable
private fun NativeChatBubble(
    msg: ChatMessage,
    accent: Color,
    onCopy: (String) -> Unit,
) {
    val isUser = msg.role == MessageRole.USER
    if (isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.6.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp))
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text(
                    text = msg.content,
                    color = InkPrimary,
                    fontSize = 12.5.sp,
                    lineHeight = 17.5.sp
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (msg.toolCalls.isNotEmpty()) "Đã chạy ${msg.toolCalls.size} tools" else "Phản hồi",
                        color = InkMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (msg.content.isNotBlank()) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy",
                        tint = InkMuted,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onCopy(msg.content) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            FormattedMessageBody(
                text = msg.content.ifBlank { if (msg.toolCalls.isNotEmpty()) "Đang thực thi công cụ..." else "..." },
                onCopyCode = onCopy
            )
        }
    }
}

/** Splits fenced ```code``` blocks cleanly so code is readable in dark monospace boxes with 1-tap copy. */
@Composable
private fun FormattedMessageBody(
    text: String,
    onCopyCode: (String) -> Unit,
) {
    val segments = remember(text) { splitCodeBlocks(text) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        segments.forEach { (isCode, lang, body) ->
            if (!isCode) {
                if (body.isNotBlank()) {
                    Text(
                        text = body.trim(),
                        color = InkPrimary.copy(alpha = 0.92f),
                        fontSize = 12.8.sp,
                        lineHeight = 18.5.sp
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0F18))
                        .border(0.6.dp, Hairline, RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lang.ifBlank { "code" },
                            color = InkMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Copy",
                            color = SquadAccents[0],
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable { onCopyCode(body) }
                        )
                    }
                    Text(
                        text = body.trimEnd(),
                        color = Color(0xFFE2E8F0),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(10.dp)
                    )
                }
            }
        }
    }
}

private fun splitCodeBlocks(input: String): List<Triple<Boolean, String, String>> {
    val result = mutableListOf<Triple<Boolean, String, String>>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
    var last = 0
    for (m in regex.findAll(input)) {
        if (m.range.first > last) {
            result.add(Triple(false, "", input.substring(last, m.range.first)))
        }
        result.add(Triple(true, m.groupValues[1], m.groupValues[2]))
        last = m.range.last + 1
    }
    if (last < input.length) {
        result.add(Triple(false, "", input.substring(last)))
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentConfigBottomSheet(
    pane: DualPaneState,
    accent: Color,
    availableAgents: List<AgentKind>,
    modelsProvider: (AgentKind) -> List<AiModel>,
    onDismiss: () -> Unit,
    onSave: (AgentKind, String, Set<DualRolePreset>, String) -> Unit,
) {
    var selectedAgent by remember(pane) { mutableStateOf(pane.agent) }
    val models = remember(selectedAgent) { modelsProvider(selectedAgent) }
    var selectedModelId by remember(pane, selectedAgent) {
        mutableStateOf(
            if (selectedAgent == pane.agent) pane.modelId
            else models.firstOrNull()?.id.orEmpty()
        )
    }
    var selectedRoles by remember(pane) { mutableStateOf(pane.roles) }
    var customNote by remember(pane) { mutableStateOf(pane.customRoleNote) }
    var query by remember { mutableStateOf("") }

    val filteredModels = remember(models, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) models
        else models.filter {
            it.displayName.lowercase().contains(q) || it.family.name.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0C111B),
        contentColor = InkPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle(color = InkMuted.copy(alpha = 0.4f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp)
        ) {
            // Sheet Header + Save Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(pane.slotId, color = BgDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Cấu hình Agent ${pane.slotId}",
                        color = InkPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Áp dụng",
                    color = BgDeep,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent)
                        .clickable { onSave(selectedAgent, selectedModelId, selectedRoles, customNote) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1) Provider / Agent Picker
                Column {
                    Text("Provider / CLI", color = InkMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        availableAgents.forEach { ag ->
                            val active = selectedAgent == ag
                            Text(
                                text = ag.name,
                                color = if (active) BgDeep else InkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) accent else BgSurface)
                                    .border(0.7.dp, if (active) accent else Hairline, RoundedCornerShape(10.dp))
                                    .clickable { selectedAgent = ag }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // 2) Multi-Role Picker (pick multiple roles for 1 agent!)
                Column {
                    Text(
                        text = "Vai trò (chọn nhiều · đã chọn ${selectedRoles.size})",
                        color = InkMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    val roleRows = remember { DualRolePreset.entries.chunked(2) }
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        roleRows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                pair.forEach { role ->
                                    val checked = role in selectedRoles
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (checked) accent.copy(alpha = 0.16f) else BgSurface)
                                            .border(
                                                0.8.dp,
                                                if (checked) accent.copy(alpha = 0.65f) else Hairline,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                selectedRoles = if (checked) selectedRoles - role else selectedRoles + role
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = role.label,
                                            color = if (checked) accent else InkPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (checked) {
                                            Icon(Icons.Outlined.Check, null, tint = accent, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customNote,
                        onValueChange = { customNote = it },
                        placeholder = { Text("Ghi chú vai trò thêm (tùy chọn)...", color = InkMuted, fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = InkPrimary,
                            unfocusedTextColor = InkPrimary,
                            focusedBorderColor = accent.copy(alpha = 0.6f),
                            unfocusedBorderColor = Hairline,
                            focusedContainerColor = BgSurface,
                            unfocusedContainerColor = BgSurface,
                        )
                    )
                }

                // 3) Searchable Clean Model List (hides MODEL_PLACEHOLDER_* raw IDs)
                Column {
                    Text(
                        text = "Chọn Model (${filteredModels.size})",
                        color = InkMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgSurface)
                            .border(0.7.dp, Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = InkMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text("Tìm model (Gemini, Claude, Codex...)...", color = InkMuted, fontSize = 12.5.sp)
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = InkPrimary, fontSize = 12.5.sp),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        filteredModels.forEach { m ->
                            val isSel = m.id == selectedModelId
                            val cleanSubtitle = cleanModelSubtitle(m)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) accent.copy(alpha = 0.14f) else BgSurface)
                                    .border(
                                        0.7.dp,
                                        if (isSel) accent.copy(alpha = 0.6f) else Hairline,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedModelId = m.id }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = m.displayName,
                                        color = if (isSel) accent else InkPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (cleanSubtitle.isNotBlank()) {
                                        Text(
                                            text = cleanSubtitle,
                                            color = InkMuted,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isSel) {
                                    Icon(Icons.Outlined.Check, null, tint = accent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (selected) BgDeep else InkMuted,
        fontSize = 11.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent else Color.White.copy(alpha = 0.05f))
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 3.dp)
    )
}

private fun resolveModelDisplayName(models: List<AiModel>, modelId: String): String {
    val found = models.firstOrNull { it.id == modelId }?.displayName
    if (!found.isNullOrBlank()) return found
    if (modelId.isBlank() || modelId.startsWith("MODEL_PLACEHOLDER", ignoreCase = true)) return "Mặc định"
    return modelId
}

private fun cleanModelSubtitle(model: AiModel): String {
    val parts = mutableListOf<String>()
    val tier = model.tier
    if (!tier.isNullOrBlank()) parts.add(tier)
    if (model.supportsThinking) parts.add("Thinking")
    if (model.contextLimit > 0) parts.add("${model.contextLimit / 1000}k ctx")
    val idClean = model.id
    if (parts.isEmpty() && idClean != model.displayName && !idClean.startsWith("MODEL_PLACEHOLDER", ignoreCase = true)) {
        parts.add(idClean)
    }
    return parts.joinToString(" · ")
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("OSMIUM Squad", text))
    MainActivity.showToast("Đã sao chép")
}
