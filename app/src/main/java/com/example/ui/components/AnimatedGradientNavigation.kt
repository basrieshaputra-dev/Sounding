package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import com.example.data.local.NavGradientSpeed
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AppTab
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.DarkInkCrisp
import com.example.ui.theme.EmeraldFresh
import com.example.ui.theme.EmeraldHeaderStart
import com.example.ui.theme.OnEmeraldDarkInk
import com.example.ui.theme.SoundingThemeExtras
import com.example.ui.theme.TealFresh

private const val GRADIENT_SHIFT_DURATION_MS = 5200

private data class NavTabSpec(
    val tab: AppTab,
    val labelRes: Int,
    val contentDescRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val bottomTag: String,
    val railTag: String
)

private val AppNavTabs = listOf(
    NavTabSpec(
        tab = AppTab.CALCULATOR,
        labelRes = R.string.tab_calculator,
        contentDescRes = R.string.tab_calculator,
        selectedIcon = Icons.Filled.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        bottomTag = "nav_tab_calculator",
        railTag = "nav_rail_calculator"
    ),
    NavTabSpec(
        tab = AppTab.BLENDING,
        labelRes = R.string.tab_blending,
        contentDescRes = R.string.tab_blending_full,
        selectedIcon = Icons.Filled.Science,
        unselectedIcon = Icons.Outlined.Science,
        bottomTag = "nav_tab_blending",
        railTag = "nav_rail_blending"
    ),
    NavTabSpec(
        tab = AppTab.HISTORY,
        labelRes = R.string.tab_history,
        contentDescRes = R.string.tab_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        bottomTag = "nav_tab_history",
        railTag = "nav_rail_history"
    ),
    NavTabSpec(
        tab = AppTab.DRAFT,
        labelRes = R.string.tab_draft,
        contentDescRes = R.string.tab_draft_full,
        selectedIcon = Icons.Filled.EditNote,
        unselectedIcon = Icons.Outlined.EditNote,
        bottomTag = "nav_tab_draft",
        railTag = "nav_rail_draft"
    ),
    NavTabSpec(
        tab = AppTab.ABOUT,
        labelRes = R.string.tab_about,
        contentDescRes = R.string.tab_about,
        selectedIcon = Icons.Filled.Info,
        unselectedIcon = Icons.Outlined.Info,
        bottomTag = "nav_tab_about",
        railTag = "nav_rail_about"
    )
)

@Composable
private fun rememberNavGradientShiftState(
    enabled: Boolean,
    speed: NavGradientSpeed
): State<Float> {
    if (!enabled || speed == NavGradientSpeed.STATIC || speed.durationMs <= 0) {
        return remember { mutableFloatStateOf(0.25f) }
    }
    return key(speed) {
        val infiniteTransition = rememberInfiniteTransition(label = "nav_gradient_transition_${speed.name}")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = speed.durationMs,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "nav_gradient_shift"
        )
    }
}

private fun buildActiveGradientStops(isDark: Boolean): List<Color> {
    return if (isDark) {
        listOf(
            EmeraldFresh,
            TealFresh,
            AmberGoldBright,
            AmberGold,
            TealFresh,
            EmeraldFresh
        )
    } else {
        listOf(
            EmeraldFresh,
            TealFresh,
            AmberGold,
            AmberGoldBright,
            TealFresh,
            EmeraldFresh
        )
    }
}

/**
 * Bottom navigation bar for E - TXT with a lightweight GPU-drawn animated gradient
 * (Emerald #10B981 -> Teal #14B8A6 -> Amber/Gold #F59E0B / #FBBF24) focused on the active tab
 * capsule, active halo, and top accent hairline. Animation state is read strictly in draw phase
 * so switching tabs stays instantaneous with zero recomposition overhead.
 */
@Composable
fun AnimatedGradientBottomNav(
    selectedTab: AppTab,
    logCount: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    val display = SoundingThemeExtras.display
    val gradientEnabled = display.navGradientEnabled
    val gradientShiftState = rememberNavGradientShiftState(
        enabled = gradientEnabled,
        speed = display.navGradientSpeed
    )
    val gradientColors = remember(extras.isDark) { buildActiveGradientStops(extras.isDark) }
    val subtleDividerColors = remember(extras.isDark) {
        gradientColors.map { it.copy(alpha = if (extras.isDark) 0.55f else 0.42f) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (extras.isDark) 0.dp else 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle animated gradient accent hairline across top edge of bottom navigation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(extras.cardBorder.copy(alpha = 0.55f))
                    .then(
                        if (gradientEnabled) {
                            Modifier.drawBehind {
                                val shift = gradientShiftState.value
                                val span = size.width * 1.8f
                                val offsetX = -size.width * 0.8f * shift
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = subtleDividerColors,
                                        start = Offset(offsetX, 0f),
                                        end = Offset(offsetX + span, 0f)
                                    )
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppNavTabs.forEach { spec ->
                    val isSelected = selectedTab == spec.tab
                    AnimatedGradientNavItem(
                        spec = spec,
                        isSelected = isSelected,
                        badgeCount = if (spec.tab == AppTab.HISTORY) logCount else 0,
                        gradientEnabled = gradientEnabled,
                        gradientColors = gradientColors,
                        phaseProvider = { gradientShiftState.value },
                        onClick = { onSelectTab(spec.tab) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(spec.bottomTag)
                    )
                }
            }
        }
    }
}

/**
 * Adaptive NavigationRail counterpart for Medium/Expanded screens using the same
 * zero-recomposition animated gradient active capsule and high-contrast E - TXT palette.
 */
@Composable
fun AnimatedGradientNavRail(
    selectedTab: AppTab,
    logCount: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    val display = SoundingThemeExtras.display
    val gradientEnabled = display.navGradientEnabled
    val gradientShiftState = rememberNavGradientShiftState(
        enabled = gradientEnabled,
        speed = display.navGradientSpeed
    )
    val gradientColors = remember(extras.isDark) { buildActiveGradientStops(extras.isDark) }

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(84.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppNavTabs.forEach { spec ->
                val isSelected = selectedTab == spec.tab
                AnimatedGradientNavItem(
                    spec = spec,
                    isSelected = isSelected,
                    badgeCount = if (spec.tab == AppTab.HISTORY) logCount else 0,
                    gradientEnabled = gradientEnabled,
                    gradientColors = gradientColors,
                    phaseProvider = { gradientShiftState.value },
                    onClick = { onSelectTab(spec.tab) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(spec.railTag)
                )
            }
        }
    }
}

@Composable
private fun AnimatedGradientNavItem(
    spec: NavTabSpec,
    isSelected: Boolean,
    badgeCount: Int,
    gradientEnabled: Boolean,
    gradientColors: List<Color>,
    phaseProvider: () -> Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = SoundingThemeExtras.colors
    val label = stringResource(spec.labelRes)
    val contentDesc = stringResource(spec.contentDescRes)
    val interactionSource = remember { MutableInteractionSource() }

    val pillScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.90f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "nav_pill_scale"
    )

    val itemShape = RoundedCornerShape(16.dp)
    val haloColors = remember(gradientColors, extras.isDark) {
        val alpha = if (extras.isDark) 0.16f else 0.13f
        gradientColors.map { it.copy(alpha = alpha) }
    }
    val borderColors = remember(gradientColors, extras.isDark) {
        val alpha = if (extras.isDark) 0.45f else 0.40f
        gradientColors.map { it.copy(alpha = alpha) }
    }
    val activeLabelColor = if (extras.isDark) DarkInkCrisp else EmeraldHeaderStart
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(itemShape)
            .then(
                if (isSelected) {
                    Modifier.drawBehind {
                        val cornerPx = 16.dp.toPx()
                        if (gradientEnabled) {
                            val shift = phaseProvider()
                            val w = size.width
                            val h = size.height
                            val span = w * 2.2f
                            val offsetX = -w * 1.2f * shift

                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = haloColors,
                                    start = Offset(offsetX, 0f),
                                    end = Offset(offsetX + span, h)
                                ),
                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                            )
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = borderColors,
                                    start = Offset(offsetX, 0f),
                                    end = Offset(offsetX + span, h)
                                ),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        } else {
                            drawRoundRect(
                                color = extras.navIndicator,
                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                            )
                            drawRoundRect(
                                color = extras.sagePrimary.copy(alpha = 0.35f),
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = extras.emeraldAccent),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { selected = isSelected }
            .padding(horizontal = 3.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Active animated-gradient pill indicator behind the icon
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .graphicsLayer {
                    scaleX = if (isSelected) pillScale else 1f
                    scaleY = if (isSelected) pillScale else 1f
                }
                .clip(RoundedCornerShape(999.dp))
                .then(
                    if (isSelected) {
                        Modifier.drawBehind {
                            val radiusPx = size.height / 2f
                            if (gradientEnabled) {
                                val shift = phaseProvider()
                                val w = size.width
                                val h = size.height
                                val span = w * 2.2f
                                val offsetX = -w * 1.2f * shift
                                drawRoundRect(
                                    brush = Brush.linearGradient(
                                        colors = gradientColors,
                                        start = Offset(offsetX, 0f),
                                        end = Offset(offsetX + span, h * 0.7f)
                                    ),
                                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                                )
                            } else {
                                drawRoundRect(
                                    color = extras.sagePrimary,
                                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                                )
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            val iconTint = when {
                !isSelected -> inactiveColor
                gradientEnabled -> OnEmeraldDarkInk
                else -> extras.onSagePrimary
            }
            val iconVector = if (isSelected) spec.selectedIcon else spec.unselectedIcon

            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = if (isSelected) EmeraldHeaderStart else extras.sagePrimary,
                            contentColor = if (isSelected) AmberGoldBright else extras.onSagePrimary
                        ) {
                            Text(
                                text = badgeCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = contentDesc,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = iconVector,
                    contentDescription = contentDesc,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                letterSpacing = if (isSelected) 0.15.sp else 0.sp
            ),
            color = if (isSelected) activeLabelColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
