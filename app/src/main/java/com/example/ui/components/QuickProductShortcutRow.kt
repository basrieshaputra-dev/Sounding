package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.CalibrationEngine
import com.example.data.local.LayoutDensity
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingThemeExtras

private data class QuickProductShortcutSpec(
    val shortLabel: String,
    val targetProduct: String
)

private val QUICK_PRODUCT_SHORTCUTS = listOf(
    QuickProductShortcutSpec(shortLabel = "RPO", targetProduct = "RBDPO"),
    QuickProductShortcutSpec(shortLabel = "RPS", targetProduct = "RBDPS"),
    QuickProductShortcutSpec(shortLabel = "RHKS", targetProduct = "RHKS"),
    QuickProductShortcutSpec(shortLabel = "RHKO", targetProduct = "RHKO"),
    QuickProductShortcutSpec(shortLabel = "RHKL", targetProduct = "RHKL")
)

private val QuickProductChipShape = RoundedCornerShape(11.dp)

/**
 * Single-row quick-select product shortcut bar placed directly above the
 * "Jenis Produk / Minyak" selector box in Parameter Sounding:
 *
 * - RPO  -> RBDPO
 * - RPS  -> RBDPS
 * - RHKS -> RHKS
 * - RHKO -> RHKO
 * - RHKL -> RHKL
 *
 * Selecting a product outside these 5 options removes active highlight without
 * altering the active product selection.
 */
@Composable
fun QuickProductShortcutRow(
    availableProducts: List<String>,
    selectedProduct: String,
    onSelectProduct: (String) -> Unit,
    modifier: Modifier = Modifier,
    chipHeightOverride: Dp? = null
) {
    val extras = SoundingThemeExtras.colors
    val isCompact = SoundingThemeExtras.display.layoutDensity == LayoutDensity.COMPACT
    val chipHeight = chipHeightOverride ?: if (isCompact) 42.dp else 46.dp

    val productByCanonical = remember(availableProducts) {
        buildMap<String, String> {
            availableProducts.forEach { product ->
                val normalized = CalibrationEngine.normalizeProductName(product).trim().uppercase()
                if (normalized.isNotEmpty() && !containsKey(normalized)) {
                    put(normalized, product)
                }
            }
        }
    }

    val normalizedSelected = remember(selectedProduct) {
        if (selectedProduct.isBlank()) {
            ""
        } else {
            CalibrationEngine.normalizeProductName(selectedProduct).trim().uppercase()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_product_shortcuts"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QUICK_PRODUCT_SHORTCUTS.forEach { spec ->
            val resolvedProduct = productByCanonical[spec.targetProduct] ?: spec.targetProduct
            val isSelected = normalizedSelected == spec.targetProduct
            val chipDescription = stringResource(
                R.string.cd_quick_product_chip_format,
                spec.shortLabel,
                resolvedProduct
            )

            val containerColor = when {
                isSelected -> extras.sagePrimary
                extras.isDark -> extras.innerContainer
                else -> extras.leafContainer.copy(alpha = 0.45f)
            }
            val borderColor = when {
                isSelected -> extras.sagePrimary
                else -> extras.cardBorder
            }
            val inkColor = when {
                isSelected -> extras.onSagePrimary
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = chipHeight)
                    .clip(QuickProductChipShape)
                    .clickable(role = Role.RadioButton) {
                        onSelectProduct(resolvedProduct)
                    }
                    .semantics {
                        contentDescription = chipDescription
                        selected = isSelected
                    }
                    .testTag("quick_product_chip_${spec.shortLabel.lowercase()}"),
                shape = QuickProductChipShape,
                color = containerColor,
                border = BorderStroke(
                    width = if (isSelected) 1.6.dp else 1.dp,
                    color = borderColor
                ),
                shadowElevation = if (isSelected && !extras.isDark) 1.5.dp else 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 3.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spec.shortLabel,
                        style = MonoTypography.badge.copy(
                            fontSize = if (chipHeight >= 45.dp) 12.5.sp else 12.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                        ),
                        color = inkColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}
