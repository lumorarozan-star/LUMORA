package com.example.ui.screens.religious

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.ReaderThemeMode
import com.example.data.preferences.UserPreferences
import com.example.data.reader.ReadingNavigationMode
import com.example.data.reader.ReadingNavigationResolver
import com.example.data.reader.ReadingUnitSpec
import com.example.data.religious.LoadedScriptureContent
import com.example.data.religious.QuranSearchResult
import com.example.data.religious.ReligiousCategory
import com.example.data.religious.ScriptureChapter
import com.example.data.religious.ScriptureEdition
import com.example.data.religious.ScriptureNavHit
import com.example.data.religious.ScriptureNavHitKind
import com.example.data.religious.ScripturePage
import com.example.data.religious.ScriptureSearchHit
import com.example.data.religious.TafsirLookupResult
import com.example.ui.components.ChapterGroupJumpRow
import com.example.ui.components.ReadingNavigationSettingsSection
import com.example.ui.theme.BookmarkRibbonRed
import com.example.ui.theme.IlluminatedGold
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.ReaderIvoryBar
import com.example.ui.theme.ReaderIvoryDesk
import com.example.ui.theme.ReaderIvoryInk
import com.example.ui.theme.ReaderIvoryMuted
import com.example.ui.theme.ReaderIvoryPaper
import com.example.ui.theme.ReaderNightBar
import com.example.ui.theme.ReaderNightDesk
import com.example.ui.theme.ReaderNightInk
import com.example.ui.theme.ReaderNightMuted
import com.example.ui.theme.ReaderNightPaper
import com.example.ui.theme.ReaderSepiaBackground
import com.example.ui.theme.ReaderSepiaDesk
import com.example.ui.theme.ReaderSepiaInk
import com.example.ui.theme.ReaderSepiaMuted
import com.example.ui.theme.ReaderSepiaSurface
import com.example.viewmodel.ReligiousLibraryState
import com.example.viewmodel.ScriptureReaderContentState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReligiousReaderScreen(
    category: ReligiousCategory,
    initialLanguageCode: String?,
    initialPage: Int?,
    initialChapterIndex: Int?,
    initialAyah: Int? = null,
    preferences: UserPreferences,
    religiousState: ReligiousLibraryState,
    readerState: ScriptureReaderContentState,
    onLoadScripture: (ReligiousCategory, ScriptureEdition) -> Unit,
    onSearchInScripture: suspend (LoadedScriptureContent, String) -> List<ScriptureSearchHit>,
    onSmartSearchScripture: suspend (LoadedScriptureContent, String) -> List<ScriptureNavHit> = { _, _ -> emptyList() },
    onGetScriptureSuggestions: suspend (LoadedScriptureContent) -> List<ScriptureNavHit> = { emptyList() },
    onSearchSurahs: (String) -> List<QuranSearchResult> = { emptyList() },
    onFindPageForAyah: (LoadedScriptureContent, Int, Int?) -> Int = { c, s, _ -> c.chapterStartPages.getOrElse(s - 1) { 0 } },
    onExtractFirstAyahOnPage: (ScripturePage) -> Int = { 1 },
    onLookupTafsir: (Int, Int) -> TafsirLookupResult? = { _, _ -> null },
    onOpenTafsir: (volumeNumber: Int, chapterIndex: Int) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    onSaveProgress: (scriptureId: String, languageCode: String, page: Int, total: Int, chIdx: Int) -> Unit,
    onToggleBookmark: (scriptureId: String, languageCode: String, page: Int, chIdx: Int, chTitle: String, snippet: String, isBookmarked: Boolean) -> Unit,
    onSetPreferredLanguage: (scriptureId: String, languageCode: String) -> Unit,
    onSetReaderTheme: (ReaderThemeMode) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetUseSerif: (Boolean) -> Unit,
    onSetFullScreen: (Boolean) -> Unit,
    onSetReadingNavigationMode: (ReadingNavigationMode) -> Unit = {},
    onSaveProgressWithMode: ((scriptureId: String, languageCode: String, page: Int, total: Int, chIdx: Int, totalChapters: Int, mode: ReadingNavigationMode) -> Unit)? = null,
    onToggleBookmarkWithMode: ((scriptureId: String, languageCode: String, page: Int, chIdx: Int, chTitle: String, snippet: String, isBookmarked: Boolean, mode: ReadingNavigationMode) -> Unit)? = null,
    initialNavigationMode: ReadingNavigationMode? = null,
    modifier: Modifier = Modifier,
) {
    val isQuran = category.religionId == "islam"
    val preferredFromDb = religiousState.preferenceFor(category.scriptureId)?.preferredLanguageCode
        ?.takeIf { it.isNotBlank() }
    var activeLanguageCode by remember(category.scriptureId, initialLanguageCode) {
        mutableStateOf(
            category.editionFor(initialLanguageCode ?: preferredFromDb)?.languageCode
                ?: category.originalEdition?.languageCode
                ?: ""
        )
    }
    var pendingTargetPage by remember(category.scriptureId, initialLanguageCode) { mutableStateOf(initialPage) }
    var pendingTargetChapter by remember(category.scriptureId, initialLanguageCode) { mutableStateOf(initialChapterIndex) }
    var pendingTargetAyah by remember(category.scriptureId, initialLanguageCode) { mutableStateOf(initialAyah) }

    val activeEdition = category.editionFor(activeLanguageCode) ?: category.originalEdition

    LaunchedEffect(category.scriptureId, activeEdition?.languageCode) {
        if (activeEdition != null) {
            onLoadScripture(category, activeEdition)
            onSetPreferredLanguage(category.scriptureId, activeEdition.languageCode)
        }
    }

    val loadedContent = (readerState as? ScriptureReaderContentState.Ready)?.content
        ?.takeIf { it.scriptureId == category.scriptureId && it.languageCode == activeEdition?.languageCode }

    val activeBookmarks = remember(religiousState.bookmarks, category.scriptureId, activeEdition?.languageCode) {
        val code = activeEdition?.languageCode.orEmpty()
        religiousState.bookmarksFor(category.scriptureId, code).map { it.pageIndex }.toSet()
    }
    val activeBookmarksByMode = remember(religiousState.bookmarks, category.scriptureId, activeEdition?.languageCode) {
        val code = activeEdition?.languageCode.orEmpty()
        val list = religiousState.bookmarksFor(category.scriptureId, code)
        mapOf(
            ReadingNavigationMode.NORMAL_PAGE_SWIPE to list
                .filter { it.navigationMode == ReadingNavigationMode.NORMAL_PAGE_SWIPE.name }
                .map { it.pageIndex }.toSet(),
            ReadingNavigationMode.WHOLE_CHAPTER_SWIPE to list
                .filter { it.navigationMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE.name }
                .map { it.pageIndex }.toSet(),
        )
    }

    val savedProgress = activeEdition?.let { religiousState.progressFor(category.scriptureId, it.languageCode) }
    val savedNormalModeProgress = activeEdition?.let {
        religiousState.modeProgressFor(category.scriptureId, it.languageCode, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
    }
    val savedChapterModeProgress = activeEdition?.let {
        religiousState.modeProgressFor(category.scriptureId, it.languageCode, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
    }

    val resolvedInitialPage = remember(loadedContent?.scriptureId, loadedContent?.languageCode) {
        if (loadedContent == null) 0
        else {
            val raw = when {
                pendingTargetPage != null -> pendingTargetPage!!
                pendingTargetChapter != null && pendingTargetAyah != null && isQuran ->
                    onFindPageForAyah(loadedContent, pendingTargetChapter!! + 1, pendingTargetAyah)
                pendingTargetChapter != null ->
                    loadedContent.chapterStartPages.getOrElse(pendingTargetChapter!!) { 0 }
                else -> savedNormalModeProgress?.pageIndex ?: savedProgress?.lastPage ?: 0
            }
            raw.coerceIn(0, (loadedContent.pages.size - 1).coerceAtLeast(0))
        }
    }

    val resolvedInitialChapterModeIndex = remember(loadedContent?.scriptureId, loadedContent?.languageCode) {
        if (loadedContent == null) 0
        else {
            val maxCh = (loadedContent.chapters.size - 1).coerceAtLeast(0)
            val raw = when {
                pendingTargetChapter != null -> pendingTargetChapter!!
                pendingTargetPage != null -> ReadingNavigationResolver.chapterIndexForPage(
                    pendingTargetPage!!,
                    loadedContent.chapterStartPages
                )
                else -> savedChapterModeProgress?.chapterIndex
                    ?: ReadingNavigationResolver.chapterIndexForPage(resolvedInitialPage, loadedContent.chapterStartPages)
            }
            raw.coerceIn(0, maxCh)
        }
    }

    SharedScriptureReaderScaffold(
        bookTitle = category.scriptureTitle,
        editionShortLabel = activeEdition?.shortLabel.orEmpty(),
        isQuran = isQuran,
        availableEditions = category.availableEditions,
        activeLanguageCode = activeEdition?.languageCode.orEmpty(),
        loadedContent = loadedContent,
        isError = readerState is ScriptureReaderContentState.Error,
        errorMessage = (readerState as? ScriptureReaderContentState.Error)?.message.orEmpty(),
        initialPage = resolvedInitialPage,
        bookmarkedPages = activeBookmarks,
        bookmarkedPagesByMode = activeBookmarksByMode,
        preferences = preferences,
        initialNavigationMode = initialNavigationMode,
        savedChapterModeIndex = resolvedInitialChapterModeIndex,
        onSetReadingNavigationMode = onSetReadingNavigationMode,
        onClearPendingTargets = {
            pendingTargetPage = null
            pendingTargetChapter = null
            pendingTargetAyah = null
        },
        onSwitchEdition = { newLangCode ->
            val targetEd = category.editionFor(newLangCode) ?: return@SharedScriptureReaderScaffold
            val targetNormal = religiousState.modeProgressFor(
                category.scriptureId,
                targetEd.languageCode,
                ReadingNavigationMode.NORMAL_PAGE_SWIPE
            )?.pageIndex ?: religiousState.progressFor(category.scriptureId, targetEd.languageCode)?.lastPage ?: 0
            pendingTargetPage = targetNormal
            pendingTargetChapter = null
            pendingTargetAyah = null
            activeLanguageCode = targetEd.languageCode
        },
        onSearchInScripture = onSearchInScripture,
        onSmartSearchScripture = onSmartSearchScripture,
        onGetScriptureSuggestions = onGetScriptureSuggestions,
        onSearchSurahs = onSearchSurahs,
        onFindPageForAyah = onFindPageForAyah,
        onExtractFirstAyahOnPage = onExtractFirstAyahOnPage,
        onLookupTafsir = onLookupTafsir,
        onOpenTafsir = onOpenTafsir,
        onSaveProgress = { pg, total, chIdx ->
            if (activeEdition != null) {
                onSaveProgress(category.scriptureId, activeEdition.languageCode, pg, total, chIdx)
            }
        },
        onSaveProgressWithMode = { pg, total, chIdx, totalCh, mode ->
            if (activeEdition != null) {
                if (onSaveProgressWithMode != null) {
                    onSaveProgressWithMode(category.scriptureId, activeEdition.languageCode, pg, total, chIdx, totalCh, mode)
                } else {
                    onSaveProgress(category.scriptureId, activeEdition.languageCode, pg, total, chIdx)
                }
            }
        },
        onToggleBookmark = { pg, chIdx, chTitle, snippet, isBm ->
            if (activeEdition != null) {
                onToggleBookmark(category.scriptureId, activeEdition.languageCode, pg, chIdx, chTitle, snippet, isBm)
            }
        },
        onToggleBookmarkWithMode = { pg, chIdx, chTitle, snippet, isBm, mode ->
            if (activeEdition != null) {
                if (onToggleBookmarkWithMode != null) {
                    onToggleBookmarkWithMode(category.scriptureId, activeEdition.languageCode, pg, chIdx, chTitle, snippet, isBm, mode)
                } else {
                    onToggleBookmark(category.scriptureId, activeEdition.languageCode, pg, chIdx, chTitle, snippet, isBm)
                }
            }
        },
        onBack = onBack,
        onSetReaderTheme = onSetReaderTheme,
        onSetFontSize = onSetFontSize,
        onSetUseSerif = onSetUseSerif,
        onSetFullScreen = onSetFullScreen,
        modifier = modifier,
    )
}

/**
 * Shared physical-leaf 3D page-swiping reader used across ALL 6 religious books:
 * Quran, Bible, Bhagavad Gita, Dhammapada, Torah, and Tazkirul Quran.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedScriptureReaderScaffold(
    bookTitle: String,
    editionShortLabel: String,
    isQuran: Boolean,
    availableEditions: List<ScriptureEdition>,
    activeLanguageCode: String,
    loadedContent: LoadedScriptureContent?,
    isError: Boolean,
    errorMessage: String,
    initialPage: Int,
    bookmarkedPages: Set<Int>,
    preferences: UserPreferences,
    onClearPendingTargets: () -> Unit = {},
    onSwitchEdition: (String) -> Unit = {},
    onSearchInScripture: suspend (LoadedScriptureContent, String) -> List<ScriptureSearchHit>,
    onSmartSearchScripture: suspend (LoadedScriptureContent, String) -> List<ScriptureNavHit> = { _, _ -> emptyList() },
    onGetScriptureSuggestions: suspend (LoadedScriptureContent) -> List<ScriptureNavHit> = { emptyList() },
    onSearchSurahs: (String) -> List<QuranSearchResult> = { emptyList() },
    onFindPageForAyah: (LoadedScriptureContent, Int, Int?) -> Int = { c, s, _ -> c.chapterStartPages.getOrElse(s - 1) { 0 } },
    onExtractFirstAyahOnPage: (ScripturePage) -> Int = { 1 },
    onLookupTafsir: (Int, Int) -> TafsirLookupResult? = { _, _ -> null },
    onOpenTafsir: (volumeNumber: Int, chapterIndex: Int) -> Unit = { _, _ -> },
    onSaveProgress: (page: Int, total: Int, chIdx: Int) -> Unit,
    onToggleBookmark: (page: Int, chIdx: Int, chTitle: String, snippet: String, isBookmarked: Boolean) -> Unit,
    onBack: () -> Unit,
    onSetReaderTheme: (ReaderThemeMode) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetUseSerif: (Boolean) -> Unit,
    onSetFullScreen: (Boolean) -> Unit,
    initialNavigationMode: ReadingNavigationMode? = null,
    savedChapterModeIndex: Int? = null,
    bookmarkedPagesByMode: Map<ReadingNavigationMode, Set<Int>>? = null,
    onSetReadingNavigationMode: (ReadingNavigationMode) -> Unit = {},
    onSaveProgressWithMode: ((page: Int, total: Int, chIdx: Int, totalChapters: Int, mode: ReadingNavigationMode) -> Unit)? = null,
    onToggleBookmarkWithMode: ((page: Int, chIdx: Int, chTitle: String, snippet: String, isBookmarked: Boolean, mode: ReadingNavigationMode) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val deskColor = when (preferences.readerThemeMode) {
        ReaderThemeMode.LIGHT -> ReaderIvoryDesk
        ReaderThemeMode.SEPIA -> ReaderSepiaDesk
        ReaderThemeMode.DARK -> ReaderNightDesk
    }
    val paperColor = when (preferences.readerThemeMode) {
        ReaderThemeMode.LIGHT -> ReaderIvoryPaper
        ReaderThemeMode.SEPIA -> ReaderSepiaBackground
        ReaderThemeMode.DARK -> ReaderNightPaper
    }
    val edgeLayerColor = when (preferences.readerThemeMode) {
        ReaderThemeMode.LIGHT -> Color(0xFFDCD2C0)
        ReaderThemeMode.SEPIA -> Color(0xFFCCB998)
        ReaderThemeMode.DARK -> Color(0xFF0E1219)
    }
    val barColor = when (preferences.readerThemeMode) {
        ReaderThemeMode.LIGHT -> ReaderIvoryBar
        ReaderThemeMode.SEPIA -> ReaderSepiaSurface
        ReaderThemeMode.DARK -> ReaderNightBar
    }
    val inkColor = when (preferences.readerThemeMode) {
        ReaderThemeMode.LIGHT -> ReaderIvoryInk
        ReaderThemeMode.SEPIA -> ReaderSepiaInk
        ReaderThemeMode.DARK -> ReaderNightInk
    }
    val mutedColor = when (preferences.readerThemeMode) {
        ReaderThemeMode.LIGHT -> ReaderIvoryMuted
        ReaderThemeMode.SEPIA -> ReaderSepiaMuted
        ReaderThemeMode.DARK -> ReaderNightMuted
    }

    var showChaptersSheet by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(deskColor)
    ) {
        when {
            isError -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = errorMessage.ifBlank { "Unable to open this book." },
                        color = inkColor,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    FilterChip(selected = false, onClick = onBack, label = { Text("Return") })
                }
            }

            loadedContent == null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = IlluminatedGold, strokeWidth = 2.5.dp)
                    Spacer(Modifier.height(14.dp))
                    Text("Opening book…", color = mutedColor, style = MaterialTheme.typography.bodySmall)
                }
            }

            else -> key(loadedContent.scriptureId, loadedContent.languageCode) {
                val pages = loadedContent.pages
                val chapters = loadedContent.chapters
                val chapterStartPages = loadedContent.chapterStartPages
                val totalPages = pages.size
                val totalChapters = chapters.size.coerceAtLeast(1)

                val unitSpec = remember(loadedContent.scriptureId, loadedContent.languageCode) {
                    ReadingNavigationResolver.forScripture(loadedContent.scriptureId, loadedContent.languageCode)
                }
                val scriptureGroups = remember(loadedContent.scriptureId, loadedContent.languageCode, chapters) {
                    ReadingNavigationResolver.extractScriptureGroups(loadedContent.scriptureId, loadedContent.languageCode, chapters)
                }
                val canUseWholeChapterMode = chapters.size >= 2

                var activeNavMode by remember(initialNavigationMode) {
                    mutableStateOf(initialNavigationMode ?: preferences.readingNavigationMode)
                }
                val effectiveWholeChapterMode = activeNavMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE && canUseWholeChapterMode

                var lastNormalPage by remember {
                    mutableIntStateOf(initialPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)))
                }
                var lastChapterPos by remember {
                    val fallbackCh = ReadingNavigationResolver.chapterIndexForPage(initialPage, chapterStartPages)
                    mutableIntStateOf((savedChapterModeIndex ?: fallbackCh).coerceIn(0, (totalChapters - 1).coerceAtLeast(0)))
                }

                val normalPagerState = rememberPagerState(
                    initialPage = lastNormalPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
                    pageCount = { totalPages.coerceAtLeast(1) }
                )
                val chapterPagerState = rememberPagerState(
                    initialPage = lastChapterPos.coerceIn(0, (totalChapters - 1).coerceAtLeast(0)),
                    pageCount = { totalChapters }
                )
                val scope = rememberCoroutineScope()

                val currentChapterIndex = if (effectiveWholeChapterMode) {
                    chapterPagerState.currentPage.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
                } else {
                    pages.getOrNull(normalPagerState.currentPage.coerceIn(0, pages.lastIndex))?.chapterIndex ?: 0
                }
                val currentChapter = chapters.getOrNull(currentChapterIndex)
                val currentPageIndex = if (effectiveWholeChapterMode) {
                    chapterStartPages.getOrElse(currentChapterIndex) { 0 }.coerceIn(0, pages.lastIndex)
                } else {
                    normalPagerState.currentPage.coerceIn(0, pages.lastIndex)
                }
                val currentPage = pages[currentPageIndex]
                val currentGroup = remember(scriptureGroups, currentChapterIndex) {
                    ReadingNavigationResolver.groupForChapter(scriptureGroups, currentChapterIndex)
                }
                val currentGroupIndex = remember(scriptureGroups, currentGroup) {
                    if (currentGroup == null) -1 else scriptureGroups.indexOf(currentGroup)
                }

                val activeModeBookmarkedPages = remember(bookmarkedPages, bookmarkedPagesByMode, activeNavMode) {
                    bookmarkedPagesByMode?.get(activeNavMode) ?: bookmarkedPages
                }
                val bookmarkedChapters = remember(activeModeBookmarkedPages, chapterStartPages, effectiveWholeChapterMode) {
                    if (!effectiveWholeChapterMode) emptySet()
                    else activeModeBookmarkedPages.map {
                        ReadingNavigationResolver.chapterIndexForPage(it, chapterStartPages)
                    }.toSet()
                }
                val isCurrentBookmarked = if (effectiveWholeChapterMode) {
                    currentChapterIndex in bookmarkedChapters
                } else {
                    activeModeBookmarkedPages.contains(currentPage.pageIndex)
                }

                val currentSurahNum = currentChapterIndex + 1
                val currentAyahNum = remember(currentPage.pageIndex, isQuran) {
                    if (isQuran) onExtractFirstAyahOnPage(currentPage) else 1
                }
                val tafsirHit = remember(currentSurahNum, currentAyahNum, isQuran) {
                    if (isQuran) onLookupTafsir(currentSurahNum, currentAyahNum) else null
                }

                fun emitProgress(pg: Int, chIdx: Int, mode: ReadingNavigationMode) {
                    val safePg = pg.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                    val safeCh = chIdx.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
                    if (onSaveProgressWithMode != null) {
                        onSaveProgressWithMode(safePg, totalPages, safeCh, totalChapters, mode)
                    } else {
                        onSaveProgress(safePg, totalPages, safeCh)
                    }
                }

                LaunchedEffect(loadedContent.scriptureId, loadedContent.languageCode) {
                    onClearPendingTargets()
                }

                LaunchedEffect(normalPagerState, effectiveWholeChapterMode) {
                    if (effectiveWholeChapterMode) return@LaunchedEffect
                    snapshotFlow { normalPagerState.currentPage }
                        .distinctUntilChanged()
                        .collect { idx ->
                            val pg = pages.getOrNull(idx) ?: return@collect
                            lastNormalPage = pg.pageIndex
                            lastChapterPos = pg.chapterIndex
                            emitProgress(pg.pageIndex, pg.chapterIndex, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
                        }
                }

                LaunchedEffect(chapterPagerState, effectiveWholeChapterMode) {
                    if (!effectiveWholeChapterMode) return@LaunchedEffect
                    snapshotFlow { chapterPagerState.currentPage }
                        .distinctUntilChanged()
                        .collect { chIdx ->
                            val safeCh = chIdx.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
                            val startPg = chapterStartPages.getOrElse(safeCh) { 0 }
                            lastChapterPos = safeCh
                            emitProgress(startPg, safeCh, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
                        }
                }

                fun switchNavigationMode(newMode: ReadingNavigationMode) {
                    if (newMode == activeNavMode) return
                    if (effectiveWholeChapterMode && newMode == ReadingNavigationMode.NORMAL_PAGE_SWIPE) {
                        val ch = chapterPagerState.currentPage.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
                        val startPg = chapterStartPages.getOrElse(ch) { 0 }
                        emitProgress(startPg, ch, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
                        val destPage = ReadingNavigationResolver.resolvePageOnSwitchToNormalMode(
                            currentChapterIndex = ch,
                            savedNormalPage = lastNormalPage,
                            chapterStartPages = chapterStartPages,
                            totalPages = totalPages,
                        )
                        lastNormalPage = destPage
                        scope.launch { normalPagerState.scrollToPage(destPage) }
                    } else if (!effectiveWholeChapterMode && newMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE) {
                        val pg = normalPagerState.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                        val ch = ReadingNavigationResolver.chapterIndexForPage(pg, chapterStartPages)
                        emitProgress(pg, ch, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
                        lastNormalPage = pg
                        lastChapterPos = ch
                        scope.launch { chapterPagerState.scrollToPage(ch.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))) }
                    }
                    activeNavMode = newMode
                    onSetReadingNavigationMode(newMode)
                }

                fun jumpToChapter(chapterIdx: Int, animate: Boolean = false) {
                    val safeCh = chapterIdx.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
                    val startPg = chapterStartPages.getOrElse(safeCh) { 0 }.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                    lastChapterPos = safeCh
                    scope.launch {
                        if (effectiveWholeChapterMode) {
                            if (animate) chapterPagerState.animateScrollToPage(safeCh, animationSpec = tween(360))
                            else chapterPagerState.scrollToPage(safeCh)
                        } else {
                            lastNormalPage = startPg
                            if (animate) normalPagerState.animateScrollToPage(startPg, animationSpec = tween(360))
                            else normalPagerState.scrollToPage(startPg)
                        }
                    }
                }

                fun jumpToCanonicalPage(pageIdx: Int) {
                    val safePg = pageIdx.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                    val safeCh = ReadingNavigationResolver.chapterIndexForPage(safePg, chapterStartPages)
                    lastNormalPage = safePg
                    lastChapterPos = safeCh
                    scope.launch {
                        if (effectiveWholeChapterMode) {
                            chapterPagerState.scrollToPage(safeCh)
                        } else {
                            normalPagerState.scrollToPage(safePg)
                        }
                    }
                }

                fun goToPreviousUnit() {
                    if (effectiveWholeChapterMode) {
                        val target = (chapterPagerState.currentPage - 1).coerceAtLeast(0)
                        if (target != chapterPagerState.currentPage) {
                            scope.launch { chapterPagerState.animateScrollToPage(target, animationSpec = tween(360)) }
                        }
                    } else {
                        val target = (normalPagerState.currentPage - 1).coerceAtLeast(0)
                        if (target != normalPagerState.currentPage) {
                            scope.launch { normalPagerState.animateScrollToPage(target, animationSpec = tween(360)) }
                        }
                    }
                }

                fun goToNextUnit() {
                    if (effectiveWholeChapterMode) {
                        val target = (chapterPagerState.currentPage + 1).coerceAtMost((totalChapters - 1).coerceAtLeast(0))
                        if (target != chapterPagerState.currentPage) {
                            scope.launch { chapterPagerState.animateScrollToPage(target, animationSpec = tween(360)) }
                        }
                    } else {
                        val target = (normalPagerState.currentPage + 1).coerceAtMost((totalPages - 1).coerceAtLeast(0))
                        if (target != normalPagerState.currentPage) {
                            scope.launch { normalPagerState.animateScrollToPage(target, animationSpec = tween(360)) }
                        }
                    }
                }

                val showControls = !preferences.readerFullScreen
                val activePagerUnitCount = if (effectiveWholeChapterMode) totalChapters else totalPages
                val subtitleText = buildString {
                    if (editionShortLabel.isNotBlank()) {
                        append(editionShortLabel)
                        append(" · ")
                    }
                    if (currentGroup != null && effectiveWholeChapterMode) {
                        append(currentGroup.label)
                        append(" · ")
                    }
                    append(currentChapter?.title ?: currentPage.chapterTitle)
                }

                // Physical Book Deck with Stacked Edges + Tap Zones + 3D Leaf Peel
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(
                            top = if (showControls) 58.dp else 10.dp,
                            bottom = if (showControls) 78.dp else 10.dp,
                            start = 8.dp,
                            end = 8.dp,
                        )
                        .pointerInput(totalPages, totalChapters, effectiveWholeChapterMode, showControls) {
                            detectTapGestures { offset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val frac = offset.x / w
                                when {
                                    frac < 0.22f -> goToPreviousUnit()
                                    frac > 0.78f -> goToNextUnit()
                                    else -> onSetFullScreen(showControls)
                                }
                            }
                        }
                        .testTag("religious_reader_tap_surface")
                ) {
                    if (activePagerUnitCount > 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 6.dp, top = 4.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 12.dp, bottomEnd = 12.dp))
                                .background(edgeLayerColor.copy(alpha = 0.7f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 4.dp, top = 2.dp, bottom = 2.dp, end = 2.dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 11.dp, bottomEnd = 11.dp))
                                .background(edgeLayerColor)
                        )
                    }

                    if (effectiveWholeChapterMode) {
                        HorizontalPager(
                            state = chapterPagerState,
                            beyondViewportPageCount = 1,
                            key = { "ch_$it" },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = if (totalChapters > 1) 4.dp else 0.dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                                .testTag("religious_reader_pager")
                        ) { chIdx ->
                            val pageOffset = (chapterPagerState.currentPage - chIdx) + chapterPagerState.currentPageOffsetFraction
                            val z = if (pageOffset >= 0f) 2f else 1f
                            val isTurningOut = pageOffset > 0f && pageOffset <= 1f
                            val isUnderneath = pageOffset < 0f && pageOffset >= -1f
                            val chapterObj = chapters.getOrNull(chIdx) ?: return@HorizontalPager
                            val grp = ReadingNavigationResolver.groupForChapter(scriptureGroups, chIdx)

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(z)
                                    .graphicsLayer {
                                        cameraDistance = 18f * density
                                        if (isUnderneath) {
                                            translationX = size.width * pageOffset
                                            val scale = 0.985f + 0.015f * (1f - abs(pageOffset))
                                            scaleX = scale
                                            scaleY = scale
                                        } else if (isTurningOut) {
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                            rotationY = -5.5f * pageOffset
                                            translationX = -size.width * pageOffset * 0.08f
                                            alpha = 1f - 0.12f * pageOffset
                                        }
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        if (isUnderneath) {
                                            val shadowAlpha = (0.28f * abs(pageOffset)).coerceIn(0f, 0.28f)
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = shadowAlpha),
                                                        Color.Black.copy(alpha = shadowAlpha * 0.2f),
                                                        Color.Transparent
                                                    ),
                                                    startX = 0f,
                                                    endX = size.width * 0.55f
                                                )
                                            )
                                        }
                                        if (isTurningOut) {
                                            val edgeAlpha = (0.20f * (1f - abs(pageOffset - 0.5f) * 2f)).coerceIn(0f, 0.20f)
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = edgeAlpha * 0.35f),
                                                        Color.Black.copy(alpha = edgeAlpha)
                                                    ),
                                                    startX = size.width * 0.84f,
                                                    endX = size.width
                                                )
                                            )
                                        }
                                    }
                            ) {
                                ScriptureFullChapterLeaf(
                                    chapterIndex = chIdx,
                                    totalChapters = totalChapters,
                                    chapter = chapterObj,
                                    groupLabel = grp?.label,
                                    unitSpec = unitSpec,
                                    pages = pages,
                                    chapterStartPages = chapterStartPages,
                                    bookTitle = bookTitle,
                                    paperColor = paperColor,
                                    inkColor = inkColor,
                                    mutedColor = mutedColor,
                                    fontSizeSp = preferences.readerFontSizeSp,
                                    useSerif = preferences.readerUseSerif,
                                    isBookmarked = chIdx in bookmarkedChapters,
                                )
                            }
                        }
                    } else {
                        HorizontalPager(
                            state = normalPagerState,
                            beyondViewportPageCount = 1,
                            key = { it },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = if (totalPages > 1) 4.dp else 0.dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                                .testTag("religious_reader_pager")
                        ) { pageIndex ->
                            val pageOffset = (normalPagerState.currentPage - pageIndex) + normalPagerState.currentPageOffsetFraction
                            val z = if (pageOffset >= 0f) 2f else 1f
                            val isTurningOut = pageOffset > 0f && pageOffset <= 1f
                            val isUnderneath = pageOffset < 0f && pageOffset >= -1f

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(z)
                                    .graphicsLayer {
                                        cameraDistance = 18f * density
                                        if (isUnderneath) {
                                            translationX = size.width * pageOffset
                                            val scale = 0.985f + 0.015f * (1f - abs(pageOffset))
                                            scaleX = scale
                                            scaleY = scale
                                        } else if (isTurningOut) {
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                            rotationY = -5.5f * pageOffset
                                            translationX = -size.width * pageOffset * 0.08f
                                            alpha = 1f - 0.12f * pageOffset
                                        }
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        if (isUnderneath) {
                                            val shadowAlpha = (0.28f * abs(pageOffset)).coerceIn(0f, 0.28f)
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = shadowAlpha),
                                                        Color.Black.copy(alpha = shadowAlpha * 0.2f),
                                                        Color.Transparent
                                                    ),
                                                    startX = 0f,
                                                    endX = size.width * 0.55f
                                                )
                                            )
                                        }
                                        if (isTurningOut) {
                                            val edgeAlpha = (0.20f * (1f - abs(pageOffset - 0.5f) * 2f)).coerceIn(0f, 0.20f)
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = edgeAlpha * 0.35f),
                                                        Color.Black.copy(alpha = edgeAlpha)
                                                    ),
                                                    startX = size.width * 0.84f,
                                                    endX = size.width
                                                )
                                            )
                                        }
                                    }
                            ) {
                                ScriptureLeafPage(
                                    page = pages[pageIndex],
                                    totalPages = totalPages,
                                    bookTitle = bookTitle,
                                    paperColor = paperColor,
                                    inkColor = inkColor,
                                    mutedColor = mutedColor,
                                    fontSizeSp = preferences.readerFontSizeSp,
                                    useSerif = preferences.readerUseSerif,
                                    isBookmarked = activeModeBookmarkedPages.contains(pageIndex),
                                )
                            }
                        }
                    }
                }

                // Minimal Top Bar
                AnimatedVisibility(
                    visible = showControls,
                    enter = slideInVertically { -it } + fadeIn(tween(180)),
                    exit = slideOutVertically { -it } + fadeOut(tween(150)),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Surface(
                        color = barColor.copy(alpha = 0.97f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .height(56.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("religious_reader_back")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = inkColor)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bookTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = PlayfairDisplayFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { showSearchSheet = true },
                                modifier = Modifier.testTag("religious_reader_search_btn")
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = "Search", tint = inkColor)
                            }
                            if (availableEditions.count { it.available } > 1) {
                                IconButton(
                                    onClick = { showLanguageSheet = true },
                                    modifier = Modifier.testTag("religious_reader_language_btn")
                                ) {
                                    Icon(Icons.Outlined.Translate, contentDescription = "Language", tint = inkColor)
                                }
                            }
                            IconButton(
                                onClick = {
                                    val targetPg = if (effectiveWholeChapterMode) {
                                        chapterStartPages.getOrElse(currentChapterIndex) { 0 }
                                    } else {
                                        currentPage.pageIndex
                                    }
                                    val bmTitle = currentChapter?.title ?: currentPage.chapterTitle
                                    val bmSnippet = pages.getOrNull(targetPg)?.text ?: currentPage.text
                                    if (onToggleBookmarkWithMode != null) {
                                        onToggleBookmarkWithMode(
                                            targetPg,
                                            currentChapterIndex,
                                            bmTitle,
                                            bmSnippet,
                                            isCurrentBookmarked,
                                            activeNavMode,
                                        )
                                    } else {
                                        onToggleBookmark(
                                            targetPg,
                                            currentChapterIndex,
                                            bmTitle,
                                            bmSnippet,
                                            isCurrentBookmarked,
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("religious_reader_bookmark_btn")
                            ) {
                                Icon(
                                    imageVector = if (isCurrentBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = if (isCurrentBookmarked) "Remove bookmark" else "Bookmark page",
                                    tint = if (isCurrentBookmarked) BookmarkRibbonRed else inkColor
                                )
                            }
                        }
                    }
                }

                // Minimal Bottom Bar (adapts smoothly to active navigation mode, preserves Quran Read Tafsir!)
                AnimatedVisibility(
                    visible = showControls,
                    enter = slideInVertically { it } + fadeIn(tween(180)),
                    exit = slideOutVertically { it } + fadeOut(tween(150)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        color = barColor.copy(alpha = 0.97f),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            val progress = if (effectiveWholeChapterMode) {
                                ((currentChapterIndex + 1).toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f)
                            } else {
                                ((currentPage.pageIndex + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = IlluminatedGold,
                                trackColor = mutedColor.copy(alpha = 0.2f),
                                strokeCap = StrokeCap.Round
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { showChaptersSheet = true },
                                    modifier = Modifier.testTag("religious_reader_chapters_btn")
                                ) {
                                    Icon(Icons.Outlined.FormatListBulleted, contentDescription = unitSpec.browseLabel, tint = inkColor)
                                }

                                if (effectiveWholeChapterMode) {
                                    IconButton(
                                        onClick = ::goToPreviousUnit,
                                        enabled = currentChapterIndex > 0,
                                        modifier = Modifier.testTag("religious_reader_prev_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                            contentDescription = unitSpec.prevLabel,
                                            tint = if (currentChapterIndex > 0) inkColor else mutedColor.copy(alpha = 0.35f)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "${unitSpec.unitSingular} ${currentChapterIndex + 1} of $totalChapters · ${(progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = mutedColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("religious_reader_unit_indicator")
                                        )
                                        if (isQuran && tafsirHit != null) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = IlluminatedGold.copy(alpha = 0.14f),
                                                border = BorderStroke(0.6.dp, IlluminatedGold.copy(alpha = 0.5f)),
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { onOpenTafsir(tafsirHit.volumeNumber, tafsirHit.chapterIndex) }
                                                    .testTag("reader_read_tafsir_btn")
                                            ) {
                                                Text(
                                                    text = "Read Tafsir · $currentSurahNum:$currentAyahNum",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 10.sp,
                                                        color = inkColor
                                                    ),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = ::goToNextUnit,
                                        enabled = currentChapterIndex < totalChapters - 1,
                                        modifier = Modifier.testTag("religious_reader_next_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = unitSpec.nextLabel,
                                            tint = if (currentChapterIndex < totalChapters - 1) inkColor else mutedColor.copy(alpha = 0.35f)
                                        )
                                    }
                                } else if (isQuran && tafsirHit != null) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = IlluminatedGold.copy(alpha = 0.16f),
                                        border = BorderStroke(0.7.dp, IlluminatedGold.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable {
                                                onOpenTafsir(tafsirHit.volumeNumber, tafsirHit.chapterIndex)
                                            }
                                            .testTag("reader_read_tafsir_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                                contentDescription = null,
                                                tint = IlluminatedGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Read Tafsir · $currentSurahNum:$currentAyahNum",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = inkColor
                                                )
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Page ${currentPage.pageIndex + 1} of $totalPages · ${(progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedColor
                                    )
                                }

                                IconButton(
                                    onClick = { showAppearanceSheet = true },
                                    modifier = Modifier.testTag("religious_reader_appearance_btn")
                                ) {
                                    Icon(Icons.Outlined.TextFields, contentDescription = "Appearance", tint = inkColor)
                                }
                            }
                        }
                    }
                }

                // Chapters / Sections / Surahs Sheet (with hierarchical group jump row)
                if (showChaptersSheet) {
                    val chapterListState = rememberLazyListState()
                    LaunchedEffect(Unit) {
                        if (currentChapterIndex in chapters.indices) {
                            chapterListState.scrollToItem(currentChapterIndex)
                        }
                    }
                    ModalBottomSheet(
                        onDismissRequest = { showChaptersSheet = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                Text(
                                    text = "${unitSpec.browseLabel} (${chapters.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = PlayfairDisplayFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                if (!unitSpec.recensionNote.isNullOrBlank()) {
                                    Text(
                                        text = unitSpec.recensionNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IlluminatedGold,
                                    )
                                }
                            }
                            if (scriptureGroups.size >= 2) {
                                ChapterGroupJumpRow(
                                    groups = scriptureGroups,
                                    activeGroupIndex = currentGroupIndex,
                                    onSelectGroup = { grp ->
                                        scope.launch {
                                            chapterListState.scrollToItem(grp.startChapterIndex)
                                        }
                                    },
                                )
                            }
                            HorizontalDivider()
                            LazyColumn(
                                state = chapterListState,
                                modifier = Modifier.height(420.dp)
                            ) {
                                items(chapters, key = { it.index }) { ch ->
                                    val isActive = ch.index == currentChapterIndex
                                    val startPg = chapterStartPages.getOrElse(ch.index) { 0 }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showChaptersSheet = false
                                                jumpToChapter(ch.index, animate = false)
                                            }
                                            .padding(horizontal = 20.dp, vertical = 14.dp)
                                            .testTag("religious_chapter_row_${ch.index}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides if (ch.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                        ) {
                                            Text(
                                                text = ch.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isActive) IlluminatedGold else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = if (effectiveWholeChapterMode) {
                                                "${unitSpec.unitSingular} ${ch.index + 1}"
                                            } else {
                                                "p.${startPg + 1}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) IlluminatedGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                // Combined Smart Search Sheet for ALL Religious Books
                if (showSearchSheet) {
                    SmartScriptureSearchSheet(
                        bookTitle = bookTitle,
                        scriptureId = loadedContent.scriptureId,
                        onLoadSuggestions = { onGetScriptureSuggestions(loadedContent) },
                        onSmartSearch = { q -> onSmartSearchScripture(loadedContent, q) },
                        onSelectNavHit = { hit ->
                            showSearchSheet = false
                            if (hit.targetVolumeNumber != null) {
                                onOpenTafsir(hit.targetVolumeNumber, hit.chapterIndex)
                            } else {
                                jumpToCanonicalPage(hit.pageIndex)
                            }
                        },
                        onDismiss = { showSearchSheet = false }
                    )
                }

                // Edition / Language Switcher Sheet (only available editions)
                val switchableEditions = availableEditions.filter { it.available }
                if (showLanguageSheet && switchableEditions.size > 1) {
                    ModalBottomSheet(onDismissRequest = { showLanguageSheet = false }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Edition & Language",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlayfairDisplayFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Reading progress and bookmarks are kept separate for each edition and mode.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            switchableEditions.forEach { ed ->
                                val selected = ed.languageCode == activeLanguageCode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) IlluminatedGold else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (!selected) {
                                                // Persist active edition's progress before switching
                                                emitProgress(currentPageIndex, currentChapterIndex, activeNavMode)
                                                onSwitchEdition(ed.languageCode)
                                            }
                                            showLanguageSheet = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ed.displayLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (selected) "Active" else "Read",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IlluminatedGold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }

                // Reading Appearance & Navigation Sheet
                if (showAppearanceSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showAppearanceSheet = false },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Reading Appearance",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlayfairDisplayFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            ReadingNavigationSettingsSection(
                                activeMode = activeNavMode,
                                unitSpec = unitSpec,
                                currentChapterIndex = currentChapterIndex,
                                totalChapters = totalChapters,
                                currentChapterTitle = currentChapter?.title ?: currentPage.chapterTitle,
                                currentGroupLabel = currentGroup?.label,
                                isCurrentTitleRtl = currentChapter?.isRtl ?: currentPage.isRtl,
                                progressFraction = ((currentChapterIndex + 1).toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f),
                                canSelectWholeChapter = canUseWholeChapterMode,
                                onSelectMode = ::switchNavigationMode,
                                onPreviousChapter = {
                                    if (currentChapterIndex > 0) jumpToChapter(currentChapterIndex - 1, animate = true)
                                },
                                onNextChapter = {
                                    if (currentChapterIndex < totalChapters - 1) jumpToChapter(currentChapterIndex + 1, animate = true)
                                },
                                onBrowseChapters = {
                                    showAppearanceSheet = false
                                    showChaptersSheet = true
                                },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReaderThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = preferences.readerThemeMode == mode,
                                        onClick = { onSetReaderTheme(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Font Size: ${preferences.readerFontSizeSp.toInt()} sp",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Slider(
                                    value = preferences.readerFontSizeSp,
                                    onValueChange = onSetFontSize,
                                    valueRange = 14f..26f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = IlluminatedGold,
                                        activeTrackColor = IlluminatedGold
                                    )
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Classic Serif Typeface", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = preferences.readerUseSerif,
                                    onCheckedChange = onSetUseSerif
                                )
                            }
                            Spacer(Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-chapter / full-Surah / full-Adhyaya / full-Sukta / full-Vagga / full-section leaf
 * used when Whole Chapter / Section Swipe is active. Streams existing page slices lazily
 * in a LazyColumn with ZERO memory duplication and full RTL/LTR & Devanagari fidelity.
 */
@Composable
private fun ScriptureFullChapterLeaf(
    chapterIndex: Int,
    totalChapters: Int,
    chapter: ScriptureChapter,
    groupLabel: String?,
    unitSpec: ReadingUnitSpec,
    pages: List<ScripturePage>,
    chapterStartPages: List<Int>,
    bookTitle: String,
    paperColor: Color,
    inkColor: Color,
    mutedColor: Color,
    fontSizeSp: Float,
    useSerif: Boolean,
    isBookmarked: Boolean,
) {
    val bodyFont = if (useSerif) FontFamily.Serif else FontFamily.SansSerif
    val pageRange = remember(chapterIndex, chapterStartPages, pages.size) {
        ReadingNavigationResolver.chapterPageRange(chapterIndex, chapterStartPages, pages.size)
    }
    val sliceCount = (pageRange.last - pageRange.first + 1).coerceAtLeast(0)
    val firstPage = pages.getOrNull(pageRange.first)
    val isRtl = chapter.isRtl || (firstPage?.isRtl == true)
    val pageDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val lineHeightSp = if (isRtl) (fontSizeSp * 1.95f) else (fontSizeSp * 1.65f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(paperColor)
    ) {
        // Subtle inner gutter shadow near book spine
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(14.dp)
                .align(Alignment.CenterStart)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.09f), Color.Transparent)
                    )
                )
        )

        if (isBookmarked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 22.dp)
                    .width(16.dp)
                    .height(34.dp)
                    .background(BookmarkRibbonRed, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("religious_chapter_scroll_$chapterIndex"),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "hdr_$chapterIndex") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = buildString {
                            append(bookTitle)
                            if (!groupLabel.isNullOrBlank()) {
                                append(" · ")
                                append(groupLabel)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = IlluminatedGold,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides pageDirection) {
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                color = inkColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("religious_chapter_heading_$chapterIndex")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = mutedColor.copy(alpha = 0.25f))
                }
            }

            items(
                count = sliceCount,
                key = { offset -> "p_${chapterIndex}_${pageRange.first + offset}" }
            ) { offset ->
                val pg = pages[pageRange.first + offset]
                val sliceDir = if (pg.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides sliceDir) {
                    Text(
                        text = pg.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = bodyFont,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp.sp,
                            color = inkColor,
                            textAlign = TextAlign.Start
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "ftr_$chapterIndex") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalDivider(
                        color = mutedColor.copy(alpha = 0.22f),
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = buildString {
                            append("${unitSpec.unitSingular} ${chapterIndex + 1} of $totalChapters")
                            if (!unitSpec.recensionNote.isNullOrBlank()) {
                                append(" · ")
                                append(unitSpec.recensionNote)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = mutedColor),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("religious_chapter_folio_$chapterIndex")
                    )
                }
            }
        }
    }
}

@Composable
private fun ScriptureLeafPage(
    page: ScripturePage,
    totalPages: Int,
    bookTitle: String,
    paperColor: Color,
    inkColor: Color,
    mutedColor: Color,
    fontSizeSp: Float,
    useSerif: Boolean,
    isBookmarked: Boolean,
) {
    val bodyFont = if (useSerif) FontFamily.Serif else FontFamily.SansSerif
    val pageDirection = if (page.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val lineHeightSp = if (page.isRtl) (fontSizeSp * 1.95f) else (fontSizeSp * 1.65f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(paperColor)
    ) {
        // Subtle inner gutter shadow near book spine
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(14.dp)
                .align(Alignment.CenterStart)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.09f), Color.Transparent)
                    )
                )
        )

        if (isBookmarked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 22.dp)
                    .width(16.dp)
                    .height(34.dp)
                    .background(BookmarkRibbonRed, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Text(
                text = if (page.isChapterStart) page.chapterTitle else bookTitle,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (page.isChapterStart) inkColor else mutedColor
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = mutedColor.copy(alpha = 0.22f))
            Spacer(Modifier.height(16.dp))

            CompositionLocalProvider(LocalLayoutDirection provides pageDirection) {
                Text(
                    text = page.text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = bodyFont,
                        fontSize = fontSizeSp.sp,
                        lineHeight = lineHeightSp.sp,
                        color = inkColor,
                        textAlign = TextAlign.Start
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "${page.pageIndex + 1} / $totalPages",
                style = MaterialTheme.typography.labelSmall.copy(color = mutedColor),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartScriptureSearchSheet(
    bookTitle: String,
    scriptureId: String,
    onLoadSuggestions: suspend () -> List<ScriptureNavHit>,
    onSmartSearch: suspend (String) -> List<ScriptureNavHit>,
    onSelectNavHit: (ScriptureNavHit) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<ScriptureNavHit>>(emptyList()) }
    var results by remember { mutableStateOf<List<ScriptureNavHit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    val placeholderText = remember(scriptureId) {
        when {
            scriptureId == "scripture_quran" -> "Surah number, name, 2:255, or word…"
            scriptureId == "scripture_bible" -> "Genesis 1, John 3:16, or word…"
            scriptureId == "scripture_gita" -> "Chapter (1–18), 2:47, or word…"
            scriptureId == "scripture_dhammapada" -> "Vagga name/number, verse, or word…"
            scriptureId == "scripture_torah" -> "Genesis 1, Deuteronomy 6, or word…"
            scriptureId.startsWith("tazkirul_quran") || scriptureId.startsWith("al_mukhtasar") -> "Volume (1–4), Surah, 2:255, or keyword…"
            else -> "Search chapter, verse, or word…"
        }
    }

    LaunchedEffect(scriptureId) {
        suggestions = onLoadSuggestions()
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(120)
        results = onSmartSearch(trimmed)
        searching = false
    }

    val navHits = remember(results) { results.filter { it.kind != ScriptureNavHitKind.PASSAGE } }
    val passageHits = remember(results) { results.filter { it.kind == ScriptureNavHitKind.PASSAGE } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Search · $bookTitle",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(placeholderText, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = IlluminatedGold) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("religious_search_clear")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("religious_search_input")
            )
            Spacer(Modifier.height(12.dp))

            when {
                searching -> Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = IlluminatedGold, modifier = Modifier.size(26.dp)) }

                query.trim().isEmpty() -> {
                    Text(
                        text = if (scriptureId == "scripture_quran") "Quick Jump — Surahs"
                        else if (scriptureId.startsWith("tazkirul_quran") || scriptureId.startsWith("al_mukhtasar")) "Volumes & Sections"
                        else "Suggestions",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = IlluminatedGold,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(suggestions, key = { "sug_${it.targetVolumeNumber ?: -1}_${it.chapterIndex}_${it.pageIndex}_${it.title}" }) { hit ->
                            ScriptureNavHitRow(hit = hit, highlightQuery = "", onClick = { onSelectNavHit(hit) })
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }

                results.isEmpty() -> Text(
                    text = "No matches found for \"$query\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )

                else -> LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (navHits.isNotEmpty()) {
                        item(key = "hdr_nav") {
                            Text(
                                text = "Chapters & References (${navHits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = IlluminatedGold,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                            )
                        }
                        items(navHits, key = { "nav_${it.targetVolumeNumber ?: -1}_${it.chapterIndex}_${it.pageIndex}_${it.title}" }) { hit ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectNavHit(hit) }
                                    .testTag("scripture_nav_hit_${hit.chapterIndex}")
                            ) {
                                ScriptureNavHitRow(hit = hit, highlightQuery = query, onClick = { onSelectNavHit(hit) })
                            }
                        }
                    }
                    if (passageHits.isNotEmpty()) {
                        item(key = "hdr_passages") {
                            Text(
                                text = "Matching Passages (${passageHits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = IlluminatedGold,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(top = if (navHits.isNotEmpty()) 10.dp else 2.dp, bottom = 4.dp)
                            )
                        }
                        items(passageHits, key = { "psg_${it.pageIndex}_${it.chapterIndex}" }) { hit ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectNavHit(hit) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = hit.title,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = hit.rightLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IlluminatedGold
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    CompositionLocalProvider(
                                        LocalLayoutDirection provides if (hit.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                    ) {
                                        Text(
                                            text = highlightQueryMatch(hit.subtitle, query, IlluminatedGold),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScriptureNavHitRow(
    hit: ScriptureNavHit,
    highlightQuery: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (hit.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Text(
                    text = highlightQueryMatch(hit.title, highlightQuery, IlluminatedGold),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hit.subtitle.isNotBlank()) {
                Text(
                    text = hit.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (hit.rightLabel.isNotBlank()) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = hit.rightLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IlluminatedGold
            )
        }
    }
}

private fun highlightQueryMatch(text: String, query: String, highlightColor: Color) = buildAnnotatedString {
    append(text)
    val q = query.trim()
    if (q.length < 2) return@buildAnnotatedString
    val lowerText = text.lowercase()
    val lowerQ = q.lowercase()
    var start = 0
    while (start < lowerText.length) {
        val idx = lowerText.indexOf(lowerQ, start)
        if (idx < 0) break
        addStyle(
            style = SpanStyle(
                background = highlightColor.copy(alpha = 0.28f),
                fontWeight = FontWeight.Bold
            ),
            start = idx,
            end = (idx + lowerQ.length).coerceAtMost(text.length)
        )
        start = idx + lowerQ.length
    }
}

