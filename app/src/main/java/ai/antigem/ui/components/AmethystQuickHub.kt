package ai.antigem.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.data.context.AmethystAssistant
import ai.antigem.data.local.LocalTerminalManager
import android.content.Context

data class PromptTemplate(val category: String, val title: String, val desc: String, val prompt: String)

object AmethystPromptTemplates {
    val categories = listOf("Tất cả", "Trợ lý", "Dev / Code", "Học tập", "Content / Sale")

    val all = listOf(
        PromptTemplate("Trợ lý", "Dịch nhanh Clipboard", "Tự lấy nội dung vừa copy ({{clipboard}}) dịch mượt", "Dịch tự nhiên sang tiếng Việt nội dung vừa copy sau:\n\n{{clipboard}}"),
        PromptTemplate("Dev / Code", "Fix lỗi từ Clipboard", "Tự dán log lỗi ({{clipboard}}) & tìm nguyên nhân gốc", "Tìm nguyên nhân gốc và sửa dứt điểm lỗi/code vừa copy sau:\n\n{{clipboard}}"),
        PromptTemplate("Trợ lý", "Lập kế hoạch ngày tối ưu", "Chia khung giờ & ưu tiên 3 việc quan trọng nhất", "Lập cho mình lịch trình tối ưu cho hôm nay theo khung giờ, ưu tiên 3 việc quan trọng nhất dựa trên danh sách sau:\n\n"),
        PromptTemplate("Trợ lý", "Tóm tắt văn bản siêu gọn", "Rút ra 5 gạch đầu dòng trọng tâm + hành động", "Tóm tắt nội dung sau thành tối đa 5 gạch đầu dòng sắc nét và nêu rõ việc cần làm tiếp theo:\n\n"),
        PromptTemplate("Trợ lý", "Soạn tin nhắn / Email chuyên nghiệp", "Lịch sự, đúng trọng tâm, không dài dòng", "Viết giúp mình một tin nhắn/email lịch sự, tự nhiên và đi thẳng vào vấn đề với nội dung:\n\n"),
        PromptTemplate("Trợ lý", "Phân tích ra quyết định", "So sánh ưu nhược điểm & chốt phương án tốt nhất", "Phân tích ưu nhược điểm, rủi ro và đề xuất lựa chọn tối ưu nhất giữa các phương án sau:\n\n"),

        PromptTemplate("Dev / Code", "Viết code / Script hoàn chỉnh", "Code sạch, tối ưu, chạy ngay không thừa", "Viết code hoàn chỉnh, gọn, dễ đọc và không lỗi cho yêu cầu sau:\n\n"),
        PromptTemplate("Dev / Code", "Bắt bug & fix dứt điểm", "Chỉ rõ nguyên nhân gốc + bản sửa chuẩn", "Tìm nguyên nhân gốc của lỗi sau và viết lại đoạn code đã sửa hoàn chỉnh:\n\n"),
        PromptTemplate("Dev / Code", "Tối ưu & refactor code", "Giảm bloat, tăng tốc độ và độ ổn định", "Review và tối ưu đoạn code sau cho gọn hơn, nhanh hơn và xử lý edge-case tốt hơn:\n\n"),
        PromptTemplate("Dev / Code", "Viết UI/UX Cyber-Glass", "Giao diện hiện đại, responsive, mượt mắt", "Thiết kế giao diện dark-mode Cyber-Glass hiện đại, responsive mobile-first cho:\n\n"),

        PromptTemplate("Học tập", "Giải bài tập từng bước", "Trình bày logic rõ ràng, dễ hiểu bản chất", "Hướng dẫn giải chi tiết từng bước và giải thích ngắn gọn vì sao áp dụng công thức/cách đó cho bài:\n\n"),
        PromptTemplate("Học tập", "Dịch Anh–Việt tự nhiên", "Chuẩn văn phong người bản xứ, không dịch máy", "Dịch đoạn sau sang tiếng Việt thật tự nhiên, mượt mà và đúng ngữ cảnh chuyên ngành:\n\n"),
        PromptTemplate("Học tập", "Tạo bộ câu hỏi ôn thi", "10 câu trắc nghiệm + đáp án giải thích", "Tạo 10 câu hỏi trắc nghiệm từ cơ bản đến nâng cao kèm đáp án và giải thích ngắn cho chủ đề:\n\n"),
        PromptTemplate("Học tập", "Giải thích như cho người mới", "Ví dụ đời thực, không từ ngữ hàn lâm", "Giải thích khái niệm sau theo cách dễ hiểu nhất kèm 2 ví dụ thực tế:\n\n"),

        PromptTemplate("Content / Sale", "Kịch bản TikTok 3s Hook", "Mở đầu giữ chân người xem + CTA chốt đơn", "Viết kịch bản video ngắn 30–45 giây có hook cực cuốn trong 3 giây đầu và CTA cuối video về:\n\n"),
        PromptTemplate("Content / Sale", "Bài đăng bán hàng chốt đơn", "Đánh đúng nỗi đau, ngắn gọn, tỷ lệ inbox cao", "Viết bài đăng bán hàng Facebook/Zalo ngắn gọn, tự nhiên, đánh trúng nhu cầu khách cho sản phẩm:\n\n"),
        PromptTemplate("Content / Sale", "5 mẫu Caption viral", "Chất, gọn, dễ kéo tương tác", "Viết 5 mẫu caption ngắn gọn, bắt trend và hút tương tác cho bài đăng về:\n\n"),
        PromptTemplate("Content / Sale", "Ý tưởng nội dung 7 ngày", "Lịch đăng bài đều đặn kéo follow", "Lên kế hoạch 7 ý tưởng nội dung cho 7 ngày tới giúp tăng follow và tương tác cho kênh về:\n\n")
    )
}

/**
 * Slim floating quick bar shown under the ChatHeader during active chats:
 * 1-tap Mode Switcher + 1-tap Prompt Library.
 */
@Composable
fun AmethystActiveChatBar(
    onInsertPrompt: (String) -> Unit,
    onOptimizeInput: () -> Unit = {},
    dualStudioViewModel: ai.antigem.ui.chat.ChatViewModel? = null
) {
    val profile by AmethystAssistant.profile.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val tick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showPromptDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showDualStudio by remember { mutableStateOf(false) }

    val onSurface = MaterialTheme.colorScheme.onSurface
    val onVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = onSurface.copy(alpha = 0.10f)
    val pillBg = onSurface.copy(alpha = 0.05f)
    val prefs = remember { context.getSharedPreferences("osmium_ui_prefs", Context.MODE_PRIVATE) }
    var showQuickStart by remember { mutableStateOf(!prefs.getBoolean("osmium_quickstart_v1_done", false)) }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (showQuickStart) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E1520))
                    .border(0.85.dp, Color(0xFF67E8F9).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "OSMIUM Quick Start",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF67E8F9)
                    )
                    Text(
                        text = "Eco Mode & Auto Clean đã bật sẵn. Mở Cài đặt → OSMIUM Studio để chọn Claude Code / Codex / OpenCode hoặc bật Liquid Glass.",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = onSurface.copy(alpha = 0.82f)
                    )
                }
                Text(
                    text = "Đã hiểu",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF07090D),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF67E8F9))
                        .clickable {
                            tick()
                            prefs.edit().putBoolean("osmium_quickstart_v1_done", true).apply()
                            showQuickStart = false
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Quiet matte Mode Switcher Pill (Thumb-Zone)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillBg)
                .border(0.75.dp, hairline, RoundedCornerShape(999.dp))
                .clickable { tick(); showModeDialog = true }
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = onVariant,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = profile.mode.label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = onSurface.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = onVariant,
                modifier = Modifier.size(14.dp)
            )
        }

        // Quiet matte Prompt Library Pill (supports {{clipboard}})
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillBg)
                .border(0.75.dp, hairline, RoundedCornerShape(999.dp))
                .clickable { tick(); showPromptDialog = true }
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Book,
                contentDescription = null,
                tint = onVariant,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "Prompt mẫu",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = onSurface.copy(alpha = 0.9f)
            )
        }

        // Quiet matte 1-tap Quota Saver / Prompt Optimizer Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillBg)
                .border(0.75.dp, hairline, RoundedCornerShape(999.dp))
                .clickable { tick(); onOptimizeInput() }
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                tint = onVariant,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "Tối ưu",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = onSurface.copy(alpha = 0.9f)
            )
        }

        // 1-tap Fix Last Terminal Error Pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(pillBg)
                .border(0.75.dp, hairline, RoundedCornerShape(999.dp))
                .clickable {
                    tick()
                    val activeId = LocalTerminalManager.activeSessionId.value
                    val activeSession = LocalTerminalManager.sessions.value.find { it.id == activeId }
                        ?: LocalTerminalManager.sessions.value.firstOrNull()
                    val rawTranscript = try {
                        activeSession?.terminalSession?.emulator?.screen?.getTranscriptText()
                            ?.lines()
                            ?.filter { it.isNotBlank() }
                            ?.takeLast(35)
                            ?.joinToString("\n")
                            ?.trim()
                            .orEmpty()
                    } catch (_: Throwable) {
                        ""
                    }
                    val prompt = if (rawTranscript.isNotBlank()) {
                        "Phân tích lỗi từ phiên Linux Terminal gần nhất, chỉ rõ nguyên nhân gốc và đưa ra lệnh/bản sửa dứt điểm:\n\n```text\n$rawTranscript\n```"
                    } else {
                        AmethystAssistant.expandVariables(
                            context,
                            "Kiểm tra lỗi lệnh Terminal vừa chạy gần nhất (hoặc log lỗi dưới đây), chỉ rõ nguyên nhân gốc và sửa dứt điểm:\n\n{{clipboard}}"
                        )
                    }
                    onInsertPrompt(prompt)
                }
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.BugReport,
                contentDescription = null,
                tint = onVariant,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "Fix Terminal",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = onSurface.copy(alpha = 0.9f)
            )
        }

        if (dualStudioViewModel != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF67E8F9).copy(alpha = 0.12f))
                    .border(0.75.dp, Color(0xFF67E8F9).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .clickable { tick(); showDualStudio = true }
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.SyncAlt,
                    contentDescription = null,
                    tint = Color(0xFF67E8F9),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Squad Studio",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF67E8F9)
                )
            }
        }
    }
    }

    if (showDualStudio && dualStudioViewModel != null) {
        DualAgentStudioDialog(
            viewModel = dualStudioViewModel,
            onDismiss = { showDualStudio = false }
        )
    }

    if (showModeDialog) {
        AmethystModeQuickDialog(
            active = profile.mode,
            onSelect = { mode ->
                tick()
                AmethystAssistant.setMode(mode)
                showModeDialog = false
            },
            onOpenProfile = {
                showModeDialog = false
                showProfileDialog = true
            },
            onDismiss = { showModeDialog = false }
        )
    }

    if (showPromptDialog) {
        AmethystPromptLibraryDialog(
            onSelectPrompt = { prompt ->
                tick()
                showPromptDialog = false
                onInsertPrompt(AmethystAssistant.expandVariables(context, prompt))
            },
            onDismiss = { showPromptDialog = false }
        )
    }

    if (showProfileDialog) {
        AmethystProfileDialogPublic(
            initial = profile,
            onDismiss = { showProfileDialog = false },
            onSave = { updated ->
                AmethystAssistant.update { updated }
                showProfileDialog = false
            }
        )
    }
}

@Composable
fun AmethystModeQuickDialog(
    active: AmethystAssistant.Mode,
    onSelect: (AmethystAssistant.Mode) -> Unit,
    onOpenProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Chuyển nhanh chế độ AI", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmethystAssistant.Mode.entries.forEach { mode ->
                    val selected = mode == active
                    Surface(
                        onClick = { onSelect(mode) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Color(0x44A855F7) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color(0xFFC084FC) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = mode.label + if (selected) "  •  Đang bật" else "",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFFE9D5FF) else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = mode.quickActions.firstOrNull()?.subtitle ?: "",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenProfile) {
                Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hồ sơ AI")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun AmethystPromptLibraryDialog(
    onSelectPrompt: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Tất cả") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "Tất cả") AmethystPromptTemplates.all
        else AmethystPromptTemplates.all.filter { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Thư viện 16 Prompt Mẫu", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmethystPromptTemplates.categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filtered.forEach { tpl ->
                        Surface(
                            onClick = { onSelectPrompt(tpl.prompt) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, Color(0x33C084FC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = tpl.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tpl.desc,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}
