package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.LayoutDensity
import com.example.data.model.TankSpec
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.OnAmberDeepInk
import com.example.ui.theme.OnEmeraldDarkInk
import com.example.ui.theme.SoundingThemeExtras

private data class QuickTankRowSpec(
    val leftCode: String,
    val rightCode: String,
    val isPreblend: Boolean,
    val rowTag: String
)

private val QUICK_TANK_ROWS = listOf(
    QuickTankRowSpec(leftCode = "101", rightCode = "111", isPreblend = true, rowTag = "quick_tank_row_1"),
    QuickTankRowSpec(leftCode = "102", rightCode = "112", isPreblend = true, rowTag = "quick_tank_row_2"),
    QuickTankRowSpec(leftCode = "121", rightCode = "122", isPreblend = true, rowTag = "quick_tank_row_3"),
    QuickTankRowSpec(leftCode = "171", rightCode = "172", isPreblend = false, rowTag = "quick_tank_row_4"),
    QuickTankRowSpec(leftCode = "173", rightCode = "174", isPreblend = false, rowTag = "quick_tank_row_5"),
    QuickTankRowSpec(leftCode = "176", rightCode = "177", isPreblend = false, rowTag = "quick_tank_row_6")
)

private val QuickTankChipShape = RoundedCornerShape(12.dp)

/**
 * 2-column × 6-row quick-select tank shortcut grid placed directly below the
 * "Nomor Tangki" dropdown in Parameter Sounding:
 *
 * - Rows 1–3 (Preblend — Emerald/Forest): 101/111, 102/112, 121/122
 * - Rows 4–6 (Towertank — Champagne Gold/Warm Amber): 171/172, 173/174, 176/177
 *
 * When a tank outside these 12 shortcuts (e.g. T.50) is active, none of the
 * shortcut buttons are highlighted while preserving the active selection.
 */
@Composable
fun QuickTankShortcutGrid(
    tanks: List<TankSpec>,
    selectedTankId: String?,
    onSelectTank: (Int) -> Unit,
    modifier: Modifier = Modifier,
    chipHeightOverride: Dp? = null,
    rowGapOverride: Dp? = null
) {
    val tankIndexById = remember(tanks) {
        tanks.mapIndexed { index, spec ->
            spec.id.trim().uppercase() to index
        }.toMap()
    }
    val activeTankId = selectedTankId?.trim()?.uppercase()
    val isCompact = SoundingThemeExtras.display.layoutDensity == LayoutDensity.COMPACT
    val chipHeight = chipHeightOverride ?: if (isCompact) 42.dp else 48.dp
    val rowGap = rowGapOverride ?: if (isCompact) 4.dp else 5.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_tank_shortcuts"),
        verticalArrangement = Arrangement.spacedBy(rowGap)
    ) {
        QUICK_TANK_ROWS.forEachIndexed { rowIndex, rowSpec ->
            if (rowIndex == 3) {
                Spacer(modifier = Modifier.height(if (chipHeight >= 44.dp) 2.dp else 1.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(rowSpec.rowTag),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickTankShortcutButton(
                    code = rowSpec.leftCode,
                    isPreblend = rowSpec.isPreblend,
                    activeTankId = activeTankId,
                    tankIndexById = tankIndexById,
                    chipHeight = chipHeight,
                    onSelectTank = onSelectTank,
                    modifier = Modifier.weight(1f)
                )
                QuickTankShortcutButton(
                    code = rowSpec.rightCode,
                    isPreblend = rowSpec.isPreblend,
                    activeTankId = activeTankId,
                    tankIndexById = tankIndexById,
                    chipHeight = chipHeight,
                    onSelectTank = onSelectTank,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickTankShortcutButton(
    code: String,
    isPreblend: Boolean,
    activeTankId: String?,
    tankIndexById: Map<String, Int>,
    chipHeight: Dp,
    onSelectTank: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    val tankId = "T.$code"
    val targetIdx = tankIndexById[tankId]
    val isSelected = activeTankId == tankId
    val chipDescription = stringResource(R.string.cd_quick_tank_chip_format, tankId)
    val groupLabel = stringResource(
        if (isPreblend) R.string.tank_group_preblend_short else R.string.tank_group_towertank_short
    )

    val containerColor = when {
        isPreblend && isSelected -> {
            if (extras.isDark) extras.preblendAccentReadable else extras.preblendAccent
        }
        isPreblend -> extras.preblendCardSurface
        isSelected -> extras.towertankAccent
        else -> extras.towertankCardSurface
    }

    val borderColor = when {
        isPreblend && isSelected -> extras.preblendCardSelectedBorder
        isPreblend -> extras.preblendCardBorder.copy(alpha = if (extras.isDark) 0.90f else 0.60f)
        isSelected -> extras.towertankCardSelectedBorder
        else -> extras.towertankCardBorder.copy(alpha = if (extras.isDark) 0.95f else 0.70f)
    }

    val primaryInk = when {
        isPreblend && isSelected -> {
            if (extras.isDark) OnEmeraldDarkInk else Color.White
        }
        isPreblend -> {
            if (extras.isDark) MaterialTheme.colorScheme.onSurface else extras.preblendAccentReadable
        }
        isSelected -> OnAmberDeepInk
        else -> extras.towertankAccentReadable
    }

    val groupTagInk = when {
        isSelected -> primaryInk.copy(alpha = 0.88f)
        isPreblend -> extras.preblendAccentReadable.copy(alpha = if (extras.isDark) 0.92f else 0.82f)
        else -> extras.towertankAccentReadable.copy(alpha = if (extras.isDark) 0.88f else 0.82f)
    }

    val dotColor = if (isPreblend) extras.preblendAccentReadable else extras.towertankAccentReadable

    Surface(
        modifier = modifier
            .heightIn(min = chipHeight)
            .clip(QuickTankChipShape)
            .clickable(
                enabled = targetIdx != null,
                role = Role.RadioButton
            ) {
                if (targetIdx != null) {
                    onSelectTank(targetIdx)
                }
            }
            .semantics {
                contentDescription = chipDescription
                selected = isSelected
            }
            .testTag("quick_tank_chip_$code"),
        shape = QuickTankChipShape,
        color = containerColor,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = borderColor
        ),
        shadowElevation = if (isSelected && !extras.isDark) 1.5.dp else 0.dp
    ) {
        val isLarge = chipHeight >= 48.dp
        val isRoomy = chipHeight >= 42.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isRoomy) 11.dp else 9.dp,
                    vertical = when {
                        isLarge -> 8.dp
                        isRoomy -> 6.dp
                        else -> 4.dp
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isRoomy) 7.dp else 6.dp)
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = primaryInk,
                        modifier = Modifier.size(
                            when {
                                isLarge -> 18.dp
                                isRoomy -> 16.5.dp
                                else -> 15.dp
                            }
                        )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(
                                when {
                                    isLarge -> 8.dp
                                    isRoomy -> 7.5.dp
                                    else -> 6.5.dp
                                }
                            )
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                Text(
                    text = code,
                    style = MonoTypography.subMetric.copy(
                        fontSize = when {
                            isLarge -> 16.5.sp
                            isRoomy -> 15.5.sp
                            else -> 14.5.sp
                        },
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                    ),
                    color = primaryInk,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = groupLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = when {
                        isLarge -> 12.sp
                        isRoomy -> 11.5.sp
                        else -> 10.5.sp
                    },
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = groupTagInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
