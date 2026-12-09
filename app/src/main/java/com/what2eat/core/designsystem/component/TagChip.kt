package com.what2eat.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 标签 Chip（v1.6.0 标签颜色）。
 *
 * 全场景统一组件（管理面板/详情页/编辑联想/历史筛选）：
 * 圆角 50 小胶囊 = 色点 + 标签名；colorArgb 为 null（无元数据行/默认色）时
 * 中性底色，与染色前视觉零差异；selected 时以标签色描边。
 * onClick 为 null 时纯展示（不响应点击）。
 *
 * 不基于 FilterChip 着色——避开 M3 chip 复杂色槽，自绘保证四场景观感一致。
 */
@Composable
fun TagChip(
    name: String,
    colorArgb: Int?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val dotColor = colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
    val isInteractive = onClick != null

    val container = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        isInteractive -> MaterialTheme.colorScheme.surfaceContainerLowest
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        selected -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        isInteractive -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        else -> null
    }

    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(50),
        color = container,
        border = border
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                horizontal = if (isInteractive) 11.dp else 9.dp,
                vertical = if (isInteractive) 6.dp else 4.dp
            )
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}
