// Adapted from Mangi-11/Eta 0fbbd4b, screens/settings/SettingsScreen.kt, GPL-3.0.
package ai.antigem.ui.settings.home

import ai.antigem.data.context.AmethystAssistant
import ai.antigem.i18n.L
import ai.antigem.theme.LiquidGlass
import ai.antigem.theme.ModernUi
import ai.antigem.theme.isAppInDarkTheme
import ai.antigem.ui.components.AmethystProfileDialogPublic
import ai.antigem.ui.components.AppIconImage
import ai.antigem.ui.settings.SettingsRowItem
import ai.antigem.ui.settings.SettingsSection
import ai.antigem.ui.settings.SettingsSection.*
import ai.antigem.ui.settings.components.SettingsGap
import ai.antigem.ui.settings.components.SettingsList
import ai.antigem.ui.settings.navigation.SettingsAvailability
import ai.antigem.ui.settings.navigationGroup
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** No runtime, account or package reads in the drawer's preparation slot. */
@Composable
internal fun SettingsHome(access: SettingsAvailability, open: (SettingsSection) -> Unit) {
    val card = ai.antigem.ui.settings.components.settingsCardColor()
    val (blue, green, amber, orange, violet) = homeAccents()
    val icons = SettingsHomeIcons
    fun row(section: SettingsSection, icon: ImageVector, tint: Color, title: String = section.title) =
        SettingsRowItem(icon, tint, title, id = section.name) { open(section) }
    val personal = listOf(
        row(APPEARANCE, icons.Appearance, green),
        row(CHAT_NAVIGATION, icons.Chat, blue),
        row(NOTIFICATIONS, icons.Alerts, amber, L.settings.home.notifications),
        row(LANGUAGE, icons.Language, violet, L.settings.home.language),
        row(HOME_SCREEN, icons.Home, orange)
    )
    val ai = listOf(
        row(AGENTS, icons.Agents, blue),
        row(JARVIS, icons.Voice, violet),
        row(TEAMS, icons.Teams, green)
    )
    val workspace = listOf(
        row(TERMINAL, icons.Terminal, green),
        row(CONNECTIONS, icons.Connections, blue),
        row(DEVICE_TOOLS, icons.Device, green),
        row(EXTENSIONS, icons.Extensions, orange)
    )
    val app = buildList {
        add(row(DATA_RECOVERY, icons.Recovery, green))
        add(row(ABOUT_HELP, icons.Info, blue))
        if (access.allows(DEVELOPER)) add(row(DEVELOPER, icons.Developer, violet))
    }
    SettingsList {
        item("nav:osmium:STUDIO", "osmium_studio") {
            OsmiumStudioCard(card, open)
            Spacer(Modifier.height(SettingsGap))
        }
        item("nav:personal:THEMES", "theme") {
            ThemeCard(orange) { open(THEMES) }
            Spacer(Modifier.height(SettingsGap))
        }
        navigationGroup("personal", personal, card)
        navigationGroup("ai", ai, card)
        navigationGroup("workspace", workspace, card)
        navigationGroup("app", app, card)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OsmiumStudioCard(cardColor: Color, openSection: (SettingsSection) -> Unit) {
    val context = LocalContext.current
    val profile by AmethystAssistant.profile.collectAsState()
    var showProfileDialog by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val hairline = colors.outlineVariant.copy(alpha = 0.55f)
    val liquidSupported = ModernUi.motionSupported
    val liquidOn = ModernUi.isLiquidEnabled
    val liquidCfg = ModernUi.liquidConfig
    val blurPct = ModernUi.blurPercent
    val motionOn = ModernUi.menuMotion

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor)
            .border(0.75.dp, hairline, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(
                contentDescription = "OSMIUM",
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.75.dp, hairline, RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "OSMIUM Studio",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
                Text(
                    "Tiết kiệm thật: ${profile.totalCharsSaved} ký tự (~${profile.totalCharsSaved / 4} tok) · ${profile.totalPromptsCleaned} lần lọc",
                    fontSize = 11.5.sp,
                    color = colors.primary
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = hairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Tiết kiệm Quota (Eco Mode)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text("Giảm token thừa cho AGY, Claude Code & Codex", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
            }
            Switch(
                checked = profile.quotaSaver,
                onCheckedChange = { checked -> AmethystAssistant.update { it.copy(quotaSaver = checked) } }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto Clean Prompt khi gửi", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text("Tự lọc mã màu ANSI & cắt log dài trước khi gửi", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
            }
            Switch(
                checked = profile.autoCleanOnSend,
                onCheckedChange = { checked -> AmethystAssistant.update { it.copy(autoCleanOnSend = checked) } }
            )
        }

        val cgStatus by ai.antigem.data.skills.CodeGraphInstaller.status.collectAsState()
        val cgBusy by ai.antigem.data.skills.CodeGraphInstaller.busy.collectAsState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("CodeGraph Skill (Mặc định)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text("Tự động cài cho 5 Agent · $cgStatus", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = { ai.antigem.data.skills.CodeGraphInstaller.ensureInstalledAsync(context, forceDownload = true) },
                enabled = !cgBusy,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(if (cgBusy) "Đang tải..." else "Cập nhật", fontSize = 12.sp)
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = hairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Liquid Glass (Kính lỏng)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text(
                    if (liquidSupported) "AGSL Shader khúc xạ & làm mờ bề mặt theo ảnh nền"
                    else "Yêu cầu Android 13+ có hỗ trợ AGSL Shader",
                    fontSize = 11.5.sp,
                    color = colors.onSurfaceVariant
                )
            }
            Switch(
                checked = liquidOn,
                onCheckedChange = { checked ->
                    if (checked && !liquidSupported) {
                        Toast.makeText(context, "Thiết bị cần Android 13+ hỗ trợ AGSL Shader", Toast.LENGTH_SHORT).show()
                    } else {
                        ModernUi.setLiquidGlass(checked)
                    }
                }
            )
        }

        if (liquidOn && liquidSupported) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OsmiumStudioChip("Mờ nhẹ") {
                    ModernUi.useBlurPercent(55)
                    ModernUi.adjustLiquid(LiquidGlass(saturation = 110, refractionDp = 10, tint = 28))
                }
                OsmiumStudioChip("Kính lỏng iOS") {
                    ModernUi.useBlurPercent(105)
                    ModernUi.adjustLiquid(LiquidGlass(saturation = 135, refractionDp = 20, tint = 18))
                }
                OsmiumStudioChip("Kính sâu") {
                    ModernUi.useBlurPercent(150)
                    ModernUi.adjustLiquid(LiquidGlass(saturation = 160, refractionDp = 28, tint = 14))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Độ mờ Blur: ${blurPct}%", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                Slider(
                    value = blurPct.toFloat(),
                    onValueChange = { ModernUi.useBlurPercent(it.toInt()) },
                    valueRange = 0f..160f
                )
                Text("Khúc xạ kính (Refraction): ${liquidCfg.refractionDp}dp", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                Slider(
                    value = liquidCfg.refractionDp.toFloat(),
                    onValueChange = { ModernUi.adjustLiquid(liquidCfg.copy(refractionDp = it.toInt())) },
                    valueRange = 0f..LiquidGlass.MAX_REFRACTION.toFloat()
                )
                Text("Độ phủ bề mặt (Tint): ${liquidCfg.tint}%", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                Slider(
                    value = liquidCfg.tint.toFloat(),
                    onValueChange = { ModernUi.adjustLiquid(liquidCfg.copy(tint = it.toInt())) },
                    valueRange = 0f..LiquidGlass.MAX_TINT.toFloat()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Hiệu ứng chuyển động (Motion)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text("Animation mở menu & bảng điều khiển mượt mà", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
            }
            Switch(
                checked = motionOn,
                onCheckedChange = { checked -> ModernUi.animateMenus(checked) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Logo OSMIUM Rainbow", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text("Tắt để dùng chữ ánh kim Cyan-Silver đồng bộ OLED", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
            }
            Switch(
                checked = profile.rainbowTitle,
                onCheckedChange = { checked -> AmethystAssistant.update { it.copy(rainbowTitle = checked) } }
            )
        }

        Text(
            "Multi-Agent CLI Hub (1 chạm cài & cấu hình)",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OsmiumStudioChip("Claude Code") { openSection(CLAUDE_PAGE) }
            OsmiumStudioChip("Codex") { openSection(CODEX_PAGE) }
            OsmiumStudioChip("OpenCode") { openSection(OPENCODE_PAGE) }
            OsmiumStudioChip("DeepSeek") { openSection(DSH_PAGE) }
            OsmiumStudioChip("Tất cả Agent") { openSection(AGENTS) }
        }

        HorizontalDivider(thickness = 0.5.dp, color = hairline)

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OsmiumStudioChip("Ảnh nền & Theme") { openSection(THEMES) }
            OsmiumStudioChip("Hồ sơ AI") { showProfileDialog = true }
            OsmiumStudioChip("Sao lưu JSON") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("OSMIUM Config", AmethystAssistant.exportConfigJson()))
                Toast.makeText(context, "Đã copy bản sao lưu JSON vào Clipboard", Toast.LENGTH_SHORT).show()
            }
            OsmiumStudioChip("Khôi phục JSON") {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (clip.isNotBlank() && AmethystAssistant.importConfigJson(clip)) {
                    Toast.makeText(context, "Đã khôi phục cấu hình OSMIUM", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Clipboard chưa có JSON cấu hình OSMIUM hợp lệ", Toast.LENGTH_SHORT).show()
                }
            }
            OsmiumStudioChip("Báo lỗi (Zalo)") {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://chat.zalo.me/0767104150")))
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
}

@Composable
private fun OsmiumStudioChip(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceContainerHigh)
            .border(0.75.dp, colors.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface
        )
    }
}

/** Search results keep the extra context omitted from the main list. */
internal val SettingsSection.homeSummary: String
    get() = when (this) {
        SettingsSection.APPEARANCE -> L.settings.home.appearanceHint
        SettingsSection.AGENTS -> L.settings.home.agentsHint
        SettingsSection.LANGUAGE -> L.settings.home.languageHint
        SettingsSection.JARVIS -> L.settings.home.jarvisHint
        SettingsSection.TEAMS -> L.settings.home.teamsHint
        SettingsSection.TERMINAL -> L.settings.home.terminalHint
        SettingsSection.DEVELOPER -> L.settings.home.developerHint
        SettingsSection.HOME_SCREEN -> L.settings.home.homeHint
        else -> subtitle
    }

@Composable
internal fun homeAccents(): List<Color> {
    val dark = isAppInDarkTheme()
    val blue = if (dark) Color(0xFF3287FF) else Color(0xFF1264D5)
    val green = if (dark) Color(0xFF28BC4B) else Color(0xFF098340)
    val amber = if (dark) Color(0xFFECA900) else Color(0xFF996200)
    val orange = if (dark) Color(0xFFFF850D) else Color(0xFFC45300)
    val violet = if (dark) Color(0xFFA388FF) else Color(0xFF7651C7)
    return listOf(blue, green, amber, orange, violet)
}
