package com.anfaro.courier.core.designsystem.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.anfaro.courier.core.designsystem.theme.CourierMotion
import com.anfaro.courier.core.designsystem.theme.LocalCourierTokens

/**
 * Brand mark replicating the web Logo component: three speed lines beside a
 * gradient hexagon with facet strokes.
 */
@Composable
fun CourierLogo(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 34.dp) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier = modifier.size(size)) {
        val scale = this.size.width / 40f
        fun p(x: Float, y: Float) = Offset(x * scale, y * scale)

        // Speed lines (left)
        val lineColors = listOf(
            scheme.primary.copy(alpha = 0.45f),
            scheme.primary.copy(alpha = 0.65f),
            scheme.primary.copy(alpha = 0.85f),
        )
        val lines = listOf(
            4f to 14f to (12f to 14f),
            2f to 20f to (10f to 20f),
            5f to 26f to (13f to 26f),
        )
        lines.forEachIndexed { index, (start, end) ->
            drawLine(
                color = lineColors[index],
                start = p(start.first, start.second),
                end = p(end.first, end.second),
                strokeWidth = 3f * scale,
                cap = StrokeCap.Round,
            )
        }

        // Hexagon body with blue-to-indigo gradient
        val hexagon = Path().apply {
            moveTo(p(18f, 12f).x, p(18f, 12f).y)
            lineTo(p(28f, 8f).x, p(28f, 8f).y)
            lineTo(p(38f, 12f).x, p(38f, 12f).y)
            lineTo(p(38f, 28f).x, p(38f, 28f).y)
            lineTo(p(28f, 32f).x, p(28f, 32f).y)
            lineTo(p(18f, 28f).x, p(18f, 28f).y)
            close()
        }
        drawPath(
            path = hexagon,
            brush = Brush.linearGradient(
                colors = listOf(scheme.primary, scheme.tertiary),
                start = p(18f, 8f),
                end = p(38f, 32f),
            ),
        )

        // Facet strokes
        val facet = Path().apply {
            moveTo(p(18f, 12f).x, p(18f, 12f).y)
            lineTo(p(28f, 16f).x, p(28f, 16f).y)
            lineTo(p(38f, 12f).x, p(38f, 12f).y)
        }
        drawPath(
            path = facet,
            color = Color.White.copy(alpha = 0.4f),
            style = Stroke(width = 1.5f * scale),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.4f),
            start = p(28f, 16f),
            end = p(28f, 32f),
            strokeWidth = 1.5f * scale,
        )
    }
}

@Composable
fun courierFieldColors(): TextFieldColors {
    val tokens = LocalCourierTokens.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = tokens.inputBg,
        unfocusedContainerColor = tokens.inputBg,
        disabledContainerColor = tokens.inputBg,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = tokens.cardBorder,
        disabledBorderColor = tokens.cardBorder,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedLabelColor = tokens.textSecondary,
        unfocusedLabelColor = tokens.textSecondary,
        focusedPlaceholderColor = tokens.textSecondary.copy(alpha = 0.55f),
        unfocusedPlaceholderColor = tokens.textSecondary.copy(alpha = 0.55f),
    )
}

/**
 * Pill search field matching the web header-search / gallery search style:
 * fully rounded, soft input background, subtle ring, inner shadow feel.
 */
@Composable
fun CourierSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    val tokens = LocalCourierTokens.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = singleLine,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = tokens.inputBg,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContainerColor = tokens.inputBg,
            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
            unfocusedBorderColor = tokens.cardBorder,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary,
            focusedPlaceholderColor = tokens.textSecondary.copy(alpha = 0.5f),
            unfocusedPlaceholderColor = tokens.textSecondary.copy(alpha = 0.5f),
        ),
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = tokens.textSecondary,
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        tint = tokens.textSecondary,
                    )
                }
            }
        },
    )
}

/**
 * Sub-page header matching the web PageHeader: translucent bar with a
 * circular glass back button and an extrabold 15sp title.
 */
@Composable
fun CourierPageHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalCourierTokens.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronLeft,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

data class CourierBottomNavItem(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
)

private val NAV_LABEL_MEASURE_STYLE = TextStyle(
    fontSize = androidx.compose.ui.unit.TextUnit(12.5f, androidx.compose.ui.unit.TextUnitType.Sp),
    fontWeight = FontWeight.ExtraBold,
)

/**
 * Fits a nav label into its slot: returns (selected font size sp, chip
 * width dp). The chip widens to the measured label (+24dp padding)
 * up to the slot cap (slot - 8dp); if the label still does not fit
 * (narrow multi-tab slots), the selected font shrinks proportionally
 * (floor 9.5sp) instead of spilling outside the chip.
 */
internal fun navLabelFit(measuredWidthDp: Float, slotWidthDp: Float): Pair<Float, Float> {
    val maxChip = (slotWidthDp - 8f).coerceAtLeast(48f)
    val desired = measuredWidthDp + 24f
    if (desired <= maxChip) {
        return 12.5f to desired.coerceAtLeast(52f).coerceAtMost(maxChip)
    }
    val available = (maxChip - 24f).coerceAtLeast(24f)
    val scale = if (measuredWidthDp > 0f) available / measuredWidthDp else 1f
    val size = (12.5f * scale).coerceIn(9.5f, 12.5f)
    return size to maxChip
}

/**
 * Material You floating bottom navigation: a pill-shaped tonal bar meant
 * to float over content (caller handles outer margins / nav-bar inset).
 * Slides down and fades out when [visible] is false (auto-hide on scroll).
 * Items keep the sliding M3 indicator pill and spring icon scaling.
 */
@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun CourierBottomNav(
    items: List<CourierBottomNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
) {
    val tokens = LocalCourierTokens.current
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        scrollBehavior = scrollBehavior,
        contentPadding = PaddingValues(0.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) {
            val itemWidth = maxWidth / items.size
            // Chip sized to the measured selected label (see navLabelFit)
            // so long labels like "Salary breakdown" stay inside it;
            // width and offset animate together with the slide spring.
            val density = LocalDensity.current
            val textMeasurer = rememberTextMeasurer()
            val selectedItem = items[selectedIndex.coerceIn(items.indices)]
            val measuredWidthDp = with(density) {
                textMeasurer.measure(selectedItem.label, NAV_LABEL_MEASURE_STYLE)
                    .size.width.toDp().value
            }
            val (fittedLabelSize, fittedChipWidthDp) = navLabelFit(measuredWidthDp, itemWidth.value)
            val fittedChipWidth = fittedChipWidthDp.dp
            val animatedChipWidth by animateDpAsState(
                targetValue = fittedChipWidth,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessHigh,
                ),
                label = "bottom-nav-chip-width",
            )
            val pillOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex + (itemWidth - fittedChipWidth) / 2,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessHigh,
                ),
                label = "bottom-nav-pill",
            )
            // Selected chip: encloses the item's icon AND label (the
            // item column is centered in the 64dp bar, icon ~y12-36 and
            // label ~y36-52, so a 52dp chip at y=6 covers both), sliding
            // between tabs with spring physics.
            Box(
                modifier = Modifier
                    .offset(x = pillOffset, y = 6.dp)
                    .width(animatedChipWidth)
                    .height(52.dp)
                    .background(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(16.dp),
                    ),
            )
            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.1f else 1f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessHigh,
                        ),
                        label = "bottom-nav-icon-$index",
                    )
                    // Selected label grows and strengthens alongside the
                    // icon scale; unselected stay small/medium so the
                    // current tab reads from its text, not just the pill.
                    val labelFontSize by animateFloatAsState(
                        targetValue = if (selected) fittedLabelSize else 11f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessHigh,
                        ),
                        label = "bottom-nav-label-$index",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                        ) {
                            androidx.compose.material3.BadgedBox(
                                badge = {
                                    if (item.badgeCount > 0) {
                                        androidx.compose.material3.Badge {
                                            Text(
                                                text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                            )
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    modifier = Modifier.size(24.dp),
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                        Text(
                            text = item.label,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = androidx.compose.ui.unit.TextUnit(labelFontSize, androidx.compose.ui.unit.TextUnitType.Sp),
                            lineHeight = androidx.compose.ui.unit.TextUnit(labelFontSize + 3f, androidx.compose.ui.unit.TextUnitType.Sp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pill button matching the web `.btn-primary`: fully rounded, bold 14sp,
 * blue-600 fill with soft blue shadow, tactile scale-0.9 press.
 */
@Composable
fun CourierButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessHigh),
        label = "courier-button-press",
    )
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Pill outline button matching the web `.btn-outline`: glass card fill,
 * hairline border, tactile press scale.
 */
@Composable
fun CourierOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tokens = LocalCourierTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessHigh),
        label = "courier-outline-button-press",
    )
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = tokens.textPrimary,
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Navigation rail for medium/expanded windows (skill: adaptive layouts).
 * Mirrors the bottom nav visuals: a chip enclosing the selected item's
 * icon and label, spring icon scaling, optional badges. [header] and
 * [footer] slots host the logo and avatar.
 */
@Composable
fun CourierNavigationRail(
    items: List<CourierBottomNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val tokens = LocalCourierTokens.current
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(80.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        header?.invoke()
        Spacer(modifier = Modifier.height(24.dp))
        val railTextMeasurer = rememberTextMeasurer()
        val railDensity = LocalDensity.current
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.1f else 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessHigh,
                ),
                label = "rail-icon-$index",
            )
            // Mirrors the bottom-nav label fit (see CourierBottomNav):
            // chip widens to the measured label within the 80dp rail,
            // selected font shrinks instead of overflowing.
            val railMeasuredWidthDp = with(railDensity) {
                railTextMeasurer.measure(item.label, NAV_LABEL_MEASURE_STYLE)
                    .size.width.toDp().value
            }
            val (railFittedSize, railFittedChipDp) = navLabelFit(railMeasuredWidthDp, 80f)
            val railLabelFontSize by animateFloatAsState(
                targetValue = if (selected) railFittedSize else 11f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessHigh,
                ),
                label = "rail-label-$index",
            )
            val railChipWidth by animateDpAsState(
                targetValue = railFittedChipDp.dp,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessHigh,
                ),
                label = "rail-chip-$index",
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Chip encloses icon + label for the selected item,
                // mirroring CourierBottomNav. Same size when unselected
                // (transparent), so item alignment never shifts.
                Column(
                    modifier = Modifier
                        .width(railChipWidth)
                        .background(
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                    ) {
                        androidx.compose.material3.BadgedBox(
                            badge = {
                                if (item.badgeCount > 0) {
                                    androidx.compose.material3.Badge {
                                        Text(
                                            text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                        )
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(24.dp),
                                tint = if (selected) {
                                    tokens.textPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Text(
                        text = item.label,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        fontSize = androidx.compose.ui.unit.TextUnit(railLabelFontSize, androidx.compose.ui.unit.TextUnitType.Sp),
                        lineHeight = androidx.compose.ui.unit.TextUnit(railLabelFontSize + 3f, androidx.compose.ui.unit.TextUnitType.Sp),
                        color = if (selected) {
                            tokens.textPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        footer?.invoke()
    }
}
