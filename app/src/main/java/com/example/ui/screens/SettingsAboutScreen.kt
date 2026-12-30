package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.insights.ReadingInsightsCalculator
import com.example.data.insights.ReadingInsightsSummary
import com.example.data.local.AppThemeMode
import com.example.data.local.BookLanguage
import com.example.data.local.ReaderThemeMode
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.viewmodel.LumoraUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAboutScreen(
    uiState: LumoraUiState,
    readingInsights: ReadingInsightsSummary,
    isAdminUnlocked: Boolean,
    onBack: () -> Unit,
    onSetAppTheme: (AppThemeMode) -> Unit,
    onSetReaderTheme: (ReaderThemeMode) -> Unit,
    onSetPreferredLanguage: (BookLanguage) -> Unit,
    onOpenReadingInsights: () -> Unit,
    onOpenAdminManager: () -> Unit,
    onOpenAboutLegal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("settings_screen"),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Settings & About",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // A. Appearance
                item {
                    SettingsSectionHeader("Appearance")
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = extras.goldAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "App Theme",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AppThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = uiState.preferences.appThemeMode == mode,
                                        onClick = { onSetAppTheme(mode) },
                                        label = {
                                            Text(
                                                text = mode.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = extras.goldSubtleBg,
                                            selectedLabelColor = extras.goldAccent,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_app_theme_${mode.name.lowercase()}"),
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                text = "Reading Theme",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                listOf(ReaderThemeMode.LIGHT, ReaderThemeMode.DARK).forEach { mode ->
                                    val selected = uiState.preferences.readerThemeMode == mode ||
                                        (mode == ReaderThemeMode.LIGHT && uiState.preferences.readerThemeMode == ReaderThemeMode.SEPIA)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSetReaderTheme(mode) },
                                        label = {
                                            Text(
                                                text = if (mode == ReaderThemeMode.LIGHT) "Light Paper" else "Dark Reading Mode",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = extras.goldSubtleBg,
                                            selectedLabelColor = extras.goldAccent,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_reader_theme_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }

                // B. Reading Preferences
                item {
                    SettingsSectionHeader("Reading Preferences")
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    tint = extras.goldAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Default Reading Language",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                BookLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = uiState.preferences.preferredReadingLanguage == lang,
                                        onClick = { onSetPreferredLanguage(lang) },
                                        label = {
                                            Text(
                                                text = lang.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = extras.goldSubtleBg,
                                            selectedLabelColor = extras.goldAccent,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_lang_${lang.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }

                // C. Reading Activity
                item {
                    SettingsSectionHeader("Reading Activity")
                    Spacer(Modifier.height(8.dp))
                    SettingsNavigationRow(
                        icon = Icons.Outlined.AccessTime,
                        title = "Lifetime Study Time",
                        subtitle = ReadingInsightsCalculator.formatDuration(readingInsights.lifetimeSeconds),
                        contentDescription = "Open Lifetime Study Time insights",
                        onClick = onOpenReadingInsights,
                        testTag = "settings_reading_insights_row",
                    )
                }

                // D. Book Manager
                item {
                    SettingsSectionHeader("Book Manager")
                    Spacer(Modifier.height(8.dp))
                    SettingsNavigationRow(
                        icon = if (isAdminUnlocked) Icons.Outlined.AdminPanelSettings else Icons.Outlined.Lock,
                        title = "Book Manager (Admin)",
                        subtitle = if (isAdminUnlocked) "Unlocked — Manage books & chapters" else "Protected access",
                        contentDescription = "Open Book Manager",
                        onClick = onOpenAdminManager,
                        highlightedBorder = true,
                        testTag = "settings_admin_manager_card",
                    )
                }

                // E. About & Legal
                item {
                    SettingsSectionHeader("About & Legal")
                    Spacer(Modifier.height(8.dp))
                    SettingsNavigationRow(
                        icon = Icons.Outlined.Balance,
                        title = "About & Legal",
                        subtitle = "Mission, copyright, privacy & attributions",
                        contentDescription = "Open About and Legal Information Center",
                        onClick = onOpenAboutLegal,
                        testTag = "settings_about_legal_row",
                    )
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "LUMORA · Version 1.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val extras = LocalLumoraColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
        ),
        color = extras.goldAccent,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsNavigationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    highlightedBorder: Boolean = false,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlightedBorder) extras.goldAccent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = DeepNavy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = contentDescription,
                tint = extras.goldAccent,
            )
        }
    }
}
