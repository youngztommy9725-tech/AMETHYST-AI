package ai.antigem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.data.context.AmethystAssistant
import java.util.Calendar

@Composable
fun AmethystAssistantDashboard(
    compact: Boolean,
    onQuickPrompt: (String) -> Unit
) {
    val profile by AmethystAssistant.profile.collectAsState()
    var showProfileDialog by remember { mutableStateOf(false) }

    val greeting = remember(profile.userName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val base = when {
            hour < 12 -> "Chào buổi sáng"
            hour < 18 -> "Chào buổi chiều"
            else -> "Chào buổi tối"
        }
        if (profile.userName.isNotBlank()) "$base, ${profile.userName}" else "$base"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!compact) {
            AppIconImage(
                contentDescription = "AMETHYST",
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(Modifier.height(14.dp))
        }

        Text(
            text = greeting,
            fontSize = if (compact) 19.sp else 23.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.4).sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "AMETHYST • ${profile.mode.label}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = { showProfileDialog = true },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Hồ sơ trợ lý",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Hồ sơ",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 1-tap Mode Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            AmethystAssistant.Mode.entries.forEach { mode ->
                val selected = profile.mode == mode
                FilterChip(
                    selected = selected,
                    onClick = { AmethystAssistant.setMode(mode) },
                    label = {
                        Text(
                            text = mode.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    shape = RoundedCornerShape(999.dp)
                )
            }
        }

        if (!compact) {
            Spacer(Modifier.height(14.dp))

            // 2x2 Quick Action Cards
            val actions = profile.mode.quickActions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                actions.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { action ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onQuickPrompt(action.prompt) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = action.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = action.subtitle,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 15.sp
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
        AmethystProfileDialog(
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
private fun AmethystProfileDialog(
    initial: AmethystAssistant.Profile,
    onDismiss: () -> Unit,
    onSave: (AmethystAssistant.Profile) -> Unit
) {
    var enabled by remember { mutableStateOf(initial.enabled) }
    var userName by remember { mutableStateOf(initial.userName) }
    var pronouns by remember { mutableStateOf(initial.pronouns) }
    var tone by remember { mutableStateOf(initial.tone) }
    var bio by remember { mutableStateOf(initial.bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Hồ sơ trợ lý AMETHYST",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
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
                        Text("Bật Persona AMETHYST", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            "Tự động nạp vào mọi model & cuộc trò chuyện",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("Tên của bạn") },
                    placeholder = { Text("VD: Anh Quân, Krypt...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Cách xưng hô (Bạn / AI)", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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

                Text("Phong cách trả lời", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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
                    label = { Text("Lĩnh vực / Ghi chú cho trợ lý") },
                    placeholder = { Text("VD: Làm lập trình, kinh doanh, thích trả lời súc tích...") },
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
                        userName = userName,
                        pronouns = pronouns,
                        tone = tone,
                        bio = bio
                    )
                )
            }) {
                Text("Lưu hồ sơ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
