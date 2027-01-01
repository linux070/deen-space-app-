package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.DarkAccent
import com.example.ui.theme.DarkAccentContainer
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkHairline
import com.example.ui.theme.DarkOnAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceRaised
import com.example.ui.theme.DarkSurfaceTonal
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.DarkTextSecondary
import com.example.ui.theme.DarkTextTertiary
import com.example.ui.theme.DeenTheme
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.LightSurface
import com.example.ui.theme.SepiaAccent
import com.example.ui.theme.SepiaBackground
import com.example.ui.theme.SepiaHairline
import com.example.ui.theme.SepiaSurface
import com.example.ui.theme.SepiaSurfaceRaised
import com.example.ui.theme.SepiaTextPrimary
import com.example.ui.theme.SepiaTextSecondary

/** Minimal Android phone bezel shell used across all 4 live showcase slides. */
@Composable
internal fun PhoneMockupFrame(
    isWireframe: Boolean,
    screenBackground: Color,
    modifier: Modifier = Modifier,
    frameAspectRatio: Float = 0.48f,
    showStatusBar: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = DeenTheme.colors
    val bezelColor = if (isWireframe) colors.hairline.copy(alpha = 0.85f) else DarkHairline.copy(alpha = 0.9f)
    val outerBg = if (isWireframe) colors.card else DarkSurface
    val notchColor = if (isWireframe) colors.hairline else DarkBackground
    val pillColor = if (isWireframe) colors.textTertiary.copy(alpha = 0.45f) else DarkTextSecondary.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .aspectRatio(frameAspectRatio)
            .clip(RoundedCornerShape(24.dp))
            .background(outerBg)
            .border(width = if (isWireframe) 1.2.dp else 1.5.dp, color = bezelColor, shape = RoundedCornerShape(24.dp))
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(screenBackground)
        ) {
            content()

            if (showStatusBar) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(notchColor)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .width(42.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(pillColor)
            )
        }
    }
}

@Composable
private fun WireframeSpecTag(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(colors.accent.copy(alpha = 0.12f))
            .border(0.6.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFont,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.accent,
            maxLines = 1
        )
    }
}

@Composable
private fun SkeletonBar(
    color: Color,
    widthFraction: Float = 1f,
    height: Dp = 6.dp
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(3.dp))
            .background(color)
    )
}

/** Slide 1: Home overview screen. */
@Composable
internal fun HomeShowcaseMockup(
    isWireframe: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val bg = if (isWireframe) colors.groupedBackground else DarkBackground
    val card = if (isWireframe) colors.card else DarkSurfaceRaised
    val border = if (isWireframe) colors.hairline else DarkHairline
    val ink = if (isWireframe) colors.textPrimary else DarkTextPrimary
    val muted = if (isWireframe) colors.textSecondary else DarkTextSecondary
    val accent = if (isWireframe) colors.accent else DarkAccent
    val accentTint = if (isWireframe) colors.accent.copy(alpha = 0.14f) else DarkAccentContainer
    val onAccent = if (isWireframe) colors.onAccent else DarkOnAccent

    PhoneMockupFrame(
        isWireframe = isWireframe,
        screenBackground = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 20.dp, start = 11.dp, end = 11.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Assalamu Alaikum",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                    color = ink,
                    maxLines = 1
                )
                if (isWireframe) WireframeSpecTag("HEADER")
            }

            // Hijri week strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(card)
                    .border(0.7.dp, border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 5.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val days = listOf("S" to "14", "M" to "15", "T" to "16", "W" to "17", "T" to "18", "F" to "19", "S" to "20")
                days.forEachIndexed { idx, (label, num) ->
                    val active = idx == 3
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) accent else Color.Transparent)
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            fontSize = 6.5.sp,
                            color = if (active) onAccent.copy(alpha = 0.8f) else muted
                        )
                        Text(
                            text = num,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) onAccent else ink
                        )
                    }
                }
            }

            // Continue Reciting hero card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentTint)
                    .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONTINUE RECITING",
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        color = accent
                    )
                    if (isWireframe) WireframeSpecTag("CARD") else Text(
                        text = "42 / 110",
                        fontSize = 7.5.sp,
                        color = muted
                    )
                }
                Text(
                    text = "Surah Al-Kahf",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ink
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(ink.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }

            // Verse of the Day card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(card)
                    .border(0.7.dp, border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Verse of the Day",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent
                    )
                    if (isWireframe) WireframeSpecTag("DAILY")
                }
                if (isWireframe) {
                    SkeletonBar(ink.copy(alpha = 0.22f), 0.72f, 8.dp)
                    SkeletonBar(muted.copy(alpha = 0.25f), 0.9f, 5.dp)
                } else {
                    Text(
                        text = "إِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
                        fontFamily = AmiriFont,
                        fontSize = 13.sp,
                        color = ink,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                    Text(
                        text = "Verily, with hardship comes ease.",
                        fontSize = 8.5.sp,
                        color = ink.copy(alpha = 0.92f),
                        lineHeight = 11.sp
                    )
                }
                Text(
                    text = "Surah Ash-Sharh · 94:6",
                    fontSize = 7.sp,
                    color = muted
                )
            }

            // 2x2 Explore tiles
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    MiniHomeTile("Daily Guidance", Icons.Outlined.Explore, isWireframe, card, border, ink, accent, Modifier.weight(1f))
                    MiniHomeTile("Bookmarks", Icons.Outlined.BookmarkBorder, isWireframe, card, border, ink, accent, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    MiniHomeTile("99 Names", Icons.Outlined.AutoAwesome, isWireframe, card, border, ink, accent, Modifier.weight(1f))
                    MiniHomeTile("Calendar", Icons.Outlined.CalendarMonth, isWireframe, card, border, ink, accent, Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 5-tab mini bottom navigation bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(card)
                    .border(0.6.dp, border, RoundedCornerShape(8.dp))
                    .padding(vertical = 5.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val navItems = listOf(
                    Icons.Filled.Home to true,
                    Icons.Outlined.Explore to false,
                    Icons.AutoMirrored.Outlined.MenuBook to false,
                    Icons.Filled.TouchApp to false,
                    Icons.Filled.Settings to false
                )
                navItems.forEach { (icon, active) ->
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) accent else muted.copy(alpha = 0.6f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniHomeTile(
    label: String,
    icon: ImageVector,
    isWireframe: Boolean,
    cardColor: Color,
    borderColor: Color,
    inkColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(cardColor)
            .border(0.7.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isWireframe) inkColor.copy(alpha = 0.55f) else accentColor,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            fontSize = 7.sp,
            fontWeight = FontWeight.Medium,
            color = inkColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Slide 2: Sepia parchment Qur'an Reader mockup using authentic Surah Al-Fatihah verses 1-3. */
@Composable
internal fun QuranReaderShowcaseMockup(
    isWireframe: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val bg = if (isWireframe) colors.groupedBackground else SepiaBackground
    val card = if (isWireframe) colors.card else SepiaSurfaceRaised
    val border = if (isWireframe) colors.hairline else SepiaHairline
    val ink = if (isWireframe) colors.textPrimary else SepiaTextPrimary
    val muted = if (isWireframe) colors.textSecondary else SepiaTextSecondary
    val accent = if (isWireframe) colors.accent else SepiaAccent
    val actionBarBg = if (isWireframe) colors.card else SepiaSurface

    val verses = listOf(
        Triple("1", "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful."),
        Triple("2", "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", "All praise is due to Allah, Lord of the worlds."),
        Triple("3", "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "The Entirely Merciful, the Especially Merciful.")
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PhoneMockupFrame(
            isWireframe = isWireframe,
            screenBackground = bg,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 18.dp, start = 10.dp, end = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Minimal reader top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = ink, modifier = Modifier.size(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(card)
                            .border(0.6.dp, border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Al-Fatihah", fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = ink)
                        Icon(Icons.Filled.KeyboardArrowDown, null, tint = muted, modifier = Modifier.size(9.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PlayArrow, null, tint = accent, modifier = Modifier.size(12.dp))
                        Icon(Icons.Filled.MoreVert, null, tint = ink, modifier = Modifier.size(11.dp))
                    }
                }

                if (isWireframe) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WireframeSpecTag("SURAH PICKER")
                        WireframeSpecTag("AUDIO + MENU")
                    }
                }

                // Verse cards
                verses.forEach { (num, arabic, translation) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(card)
                            .border(0.7.dp, border, RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = num,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            if (isWireframe) {
                                WireframeSpecTag("AR + EN")
                            } else {
                                Text(
                                    text = arabic,
                                    fontFamily = AmiriFont,
                                    fontSize = 11.5.sp,
                                    color = ink,
                                    textAlign = TextAlign.End,
                                    maxLines = 1
                                )
                            }
                        }
                        if (isWireframe) {
                            SkeletonBar(ink.copy(alpha = 0.22f), 0.78f, 7.dp)
                            SkeletonBar(muted.copy(alpha = 0.25f), 0.94f, 5.dp)
                        } else {
                            Text(
                                text = translation,
                                fontSize = 7.8.sp,
                                color = muted,
                                lineHeight = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bottom verse action bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(actionBarBg)
                        .border(0.7.dp, border, RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Icons.Filled.BookmarkBorder,
                        Icons.Outlined.ContentCopy,
                        Icons.Outlined.Share,
                        Icons.Filled.PlayArrow
                    ).forEach { icon ->
                        Icon(icon, contentDescription = null, tint = ink.copy(alpha = 0.8f), modifier = Modifier.size(11.dp))
                    }
                }
            }
        }

        // Theme palette swatches indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(LightSurface, SepiaBackground, DarkSurfaceRaised).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(0.6.dp, colors.hairline, CircleShape)
                )
            }
            Text(
                text = "Light · Sepia · Dark",
                fontSize = 9.sp,
                color = if (isWireframe) colors.textSecondary else DarkTextSecondary
            )
        }
    }
}

/** Slide 3: Offline Recitation library & audio player mockup. */
@Composable
internal fun OfflineAudioShowcaseMockup(
    isWireframe: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val bg = if (isWireframe) colors.groupedBackground else DarkBackground
    val card = if (isWireframe) colors.card else DarkSurfaceRaised
    val tonal = if (isWireframe) colors.groupedBackground else DarkSurfaceTonal
    val border = if (isWireframe) colors.hairline else DarkHairline
    val ink = if (isWireframe) colors.textPrimary else DarkTextPrimary
    val muted = if (isWireframe) colors.textSecondary else DarkTextSecondary
    val accent = if (isWireframe) colors.accent else DarkAccent
    val onAccent = if (isWireframe) colors.onAccent else DarkOnAccent

    PhoneMockupFrame(
        isWireframe = isWireframe,
        screenBackground = bg,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, start = 10.dp, end = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Qur'an", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ink)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(card)
                        .border(0.6.dp, border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reciter", fontSize = 7.sp, color = ink)
                    Icon(Icons.Filled.KeyboardArrowDown, null, tint = muted, modifier = Modifier.size(9.dp))
                }
            }

            // Shared search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(card)
                    .border(0.6.dp, border, RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Filled.Search, null, tint = muted, modifier = Modifier.size(10.dp))
                Text("Search surah...", fontSize = 7.5.sp, color = muted)
            }

            // Read | Recitation segmented bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(tonal)
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Read", fontSize = 7.5.sp, color = muted)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(card)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Recitation", fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold, color = ink)
                }
            }

            // Offline Library card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(card)
                    .border(0.7.dp, border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Offline Library", fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, color = ink)
                    Text("114 Surahs · 9 reciters", fontSize = 6.5.sp, color = muted)
                }
                Text(
                    text = "24 / 114",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }

            // Compact boxed filters + Download All aligned right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .border(0.8.dp, accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Text("All (114)", fontSize = 6.5.sp, fontWeight = FontWeight.Medium, color = ink)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .border(0.6.dp, border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    ) {
                        Text("Offline (24)", fontSize = 6.5.sp, color = muted)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text("Download All", fontSize = 6.5.sp, fontWeight = FontWeight.SemiBold, color = onAccent)
                }
            }

            if (isWireframe) {
                WireframeSpecTag("INLINE FILTER + CTA")
            }

            // Surah rows
            listOf("1" to "Al-Fatihah", "2" to "Al-Baqarah", "3" to "Ali 'Imran", "4" to "An-Nisa").forEach { (num, name) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(card)
                        .border(0.6.dp, border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(tonal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(num, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, color = muted)
                    }
                    Text(name, fontSize = 8.sp, fontWeight = FontWeight.Medium, color = ink, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Check, null, tint = onAccent, modifier = Modifier.size(8.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Mini audio player bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(card)
                    .border(0.7.dp, border, RoundedCornerShape(9.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Pause, null, tint = onAccent, modifier = Modifier.size(9.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(border)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }
    }
}

/** Slide 4: Staggered dual-phone Duas & Tasbih showcase. */
@Composable
internal fun DuasTasbihShowcaseMockup(
    isWireframe: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DeenTheme.colors
    val bg = if (isWireframe) colors.groupedBackground else DarkBackground
    val card = if (isWireframe) colors.card else DarkSurfaceRaised
    val border = if (isWireframe) colors.hairline else DarkHairline
    val ink = if (isWireframe) colors.textPrimary else DarkTextPrimary
    val muted = if (isWireframe) colors.textSecondary else DarkTextSecondary
    val accent = if (isWireframe) colors.accent else DarkAccent
    val accentTint = if (isWireframe) colors.accent.copy(alpha = 0.14f) else DarkAccentContainer
    val onAccent = if (isWireframe) colors.onAccent else DarkOnAccent

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Right recessed Tasbih phone
        PhoneMockupFrame(
            isWireframe = isWireframe,
            screenBackground = bg,
            frameAspectRatio = 0.49f,
            modifier = Modifier
                .fillMaxHeight(0.86f)
                .align(Alignment.CenterEnd)
                .offset(x = (-6).dp, y = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 24.dp, start = 10.dp, end = 10.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Tasbih", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ink)
                    Text("SubhanAllah", fontSize = 7.5.sp, color = muted)
                }

                Box(
                    modifier = Modifier.size(86.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 4.dp.toPx()
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                        drawArc(
                            color = border,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "33",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = card,
                        border = BorderStroke(0.7.dp, border)
                    ) {
                        Text(
                            "Reset",
                            fontSize = 7.5.sp,
                            color = ink,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent
                    ) {
                        Text(
                            "Target",
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Front-left Duas phone
        PhoneMockupFrame(
            isWireframe = isWireframe,
            screenBackground = bg,
            frameAspectRatio = 0.49f,
            modifier = Modifier
                .fillMaxHeight(0.92f)
                .align(Alignment.CenterStart)
                .offset(x = 6.dp, y = (-8).dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 20.dp, start = 9.dp, end = 9.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Duas", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ink)
                    if (isWireframe) WireframeSpecTag("2-COL")
                }

                // Morning Daily Guidance hero card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentTint)
                        .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Morning", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = ink)
                    Text("Daily Guidance", fontSize = 7.sp, color = accent)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(ink.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(accent)
                        )
                    }
                }

                val categories = listOf(
                    "After Salah" to "Morning",
                    "Evening" to "Protection",
                    "99 Names" to "Gratitude"
                )
                categories.forEach { (left, right) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(left, right).forEach { title ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(card)
                                    .border(0.6.dp, border, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 6.8.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ink,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
