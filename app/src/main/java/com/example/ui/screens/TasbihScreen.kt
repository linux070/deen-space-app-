package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.TasbihPreset
import com.example.ui.components.AppTopBar
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SectionHeader
import com.example.ui.components.performDeenHaptic
import com.example.ui.theme.DeenTheme
import com.example.ui.viewmodel.DeenViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val QuickTargets = listOf(33, 99, 100, 1000)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
    viewModel: DeenViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = DeenTheme.colors
    val scope = rememberCoroutineScope()

    val allPresets by viewModel.allTasbihPresets.collectAsState()
    val customPresets by viewModel.customTasbihPresets.collectAsState()
    val preset = viewModel.selectedTasbihPreset.value
    val count = viewModel.tasbihCount.value
    val target = viewModel.tasbihTarget.value
    val laps = viewModel.tasbihLaps.value
    val total = viewModel.tasbihTotal.value
    val hapticEnabled by viewModel.hapticFeedback.collectAsState()
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()

    DisposableEffect(view, keepScreenOn) {
        val prev = view.keepScreenOn
        if (keepScreenOn) view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = prev
        }
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showTargetSheet by remember { mutableStateOf(false) }
    var showPresetPickerSheet by remember { mutableStateOf(false) }
    var showCreateCustomSheet by remember { mutableStateOf(false) }

    var customTargetInput by remember { mutableStateOf(target.toString()) }
    var newDhikrName by remember { mutableStateOf("") }
    var newDhikrArabic by remember { mutableStateOf("") }
    var newDhikrMeaning by remember { mutableStateOf("") }
    var newDhikrTarget by remember { mutableStateOf("33") }
    var newDhikrError by remember { mutableStateOf(false) }

    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "tasbih_press_scale"
    )

    val progress = if (target > 0) (count.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tasbih_ring_progress"
    )

    fun triggerHaptic(isLapComplete: Boolean) {
        performDeenHaptic(context, view, hapticEnabled, isLapComplete)
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.hairline,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.textSecondary,
        cursorColor = colors.accent,
        focusedContainerColor = colors.tonalFill.copy(alpha = 0.45f),
        unfocusedContainerColor = colors.tonalFill.copy(alpha = 0.35f)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("tasbih_screen_content")
    ) {
        AppTopBar(
            title = "Tasbih",
            largeTitle = true,
            containerColor = colors.background,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            customTargetInput = target.toString()
                            showTargetSheet = true
                        },
                        modifier = Modifier.testTag("tasbih_target_action")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Set target",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("tasbih_more_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More Tasbih options",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            properties = PopupProperties(
                                focusable = true,
                                dismissOnBackPress = true,
                                dismissOnClickOutside = true
                            ),
                            containerColor = colors.card,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .width(220.dp)
                                .testTag("tasbih_more_dropdown")
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Create custom dhikr",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.textPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    scope.launch {
                                        delay(70)
                                        newDhikrName = ""
                                        newDhikrArabic = ""
                                        newDhikrMeaning = ""
                                        newDhikrTarget = "33"
                                        newDhikrError = false
                                        showCreateCustomSheet = true
                                    }
                                },
                                modifier = Modifier.testTag("tasbih_create_custom_menu_item")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Zikr list",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.textPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    scope.launch {
                                        delay(70)
                                        showPresetPickerSheet = true
                                    }
                                },
                                modifier = Modifier.testTag("tasbih_all_presets_menu_item")
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Haptic feedback",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = colors.textPrimary
                                        )
                                        if (hapticEnabled) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Enabled",
                                                tint = colors.accent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Vibration,
                                        contentDescription = null,
                                        tint = if (hapticEnabled) colors.accent else colors.textTertiary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    viewModel.setHapticFeedback(!hapticEnabled)
                                },
                                modifier = Modifier.testTag("tasbih_haptic_menu_item")
                            )
                        }
                    }
                }
            }
        )

        // Uniform, theme-aware zikr chip bar (text-only "All" + zikr items)
        val unselectedChipColor = if (colors.isDark) colors.tonalFill else colors.card
        val unselectedChipBorder = colors.hairline.copy(
            alpha = when {
                colors.isSepia -> 0.85f
                colors.isDark -> 0.65f
                else -> 0.55f
            }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "all_presets_chip") {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showPresetPickerSheet = true }
                        .testTag("tasbih_all_presets_chip")
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = unselectedChipColor,
                        border = BorderStroke(0.7.dp, unselectedChipBorder)
                    ) {
                        Text(
                            text = "All",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.1.sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            items(allPresets, key = { it.id }) { item ->
                val selected = item.id == preset.id
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.selectTasbihPreset(item) }
                        .testTag("tasbih_preset_${item.id}")
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.accentSoft else unselectedChipColor,
                        border = BorderStroke(
                            width = if (selected) 1.dp else 0.7.dp,
                            color = if (selected) {
                                colors.accent.copy(alpha = if (colors.isDark) 0.65f else 0.50f)
                            } else {
                                unselectedChipBorder
                            }
                        )
                    ) {
                        Text(
                            text = item.transliteration,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                letterSpacing = 0.1.sp
                            ),
                            color = if (selected) colors.accent else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Main calm tap canvas & balanced controls
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.55f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isPressed = true
                        scope.launch {
                            delay(80)
                            isPressed = false
                        }
                        val reached = viewModel.incrementTasbih()
                        triggerHaptic(reached)
                    }
                    .padding(horizontal = 32.dp, vertical = 8.dp)
                    .testTag("tasbih_counter_button"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (preset.arabicLabel.isNotBlank()) {
                    Text(
                        text = preset.arabicLabel,
                        fontFamily = DeenTheme.arabicFont,
                        fontSize = 34.sp,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Text(
                        text = preset.transliteration,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (preset.meaning.isNotBlank()) {
                    Text(
                        text = preset.meaning,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 20.sp
                        ),
                        color = colors.textTertiary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Layered geometric mandala counter with outer sweeping arc & illuminating bead dots
                val mandalaPreviewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_tasbih_mandala_clean_1798797277990)
                } else {
                    null
                }
                val beadCount = target.coerceIn(1, 33)
                val litBeads = if (target <= 33) {
                    count.coerceIn(0, beadCount)
                } else {
                    ((progress * beadCount) + 0.001f).toInt().coerceIn(0, beadCount)
                }
                val outerRingBezel = if (colors.isDark) Color(0xFF34383B) else colors.hairline.copy(alpha = 0.9f)
                val trackColor = if (colors.isDark) Color(0xFF1E2D28) else colors.tonalFill
                val unlitDotColor = if (colors.isDark) Color(0xFF181E1C) else colors.textTertiary.copy(alpha = 0.28f)
                val goldDotColor = Color(0xFFF0C975)
                val discScrimColor = if (colors.isDark) {
                    Color(0xFF1E2322).copy(alpha = 0.56f)
                } else if (colors.isSepia) {
                    Color(0xFFE7DAC0).copy(alpha = 0.62f)
                } else {
                    Color(0xFFF0F2F5).copy(alpha = 0.72f)
                }

                Box(
                    modifier = Modifier
                        .size(252.dp)
                        .scale(scale),
                    contentAlignment = Alignment.Center
                ) {
                    // Carved geometric mandala artwork clipped neatly inside the dial disc
                    AsyncImage(
                        model = R.drawable.img_tasbih_mandala_clean_1798797277990,
                        contentDescription = null,
                        placeholder = mandalaPreviewPainter,
                        error = mandalaPreviewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(204.dp)
                            .clip(CircleShape)
                    )

                    // Soft matte scrim + subtle center halo so existing typography stays crisp across all themes
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .clip(CircleShape)
                            .background(discScrimColor)
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val minDim = size.minDimension

                        // Outer matte bezel frame
                        val bezelStroke = 10.dp.toPx()
                        val bezelRadius = (minDim - bezelStroke) / 2f
                        drawCircle(
                            color = outerRingBezel,
                            radius = bezelRadius,
                            center = center,
                            style = Stroke(width = bezelStroke)
                        )

                        // Progress arc track & sweeping accent arc
                        val arcStroke = 9.dp.toPx()
                        val arcInset = bezelStroke + arcStroke / 2f + 1.dp.toPx()
                        val arcSize = Size(minDim - arcInset * 2f, minDim - arcInset * 2f)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                        )
                        if (animatedProgress > 0f) {
                            drawArc(
                                color = colors.accent,
                                startAngle = -90f,
                                sweepAngle = animatedProgress * 360f,
                                useCenter = false,
                                topLeft = Offset(arcInset, arcInset),
                                size = arcSize,
                                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                            )
                        }

                        // Ring of layered bead dots illuminating one by one around the dial
                        val beadRingRadius = minDim / 2f - bezelStroke - arcStroke - 11.dp.toPx()
                        val unlitRadius = 2.6.dp.toPx()
                        val litRadius = 3.5.dp.toPx()
                        for (i in 0 until beadCount) {
                            val angleRad = ((-90.0 + (360.0 / beadCount) * i) * PI / 180.0)
                            val dotCenter = Offset(
                                x = center.x + (beadRingRadius * cos(angleRad)).toFloat(),
                                y = center.y + (beadRingRadius * sin(angleRad)).toFloat()
                            )
                            val isLit = i < litBeads
                            if (isLit) {
                                drawCircle(
                                    color = goldDotColor.copy(alpha = 0.28f),
                                    radius = litRadius * 1.7f,
                                    center = dotCenter
                                )
                            }
                            drawCircle(
                                color = if (isLit) goldDotColor else unlitDotColor,
                                radius = if (isLit) litRadius else unlitRadius,
                                center = dotCenter
                            )
                        }
                    }

                    // Existing counting typography preserved unchanged per user request
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 62.sp,
                                lineHeight = 68.sp,
                                fontWeight = FontWeight.Light,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "of $target",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier.testTag("tasbih_target_label")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Reset button placed neatly beneath the counter ring
            Surface(
                onClick = { showResetDialog = true },
                shape = CircleShape,
                color = colors.tonalFill,
                border = if (colors.isSepia) {
                    BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.7f))
                } else null,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("tasbih_reset_action")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reset counter",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Balanced Rounds & Total capsule card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.tonalFill.copy(alpha = if (colors.isDark) 0.55f else 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatItem(label = "Rounds", value = "$laps")
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(28.dp)
                            .background(colors.hairline)
                    )
                    StatItem(label = "Total", value = "$total")
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }

    // Reset confirmation dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Reset counter?") },
            text = { Text("Current count and rounds will return to zero.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetTasbih()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("tasbih_reset_confirm")
                ) {
                    Text("Reset", color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Modern rounded Target bottom sheet with quick chips
    if (showTargetSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTargetSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card,
            contentColor = colors.textPrimary,
            modifier = Modifier.testTag("tasbih_target_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Set target",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTargets.forEach { presetNum ->
                        val isActive = customTargetInput == presetNum.toString()
                        Surface(
                            onClick = { customTargetInput = presetNum.toString() },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActive) colors.accentSoft else colors.tonalFill,
                            border = if (isActive) {
                                BorderStroke(1.dp, colors.accent.copy(alpha = 0.65f))
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tasbih_quick_target_$presetNum")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$presetNum",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isActive) colors.accent else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customTargetInput,
                    onValueChange = { customTargetInput = it.filter(Char::isDigit).take(4) },
                    label = { Text("Custom count") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbih_target_input")
                )

                Button(
                    onClick = {
                        customTargetInput.toIntOrNull()?.takeIf { it > 0 }?.let {
                            viewModel.setCustomTarget(it)
                        }
                        showTargetSheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("tasbih_target_save_button")
                ) {
                    Text(
                        text = "Save target",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }

    // All Presets picker bottom sheet (built-in + custom with delete)
    if (showPresetPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPresetPickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card,
            contentColor = colors.textPrimary,
            modifier = Modifier.testTag("tasbih_preset_picker_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Zikr list",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    TextButton(
                        onClick = {
                            showPresetPickerSheet = false
                            newDhikrName = ""
                            newDhikrArabic = ""
                            newDhikrMeaning = ""
                            newDhikrTarget = "33"
                            newDhikrError = false
                            showCreateCustomSheet = true
                        },
                        modifier = Modifier.testTag("tasbih_sheet_new_custom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    items(viewModel.tasbihPresets, key = { "builtin_${it.id}" }) { item ->
                        PresetSheetRow(
                            item = item,
                            selected = item.id == preset.id,
                            onSelect = {
                                viewModel.selectTasbihPreset(item)
                                showPresetPickerSheet = false
                            },
                            onDelete = null
                        )
                        HairlineDivider(startIndent = 12.dp, endIndent = 12.dp)
                    }

                    if (customPresets.isNotEmpty()) {
                        item(key = "custom_header") {
                            Spacer(modifier = Modifier.height(14.dp))
                            SectionHeader(text = "Custom")
                        }
                        items(customPresets, key = { "custom_${it.id}" }) { item ->
                            PresetSheetRow(
                                item = item,
                                selected = item.id == preset.id,
                                onSelect = {
                                    viewModel.selectTasbihPreset(item)
                                    showPresetPickerSheet = false
                                },
                                onDelete = { viewModel.deleteCustomTasbihPreset(item.id) }
                            )
                            HairlineDivider(startIndent = 12.dp, endIndent = 12.dp)
                        }
                    }
                }
            }
        }
    }

    // Create custom dhikr bottom sheet
    if (showCreateCustomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateCustomSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card,
            contentColor = colors.textPrimary,
            modifier = Modifier.testTag("tasbih_create_custom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Create custom dhikr",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )

                OutlinedTextField(
                    value = newDhikrName,
                    onValueChange = {
                        newDhikrName = it
                        if (newDhikrError && it.isNotBlank()) newDhikrError = false
                    },
                    label = { Text("Title / Transliteration") },
                    isError = newDhikrError,
                    supportingText = if (newDhikrError) {
                        { Text("Please enter a dhikr name") }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dhikr_name_input")
                )

                OutlinedTextField(
                    value = newDhikrArabic,
                    onValueChange = { newDhikrArabic = it },
                    label = { Text("Arabic text (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dhikr_arabic_input")
                )

                OutlinedTextField(
                    value = newDhikrMeaning,
                    onValueChange = { newDhikrMeaning = it },
                    label = { Text("Meaning (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dhikr_meaning_input")
                )

                OutlinedTextField(
                    value = newDhikrTarget,
                    onValueChange = { newDhikrTarget = it.filter(Char::isDigit).take(4) },
                    label = { Text("Default target") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dhikr_target_input")
                )

                Button(
                    onClick = {
                        val parsedTarget = newDhikrTarget.toIntOrNull()?.takeIf { it > 0 } ?: 33
                        val created = viewModel.addCustomTasbihPreset(
                            transliteration = newDhikrName,
                            arabicLabel = newDhikrArabic,
                            meaning = newDhikrMeaning,
                            defaultTarget = parsedTarget
                        )
                        if (created != null) {
                            showCreateCustomSheet = false
                        } else {
                            newDhikrError = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("custom_dhikr_save_button")
                ) {
                    Text(
                        text = "Save & select",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetSheetRow(
    item: TasbihPreset,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = DeenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 13.dp)
            .testTag("tasbih_sheet_preset_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.transliteration,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            val subtitle = buildString {
                if (item.meaning.isNotBlank()) append(item.meaning)
                if (isNotEmpty()) append(" · ")
                append("Target ${item.defaultTarget}")
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeight = 19.sp
                ),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = colors.accent,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(18.dp)
            )
        }

        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("tasbih_delete_preset_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete custom dhikr",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    val colors = DeenTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = colors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary
        )
    }
}
