package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.ui.components.BookCoverArt
import com.example.ui.components.BookListRowCard
import com.example.ui.components.FeaturedBookCard
import com.example.ui.components.LumoraWordmark
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryIcon
import com.example.data.religious.ReligiousCategory
import com.example.ui.screens.religious.ReligiousLibraryHomeSection
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalLumoraColors
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.viewmodel.LumoraUiState

@Composable
fun HomeScreen(
    uiState: LumoraUiState,
    religiousCategories: List<ReligiousCategory> = emptyList(),
    onBookClick: (String) -> Unit,
    onReadBook: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onReligiousCategoryClick: (String) -> Unit = {},
    onExploreAllClick: () -> Unit,
    onSearchClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current
    val categoryMap = uiState.categoryMap

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Calm, dignified classic library header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(DeepNavy)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_library_1798029346870),
                    contentDescription = "LUMORA library",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    DeepNavy.copy(alpha = 0.94f),
                                    DeepNavy.copy(alpha = 0.78f),
                                    DeepNavy.copy(alpha = 0.35f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LumoraWordmark(lightOnDark = true)
                        IconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier.testTag("home_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings and About",
                                tint = BrightGold
                            )
                        }
                    }

                    Text(
                        text = "Illuminate Your Mind.",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = LoraSerifFamily,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFF6F1E6),
                            fontSize = 21.sp
                        )
                    )
                }
            }
        }

        // Clean Search Shortcut
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onSearchClick)
                    .testTag("home_search_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = extras.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Search books or authors…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Prominent front-interface Connect With LUMORA section
        item {
            HomeConnectWithLumoraSection(
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        // Continue Reading (or quiet My Library card)
        if (uiState.continueReadingBooks.isNotEmpty()) {
            val activeBook = uiState.continueReadingBooks.first()
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    SectionHeader(
                        title = "Continue Reading",
                        actionLabel = "Library",
                        onActionClick = onLibraryClick
                    )
                    Spacer(Modifier.height(10.dp))
                    ContinueReadingBanner(
                        book = activeBook,
                        category = categoryMap[activeBook.categoryId],
                        onResume = { onReadBook(activeBook.id) },
                        onDetails = { onBookClick(activeBook.id) }
                    )
                }
            }
        } else {
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    QuickLibraryCard(
                        savedCount = uiState.savedLibraryBooks.size,
                        bookmarkCount = uiState.bookmarks.size,
                        onClick = onLibraryClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_library_shortcut")
                    )
                }
            }
        }

        // Featured Books Shelf
        item {
            Column {
                SectionHeader(
                    title = "Featured Books",
                    actionLabel = "Explore",
                    onActionClick = onExploreAllClick,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uiState.featuredBooks, key = { it.id }) { book ->
                        FeaturedBookCard(
                            book = book,
                            category = categoryMap[book.categoryId],
                            onClick = { onBookClick(book.id) },
                            width = 142.dp
                        )
                    }
                }
            }
        }

        // Browse Categories Shelf
        item {
            Column {
                SectionHeader(
                    title = "Categories",
                    actionLabel = "See All",
                    onActionClick = onExploreAllClick,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.categories, key = { it.id }) { category ->
                        CategorySimpleCard(
                            category = category,
                            bookCount = uiState.books.count { it.categoryId == category.id && !it.isUserImported },
                            onClick = { onCategoryClick(category.id) }
                        )
                    }
                }
            }
        }

        // Religious Library Shelf (5 World Religions — kept strictly separate from general library)
        if (religiousCategories.isNotEmpty()) {
            item {
                ReligiousLibraryHomeSection(
                    categories = religiousCategories,
                    onCategoryClick = onReligiousCategoryClick,
                )
            }
        }

        // Essential Reading List
        item {
            SectionHeader(
                title = "Essential Reading",
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        items(uiState.popularBooks.take(4), key = { "pop_${it.id}" }) { book ->
            BookListRowCard(
                book = book,
                category = categoryMap[book.categoryId],
                onClick = { onBookClick(book.id) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // Simple Explore All CTA
        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = onExploreAllClick,
                    modifier = Modifier.testTag("home_explore_all_btn")
                ) {
                    Text(
                        text = "Explore Books",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = extras.goldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = extras.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        // Official Contact Section
        item {
            HomeContactSection(
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun HomeConnectWithLumoraSection(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalLumoraColors.current
    val fallbackMessage = stringResource(R.string.social_link_unavailable)

    val openInstagram = {
        openLumoraExternalUrl(
            context = context,
            url = LumoraSocialLinks.INSTAGRAM_URL,
            fallbackMessage = fallbackMessage,
        )
    }
    val openWhatsApp = {
        openLumoraExternalUrl(
            context = context,
            url = LumoraSocialLinks.WHATSAPP_CHANNEL_URL,
            fallbackMessage = fallbackMessage,
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_connect_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.home_social_heading),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
                color = extras.goldAccent,
            )
            Text(
                text = stringResource(R.string.home_social_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useCompactRows = maxWidth < 380.dp
            if (useCompactRows) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeSocialRowCard(
                        iconRes = R.drawable.ic_social_instagram,
                        iconContentDescription = "Instagram",
                        title = stringResource(R.string.home_social_instagram_title),
                        detail = stringResource(R.string.social_instagram_username),
                        ctaLabel = stringResource(R.string.home_social_instagram_cta),
                        onClick = openInstagram,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_social_instagram_card"),
                    )
                    HomeSocialRowCard(
                        iconRes = R.drawable.ic_social_whatsapp,
                        iconContentDescription = "WhatsApp Channel",
                        title = stringResource(R.string.home_social_whatsapp_title),
                        detail = stringResource(R.string.home_social_whatsapp_subtitle),
                        ctaLabel = stringResource(R.string.home_social_whatsapp_cta),
                        onClick = openWhatsApp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_social_whatsapp_card"),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HomeSocialCard(
                        iconRes = R.drawable.ic_social_instagram,
                        iconContentDescription = "Instagram",
                        title = stringResource(R.string.home_social_instagram_title),
                        detail = stringResource(R.string.social_instagram_username),
                        ctaLabel = stringResource(R.string.home_social_instagram_cta),
                        onClick = openInstagram,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_social_instagram_card"),
                    )
                    HomeSocialCard(
                        iconRes = R.drawable.ic_social_whatsapp,
                        iconContentDescription = "WhatsApp Channel",
                        title = stringResource(R.string.home_social_whatsapp_title),
                        detail = stringResource(R.string.home_social_whatsapp_subtitle),
                        ctaLabel = stringResource(R.string.home_social_whatsapp_cta),
                        onClick = openWhatsApp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_social_whatsapp_card"),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSocialRowCard(
    @DrawableRes iconRes: Int,
    iconContentDescription: String,
    title: String,
    detail: String,
    ctaLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DeepNavy),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = iconContentDescription,
                    tint = BrightGold,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = extras.goldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeepNavy,
                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BrightGold,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSocialCard(
    @DrawableRes iconRes: Int,
    iconContentDescription: String,
    title: String,
    detail: String,
    ctaLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.35f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeepNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = iconContentDescription,
                        tint = BrightGold,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeepNavy,
                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BrightGold,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

internal fun buildLumoraContactEmailIntent(
    email: String,
    subject: String,
): Intent = Intent(Intent.ACTION_SENDTO).apply {
    data = Uri.parse("mailto:$email")
    putExtra(Intent.EXTRA_SUBJECT, subject)
}

internal fun openLumoraContactEmail(
    context: Context,
    email: String,
    subject: String,
    fallbackMessage: String,
) {
    val intent = buildLumoraContactEmailIntent(email, subject)
    if (context !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun HomeContactSection(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extras = LocalLumoraColors.current
    val heading = stringResource(R.string.contact_heading)
    val description = stringResource(R.string.contact_description)
    val email = stringResource(R.string.contact_email)
    val buttonLabel = stringResource(R.string.contact_button_label)
    val subject = stringResource(R.string.contact_email_subject)
    val fallbackMessage = stringResource(R.string.contact_no_email_app)

    val launchEmail = {
        openLumoraContactEmail(
            context = context,
            email = email,
            subject = subject,
            fallbackMessage = fallbackMessage,
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_contact_section"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeepNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MailOutline,
                        contentDescription = null,
                        tint = BrightGold,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = email,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = extras.goldAccent,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = launchEmail)
                        .padding(vertical = 8.dp)
                        .testTag("home_contact_email"),
                )
                Button(
                    onClick = launchEmail,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepNavy,
                        contentColor = BrightGold,
                    ),
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("home_contact_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MailOutline,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingBanner(
    book: BookEntity,
    category: CategoryEntity?,
    onResume: () -> Unit,
    onDetails: () -> Unit,
) {
    val activeLang = book.lastActiveLanguage
    val activePage = book.lastPageFor(activeLang)
    val activeTotal = book.totalPagesFor(activeLang).coerceAtLeast(1)
    val progress = ((activePage + 1).toFloat() / activeTotal).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeepNavy,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onResume)
            .testTag("continue_reading_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverArt(
                book = book,
                category = category,
                modifier = Modifier.width(60.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlayfairDisplayFamily,
                        color = Color(0xFFF7F4EC),
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFBFC8DA)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = BrightGold,
                    trackColor = Color(0xFF233658),
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${activeLang.shortLabel} · Page ${activePage + 1} of $activeTotal",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFCBD4E4))
                    )
                    Text(
                        text = "Details",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BrightGold,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onDetails)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLibraryCard(
    savedCount: Int,
    bookmarkCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalLumoraColors.current
    val subtitle = when {
        savedCount == 0 && bookmarkCount == 0 -> "Saved books and bookmarks"
        else -> "$savedCount saved · $bookmarkCount bookmarks"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(extras.goldSubtleBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bookmarks,
                    contentDescription = null,
                    tint = extras.goldAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "My Library",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CategorySimpleCard(
    category: CategoryEntity,
    bookCount: Int,
    onClick: () -> Unit,
) {
    val accent = Color(category.colorHex)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(148.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("home_category_${category.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category.iconKey),
                    contentDescription = null,
                    tint = if (LocalLumoraColors.current.isDark) BrightGold else accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$bookCount ${if (bookCount == 1) "book" else "books"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
