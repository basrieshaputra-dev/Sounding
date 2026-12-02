package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import java.util.Locale

enum class OperatorSection(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isAvailable: Boolean,
    @DrawableRes val iconRes: Int? = null
) {
    PREBLEND(
        id = "PREBLEND",
        label = "Preblend",
        icon = Icons.Outlined.Storage,
        isAvailable = true,
        iconRes = R.drawable.ic_preblend_tank
    ),
    PROSES(
        id = "PROSES",
        label = "Proses",
        icon = Icons.Outlined.Factory,
        isAvailable = false
    ),
    KARTON_ERECTOR(
        id = "KARTON_ERECTOR",
        label = "Karton Erector",
        icon = Icons.Outlined.Inventory2,
        isAvailable = false
    ),
    PACKAGING(
        id = "PACKAGING",
        label = "Packaging",
        icon = Icons.Outlined.Widgets,
        isAvailable = false
    ),
    TALLY(
        id = "TALLY",
        label = "Tally",
        icon = Icons.Outlined.Assignment,
        isAvailable = false
    );

    companion object {
        const val DEFAULT_SECTION_ID: String = "PREBLEND"

        fun normalizeId(raw: String?): String {
            val cleaned = raw?.trim().orEmpty()
            return if (cleaned.isEmpty()) DEFAULT_SECTION_ID else cleaned.uppercase(Locale.US)
        }

        fun fromId(raw: String?): OperatorSection {
            val normalized = normalizeId(raw)
            return entries.firstOrNull { it.id.equals(normalized, ignoreCase = true) } ?: PREBLEND
        }
    }
}
