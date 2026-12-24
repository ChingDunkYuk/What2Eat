package com.what2eat.feature.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.what2eat.R
import com.what2eat.core.designsystem.icon.What2EatIcons
import com.what2eat.domain.feedback.MealFeedbackPlanner
import com.what2eat.domain.feedback.MealFeedbackVerdict
import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.OptionPreferenceLevel
import com.what2eat.domain.model.PersonProfile

/**
 * 吃后打卡面板所需目标数据。
 */
data class MealFeedbackTarget(
    val sessionId: String?,
    val optionId: String,
    val optionName: String,
    val areaText: String?,
    val currentCollections: Set<CollectionType>,
    val profiles: List<PersonProfile>,
    val initialPreferences: Map<String, OptionPreferenceLevel>
)

/**
 * 通用「吃后打卡 & 列表流转」底部面板（复用自首页「最近帮衬」与历史页）。
 *
 * 零数据库迁移：提交后直接更新 `SavedOptionCollection`、`SavedOption.notes` 与 `PersonOptionPreference`。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealFeedbackSheet(
    target: MealFeedbackTarget,
    onDismiss: () -> Unit,
    onDismissPromptForever: (() -> Unit)? = null,
    onSubmit: (
        verdict: MealFeedbackVerdict,
        preferences: Map<String, OptionPreferenceLevel>,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedVerdict by remember(target.optionId) {
        mutableStateOf(MealFeedbackPlanner.defaultVerdict(target.currentCollections))
    }
    var noteText by remember(target.optionId) { mutableStateOf("") }
    val prefState = remember(target.optionId) {
        mutableStateMapOf<String, OptionPreferenceLevel>().apply {
            target.profiles.forEach { profile ->
                put(profile.id, target.initialPreferences[profile.id] ?: OptionPreferenceLevel.NEUTRAL)
            }
        }
    }
    val userTouchedPref = remember(target.optionId) { mutableStateMapOf<String, Boolean>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── 顶部标题 ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(R.drawable.mascot_onigiri),
                            contentDescription = "饭团仔",
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "吃后打卡 · ${target.optionName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val currentLabel = target.currentCollections
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString(" / ") { it.label }
                        ?: "未分组"
                    val areaSuffix = target.areaText?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                    Text(
                        text = "当前：$currentLabel$areaSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // ── 2x2 快速流转列表选择 ──
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "呢餐食得点样？顺手流转列表",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val selectVerdict: (MealFeedbackVerdict) -> Unit = { verdict ->
                    selectedVerdict = verdict
                    verdict.suggestedPreference?.let { suggested ->
                        target.profiles.forEach { profile ->
                            if (userTouchedPref[profile.id] != true &&
                                target.initialPreferences[profile.id] == null
                            ) {
                                prefState[profile.id] = suggested
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerdictTile(
                        verdict = MealFeedbackVerdict.FREQUENT,
                        selected = selectedVerdict == MealFeedbackVerdict.FREQUENT,
                        onClick = { selectVerdict(MealFeedbackVerdict.FREQUENT) },
                        modifier = Modifier.weight(1f)
                    )
                    VerdictTile(
                        verdict = MealFeedbackVerdict.VISITED,
                        selected = selectedVerdict == MealFeedbackVerdict.VISITED,
                        onClick = { selectVerdict(MealFeedbackVerdict.VISITED) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerdictTile(
                        verdict = MealFeedbackVerdict.AVOIDED,
                        selected = selectedVerdict == MealFeedbackVerdict.AVOIDED,
                        isDanger = true,
                        onClick = { selectVerdict(MealFeedbackVerdict.AVOIDED) },
                        modifier = Modifier.weight(1f)
                    )
                    VerdictTile(
                        verdict = MealFeedbackVerdict.KEEP,
                        selected = selectedVerdict == MealFeedbackVerdict.KEEP,
                        onClick = { selectVerdict(MealFeedbackVerdict.KEEP) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ── 人物偏好快捷打分 ──
            if (target.profiles.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "顺手更新喜欢程度",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    target.profiles.forEach { profile ->
                        val currentLevel = prefState[profile.id] ?: OptionPreferenceLevel.NEUTRAL
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OptionPreferenceLevel.entries.forEach { level ->
                                    val active = currentLevel == level
                                    val tint = when {
                                        !active -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        level.value < 0 -> MaterialTheme.colorScheme.error
                                        level.value == 0 -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) {
                                            if (level.value < 0) MaterialTheme.colorScheme.errorContainer
                                            else MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = if (active) BorderStroke(1.dp, tint.copy(alpha = 0.5f)) else null,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                userTouchedPref[profile.id] = true
                                                prefState[profile.id] = level
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = moodIconFor(level),
                                                contentDescription = level.label,
                                                tint = tint,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 可选吃后感备注 ──
            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 80) noteText = it },
                label = { Text("追加一句吃后感（可选）") },
                placeholder = { Text("如：微辣刚好、吊龙好嫩、周末要排队") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // ── 底部操作按钮 ──
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = { onSubmit(selectedVerdict, prefState.toMap(), noteText) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("保存打卡", fontWeight = FontWeight.Bold)
                }

                if (onDismissPromptForever != null) {
                    TextButton(onClick = onDismissPromptForever) {
                        Text(
                            text = "这次先不提醒",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
private fun VerdictTile(
    verdict: MealFeedbackVerdict,
    selected: Boolean,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val activeBg = if (isDanger) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val activeText = if (isDanger) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) activeBg else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) activeColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = verdict.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) activeText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = verdict.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) activeText.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun moodIconFor(level: OptionPreferenceLevel): ImageVector = when (level) {
    OptionPreferenceLevel.VERY_DISLIKE -> What2EatIcons.MoodCry
    OptionPreferenceLevel.DISLIKE -> What2EatIcons.MoodFrown
    OptionPreferenceLevel.NEUTRAL -> What2EatIcons.MoodNeutral
    OptionPreferenceLevel.LIKE -> What2EatIcons.MoodSmile
    OptionPreferenceLevel.VERY_LIKE -> What2EatIcons.MoodLove
}
