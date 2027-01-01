package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.audio.QuranReciter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.data.model.LastReadSurah
import com.example.data.repository.AppThemeMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.ArabicLineSpacing
import com.example.ui.theme.ArabicScriptFont
import com.example.ui.theme.DeenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Triggers crisp tactile feedback across Android versions when enabled, and stays strictly silent when disabled.
 */
fun performDeenHaptic(
    context: Context,
    view: View,
    enabled: Boolean,
    isComplete: Boolean = false
) {
    if (!enabled) return
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (isComplete) {
                    if (vibrator.hasAmplitudeControl()) {
                        VibrationEffect.createWaveform(
                            longArrayOf(0, 55, 50, 85),
                            intArrayOf(0, 220, 0, 255),
                            -1
                        )
                    } else {
                        VibrationEffect.createWaveform(longArrayOf(0, 55, 50, 85), -1)
                    }
                } else {
                    if (vibrator.hasAmplitudeControl()) {
                        VibrationEffect.createOneShot(28, 190)
                    } else {
                        VibrationEffect.createOneShot(28, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect, audioAttrs)
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isComplete) 120L else 28L)
            }
        } else {
            view.performHapticFeedback(
                if (isComplete) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    } catch (_: Exception) {
    }
}

/**
 * Clean, single-line native top bar without redundant subtitle clutter.
 */
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    containerColor: Color = DeenTheme.colors.background,
    showBack: Boolean = false,
    onBack: (() -> Unit)? = null,
    largeTitle: Boolean = false,
    showDivider: Boolean = false,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = DeenTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(
                    start = if (showBack) 4.dp else 20.dp,
                    end = 8.dp,
                    top = if (largeTitle) 10.dp else 4.dp,
                    bottom = if (largeTitle) 6.dp else 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBack && onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            Text(
                text = title,
                style = if (largeTitle) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (trailing != null) {
                trailing()
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
        }

        if (showDivider) {
            HairlineDivider()
        }
    }
}

/**
 * Crisp 0.5dp native list divider.
 */
@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = 0.5.dp,
        color = DeenTheme.colors.hairline
    )
}

/**
 * Filled tonal pill search bar inspired by native messaging & reader apps.
 */
@Composable
fun AppSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val fieldShape = RoundedCornerShape(14.dp)
    val searchBg = when {
        colors.isDark -> colors.card
        colors.isSepia -> colors.card
        else -> colors.card
    }
    val searchBorder = when {
        colors.isDark -> Color.White.copy(alpha = 0.12f)
        colors.isSepia -> colors.hairline.copy(alpha = 0.95f)
        else -> colors.hairline.copy(alpha = 0.85f)
    }
    val iconTint = if (colors.isDark) colors.textSecondary else colors.textTertiary
    val placeholderTint = colors.textSecondary.copy(alpha = if (colors.isDark) 0.78f else 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(fieldShape)
            .background(searchBg)
            .border(width = 0.8.dp, color = searchBorder, shape = fieldShape)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = placeholderTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.textPrimary
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_bar_input")
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.textTertiary.copy(alpha = 0.25f))
                        .clickable { onQueryChange("") }
                        .testTag("clear_search_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Clean native segmented control (like iOS/modern Android tabs).
 */
@Composable
fun SegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segment"
) {
    val colors = DeenTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.tonalFill)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Surface(
                onClick = { onSelect(index) },
                shape = RoundedCornerShape(8.dp),
                color = if (selected) colors.card else Color.Transparent,
                border = if (selected && colors.isSepia) {
                    BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.6f))
                } else null,
                shadowElevation = if (selected && !colors.isDark && !colors.isSepia) 0.5.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(42.dp)
                    .testTag("${testTagPrefix}_$index")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Subtle uppercase section label used above grouped lists (Settings, Home, Duas).
 */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 0.7.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = DeenTheme.colors.textTertiary,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
    )
}

/**
 * Clean borderless rounded container grouping native list rows together.
 */
@Composable
fun GroupedContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = DeenTheme.colors
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = colors.card,
        border = if (colors.isSepia) {
            BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.45f))
        } else null,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Compact anchored pill dropdown row matching native Settings & Reader typography controls.
 */
data class CompactDropdownOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val titleFontFamily: FontFamily? = null,
    val trailingPreview: String? = null,
    val trailingPreviewFont: FontFamily? = null,
    val testTag: String? = null
)

@Composable
fun <T> CompactDropdownRow(
    label: String,
    selectedText: String,
    options: List<CompactDropdownOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    selectedTextFontFamily: FontFamily? = null,
    horizontalPadding: Dp = 16.dp,
    minHeight: Dp = 56.dp,
    menuWidth: Dp = 248.dp,
    triggerTestTag: String? = null,
    menuTestTag: String? = null,
    selectedIconTagProvider: ((T) -> String)? = null,
    labelColor: Color = DeenTheme.colors.textPrimary,
    labelStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
) {
    val colors = DeenTheme.colors
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(if (triggerTestTag != null) Modifier.testTag(triggerTestTag) else Modifier)
            .clickable { expanded = true }
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = labelStyle,
            color = labelColor,
            modifier = Modifier.weight(1f)
        )

        Box {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.tonalFill
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedText,
                        fontFamily = selectedTextFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = colors.textPrimary
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = contentDescription,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true
                ),
                containerColor = colors.card,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .width(menuWidth)
                    .then(if (menuTestTag != null) Modifier.testTag(menuTestTag) else Modifier)
            ) {
                options.forEach { option ->
                    val isSelected = option.value == selectedValue
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.title,
                                        fontFamily = option.titleFontFamily,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 15.sp,
                                        color = if (isSelected) colors.accent else colors.textPrimary
                                    )
                                    if (!option.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary
                                        )
                                    }
                                }
                                if (!option.trailingPreview.isNullOrBlank()) {
                                    Text(
                                        text = option.trailingPreview,
                                        fontFamily = option.trailingPreviewFont,
                                        fontSize = 18.sp,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                }
                                if (isSelected) {
                                    val checkTag = selectedIconTagProvider?.invoke(option.value)
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected $label",
                                        tint = colors.accent,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .then(if (checkTag != null) Modifier.testTag(checkTag) else Modifier)
                                    )
                                }
                            }
                        },
                        onClick = {
                            expanded = false
                            scope.launch {
                                delay(90)
                                onSelect(option.value)
                            }
                        },
                        modifier = if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier
                    )
                }
            }
        }
    }
}

/**
 * Standard native row inside a GroupedContainer or flat list.
 */
@Composable
fun NativeListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color = DeenTheme.colors.accent,
    trailingText: String? = null,
    showChevron: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    testTag: String? = null
) {
    val colors = DeenTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(leadingTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = leadingTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        } else {
            if (!trailingText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textTertiary
                )
            }
            if (showChevron) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Crisp RTL Arabic text renderer using the user's selected bundled Qur'anic script font.
 */
@Composable
fun ArabicText(
    text: String,
    fontSize: TextUnit = 26.sp,
    color: Color = DeenTheme.colors.textPrimary,
    textAlign: TextAlign = TextAlign.End,
    modifier: Modifier = Modifier,
    lineHeightMultiplier: Float = DeenTheme.arabicLineSpacing
) {
    Text(
        text = text,
        fontFamily = DeenTheme.arabicFont,
        fontSize = fontSize,
        lineHeight = (fontSize.value * lineHeightMultiplier).sp,
        color = color,
        textAlign = textAlign,
        style = MaterialTheme.typography.bodyLarge.copy(
            textDirection = TextDirection.Rtl
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Minimal empty state placeholder.
 */
@Composable
fun EmptyPlaceholder(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textTertiary.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

private val RubElHizbVertices = listOf(
    18f to 2.5f,
    22.54f to 7.04f,
    28.96f to 7.04f,
    28.96f to 13.46f,
    33.5f to 18f,
    28.96f to 22.54f,
    28.96f to 28.96f,
    22.54f to 28.96f,
    18f to 33.5f,
    13.46f to 28.96f,
    7.04f to 28.96f,
    7.04f to 22.54f,
    2.5f to 18f,
    7.04f to 13.46f,
    7.04f to 7.04f,
    13.46f to 7.04f
)

/**
 * Geometric 8-point Rub el Hizb Surah number badge matching the web app's emblem.
 */
@Composable
fun RubElHizbStarBadge(
    number: Int,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 46.dp
) {
    val colors = DeenTheme.colors
    val fontSize = when {
        number >= 100 -> (badgeSize.value * 0.25f).sp
        number >= 10 -> (badgeSize.value * 0.29f).sp
        else -> (badgeSize.value * 0.32f).sp
    }

    Box(
        modifier = modifier
            .size(badgeSize)
            .testTag("surah_star_badge_$number"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val scale = size.minDimension / 36f
            val path = Path().apply {
                RubElHizbVertices.forEachIndexed { index, (vx, vy) ->
                    val px = vx * scale
                    val py = vy * scale
                    if (index == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(
                path = path,
                color = colors.accentSoft
            )
            drawPath(
                path = path,
                color = colors.accent,
                style = Stroke(
                    width = 1.3f * scale,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawCircle(
                color = colors.accent.copy(alpha = 0.45f),
                radius = 9.5f * scale,
                center = Offset(18f * scale, 18f * scale),
                style = Stroke(
                    width = 0.75f * scale,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(2f * scale, 1.5f * scale),
                        0f
                    )
                )
            )
        }
        Text(
            text = "$number",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                lineHeight = fontSize
            ),
            color = colors.textPrimary,
            maxLines = 1
        )
    }
}

/**
 * Shared modern Continue Reciting card used identically on both Home and Qur'an screens.
 */
@Composable
fun ContinueRecitingCard(
    item: LastReadSurah,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "continue_reciting_card"
) {
    val colors = DeenTheme.colors
    val totalAyahs = item.numberOfAyahs.coerceAtLeast(1)
    val currentAyah = item.lastAyah.coerceIn(1, totalAyahs)
    val progress = (currentAyah.toFloat() / totalAyahs.toFloat()).coerceIn(0.04f, 1f)

    val hasPageInfo = item.lastPage > 0
    val subtitleText = if (hasPageInfo) {
        "Page ${item.lastPage} · Verse $currentAyah of $totalAyahs"
    } else {
        "Surah ${item.surahNumber} · Verse $currentAyah of $totalAyahs"
    }
    val footerLeftText = "Stopped at ${item.surahNumber}:$currentAyah"
    val footerRightText = if (hasPageInfo) {
        "Page ${item.lastPage} / ${item.totalPages.coerceAtLeast(604)}"
    } else {
        "$currentAyah / $totalAyahs"
    }

    GroupedContainer(
        cornerRadius = 20.dp,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RubElHizbStarBadge(
                    number = item.surahNumber,
                    badgeSize = 48.dp
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONTINUE RECITING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.accent
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = item.englishName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume reading",
                        tint = colors.onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.tonalFill)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = footerLeftText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textSecondary
                )
                Text(
                    text = footerRightText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textTertiary
                )
            }
        }
    }
}

/**
 * Centered Rub el Hizb glyph (۞) flanked by tapering antique-gold hairline dividers.
 */
@Composable
fun VerseOrnamentDivider(
    modifier: Modifier = Modifier
) {
    val accent = DeenTheme.colors.accent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("verse_ornament_divider"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(1.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = 0.55f))
                    )
                )
        )
        Text(
            text = "۞",
            color = accent.copy(alpha = 0.85f),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(1.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
    }
}

/**
 * Clean Telegram-style pill toggle switch with smooth animated thumb and 48dp touch target.
 */
@Composable
fun TelegramToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = DeenTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.tonalFill,
        animationSpec = tween(durationMillis = 160),
        label = "tg_switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.card else colors.textSecondary,
        animationSpec = tween(durationMillis = 160),
        label = "tg_switch_thumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tg_switch_offset"
    )
    val borderColor = if (checked) Color.Transparent else colors.hairline

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .size(width = 48.dp, height = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 46.dp, height = 26.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(width = 1.dp, color = borderColor, shape = CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) colors.onAccent else thumbColor)
            )
        }
    }
}

/**
 * Material 3 slider preserving full track proportions while removing the trailing stop dot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val sliderColors = SliderDefaults.colors(
        thumbColor = colors.accent,
        activeTrackColor = colors.accent,
        inactiveTrackColor = colors.tonalFill,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent
    )
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = sliderColors,
        track = { sliderState ->
            SliderDefaults.Track(
                sliderState = sliderState,
                colors = sliderColors,
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp
            )
        },
        modifier = modifier
    )
}

/**
 * Shared reading typography & appearance bottom sheet used by both Surah Reader and Dua Reader.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderTypographySheet(
    onDismiss: () -> Unit,
    themeMode: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    arabicSize: Float,
    onArabicSizeChange: (Float) -> Unit,
    translationSize: Float,
    onTranslationSizeChange: (Float) -> Unit,
    showTransliteration: Boolean,
    onShowTransliterationChange: (Boolean) -> Unit,
    showTranslation: Boolean,
    onShowTranslationChange: (Boolean) -> Unit,
    isMushafMode: Boolean? = null,
    onSelectMushafMode: ((Boolean) -> Unit)? = null,
    selectedReciter: QuranReciter? = null,
    onSelectReciter: ((QuranReciter) -> Unit)? = null,
    arabicScriptFont: ArabicScriptFont? = null,
    onSelectArabicScriptFont: ((ArabicScriptFont) -> Unit)? = null,
    arabicLineSpacing: ArabicLineSpacing? = null,
    onSelectArabicLineSpacing: ((ArabicLineSpacing) -> Unit)? = null,
    readingTipTitle: String? = null,
    readingTipBody: String? = null
) {
    val colors = DeenTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.textPrimary,
        modifier = Modifier.testTag("reader_typography_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Reading",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )

            SegmentedSwitch(
                options = AppThemeMode.entries.map { it.label },
                selectedIndex = AppThemeMode.entries.indexOf(themeMode),
                onSelect = { idx -> onSelectTheme(AppThemeMode.entries[idx]) },
                testTagPrefix = "reader_theme"
            )

            if (isMushafMode != null && onSelectMushafMode != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.tonalFill)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReadingStyleOptionButton(
                        label = "Verse by verse",
                        icon = Icons.Outlined.ViewAgenda,
                        selected = !isMushafMode,
                        onClick = { onSelectMushafMode(false) },
                        testTag = "reader_style_0",
                        modifier = Modifier.weight(1f)
                    )
                    ReadingStyleOptionButton(
                        label = "Qur'an mode",
                        icon = Icons.Outlined.AutoStories,
                        selected = isMushafMode,
                        onClick = { onSelectMushafMode(true) },
                        testTag = "reader_style_1",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!readingTipTitle.isNullOrBlank() && !readingTipBody.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (colors.isDark) colors.tonalFill else colors.accentSoft.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = 0.6.dp,
                        color = if (colors.isDark) colors.hairline else colors.accent.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_tracking_tip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "Stopping place flag",
                            tint = colors.accent,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = readingTipTitle,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = readingTipBody,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                ),
                                color = colors.textPrimary.copy(alpha = if (colors.isDark) 0.88f else 0.82f)
                            )
                        }
                    }
                }
            }

            if (selectedReciter != null && onSelectReciter != null) {
                CompactDropdownRow(
                    label = "Reciter",
                    selectedText = selectedReciter.displayName,
                    options = QuranReciter.entries.map { reciter ->
                        CompactDropdownOption(
                            value = reciter,
                            title = reciter.displayName,
                            subtitle = reciter.styleLabel,
                            testTag = "reciter_option_${reciter.id}"
                        )
                    },
                    selectedValue = selectedReciter,
                    onSelect = onSelectReciter,
                    contentDescription = "Select reciter",
                    horizontalPadding = 0.dp,
                    minHeight = 46.dp,
                    menuWidth = 264.dp,
                    triggerTestTag = "reader_reciter_button",
                    menuTestTag = "reader_reciter_dropdown",
                    labelColor = colors.textSecondary,
                    labelStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
            }

            if (arabicScriptFont != null && onSelectArabicScriptFont != null) {
                CompactDropdownRow(
                    label = "Script",
                    selectedText = arabicScriptFont.displayName,
                    options = ArabicScriptFont.entries.map { script ->
                        CompactDropdownOption(
                            value = script,
                            title = script.displayName,
                            subtitle = script.styleTag,
                            trailingPreview = script.sampleArabic,
                            trailingPreviewFont = script.fontFamily,
                            testTag = "reader_script_option_${script.name.lowercase()}"
                        )
                    },
                    selectedValue = arabicScriptFont,
                    onSelect = onSelectArabicScriptFont,
                    contentDescription = "Select script",
                    horizontalPadding = 0.dp,
                    minHeight = 46.dp,
                    menuWidth = 256.dp,
                    triggerTestTag = "reader_script_dropdown_trigger",
                    menuTestTag = "reader_script_dropdown_menu",
                    labelColor = colors.textSecondary,
                    labelStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
            }

            if (arabicLineSpacing != null && onSelectArabicLineSpacing != null) {
                CompactDropdownRow(
                    label = "Line spacing",
                    selectedText = arabicLineSpacing.label,
                    options = ArabicLineSpacing.entries.map { spacing ->
                        CompactDropdownOption(
                            value = spacing,
                            title = spacing.label,
                            subtitle = spacing.styleTag,
                            testTag = "reader_line_spacing_option_${spacing.name.lowercase()}"
                        )
                    },
                    selectedValue = arabicLineSpacing,
                    onSelect = onSelectArabicLineSpacing,
                    contentDescription = "Select line spacing",
                    horizontalPadding = 0.dp,
                    minHeight = 46.dp,
                    menuWidth = 220.dp,
                    triggerTestTag = "reader_line_spacing_dropdown_trigger",
                    menuTestTag = "reader_line_spacing_dropdown_menu",
                    labelColor = colors.textSecondary,
                    labelStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
            }

            HairlineDivider()

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Arabic size",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "${arabicSize.toInt()}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary
                    )
                }
                CleanSlider(
                    value = arabicSize,
                    onValueChange = onArabicSizeChange,
                    valueRange = 20f..40f,
                    modifier = Modifier.testTag("reader_arabic_size_slider")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Translation size",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "${translationSize.toInt()}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.textPrimary
                    )
                }
                CleanSlider(
                    value = translationSize,
                    onValueChange = onTranslationSizeChange,
                    valueRange = 13f..22f,
                    modifier = Modifier.testTag("reader_translation_size_slider")
                )
            }

            HairlineDivider()

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transliteration",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary
                    )
                    TelegramToggleSwitch(
                        checked = showTransliteration,
                        onCheckedChange = onShowTransliterationChange,
                        testTag = "reader_toggle_transliteration"
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Translation",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary
                    )
                    TelegramToggleSwitch(
                        checked = showTranslation,
                        onCheckedChange = onShowTranslationChange,
                        testTag = "reader_toggle_translation"
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadingStyleOptionButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) colors.card else Color.Transparent,
        border = if (selected && colors.isSepia) {
            BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.6f))
        } else null,
        shadowElevation = if (selected && !colors.isDark && !colors.isSepia) 0.5.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(42.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.textPrimary else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
