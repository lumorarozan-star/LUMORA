package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Copyright
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.religious.CompanionBook
import com.example.data.religious.ReligiousCategory
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors

object LumoraSocialLinks {
    const val INSTAGRAM_URL = "https://www.instagram.com/lumora.insta?evlk=c25jMHU4bnRsODgz"
    const val WHATSAPP_CHANNEL_URL = "https://whatsapp.com/channel/0029VbEpU5c77qVR3BB1Yg3T"
}

internal fun buildLumoraExternalUrlIntent(url: String): Intent =
    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }

internal fun openLumoraExternalUrl(
    context: Context,
    url: String,
    fallbackMessage: String,
) {
    val intent = buildLumoraExternalUrlIntent(url)
    if (context !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutLegalScreen(
    catalogCount: Int,
    categoryCount: Int,
    religiousCategories: List<ReligiousCategory>,
    additionalScriptures: List<ReligiousCategory>,
    companionBooks: List<CompanionBook>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current
    var showGeneralLicences by remember { mutableStateOf(false) }
    var showSacredLicences by remember { mutableStateOf(false) }

    val allScriptures = remember(religiousCategories, additionalScriptures) {
        (religiousCategories + additionalScriptures).distinctBy { it.scriptureId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("about_legal_screen"),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "About & Legal",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("about_legal_back"),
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
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                // Header wordmark
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "LUMORA",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 4.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = extras.goldAccent,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Digital Library & Reading Companion · Version 1.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 1. About LUMORA
                item {
                    LegalSectionBlock(
                        title = "About LUMORA",
                        body = "LUMORA is a curated digital library designed for focused, distraction-free reading across $catalogCount general books in $categoryCount subject categories alongside revered world scriptures and scholarly commentary. Its clean interface brings together timeless literature, educational texts, and multilingual editions in one calm reading environment.",
                    )
                }

                // 2. Developed By
                item {
                    LegalSectionBlock(
                        title = "Developed By",
                        body = "This application is developed by ROZAN.\n\nLUMORA is independently developed and maintained by ROZAN with a focus on respectful presentation, clarity, and enduring craftsmanship.",
                        modifier = Modifier.testTag("about_developed_by"),
                    )
                }

                // Connect With LUMORA (Official Social Media Links)
                item {
                    ConnectWithLumoraSection()
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // 3. Our Mission
                item {
                    LegalSectionBlock(
                        title = "Our Mission",
                        body = "Our mission is to make enduring knowledge, classical thought, and foundational texts effortless to read and study. Every design choice prioritizes legibility, calm navigation, and respect for original scholarship.",
                    )
                }

                // 4. Educational Purpose
                item {
                    LegalSectionBlock(
                        title = "Educational Purpose",
                        body = "LUMORA is intended solely for educational, literary, cultural, and personal study purposes. It serves as a structured reading environment to support independent learning, reflection, and lifelong curiosity.",
                    )
                }

                // 5. Responsible Use
                item {
                    LegalSectionBlock(
                        title = "Responsible Use",
                        body = "Readers are encouraged to consult texts with thoughtfulness, accuracy, and respect for the traditions, disciplines, and authors they represent. Content included in this library should not be quoted out of context or treated as a substitute for qualified professional advice.",
                    )
                }

                // 6. Copyright & Intellectual Property
                item {
                    LegalSectionBlock(
                        title = "Copyright & Intellectual Property",
                        body = "The LUMORA application name, interface design, layout structure, and original software code are the intellectual property of their developer. Literary works, historical texts, scriptures, translations, and scholarly editions remain the property of their respective authors, translators, publishers, or the public domain under applicable copyright laws.",
                    )
                }

                // 7. Third-Party Content
                item {
                    LegalSectionBlock(
                        title = "Third-Party Content",
                        body = "Included books and sacred texts are sourced from Public Domain collections and Creative Commons repositories. All required author credits, translator attributions, source references, and licence notices are preserved below and within each individual book's details view.",
                    )
                }

                // 8. Privacy & Data
                item {
                    LegalSectionBlock(
                        title = "Privacy & Data",
                        body = "Your library data stays on your device. Bookmarks, reading progress, preferences, favourites, and Lifetime Study Time records are stored strictly in local device storage using Android Room and DataStore. LUMORA does not transmit personal reading activity to external servers or third-party analytics platforms. Uninstalling the app or clearing app storage may remove locally stored records unless backed up by your device.",
                    )
                }

                // 9. Disclaimer
                item {
                    LegalSectionBlock(
                        title = "Disclaimer",
                        body = "LUMORA is provided \"as is\" for informational and educational reading without warranties of any kind regarding completeness, uninterrupted availability, or suitability for a particular professional purpose. Texts relating to medicine, engineering, law, finance, or religion are offered strictly for general study and do not constitute medical, legal, financial, or doctrinal advice.",
                    )
                }

                // 10. Rights & Content Enquiries
                item {
                    LegalSectionBlock(
                        title = "Rights & Content Enquiries",
                        body = "If you are a copyright holder, author, translator, or publisher and have a question regarding attribution, licence compliance, or any material displayed in LUMORA, please submit a rights enquiry through the official distribution channel or store listing from which you obtained this application. No third-party claim is dismissed, and verified attribution or removal requests are addressed promptly.",
                    )
                }

                // Expandable Sources & Licences section (preserves 100% of mandatory attributions)
                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Sources & Licences",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                        color = extras.goldAccent,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )

                    ExpandableLegalPanel(
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Copyright,
                                contentDescription = null,
                                tint = extras.goldAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        },
                        title = "General Library & Open-Source Licences",
                        subtitle = "$catalogCount books · Public Domain & Creative Commons",
                        expanded = showGeneralLicences,
                        onToggle = { showGeneralLicences = !showGeneralLicences },
                        testTag = "legal_general_licences_toggle",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "• The $catalogCount included books are Public Domain (Project Gutenberg, Internet Archive) or Creative Commons (OpenStax, BCcampus, UPEI, TMU Pressbooks, Wikibooks) editions — licensed under CC BY 4.0, CC BY-SA 4.0, CC BY-NC 4.0, or CC BY-NC-SA 4.0 with full attribution preserved per book.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "• Open-source libraries: Kotlin, Jetpack Compose, Material 3, AndroidX Lifecycle, Room, DataStore, XZ for Java, and Android PdfRenderer.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "• Individual author, translator, publisher, and source URL notices appear inside each book's details page.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (allScriptures.isNotEmpty() || companionBooks.isNotEmpty()) {
                        ExpandableLegalPanel(
                            icon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = null,
                                    tint = extras.goldAccent,
                                    modifier = Modifier.size(19.dp),
                                )
                            },
                            title = "Sacred Texts & Commentary Attributions",
                            subtitle = "${allScriptures.size + companionBooks.size} editions & commentaries",
                            expanded = showSacredLicences,
                            onToggle = { showSacredLicences = !showSacredLicences },
                            testTag = "legal_sacred_licences_toggle",
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                allScriptures.forEach { cat ->
                                    val available = cat.editions.filter { it.available }
                                    if (available.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "${cat.name} — ${cat.scriptureTitle}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = extras.goldAccent,
                                            )
                                            available.forEach { ed ->
                                                Text(
                                                    text = "• ${ed.displayLabel} [${ed.licenseName}]: ${ed.attribution}",
                                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                                companionBooks.forEach { book ->
                                    val available = book.editions.filter { it.available }
                                    if (available.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "${book.title} (${book.arabicTitle})",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = extras.goldAccent,
                                            )
                                            available.forEach { ed ->
                                                Text(
                                                    text = "• ${ed.displayLabel} [${ed.licenseName}]: ${ed.attribution}",
                                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun LegalSectionBlock(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ExpandableLegalPanel(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                icon()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = extras.goldAccent,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun ConnectWithLumoraSection() {
    val context = LocalContext.current
    val extras = LocalLumoraColors.current
    val fallbackMessage = stringResource(R.string.social_link_unavailable)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
            .testTag("about_connect_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.social_connect_heading),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
            ),
            color = extras.goldAccent,
        )
        Text(
            text = stringResource(R.string.social_connect_description),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        SocialLinkCard(
            iconRes = R.drawable.ic_social_instagram,
            iconContentDescription = "Instagram",
            title = stringResource(R.string.social_instagram_title),
            username = stringResource(R.string.social_instagram_username),
            subtitle = stringResource(R.string.social_instagram_subtitle),
            onClick = {
                openLumoraExternalUrl(
                    context = context,
                    url = LumoraSocialLinks.INSTAGRAM_URL,
                    fallbackMessage = fallbackMessage,
                )
            },
            testTag = "social_instagram_card",
        )
        SocialLinkCard(
            iconRes = R.drawable.ic_social_whatsapp,
            iconContentDescription = "WhatsApp Channel",
            title = stringResource(R.string.social_whatsapp_title),
            username = null,
            subtitle = stringResource(R.string.social_whatsapp_subtitle),
            onClick = {
                openLumoraExternalUrl(
                    context = context,
                    url = LumoraSocialLinks.WHATSAPP_CHANNEL_URL,
                    fallbackMessage = fallbackMessage,
                )
            },
            testTag = "social_whatsapp_card",
        )
    }
}

@Composable
private fun SocialLinkCard(
    @DrawableRes iconRes: Int,
    iconContentDescription: String,
    title: String,
    username: String?,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepNavy),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = iconContentDescription,
                    tint = BrightGold,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!username.isNullOrBlank()) {
                    Text(
                        text = username,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = extras.goldAccent,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Open $title",
                tint = extras.goldAccent,
            )
        }
    }
}

