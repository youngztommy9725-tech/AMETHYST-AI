package ai.antigem.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.data.context.AmethystAssistant
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AmethystAssistantDashboard(
    compact: Boolean,
    onQuickPrompt: (String) -> Unit
) {
    val profile by AmethystAssistant.profile.collectAsState()
    var showProfileDialog by remember { mutableStateOf(false) }
    var showPromptLibrary by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "amethystAura")
    val auraPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraPulse"
    )
    val floatY by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    val greeting = remember(profile.userName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val base = when {
            hour < 12 -> "Chào buổi sáng"
            hour < 18 -> "Chào buổi chiều"
            else -> "Chào buổi tối"
        }
        if (profile.userName.isNotBlank()) "$base, ${profile.userName}" else base
    }

    val dateLabel = remember {
        SimpleDateFormat("EEE, dd/MM", Locale("vi", "VN")).format(Date())
    }

    val cardAccents = remember {
        listOf(
            Color(0xFFC084FC) to Icons.Outlined.AutoAwesome,
            Color(0xFF38BDF8) to Icons.Outlined.Bolt,
            Color(0xFFF472B6) to Icons.Outlined.Checklist,
            Color(0xFFFBBF24) to Icons.Outlined.Lightbulb
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!compact) {
            // Live Status Glass Pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0x6616112B),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0x66C084FC), Color(0x44F472B6), Color(0x6638BDF8))
                    )
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer { alpha = dotAlpha }
                            .clip(CircleShape)
                            .background(Color(0xFF4ADE80))
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "AMETHYST CORE  •  $dateLabel",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        color = Color(0xFFE9D5FF)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Levitating Crystal Emblem with Breathing Radial Aura
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            scaleX = auraPulse
                            scaleY = auraPulse
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0x70A855F7),
                                    Color(0x35EC4899),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationY = floatY }
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = 1.6.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFE9D5FF), Color(0xFFA855F7), Color(0xFFF472B6))
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                ) {
                    AppIconImage(
                        contentDescription = "AMETHYST",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        // Gradient Luxury Greeting
        Text(
            text = greeting,
            style = TextStyle(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFF3E8FF), Color(0xFFC084FC))
                ),
                fontSize = if (compact) 20.sp else 25.sp,
                lineHeight = 30.sp,
                letterSpacing = (-0.4).sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.semantics { heading() }
        )

        Spacer(Modifier.height(6.dp))

        // Active Mode Subtitle + VIP Profile Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (profile.enabled) profile.tone else "Chế độ mặc định",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = { showProfileDialog = true },
                shape = RoundedCornerShape(999.dp),
                color = Color(0x552E1065),
                border = BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(Color(0xAAC084FC), Color(0x88F472B6)))
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Hồ sơ trợ lý",
                        tint = Color(0xFFE9D5FF),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Hồ sơ AI",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF5F3FF)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                onClick = { showPromptLibrary = true },
                shape = RoundedCornerShape(999.dp),
                color = Color(0x5510203A),
                border = BorderStroke(1.dp, Color(0x8867E8F9))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Prompt mẫu",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE0F2FE)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Animated Gradient Mode Presets with Icons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            AmethystAssistant.Mode.entries.forEach { mode ->
                val selected = profile.mode == mode
                val modeIcon = modeIconFor(mode)
                val bgModifier = if (selected) {
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF9333EA), Color(0xFFC026D3))
                            )
                        )
                        .border(
                            1.dp,
                            Color(0xFFE9D5FF).copy(alpha = 0.7f),
                            RoundedCornerShape(999.dp)
                        )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x55181331))
                        .border(
                            1.dp,
                            Color(0x44C084FC),
                            RoundedCornerShape(999.dp)
                        )
                }
                Row(
                    modifier = bgModifier
                        .clickable { AmethystAssistant.setMode(mode) }
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = if (selected) Color.White else Color(0xFFC4B5FD),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = mode.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else Color(0xFFE2D9F8)
                    )
                }
            }
        }

        if (!compact) {
            Spacer(Modifier.height(16.dp))

            // Frosted Cyber-Glass 2x2 Quick Action Cards
            val actions = profile.mode.quickActions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                actions.chunked(2).forEachIndexed { rowIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEachIndexed { colIdx, action ->
                            val idx = (rowIdx * 2 + colIdx) % cardAccents.size
                            val (accent, icon) = cardAccents[idx]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0x991C1538),
                                                Color(0xCC110C24)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                accent.copy(alpha = 0.55f),
                                                Color(0x22FFFFFF)
                                            )
                                        ),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onQuickPrompt(action.prompt) }
                                    .padding(14.dp)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accent.copy(alpha = 0.18f))
                                            .border(
                                                0.8.dp,
                                                accent.copy(alpha = 0.45f),
                                                RoundedCornerShape(10.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = action.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF8F6FF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = action.subtitle,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFFB4A9D6),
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

private fun modeIconFor(mode: AmethystAssistant.Mode): ImageVector = when (mode) {
    AmethystAssistant.Mode.PERSONAL -> Icons.Outlined.AutoAwesome
    AmethystAssistant.Mode.CODER -> Icons.Outlined.Code
    AmethystAssistant.Mode.STUDY -> Icons.Outlined.School
    AmethystAssistant.Mode.BUSINESS -> Icons.Outlined.TrendingUp
    AmethystAssistant.Mode.FREE -> Icons.Outlined.Explore
}

@Composable
fun AmethystProfileDialogPublic(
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
            AppIconImage(
                contentDescription = "AMETHYST",
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(Color(0xFFC084FC), Color(0xFFF472B6))),
                        RoundedCornerShape(12.dp)
                    )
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
