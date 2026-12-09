package com.what2eat.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.what2eat.BuildConfig
import com.what2eat.R
import com.what2eat.core.designsystem.animation.gentleBob
import com.what2eat.core.designsystem.icon.What2EatIcons
import com.what2eat.domain.model.AppUsageMode
import com.what2eat.domain.model.PersonProfile
import kotlinx.coroutines.delay

private val easterEggQuotes = listOf(
    "吃你-晴 🧡",
    "晴话食咩就食咩 🍙",
    "今日都要同晴好好食饭 ✨",
    "叽里咕噜说啥呢，吃你-晴 💖"
)

/**
 * 设置页面（V5 视觉升级：胶囊情侣模式切换 + 纯白分组卡片 + 原版饭团仔「吃你-晴」互动彩蛋）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToPreference: (String) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val meituanLoggedIn by viewModel.meituanLoggedIn.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshMeituanLogin()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var editingPerson by remember { mutableStateOf<PersonProfile?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportTo) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::importFrom) }

    LaunchedEffect(backupState.message) {
        if (backupState.message != null) {
            delay(3200L)
            viewModel.consumeBackupMessage()
        }
    }

    when {
        uiState.isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        uiState.hasLoadError -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = What2EatIcons.WarningAmber,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = stringResource(R.string.settings_load_error),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    text = uiState.loadError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = { viewModel.retryLoad() }) {
                    Text(stringResource(R.string.settings_retry))
                }
            }
        }

        else -> SettingsContent(
            uiState = uiState,
            onNavigateToPreference = onNavigateToPreference,
            onEditName = { editingPerson = it },
            onRepairPrimary = viewModel::repairPrimary,
            backupState = backupState,
            onExportClick = { exportLauncher.launch(viewModel.defaultBackupFileName()) },
            onImportClick = {
                importLauncher.launch(
                    arrayOf("application/json", "application/octet-stream", "text/plain")
                )
            },
            meituanLoggedIn = meituanLoggedIn,
            onMeituanLoginClick = viewModel::openMeituanLogin,
            onMeituanLogoutClick = viewModel::logoutMeituan,
            viewModel = viewModel
        )
    }

    editingPerson?.let { person ->
        EditNameDialog(
            currentName = person.name,
            isSaving = uiState.isSaving,
            onDismiss = { editingPerson = null },
            onSave = { newName ->
                viewModel.saveName(person.id, newName)
                editingPerson = null
            }
        )
    }

    backupState.pendingImport?.let { pending ->
        val s = pending.summary
        AlertDialog(
            onDismissRequest = { if (!backupState.isWorking) viewModel.dismissImportPreview() },
            icon = { Icon(What2EatIcons.WarningAmber, contentDescription = null) },
            title = { Text("恢复这份备份？") },
            text = {
                Text(
                    "备份内容：${s.profileCount} 位人物、${s.optionCount} 家店、" +
                        "${s.tagCount} 个标签、${s.sessionCount} 条决定历史。\n\n" +
                        "导入将覆盖当前全部数据，且无法撤销。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmImport,
                    enabled = !backupState.isWorking
                ) {
                    Text("覆盖恢复", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissImportPreview,
                    enabled = !backupState.isWorking
                ) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SettingsContent(
    uiState: SettingsUiState,
    onNavigateToPreference: (String) -> Unit,
    onEditName: (PersonProfile) -> Unit,
    onRepairPrimary: (String) -> Unit,
    backupState: BackupUiState,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    meituanLoggedIn: Boolean,
    onMeituanLoginClick: () -> Unit,
    onMeituanLogoutClick: () -> Unit,
    viewModel: SettingsViewModel
) {
    var easterTapCount by remember { mutableIntStateOf(0) }
    var showEasterBubble by remember { mutableStateOf(false) }

    LaunchedEffect(easterTapCount) {
        if (easterTapCount > 0) {
            showEasterBubble = true
            delay(1800L)
            showEasterBubble = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // ── 标题 ──
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // ── 胶囊分段模式切换器：单人模式 | 🧡 情侣模式 ──
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                ModeSegmentItem(
                    label = stringResource(R.string.settings_mode_single),
                    selected = uiState.usageMode == AppUsageMode.SINGLE,
                    onClick = { viewModel.setUsageMode(AppUsageMode.SINGLE) },
                    modifier = Modifier.weight(1f)
                )
                ModeSegmentItem(
                    label = "🧡 ${stringResource(R.string.settings_mode_couple)}",
                    selected = uiState.usageMode == AppUsageMode.COUPLE,
                    onClick = { viewModel.setUsageMode(AppUsageMode.COUPLE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ── 情侣/个人档案与饮食偏好分组卡 ──
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (uiState.usageMode == AppUsageMode.COUPLE) "情侣档案与饮食偏好" else "个人档案与饮食偏好",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    uiState.primaryProfile?.let { primary ->
                        ProfileRow(
                            profile = primary,
                            roleLabel = stringResource(R.string.settings_profile_primary),
                            preferenceSummary = uiState.primaryPreferenceSummary,
                            onEditClick = { onEditName(primary) },
                            onPreferenceClick = { onNavigateToPreference(primary.id) }
                        )
                    }

                    if (uiState.usageMode == AppUsageMode.COUPLE && uiState.secondaryProfile != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        ProfileRow(
                            profile = uiState.secondaryProfile,
                            roleLabel = stringResource(R.string.settings_profile_secondary),
                            preferenceSummary = uiState.secondaryPreferenceSummary,
                            onEditClick = { onEditName(uiState.secondaryProfile) },
                            onPreferenceClick = { onNavigateToPreference(uiState.secondaryProfile.id) }
                        )
                    }
                }
            }
        }

        // ── 数据资产与店名抓取分组卡 ──
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "数据资产与店名抓取",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 备份与恢复行
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "备份与恢复（本地 JSON）",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "全量导出 12 张表或换机恢复",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallActionPill(
                                    label = if (backupState.isWorking) "处理中…" else "导出",
                                    isPrimary = true,
                                    enabled = !backupState.isWorking,
                                    onClick = onExportClick
                                )
                                SmallActionPill(
                                    label = "导入",
                                    isPrimary = false,
                                    enabled = !backupState.isWorking,
                                    onClick = onImportClick
                                )
                            }
                        }

                        backupState.message?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (backupState.isError) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    // 美团通行证（实验性）行
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = if (meituanLoggedIn) onMeituanLogoutClick else onMeituanLoginClick)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "美团通行证（实验性）",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (meituanLoggedIn) {
                                    "已登录通行证 · 子域会话不互通，识别以滑块验证为主"
                                } else {
                                    "店名识别以滑块验证信任期为主，失败可手动输入"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (meituanLoggedIn) "退出 ›" else "未登录 ›",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (meituanLoggedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ── 关于 & 专属彩蛋卡（必留：What2Eat - 叽里咕噜说啥呢，吃你-晴）──
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_about),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedVisibility(
                    visible = showEasterBubble,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = easterEggQuotes[easterTapCount % easterEggQuotes.size],
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            val auraColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { easterTapCount++ }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(auraColor, Color.Transparent),
                                    center = Offset(size.width * 0.9f, size.height * 0.25f),
                                    radius = size.width * 0.45f
                                ),
                                radius = size.width * 0.45f,
                                center = Offset(size.width * 0.9f, size.height * 0.25f)
                            )
                        }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_about_desc),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${stringResource(R.string.settings_version, BuildConfig.VERSION_NAME)} · 本地优先",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Image(
                        painter = painterResource(R.drawable.mascot_onigiri),
                        contentDescription = "饭团仔",
                        modifier = Modifier
                            .size(42.dp)
                            .gentleBob()
                    )
                }
            }
        }
    }

    if (uiState.needsPrimarySelection && uiState.candidatesForSelection.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(What2EatIcons.WarningAmber, contentDescription = null) },
            title = { Text(stringResource(R.string.settings_repair_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_repair_desc))
                    uiState.candidatesForSelection.forEach { candidate ->
                        Button(
                            onClick = { onRepairPrimary(candidate.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(candidate.name)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {}
        )
    }
}

@Composable
private fun ModeSegmentItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 9.dp)
        )
    }
}

@Composable
private fun SmallActionPill(
    label: String,
    isPrimary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isPrimary) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (isPrimary) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        } else null,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isPrimary) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ProfileRow(
    profile: PersonProfile,
    roleLabel: String,
    preferenceSummary: PreferenceSummary,
    onEditClick: () -> Unit,
    onPreferenceClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreferenceClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "· $roleLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "改名",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onEditClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Text(
                text = "编辑偏好 ›",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = buildPreferenceSummaryText(preferenceSummary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun buildPreferenceSummaryText(summary: PreferenceSummary): String {
    return if (summary.isNotSet) {
        "尚未设置饮食偏好"
    } else {
        val setPart = "已设置 ${summary.setCount} 项"
        val excludedPart = if (summary.excludedCount > 0) {
            " · 长期唔食 ${summary.excludedCount} 项"
        } else {
            " · 暂无长期排除"
        }
        setPart + excludedPart
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditNameDialog(
    currentName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var inputText by remember { mutableStateOf(currentName) }
    var error by remember { mutableStateOf<String?>(null) }

    val trimmedInput = inputText.trim()
    val hasChanges = trimmedInput != currentName.trim()
    val isValid = trimmedInput.isNotBlank() && trimmedInput.length <= 20

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(stringResource(R.string.settings_edit_name)) },
        text = {
            Column {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.settings_name_hint)) },
                    isError = error != null,
                    supportingText = {
                        error?.let { errText ->
                            Text(
                                text = errText,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    enabled = !isSaving
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = inputText.trim()
                    when {
                        trimmed.isBlank() -> error = "名称不能为空"
                        trimmed.length > 20 -> error = "名称不能超过20个字符"
                        else -> onSave(trimmed)
                    }
                },
                enabled = hasChanges && isValid && !isSaving
            ) {
                Text(stringResource(R.string.settings_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text(stringResource(R.string.settings_cancel))
            }
        }
    )
}
