package ai.antigem.ui.components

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
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.data.context.AmethystAssistant
import java.util.Locale

/**
 * Quiet-luxury editorial empty-chat dashboard (Linear / Claude / Apple aesthetic).
 * Zero neon gradients, zero fake status dots, zero rainbow boxes.
 */
@Composable
fun AmethystAssistantDashboard(
    compact: Boolean,
    onQuickPrompt: (String) -> Unit
) {
    val profile by AmethystAssistant.profile.collectAsState()
    var showProfileDialog by remember { mutableStateOf(false) }
    var showPromptLibrary by remember { mutableStateOf(false) }

    val onSurface = MaterialTheme.colorScheme.onSurface
    val onVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = onSurface.copy(alpha = 0.09f)
    val cardBg = onSurface.copy(alpha = 0.04f)
    val selectedBg = onSurface.copy(alpha = 0.12f)

    val greeting = remember(profile.userName) {
        val isVi = Locale.getDefault().language.equals("vi", ignoreCase = true)
        val base = if (isVi) "Hôm nay cần làm gì?" else "What can I help with?"
        if (profile.userName.isNotBlank()) {
            if (isVi) "Hôm nay cần làm gì, ${profile.userName}?" else "What can I help with, ${profile.userName}?"
        } else base
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!compact) {
            AppIconImage(
                contentDescription = "AMETHYST",
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.75.dp, hairline, RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.height(16.dp))
        }

        // Crisp editorial greeting — solid color, tight tracking, zero gradient slop
        Text(
            text = greeting,
            fontSize = if (compact) 20.sp else 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.6).sp,
            fontWeight = FontWeight.SemiBold,
            color = onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(Modifier.height(6.dp))

        // Quiet inline utility links (Profile + Prompt Library)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showProfileDialog = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = onVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Hồ sơ",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = onVariant
                )
            }

            Text(
                text = "·",
                fontSize = 14.sp,
                color = onVariant.copy(alpha = 0.4f)
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showPromptLibrary = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Book,
                    contentDescription = null,
                    tint = onVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Prompt mẫu",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = onVariant
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Matte monochrome segmented mode selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            AmethystAssistant.Mode.entries.forEach { mode ->
                val selected = profile.mode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) selectedBg else Color.Transparent)
                        .border(
                            width = 0.75.dp,
                            color = if (selected) onSurface.copy(alpha = 0.22f) else hairline,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { AmethystAssistant.setMode(mode) }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = mode.label,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) onSurface else onVariant
                    )
                }
            }
        }

        if (!compact) {
            Spacer(Modifier.height(18.dp))

            // Quiet editorial 2x2 prompt grid — matte hairline cards, zero rainbow borders
            val actions = profile.mode.quickActions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                actions.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { action ->
                            Surface(
                                onClick = { onQuickPrompt(action.prompt) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                border = BorderStroke(0.75.dp, hairline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = action.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = onVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = action.subtitle,
                                        fontSize = 11.5.sp,
                                        color = onVariant.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 15.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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

    if (showPromptLibrary) {
        AmethystPromptLibraryDialog(
            onSelectPrompt = { prompt ->
                showPromptLibrary = false
                onQuickPrompt(prompt)
            },
            onDismiss = { showPromptLibrary = false }
        )
    }
}

@Composable
fun AmethystProfileDialogPublic(
    initial: AmethystAssistant.Profile,
    onDismiss: () -> Unit,
    onSave: (AmethystAssistant.Profile) -> Unit
) {
    var enabled by remember { mutableStateOf(initial.enabled) }
    var quotaSaver by remember { mutableStateOf(initial.quotaSaver) }
    var userName by remember { mutableStateOf(initial.userName) }
    var pronouns by remember { mutableStateOf(initial.pronouns) }
    var tone by remember { mutableStateOf(initial.tone) }
    var bio by remember { mutableStateOf(initial.bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(
                    contentDescription = "AMETHYST",
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Hồ sơ trợ lý",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kích hoạt Persona AMETHYST", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(
                            "Áp dụng cho mọi model & cuộc trò chuyện",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tiết kiệm Quota (Eco Mode)", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(
                            "Giảm token thừa cho Antigravity, Claude Code & Codex",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = quotaSaver, onCheckedChange = { quotaSaver = it })
                }

                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("Tên của bạn") },
                    placeholder = { Text("VD: Anh Quân, Krypt...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Cách xưng hô", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmethystAssistant.PRONOUN_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = pronouns == opt,
                            onClick = { pronouns = opt },
                            label = { Text(opt, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Phong cách trả lời", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AmethystAssistant.TONE_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = tone == opt,
                            onClick = { tone = opt },
                            label = { Text(opt, fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Lĩnh vực / Ghi chú thêm") },
                    placeholder = { Text("VD: Lập trình, kinh doanh, thích trả lời súc tích...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        enabled = enabled,
                        quotaSaver = quotaSaver,
                        userName = userName,
                        pronouns = pronouns,
                        tone = tone,
                        bio = bio
                    )
                )
            }) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
