package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BindReadingSessionTimer
import com.example.ui.components.readingActivityDetector
import com.example.ui.navigation.LumoraDestination
import com.example.ui.navigation.LumoraTab
import com.example.ui.screens.AboutLegalScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.ReadingInsightsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsAboutScreen
import com.example.ui.screens.admin.AdminBookEditorScreen
import com.example.ui.screens.admin.AdminBookManagerScreen
import com.example.ui.screens.admin.AdminChaptersScreen
import com.example.ui.screens.admin.AdminGateScreen
import com.example.ui.screens.religious.ReligiousCategoryScreen
import com.example.ui.screens.religious.ReligiousReaderScreen
import com.example.ui.screens.religious.SharedScriptureReaderScaffold
import com.example.ui.screens.religious.TafsirDetailScreen
import com.example.ui.theme.LocalLumoraColors
import com.example.viewmodel.LumoraViewModel

private data class TabItem(
    val tab: LumoraTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val lumoraTabs = listOf(
    TabItem(LumoraTab.HOME, Icons.Filled.Home, Icons.Outlined.Home),
    TabItem(LumoraTab.EXPLORE, Icons.Filled.Explore, Icons.Outlined.Explore),
    TabItem(LumoraTab.SEARCH, Icons.Filled.Search, Icons.Outlined.Search),
    TabItem(LumoraTab.LIBRARY, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
)

@Composable
fun LumoraApp(viewModel: LumoraViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val religiousState by viewModel.religiousState.collectAsStateWithLifecycle()
    val scriptureReaderState by viewModel.scriptureReaderState.collectAsStateWithLifecycle()
    val readingInsights by viewModel.readingInsights.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val backStack = remember {
        mutableStateListOf<LumoraDestination>(LumoraDestination.TabRoot(LumoraTab.HOME))
    }
    val current = backStack.lastOrNull() ?: LumoraDestination.TabRoot(LumoraTab.HOME)
    val isTopLevel = current is LumoraDestination.TabRoot
    val currentTab = (current as? LumoraDestination.TabRoot)?.tab

    fun switchTab(tab: LumoraTab) {
        backStack.clear()
        backStack.add(LumoraDestination.TabRoot(tab))
    }

    fun push(dest: LumoraDestination) {
        if (backStack.lastOrNull() != dest) {
            backStack.add(dest)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else if (currentTab != LumoraTab.HOME) {
            switchTab(LumoraTab.HOME)
        }
    }

    BackHandler(enabled = backStack.size > 1 || currentTab != LumoraTab.HOME) {
        popBack()
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val extras = LocalLumoraColors.current

    if (current is LumoraDestination.Reader) {
        val readerBook = uiState.allBooks.find { it.id == current.bookId }
        val resolvedLang = current.language?.let { name ->
            runCatching { com.example.data.local.BookLanguage.valueOf(name) }.getOrNull()
        } ?: readerBook?.selectedLanguage ?: uiState.preferences.preferredReadingLanguage
        val loadedReadyBook = (readerState as? com.example.viewmodel.ReaderContentState.Ready)?.content
            ?.takeIf { readerBook != null && it.title == readerBook.title }
        val shouldTrackReading = !current.isAdminPreview &&
            readerBook != null &&
            loadedReadyBook != null &&
            loadedReadyBook.isCompleteBook
        BindReadingSessionTimer(
            tracker = viewModel.readingSessionTracker,
            enabled = shouldTrackReading,
            contentType = "BOOK",
            contentId = current.bookId,
            contentTitle = readerBook?.title.orEmpty(),
            languageCode = loadedReadyBook?.language?.name ?: resolvedLang.name,
            initialChapterIndex = current.initialChapterIndex ?: 0,
            isCompleted = readerBook?.let { it.totalPages > 0 && it.lastReadPage >= it.totalPages - 1 } ?: false,
        )
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            ReaderScreen(
                bookId = current.bookId,
                initialPage = current.initialPage,
                initialChapterIndex = current.initialChapterIndex,
                initialLanguage = resolvedLang,
                isAdminPreview = current.isAdminPreview,
                uiState = uiState,
                readerState = readerState,
                onLoadBook = { b, lang -> viewModel.loadReaderBook(b, lang) },
                onBack = ::popBack,
                onSaveProgress = { id, page, total, ch, lang ->
                    if (shouldTrackReading) {
                        viewModel.readingSessionTracker.onChapterVisited(
                            chapterIndex = ch,
                            isCompleted = total > 0 && page >= total - 1,
                        )
                    }
                    viewModel.saveReadingProgress(id, page, total, ch, lang)
                },
                onToggleBookmark = { id, page, chTitle, snippet, isBm, lang ->
                    viewModel.toggleBookmark(id, page, chTitle, snippet, isBm, lang)
                },
                onSetBookLanguage = viewModel::setBookPreferredLanguage,
                onSetReaderTheme = viewModel::setReaderTheme,
                onSetFontSize = viewModel::setReaderFontSize,
                onSetUseSerif = viewModel::setReaderUseSerif,
                onSetFullScreen = viewModel::setReaderFullScreen,
                onSetReadingNavigationMode = viewModel::setReadingNavigationMode,
                onSaveProgressWithMode = { id, page, total, ch, totalCh, lang, mode ->
                    if (shouldTrackReading) {
                        val reachedEnd = (total > 0 && page >= total - 1) || (totalCh > 0 && ch >= totalCh - 1)
                        viewModel.readingSessionTracker.onChapterVisited(
                            chapterIndex = ch,
                            isCompleted = reachedEnd,
                        )
                    }
                    viewModel.saveReadingProgress(id, page, total, ch, lang, totalChapters = totalCh, navigationMode = mode)
                },
                onToggleBookmarkWithMode = { id, page, chTitle, snippet, isBm, lang, mode ->
                    viewModel.toggleBookmark(id, page, chTitle, snippet, isBm, lang, navigationMode = mode)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .readingActivityDetector(viewModel.readingSessionTracker, enabled = shouldTrackReading)
            )
        }
        return
    }

    if (current is LumoraDestination.ReligiousReader) {
        val religiousCat = religiousState.resolveScripture(current.religionId, current.scriptureId)
        val loadedScripture = (scriptureReaderState as? com.example.viewmodel.ScriptureReaderContentState.Ready)?.content
            ?.takeIf { religiousCat != null && it.scriptureId == religiousCat.scriptureId }
        val shouldTrackScripture = religiousCat != null && loadedScripture != null
        BindReadingSessionTimer(
            tracker = viewModel.readingSessionTracker,
            enabled = shouldTrackScripture,
            contentType = "SCRIPTURE",
            contentId = religiousCat?.scriptureId.orEmpty(),
            contentTitle = religiousCat?.scriptureTitle.orEmpty(),
            languageCode = loadedScripture?.languageCode ?: current.languageCode.orEmpty(),
            initialChapterIndex = current.initialChapterIndex ?: 0,
            isCompleted = false,
        )
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            if (religiousCat != null) {
                ReligiousReaderScreen(
                    category = religiousCat,
                    initialLanguageCode = current.languageCode,
                    initialPage = current.initialPage,
                    initialChapterIndex = current.initialChapterIndex,
                    initialAyah = current.initialAyah,
                    preferences = uiState.preferences,
                    religiousState = religiousState,
                    readerState = scriptureReaderState,
                    onLoadScripture = viewModel::loadScripture,
                    onSearchInScripture = viewModel::searchInScripture,
                    onSmartSearchScripture = viewModel::smartSearchScripture,
                    onGetScriptureSuggestions = viewModel::getScriptureSuggestions,
                    onSearchSurahs = viewModel::searchSurahs,
                    onFindPageForAyah = viewModel::findPageForAyah,
                    onExtractFirstAyahOnPage = viewModel::extractFirstAyahOnPage,
                    onLookupTafsir = viewModel::lookupTafsirForAyah,
                    onOpenTafsir = { volNum, chIdx ->
                        push(
                            LumoraDestination.TafsirReader(
                                bookId = "tafsir_ibn_kathir",
                                volumeNumber = volNum,
                                languageCode = "ar",
                                initialPage = null,
                                initialChapterIndex = chIdx,
                            )
                        )
                    },
                    onBack = ::popBack,
                    onSaveProgress = { sid, lang, page, total, chIdx ->
                        if (shouldTrackScripture) {
                            viewModel.readingSessionTracker.onChapterVisited(
                                chapterIndex = chIdx,
                                isCompleted = total > 0 && page >= total - 1,
                            )
                        }
                        viewModel.saveScriptureProgress(sid, lang, page, total, chIdx)
                    },
                    onToggleBookmark = viewModel::toggleScriptureBookmark,
                    onSetPreferredLanguage = viewModel::setScripturePreferredLanguage,
                    onSetReaderTheme = viewModel::setReaderTheme,
                    onSetFontSize = viewModel::setReaderFontSize,
                    onSetUseSerif = viewModel::setReaderUseSerif,
                    onSetFullScreen = viewModel::setReaderFullScreen,
                    onSetReadingNavigationMode = viewModel::setReadingNavigationMode,
                    onSaveProgressWithMode = { sid, lang, page, total, chIdx, totalCh, mode ->
                        if (shouldTrackScripture) {
                            val reachedEnd = (total > 0 && page >= total - 1) || (totalCh > 0 && chIdx >= totalCh - 1)
                            viewModel.readingSessionTracker.onChapterVisited(
                                chapterIndex = chIdx,
                                isCompleted = reachedEnd,
                            )
                        }
                        viewModel.saveScriptureProgress(sid, lang, page, total, chIdx, totalChapters = totalCh, navigationMode = mode)
                    },
                    onToggleBookmarkWithMode = { sid, lang, page, chIdx, chTitle, snippet, isBm, mode ->
                        viewModel.toggleScriptureBookmark(sid, lang, page, chIdx, chTitle, snippet, isBm, navigationMode = mode)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .readingActivityDetector(viewModel.readingSessionTracker, enabled = shouldTrackScripture)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = extras.goldAccent)
                }
            }
        }
        return
    }

    if (current is LumoraDestination.TafsirReader) {
        val book = religiousState.companionBookById(current.bookId)
        val edition = book?.editions?.firstOrNull { it.languageCode == current.languageCode && it.available }
            ?: book?.availableEdition
        val volume = edition?.volumes?.firstOrNull { it.volumeNumber == current.volumeNumber }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            if (book != null && edition != null && volume != null) {
                val volScriptureId = "${book.bookId}_v${volume.volumeNumber}"
                LaunchedEffect(book.bookId, edition.languageCode, volume.volumeNumber) {
                    viewModel.loadCompanionVolume(book, edition, volume)
                }
                val loadedContent = (scriptureReaderState as? com.example.viewmodel.ScriptureReaderContentState.Ready)?.content
                    ?.takeIf { it.scriptureId == volScriptureId && it.languageCode == edition.languageCode }
                val activeBookmarks = remember(religiousState.bookmarks, volScriptureId, edition.languageCode) {
                    religiousState.bookmarksFor(volScriptureId, edition.languageCode).map { it.pageIndex }.toSet()
                }
                val activeBookmarksByMode = remember(religiousState.bookmarks, volScriptureId, edition.languageCode) {
                    val list = religiousState.bookmarksFor(volScriptureId, edition.languageCode)
                    mapOf(
                        com.example.data.reader.ReadingNavigationMode.NORMAL_PAGE_SWIPE to list
                            .filter { it.navigationMode == com.example.data.reader.ReadingNavigationMode.NORMAL_PAGE_SWIPE.name }
                            .map { it.pageIndex }.toSet(),
                        com.example.data.reader.ReadingNavigationMode.WHOLE_CHAPTER_SWIPE to list
                            .filter { it.navigationMode == com.example.data.reader.ReadingNavigationMode.WHOLE_CHAPTER_SWIPE.name }
                            .map { it.pageIndex }.toSet(),
                    )
                }
                val savedProgress = religiousState.progressFor(volScriptureId, edition.languageCode)
                val savedNormalMode = religiousState.modeProgressFor(
                    volScriptureId,
                    edition.languageCode,
                    com.example.data.reader.ReadingNavigationMode.NORMAL_PAGE_SWIPE
                )
                val savedChapterMode = religiousState.modeProgressFor(
                    volScriptureId,
                    edition.languageCode,
                    com.example.data.reader.ReadingNavigationMode.WHOLE_CHAPTER_SWIPE
                )
                val resolvedInitialPage = remember(loadedContent?.scriptureId, loadedContent?.languageCode, current.initialPage, current.initialChapterIndex) {
                    if (loadedContent == null) 0
                    else {
                        val raw = when {
                            current.initialPage != null -> current.initialPage
                            current.initialChapterIndex != null ->
                                loadedContent.chapterStartPages.getOrElse(current.initialChapterIndex) { 0 }
                            else -> savedNormalMode?.pageIndex ?: savedProgress?.lastPage ?: 0
                        }
                        raw.coerceIn(0, (loadedContent.pages.size - 1).coerceAtLeast(0))
                    }
                }
                val resolvedInitialChapterModeIndex = remember(loadedContent?.scriptureId, loadedContent?.languageCode, current.initialPage, current.initialChapterIndex) {
                    if (loadedContent == null) 0
                    else {
                        val raw = when {
                            current.initialChapterIndex != null -> current.initialChapterIndex
                            current.initialPage != null -> com.example.data.reader.ReadingNavigationResolver.chapterIndexForPage(
                                current.initialPage,
                                loadedContent.chapterStartPages
                            )
                            else -> savedChapterMode?.chapterIndex
                                ?: com.example.data.reader.ReadingNavigationResolver.chapterIndexForPage(
                                    resolvedInitialPage,
                                    loadedContent.chapterStartPages
                                )
                        }
                        raw.coerceIn(0, (loadedContent.chapters.size - 1).coerceAtLeast(0))
                    }
                }
                val switchableScriptureEditions = remember(book.editions) {
                    book.availableEditions.map { ce ->
                        com.example.data.religious.ScriptureEdition(
                            languageCode = ce.languageCode,
                            displayLabel = ce.displayLabel,
                            shortLabel = ce.shortLabel,
                            editionTitle = ce.editionTitle,
                            available = ce.available,
                            isRtl = ce.isRtl,
                            isOriginal = ce.isOriginal,
                            translatorOrEditor = ce.translatorOrEditor,
                            licenseName = ce.licenseName,
                            attribution = ce.attribution,
                            sourceUrl = ce.sourceUrl,
                            unavailableReason = ce.unavailableReason,
                            assetPath = "",
                            sizeBytes = ce.sizeBytes,
                            sha256 = "",
                            chapterCount = ce.volumeCount,
                            verseCount = ce.sectionCount,
                        )
                    }
                }
                BindReadingSessionTimer(
                    tracker = viewModel.readingSessionTracker,
                    enabled = loadedContent != null,
                    contentType = "SCRIPTURE",
                    contentId = volScriptureId,
                    contentTitle = "${book.title} · Vol ${volume.volumeNumber}",
                    languageCode = edition.languageCode,
                    initialChapterIndex = current.initialChapterIndex ?: 0,
                    isCompleted = false,
                )
                SharedScriptureReaderScaffold(
                    bookTitle = "${book.title} · Vol ${volume.volumeNumber}",
                    editionShortLabel = edition.shortLabel,
                    isQuran = false,
                    availableEditions = switchableScriptureEditions,
                    activeLanguageCode = edition.languageCode,
                    loadedContent = loadedContent,
                    isError = scriptureReaderState is com.example.viewmodel.ScriptureReaderContentState.Error,
                    errorMessage = (scriptureReaderState as? com.example.viewmodel.ScriptureReaderContentState.Error)?.message.orEmpty(),
                    initialPage = resolvedInitialPage,
                    bookmarkedPages = activeBookmarks,
                    bookmarkedPagesByMode = activeBookmarksByMode,
                    preferences = uiState.preferences,
                    savedChapterModeIndex = resolvedInitialChapterModeIndex,
                    onSetReadingNavigationMode = viewModel::setReadingNavigationMode,
                    onSwitchEdition = { newLangCode ->
                        if (newLangCode != edition.languageCode && book.editionFor(newLangCode) != null) {
                            viewModel.setScripturePreferredLanguage(book.bookId, newLangCode)
                            if (backStack.lastOrNull() is LumoraDestination.TafsirReader) {
                                backStack.removeAt(backStack.lastIndex)
                            }
                            push(
                                LumoraDestination.TafsirReader(
                                    bookId = book.bookId,
                                    volumeNumber = volume.volumeNumber,
                                    languageCode = newLangCode,
                                    initialPage = null,
                                    initialChapterIndex = null,
                                )
                            )
                        }
                    },
                    onSearchInScripture = viewModel::searchInScripture,
                    onSmartSearchScripture = viewModel::smartSearchScripture,
                    onGetScriptureSuggestions = viewModel::getScriptureSuggestions,
                    onOpenTafsir = { volNum, chIdx ->
                        if (backStack.lastOrNull() is LumoraDestination.TafsirReader) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                        push(
                            LumoraDestination.TafsirReader(
                                bookId = book.bookId,
                                volumeNumber = volNum,
                                languageCode = edition.languageCode,
                                initialPage = null,
                                initialChapterIndex = chIdx,
                            )
                        )
                    },
                    onSaveProgress = { pg, total, chIdx ->
                        if (loadedContent != null) {
                            viewModel.readingSessionTracker.onChapterVisited(
                                chapterIndex = chIdx,
                                isCompleted = total > 0 && pg >= total - 1,
                            )
                        }
                        viewModel.saveScriptureProgress(volScriptureId, edition.languageCode, pg, total, chIdx)
                    },
                    onSaveProgressWithMode = { pg, total, chIdx, totalCh, mode ->
                        if (loadedContent != null) {
                            val reachedEnd = (total > 0 && pg >= total - 1) || (totalCh > 0 && chIdx >= totalCh - 1)
                            viewModel.readingSessionTracker.onChapterVisited(
                                chapterIndex = chIdx,
                                isCompleted = reachedEnd,
                            )
                        }
                        viewModel.saveScriptureProgress(volScriptureId, edition.languageCode, pg, total, chIdx, totalChapters = totalCh, navigationMode = mode)
                    },
                    onToggleBookmark = { pg, chIdx, chTitle, snippet, isBm ->
                        viewModel.toggleScriptureBookmark(volScriptureId, edition.languageCode, pg, chIdx, chTitle, snippet, isBm)
                    },
                    onToggleBookmarkWithMode = { pg, chIdx, chTitle, snippet, isBm, mode ->
                        viewModel.toggleScriptureBookmark(volScriptureId, edition.languageCode, pg, chIdx, chTitle, snippet, isBm, navigationMode = mode)
                    },
                    onBack = ::popBack,
                    onSetReaderTheme = viewModel::setReaderTheme,
                    onSetFontSize = viewModel::setReaderFontSize,
                    onSetUseSerif = viewModel::setReaderUseSerif,
                    onSetFullScreen = viewModel::setReaderFullScreen,
                    modifier = Modifier
                        .fillMaxSize()
                        .readingActivityDetector(viewModel.readingSessionTracker, enabled = loadedContent != null)
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = extras.goldAccent)
                }
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        lumoraTabs.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { switchTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = extras.goldAccent,
                                    selectedTextColor = extras.goldAccent,
                                    indicatorColor = extras.goldSubtleBg,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        Spacer(Modifier.weight(0.2f))
                        lumoraTabs.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { switchTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = extras.goldAccent,
                                    selectedTextColor = extras.goldAccent,
                                    indicatorColor = extras.goldSubtleBg
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (uiState.isLoading && uiState.categories.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = extras.goldAccent)
                        }
                    } else {
                        when (current) {
                            is LumoraDestination.TabRoot -> when (current.tab) {
                                LumoraTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    religiousCategories = religiousState.categories,
                                    onBookClick = { push(LumoraDestination.BookDetail(it)) },
                                    onReadBook = { push(LumoraDestination.Reader(it)) },
                                    onCategoryClick = { push(LumoraDestination.CategoryDetail(it)) },
                                    onReligiousCategoryClick = { push(LumoraDestination.ReligiousCategory(it)) },
                                    onExploreAllClick = { switchTab(LumoraTab.EXPLORE) },
                                    onSearchClick = { switchTab(LumoraTab.SEARCH) },
                                    onLibraryClick = { switchTab(LumoraTab.LIBRARY) },
                                    onSettingsClick = { push(LumoraDestination.Settings) },
                                )
                                LumoraTab.EXPLORE -> ExploreScreen(
                                    uiState = uiState,
                                    onCategoryClick = { push(LumoraDestination.CategoryDetail(it)) }
                                )
                                LumoraTab.SEARCH -> SearchScreen(
                                    uiState = uiState,
                                    onBookClick = { push(LumoraDestination.BookDetail(it)) }
                                )
                                LumoraTab.LIBRARY -> LibraryScreen(
                                    uiState = uiState,
                                    onBookClick = { push(LumoraDestination.BookDetail(it)) },
                                    onOpenReaderPage = { id, page, lang ->
                                        push(LumoraDestination.Reader(bookId = id, initialPage = page, language = lang.name))
                                    },
                                    onRemoveFromLibrary = viewModel::toggleSavedInLibrary,
                                    onDeleteBookmark = viewModel::deleteBookmark,
                                    onExploreClick = { switchTab(LumoraTab.EXPLORE) },
                                    onSettingsClick = { push(LumoraDestination.Settings) },
                                )
                            }
                            is LumoraDestination.CategoryDetail -> CategoryDetailScreen(
                                categoryId = current.categoryId,
                                uiState = uiState,
                                onBack = ::popBack,
                                onBookClick = { push(LumoraDestination.BookDetail(it)) }
                            )
                            is LumoraDestination.BookDetail -> BookDetailScreen(
                                bookId = current.bookId,
                                uiState = uiState,
                                onBack = ::popBack,
                                onReadBook = { id, chapterIdx, lang ->
                                    push(
                                        LumoraDestination.Reader(
                                            bookId = id,
                                            initialChapterIndex = chapterIdx,
                                            language = lang.name
                                        )
                                    )
                                },
                                onSetBookLanguage = viewModel::setBookPreferredLanguage,
                                onToggleLibrary = viewModel::toggleSavedInLibrary,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onLoadToc = { b, lang -> viewModel.loadBookToc(b, lang) },
                            )
                            LumoraDestination.Settings -> SettingsAboutScreen(
                                uiState = uiState,
                                readingInsights = readingInsights,
                                isAdminUnlocked = uiState.isAdminUnlocked,
                                onBack = ::popBack,
                                onSetAppTheme = viewModel::setAppTheme,
                                onSetReaderTheme = viewModel::setReaderTheme,
                                onSetPreferredLanguage = viewModel::setPreferredLanguage,
                                onOpenReadingInsights = { push(LumoraDestination.ReadingInsights) },
                                onOpenAdminManager = {
                                    if (uiState.isAdminUnlocked) {
                                        push(LumoraDestination.AdminManager)
                                    } else {
                                        push(LumoraDestination.AdminGate)
                                    }
                                },
                                onOpenAboutLegal = { push(LumoraDestination.AboutLegal) },
                            )
                            LumoraDestination.ReadingInsights -> ReadingInsightsScreen(
                                summary = readingInsights,
                                onBack = ::popBack,
                            )
                            LumoraDestination.AboutLegal -> AboutLegalScreen(
                                catalogCount = uiState.books.count { !it.isUserImported },
                                categoryCount = uiState.categories.size,
                                religiousCategories = religiousState.categories,
                                additionalScriptures = religiousState.additionalScriptures,
                                companionBooks = religiousState.companionBooks,
                                onBack = ::popBack,
                            )
                            is LumoraDestination.ReligiousCategory -> {
                                val religiousCat = religiousState.resolveScripture(
                                    current.religionId,
                                    current.scriptureId
                                )
                                if (religiousCat != null) {
                                    ReligiousCategoryScreen(
                                        category = religiousCat,
                                        religiousState = religiousState,
                                        additionalBooks = religiousState.additionalScripturesFor(religiousCat.religionId),
                                        onSearchSurahs = viewModel::searchSurahs,
                                        onBack = ::popBack,
                                        onOpenEdition = { langCode, page, chIdx, ayah ->
                                            push(
                                                LumoraDestination.ReligiousReader(
                                                    religionId = religiousCat.religionId,
                                                    languageCode = langCode,
                                                    initialPage = page,
                                                    initialChapterIndex = chIdx,
                                                    initialAyah = ayah,
                                                    scriptureId = religiousCat.scriptureId,
                                                )
                                            )
                                        },
                                        onOpenScripture = { scriptureId ->
                                            push(
                                                LumoraDestination.ReligiousCategory(
                                                    religionId = religiousCat.religionId,
                                                    scriptureId = scriptureId,
                                                )
                                            )
                                        },
                                        onOpenCompanionBook = { bookId ->
                                            push(LumoraDestination.TafsirDetail(bookId))
                                        },
                                        onToggleSaved = { saved ->
                                            viewModel.toggleScriptureSaved(religiousCat.scriptureId, saved)
                                        },
                                        onToggleFavorite = { fav ->
                                            viewModel.toggleScriptureFavorite(religiousCat.scriptureId, fav)
                                        },
                                        onSetPreferredLanguage = { langCode ->
                                            viewModel.setScripturePreferredLanguage(religiousCat.scriptureId, langCode)
                                        },
                                        onDeleteBookmark = viewModel::deleteScriptureBookmark,
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = extras.goldAccent)
                                    }
                                }
                            }
                            is LumoraDestination.TafsirDetail -> {
                                val book = religiousState.companionBookById(current.bookId)
                                if (book != null) {
                                    TafsirDetailScreen(
                                        book = book,
                                        religiousState = religiousState,
                                        onBack = ::popBack,
                                        onSetPreferredLanguage = { langCode ->
                                            viewModel.setScripturePreferredLanguage(book.bookId, langCode)
                                        },
                                        onOpenVolume = { volNum, langCode, page, chIdx ->
                                            push(
                                                LumoraDestination.TafsirReader(
                                                    bookId = book.bookId,
                                                    volumeNumber = volNum,
                                                    languageCode = langCode,
                                                    initialPage = page,
                                                    initialChapterIndex = chIdx,
                                                )
                                            )
                                        },
                                    )
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = extras.goldAccent)
                                    }
                                }
                            }
                            LumoraDestination.AdminGate -> AdminGateScreen(
                                isConfigured = uiState.preferences.isAdminPassphraseConfigured,
                                onBack = ::popBack,
                                onSetupPassphrase = viewModel::setupAdminPassphrase,
                                onUnlock = viewModel::unlockAdmin,
                                onSuccess = {
                                    if (backStack.lastOrNull() == LumoraDestination.AdminGate) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                    push(LumoraDestination.AdminManager)
                                },
                            )
                            LumoraDestination.AdminManager -> {
                                if (!uiState.isAdminUnlocked) {
                                    LaunchedEffect(Unit) {
                                        popBack()
                                    }
                                } else {
                                    AdminBookManagerScreen(
                                        uiState = uiState,
                                        onBack = ::popBack,
                                        onLockSession = {
                                            viewModel.lockAdmin()
                                            popBack()
                                        },
                                        onAddBook = { push(LumoraDestination.AdminBookEditor(bookId = null)) },
                                        onEditBook = { push(LumoraDestination.AdminBookEditor(bookId = it)) },
                                        onManageChapters = { push(LumoraDestination.AdminChapters(bookId = it)) },
                                        onPreviewBook = { push(LumoraDestination.Reader(bookId = it, isAdminPreview = true)) },
                                        onTogglePublished = viewModel::setBookPublished,
                                        onDeleteBook = viewModel::deleteBook,
                                    )
                                }
                            }
                            is LumoraDestination.AdminBookEditor -> {
                                if (!uiState.isAdminUnlocked) {
                                    LaunchedEffect(Unit) {
                                        popBack()
                                    }
                                } else {
                                    AdminBookEditorScreen(
                                        bookId = current.bookId,
                                        uiState = uiState,
                                        onBack = ::popBack,
                                        onSaveBook = viewModel::saveAdminBook,
                                        onAttachCover = viewModel::attachCoverImage,
                                        onImportContent = viewModel::importContentForBook,
                                        onFetchOnlineContent = viewModel::fetchAuthorizedOnlineBook,
                                        onOpenChapters = { push(LumoraDestination.AdminChapters(bookId = it)) },
                                        onPreviewBook = { push(LumoraDestination.Reader(bookId = it, isAdminPreview = true)) },
                                    )
                                }
                            }
                            is LumoraDestination.AdminChapters -> {
                                if (!uiState.isAdminUnlocked) {
                                    LaunchedEffect(Unit) {
                                        popBack()
                                    }
                                } else {
                                    AdminChaptersScreen(
                                        bookId = current.bookId,
                                        uiState = uiState,
                                        onBack = ::popBack,
                                        onPreviewBook = { push(LumoraDestination.Reader(bookId = it, isAdminPreview = true)) },
                                        onSaveChapter = viewModel::saveChapter,
                                        onDeleteChapter = viewModel::deleteChapter,
                                        onMoveChapter = viewModel::moveChapter,
                                    )
                                }
                            }
                            is LumoraDestination.Reader -> Unit
                            is LumoraDestination.ReligiousReader -> Unit
                            is LumoraDestination.TafsirReader -> Unit
                        }
                    }
                }
            }
        }
    }
}
