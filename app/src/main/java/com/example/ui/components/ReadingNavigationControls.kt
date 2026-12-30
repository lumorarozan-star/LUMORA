package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.reader.ChapterGroup
import com.example.data.reader.ReadingNavigationMode
import com.example.data.reader.ReadingUnitSpec
import com.example.ui.theme.IlluminatedGold
import com.example.ui.theme.PlayfairDisplayFamily

/**
 * Shared, minimal, premium Reading Navigation control section placed inside the
 * reader's Appearance / Settings modal bottom sheet (both General & Religious readers).
 * Never clutters the distraction-free reading surface.
 */
@Composable
fun ReadingNavigationSettingsSection(
    activeMode: ReadingNavigationMode,
    unitSpec: ReadingUnitSpec,
    currentChapterIndex: Int,
    totalChapters: Int,
    currentChapterTitle: String,
    currentGroupLabel: String?,
    isCurrentTitleRtl: Boolean,
    progressFraction: Float,
    canSelectWholeChapter: Boolean,
    onSelectMode: (ReadingNavigationMode) -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onBrowseChapters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeTotal = totalChapters.coerceAtLeast(1)
    val safeIdx = currentChapterIndex.coerceIn(0, safeTotal - 1)
    val pct = (progressFraction.coerceIn(0f, 1f) * 100).toInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Reading Navigation",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )

        // Option 1: Normal Page Swipe
        NavigationModeOptionCard(
            indexLabel = "1",
            title = "Normal Page Swipe",
            subtitle = "Swipe page by page with full leaf animation",
            icon = Icons.Outlined.Swipe,
            selected = activeMode == ReadingNavigationMode.NORMAL_PAGE_SWIPE,
            enabled = true,
            onClick = { onSelectMode(ReadingNavigationMode.NORMAL_PAGE_SWIPE) },
            testTag = "nav_mode_normal_page_swipe",
        )

        // Option 2: Whole Chapter / Section Swipe (uses exact traditional scripture/book terminology)
        NavigationModeOptionCard(
            indexLabel = "2",
            title = unitSpec.wholeModeTitle,
            subtitle = if (canSelectWholeChapter) {
                unitSpec.wholeModeSubtitle
            } else {
                "Single-section document — page swipe active"
            },
            icon = Icons.Outlined.AutoStories,
            selected = activeMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE && canSelectWholeChapter,
            enabled = canSelectWholeChapter,
            onClick = { onSelectMode(ReadingNavigationMode.WHOLE_CHAPTER_SWIPE) },
            testTag = "nav_mode_whole_chapter_swipe",
        )

        // Current chapter / section quick navigator card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (!currentGroupLabel.isNullOrBlank()) {
                            "${unitSpec.parentGroupLabel ?: "Group"}: $currentGroupLabel"
                        } else {
                            "Current ${unitSpec.unitSingular}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = IlluminatedGold,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${unitSpec.unitSingular} ${safeIdx + 1} of $safeTotal · $pct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("nav_settings_progress_text")
                    )
                }

                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isCurrentTitleRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = currentChapterTitle.ifBlank { "${unitSpec.unitSingular} ${safeIdx + 1}" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nav_settings_chapter_title")
                    )
                }

                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = IlluminatedGold,
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPreviousChapter,
                        enabled = safeIdx > 0,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("nav_settings_prev_chapter_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = unitSpec.prevLabel,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = unitSpec.prevLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    OutlinedButton(
                        onClick = onNextChapter,
                        enabled = safeIdx < safeTotal - 1,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("nav_settings_next_chapter_btn")
                    ) {
                        Text(
                            text = unitSpec.nextLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = unitSpec.nextLabel,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IlluminatedGold.copy(alpha = 0.12f),
                    border = BorderStroke(0.7.dp, IlluminatedGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onBrowseChapters)
                        .testTag("nav_settings_browse_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.List,
                            contentDescription = null,
                            tint = IlluminatedGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${unitSpec.browseLabel} ($safeTotal)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationModeOptionCard(
    indexLabel: String,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val borderColor = when {
        selected -> IlluminatedGold
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = when {
        selected -> IlluminatedGold.copy(alpha = 0.13f)
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.surface
    }
    val alpha = if (enabled) 1f else 0.52f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) IlluminatedGold.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) IlluminatedGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$indexLabel. $title",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = IlluminatedGold,
                ) {
                    Text(
                        text = "Active",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact horizontal jump row for hierarchical structures:
 * Torah (5 Books), Bible (66 Books), Rigveda (10 Mandalas), Atharvaveda (20 Kandas),
 * Samaveda (Archikas / Books), Tafsir Ibn Kathir (Surahs), and multi-chapter textbooks.
 */
@Composable
fun ChapterGroupJumpRow(
    groups: List<ChapterGroup>,
    activeGroupIndex: Int,
    onSelectGroup: (ChapterGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (groups.size < 2) return
    val listState = rememberLazyListState()
    LaunchedEffect(activeGroupIndex) {
        if (activeGroupIndex in groups.indices) {
            listState.animateScrollToItem(activeGroupIndex)
        }
    }
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chapter_group_jump_row")
    ) {
        itemsIndexed(groups, key = { idx, g -> "grp_${idx}_${g.startChapterIndex}" }) { idx, group ->
            val selected = idx == activeGroupIndex
            FilterChip(
                selected = selected,
                onClick = { onSelectGroup(group) },
                label = {
                    Text(
                        text = group.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = IlluminatedGold.copy(alpha = 0.2f),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("chapter_group_chip_$idx")
            )
        }
    }
}
