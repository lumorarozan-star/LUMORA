package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.text.Html
import android.text.method.LinkMovementMethod
import android.util.LruCache
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.data.local.BookEntity
import com.example.data.local.BookLanguage
import com.example.data.local.ReaderThemeMode
import com.example.data.reader.BookSearchCache
import com.example.data.reader.BookSearchHit
import com.example.data.reader.BookSearchHitKind
import com.example.data.reader.LoadedBookContent
import com.example.data.reader.ReaderPage
import com.example.data.reader.ReadingNavigationMode
import com.example.data.reader.ReadingNavigationResolver
import com.example.ui.components.ChapterGroupJumpRow
import com.example.ui.components.ReadingNavigationSettingsSection
import com.example.ui.theme.BookmarkRibbonRed
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IlluminatedGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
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
import com.example.viewmodel.LumoraUiState
import com.example.viewmodel.ReaderContentState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    bookId: String,
    initialPage: Int?,
    initialChapterIndex: Int? = null,
    initialLanguage: BookLanguage? = null,
    isAdminPreview: Boolean,
    uiState: LumoraUiState,
    readerState: ReaderContentState,
    onLoadBook: (BookEntity, BookLanguage) -> Unit,
    onBack: () -> Unit,
    onSaveProgress: (String, Int, Int, Int, BookLanguage) -> Unit,
    onToggleBookmark: (String, Int, String, String, Boolean, BookLanguage) -> Unit,
    onSetBookLanguage: (String, BookLanguage) -> Unit = { _, _ -> },
    onSetReaderTheme: (ReaderThemeMode) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetUseSerif: (Boolean) -> Unit,
    onSetFullScreen: (Boolean) -> Unit,
    onSetReadingNavigationMode: (ReadingNavigationMode) -> Unit = {},
    onSaveProgressWithMode: ((String, Int, Int, Int, Int, BookLanguage, ReadingNavigationMode) -> Unit)? = null,
    onToggleBookmarkWithMode: ((String, Int, String, String, Boolean, BookLanguage, ReadingNavigationMode) -> Unit)? = null,
    initialNavigationMode: ReadingNavigationMode? = null,
    modifier: Modifier = Modifier,
) {
    val book = uiState.allBooks.find { it.id == bookId }
    val prefs = uiState.preferences
    val scope = rememberCoroutineScope()

    var activeLanguage by remember(bookId, initialLanguage) {
        mutableStateOf(initialLanguage ?: book?.selectedLanguage ?: prefs.preferredReadingLanguage)
    }
    var activeNavMode by remember(bookId, initialNavigationMode) {
        mutableStateOf(initialNavigationMode ?: prefs.readingNavigationMode)
    }
    var pendingPageOverride by remember(bookId, initialPage) { mutableStateOf(initialPage) }
    var pendingChapterOverride by remember(bookId, initialChapterIndex) { mutableStateOf(initialChapterIndex) }

    var totalPages by remember(bookId, activeLanguage) {
        mutableIntStateOf((book?.totalPagesFor(activeLanguage) ?: 1).coerceAtLeast(1))
    }
    var targetInitialPositionApplied by remember(bookId, activeLanguage, pendingPageOverride, pendingChapterOverride) {
        mutableStateOf(false)
    }
    var pdfRenderer by remember(bookId) { mutableStateOf<PdfRenderer?>(null) }
    var pdfDescriptor by remember(bookId) { mutableStateOf<ParcelFileDescriptor?>(null) }
    val pdfCache = remember(bookId) { LruCache<Int, Bitmap>(4) }

    // Distraction-free reading by default: all bars/controls stay hidden until user taps center
    var showControls by remember(bookId) { mutableStateOf(false) }
    var controlInteractionTick by remember { mutableIntStateOf(0) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }

    // Track last known normal-mode page & chapter index independently per language for seamless mode switching
    var lastNormalPage by remember(bookId, activeLanguage) {
        val saved = uiState.modeProgressFor(bookId, activeLanguage, ReadingNavigationMode.NORMAL_PAGE_SWIPE)?.pageIndex
        mutableIntStateOf((pendingPageOverride ?: saved ?: book?.lastPageFor(activeLanguage) ?: 0).coerceAtLeast(0))
    }
    var lastChapterPos by remember(bookId, activeLanguage) {
        val savedCh = uiState.modeProgressFor(bookId, activeLanguage, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)?.chapterIndex
        val fallbackCh = if (activeLanguage == BookLanguage.HINGLISH) book?.lastChapterIndexHinglish else book?.lastChapterIndex
        mutableIntStateOf((pendingChapterOverride ?: savedCh ?: fallbackCh ?: 0).coerceAtLeast(0))
    }

    // Auto-hide reader controls after 4.5s of inactivity when no sheet is open
    LaunchedEffect(showControls, controlInteractionTick, showAppearanceSheet, showChaptersSheet, showSearchSheet) {
        if (showControls && !showAppearanceSheet && !showChaptersSheet && !showSearchSheet) {
            delay(4500L)
            showControls = false
        }
    }

    LaunchedEffect(bookId, activeLanguage, book?.localFilePath, uiState.chaptersByBook[bookId]?.size) {
        if (book != null) {
            onLoadBook(book, activeLanguage)
        }
    }

    DisposableEffect(readerState) {
        val ready = readerState as? ReaderContentState.Ready
        if (ready?.content?.isPdf == true && !ready.content.pdfFilePath.isNullOrBlank()) {
            val file = File(ready.content.pdfFilePath)
            if (file.exists()) {
                runCatching {
                    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    val renderer = PdfRenderer(fd)
                    pdfDescriptor = fd
                    pdfRenderer = renderer
                    totalPages = renderer.pageCount.coerceAtLeast(1)
                }
            }
        }
        onDispose {
            pdfCache.evictAll()
            runCatching { pdfRenderer?.close() }
            runCatching { pdfDescriptor?.close() }
            pdfRenderer = null
            pdfDescriptor = null
        }
    }

    val readyContent = (readerState as? ReaderContentState.Ready)?.content
    val chapterList = readyContent?.chapters.orEmpty()
    val totalChapters = chapterList.size.coerceAtLeast(1)
    val chapterStartPagesList = remember(chapterList) { chapterList.map { it.startPageIndex } }
    val unitSpec = remember(chapterList) { ReadingNavigationResolver.forGeneralBook(chapterList) }
    val bookGroups = remember(chapterList) { ReadingNavigationResolver.extractBookGroups(chapterList) }
    val canUseWholeChapterMode = readyContent != null && !readyContent.isPdf && chapterList.size >= 2
    val effectiveWholeChapterMode = activeNavMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE && canUseWholeChapterMode

    val startPage = (pendingPageOverride ?: lastNormalPage).coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val normalPagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { totalPages.coerceAtLeast(1) }
    )
    val chapterPagerState = rememberPagerState(
        initialPage = lastChapterPos.coerceIn(0, (totalChapters - 1).coerceAtLeast(0)),
        pageCount = { totalChapters.coerceAtLeast(1) }
    )

    val currentPage = if (effectiveWholeChapterMode) {
        val chIdx = chapterPagerState.currentPage.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
        chapterStartPagesList.getOrElse(chIdx) { 0 }.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    } else {
        normalPagerState.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    }

    val currentChapterIndex = if (effectiveWholeChapterMode) {
        chapterPagerState.currentPage.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
    } else {
        ReadingNavigationResolver.chapterIndexForPage(currentPage, chapterStartPagesList)
    }

    val bookBookmarks = remember(uiState.bookmarks, bookId, activeLanguage, activeNavMode) {
        uiState.bookmarks
            .filter {
                it.bookId == bookId &&
                    it.bookLanguage == activeLanguage &&
                    it.navigationMode == activeNavMode.name
            }
            .sortedBy { it.pageIndex }
    }
    val bookmarkedPages = remember(bookBookmarks) {
        bookBookmarks.map { it.pageIndex }.toSet()
    }
    val bookmarkedChapterStarts = remember(bookBookmarks, chapterStartPagesList, effectiveWholeChapterMode) {
        if (!effectiveWholeChapterMode) emptySet()
        else bookBookmarks.map {
            ReadingNavigationResolver.chapterIndexForPage(it.pageIndex, chapterStartPagesList)
        }.toSet()
    }
    val isCurrentUnitBookmarked = if (effectiveWholeChapterMode) {
        currentChapterIndex in bookmarkedChapterStarts
    } else {
        currentPage in bookmarkedPages
    }

    fun emitProgress(page: Int, chapterIdx: Int, mode: ReadingNavigationMode) {
        if (book == null || isAdminPreview || readyContent == null) return
        if (readyContent.language != activeLanguage || !readyContent.isCompleteBook) return
        val safePage = page.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        val safeCh = chapterIdx.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
        if (onSaveProgressWithMode != null) {
            onSaveProgressWithMode(book.id, safePage, totalPages, safeCh, totalChapters, activeLanguage, mode)
        } else {
            onSaveProgress(book.id, safePage, totalPages, safeCh, activeLanguage)
        }
    }

    LaunchedEffect(readerState, activeLanguage) {
        if (readerState is ReaderContentState.Ready && readerState.content.language == activeLanguage) {
            val count = if (readerState.content.isPdf) {
                (pdfRenderer?.pageCount ?: 1).coerceAtLeast(1)
            } else {
                readerState.content.pages.size.coerceAtLeast(1)
            }
            totalPages = count
            val chStarts = readerState.content.chapters.map { it.startPageIndex }
            val chCount = readerState.content.chapters.size.coerceAtLeast(1)
            if (!targetInitialPositionApplied) {
                val chapterPage = pendingChapterOverride?.let { chIdx ->
                    readerState.content.chapters.getOrNull(chIdx)?.startPageIndex
                }
                val savedNormal = uiState.modeProgressFor(bookId, activeLanguage, ReadingNavigationMode.NORMAL_PAGE_SWIPE)?.pageIndex
                val destPage = (chapterPage ?: pendingPageOverride ?: savedNormal ?: book?.lastPageFor(activeLanguage) ?: 0)
                    .coerceIn(0, count - 1)
                val savedChapter = uiState.modeProgressFor(bookId, activeLanguage, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)?.chapterIndex
                val fromPageOverride = if (pendingPageOverride != null) {
                    ReadingNavigationResolver.chapterIndexForPage(destPage, chStarts)
                } else {
                    null
                }
                val destCh = (pendingChapterOverride
                    ?: fromPageOverride
                    ?: savedChapter
                    ?: ReadingNavigationResolver.chapterIndexForPage(destPage, chStarts))
                    .coerceIn(0, chCount - 1)

                lastNormalPage = destPage
                lastChapterPos = destCh
                if (normalPagerState.currentPage != destPage) {
                    normalPagerState.scrollToPage(destPage)
                }
                if (chapterPagerState.currentPage != destCh) {
                    chapterPagerState.scrollToPage(destCh)
                }
                targetInitialPositionApplied = true
            }
        }
    }

    // Save reading progress independently per language & mode after page/chapter turn settles
    LaunchedEffect(normalPagerState, totalPages, readyContent, activeLanguage, effectiveWholeChapterMode) {
        if (effectiveWholeChapterMode) return@LaunchedEffect
        if (book == null || isAdminPreview || readyContent == null) return@LaunchedEffect
        if (readyContent.language != activeLanguage || !readyContent.isCompleteBook) return@LaunchedEffect
        snapshotFlow { normalPagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val safePage = settled.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                val chapterIdx = ReadingNavigationResolver.chapterIndexForPage(safePage, chapterStartPagesList)
                lastNormalPage = safePage
                lastChapterPos = chapterIdx
                emitProgress(safePage, chapterIdx, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
            }
    }

    LaunchedEffect(chapterPagerState, totalChapters, readyContent, activeLanguage, effectiveWholeChapterMode) {
        if (!effectiveWholeChapterMode) return@LaunchedEffect
        if (book == null || isAdminPreview) return@LaunchedEffect
        if (readyContent.language != activeLanguage || !readyContent.isCompleteBook) return@LaunchedEffect
        snapshotFlow { chapterPagerState.settledPage }
            .distinctUntilChanged()
            .collect { settledCh ->
                val safeCh = settledCh.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
                val startPg = chapterStartPagesList.getOrElse(safeCh) { 0 }
                lastChapterPos = safeCh
                emitProgress(startPg, safeCh, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
            }
    }

    fun switchNavigationMode(newMode: ReadingNavigationMode) {
        if (newMode == activeNavMode) return
        controlInteractionTick++
        // Preserve current chapter & approximate reading position across mode switches
        if (effectiveWholeChapterMode && newMode == ReadingNavigationMode.NORMAL_PAGE_SWIPE) {
            val ch = chapterPagerState.currentPage.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
            val startPg = chapterStartPagesList.getOrElse(ch) { 0 }
            emitProgress(startPg, ch, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
            val destPage = ReadingNavigationResolver.resolvePageOnSwitchToNormalMode(
                currentChapterIndex = ch,
                savedNormalPage = lastNormalPage,
                chapterStartPages = chapterStartPagesList,
                totalPages = totalPages,
            )
            lastNormalPage = destPage
            scope.launch { normalPagerState.scrollToPage(destPage) }
        } else if (!effectiveWholeChapterMode && newMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE) {
            val pg = normalPagerState.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
            val ch = ReadingNavigationResolver.chapterIndexForPage(pg, chapterStartPagesList)
            emitProgress(pg, ch, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
            lastNormalPage = pg
            lastChapterPos = ch
            scope.launch { chapterPagerState.scrollToPage(ch.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))) }
        }
        activeNavMode = newMode
        onSetReadingNavigationMode(newMode)
    }

    fun switchEditionLanguage(newLang: BookLanguage) {
        if (newLang == activeLanguage) return
        controlInteractionTick++
        // Persist current language position before switching
        if (effectiveWholeChapterMode) {
            val ch = chapterPagerState.currentPage.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
            val startPg = chapterStartPagesList.getOrElse(ch) { 0 }
            emitProgress(startPg, ch, ReadingNavigationMode.WHOLE_CHAPTER_SWIPE)
        } else {
            val pg = normalPagerState.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
            val ch = ReadingNavigationResolver.chapterIndexForPage(pg, chapterStartPagesList)
            emitProgress(pg, ch, ReadingNavigationMode.NORMAL_PAGE_SWIPE)
        }
        pendingPageOverride = null
        pendingChapterOverride = null
        activeLanguage = newLang
        if (book != null) {
            onSetBookLanguage(book.id, newLang)
        }
    }

    val colors = when (prefs.readerThemeMode) {
        ReaderThemeMode.LIGHT -> ReaderPaperColors(
            desk = ReaderIvoryDesk,
            paper = ReaderIvoryPaper,
            bar = ReaderIvoryBar,
            ink = ReaderIvoryInk,
            muted = ReaderIvoryMuted,
            edgeLayer = Color(0xFFE1D8C7),
            spineShadow = Color(0x20352715),
            accent = IlluminatedGold,
            isDark = false,
            ribbon = BookmarkRibbonRed,
        )
        ReaderThemeMode.SEPIA -> ReaderPaperColors(
            desk = ReaderSepiaDesk,
            paper = ReaderSepiaBackground,
            bar = ReaderSepiaSurface,
            ink = ReaderSepiaInk,
            muted = ReaderSepiaMuted,
            edgeLayer = Color(0xFFD7C6A7),
            spineShadow = Color(0x243B2A14),
            accent = Color(0xFF9C7228),
            isDark = false,
            ribbon = BookmarkRibbonRed,
        )
        ReaderThemeMode.DARK -> ReaderPaperColors(
            desk = Color(0xFF101216),
            paper = Color(0xFF17191E),
            bar = Color(0xFF13161B),
            ink = Color(0xFFE4DFD5),
            muted = Color(0xFF948D80),
            edgeLayer = Color(0xFF20242C),
            spineShadow = Color(0x55000000),
            accent = BrightGold,
            isDark = true,
            ribbon = BrightGold,
        )
    }

    val readerFontFamily = if (prefs.readerUseSerif) LoraSerifFamily else PlusJakartaSansFamily
    val activeChapterTitle = chapterList.getOrNull(currentChapterIndex)?.title ?: "Chapter"
    val activeGroup = remember(bookGroups, currentChapterIndex) {
        ReadingNavigationResolver.groupForChapter(bookGroups, currentChapterIndex)
    }
    val chapterStartPages = remember(readyContent?.chapters) {
        readyContent?.chapters?.associateBy { it.startPageIndex } ?: emptyMap()
    }

    fun jumpToChapter(chapterIdx: Int, animate: Boolean = true) {
        val safeCh = chapterIdx.coerceIn(0, (totalChapters - 1).coerceAtLeast(0))
        val destPage = chapterStartPagesList.getOrElse(safeCh) { 0 }.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        lastChapterPos = safeCh
        scope.launch {
            if (effectiveWholeChapterMode) {
                if (animate) chapterPagerState.animateScrollToPage(safeCh, animationSpec = tween(durationMillis = 360))
                else chapterPagerState.scrollToPage(safeCh)
            } else {
                lastNormalPage = destPage
                if (animate) normalPagerState.animateScrollToPage(destPage, animationSpec = tween(durationMillis = 360))
                else normalPagerState.scrollToPage(destPage)
            }
        }
    }

    fun jumpToCanonicalPage(pageIdx: Int, animate: Boolean = false) {
        val safePage = pageIdx.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        val safeCh = ReadingNavigationResolver.chapterIndexForPage(safePage, chapterStartPagesList)
        lastNormalPage = safePage
        lastChapterPos = safeCh
        scope.launch {
            if (effectiveWholeChapterMode) {
                if (animate) chapterPagerState.animateScrollToPage(safeCh, animationSpec = tween(durationMillis = 360))
                else chapterPagerState.scrollToPage(safeCh)
            } else {
                if (animate) normalPagerState.animateScrollToPage(safePage, animationSpec = tween(durationMillis = 360))
                else normalPagerState.scrollToPage(safePage)
            }
        }
    }

    fun goToPreviousUnit() {
        if (effectiveWholeChapterMode) {
            val target = (chapterPagerState.currentPage - 1).coerceAtLeast(0)
            if (target != chapterPagerState.currentPage) {
                scope.launch {
                    chapterPagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 360))
                }
            }
        } else {
            val target = (normalPagerState.currentPage - 1).coerceAtLeast(0)
            if (target != normalPagerState.currentPage) {
                scope.launch {
                    normalPagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 360))
                }
            }
        }
    }

    fun goToNextUnit() {
        if (effectiveWholeChapterMode) {
            val target = (chapterPagerState.currentPage + 1).coerceAtMost((totalChapters - 1).coerceAtLeast(0))
            if (target != chapterPagerState.currentPage) {
                scope.launch {
                    chapterPagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 360))
                }
            }
        } else {
            val target = (normalPagerState.currentPage + 1).coerceAtMost((totalPages - 1).coerceAtLeast(0))
            if (target != normalPagerState.currentPage) {
                scope.launch {
                    normalPagerState.animateScrollToPage(target, animationSpec = tween(durationMillis = 360))
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.desk)
    ) {
        when (readerState) {
            is ReaderContentState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Opening book…",
                            fontFamily = LoraSerifFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 15.sp,
                            color = colors.muted
                        )
                    }
                }
            }
            is ReaderContentState.Error -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Unable to Open Book", style = MaterialTheme.typography.headlineSmall, color = colors.ink)
                    Spacer(Modifier.height(8.dp))
                    Text(readerState.message, style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = onBack) { Text("Return", color = colors.accent) }
                }
            }
            is ReaderContentState.Ready -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(
                            top = if (showControls) 58.dp else 10.dp,
                            bottom = if (showControls) 78.dp else 10.dp,
                            start = 8.dp,
                            end = 8.dp
                        )
                        .pointerInput(totalPages, totalChapters, effectiveWholeChapterMode) {
                            detectTapGestures { offset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val frac = offset.x / w
                                when {
                                    frac < 0.22f -> goToPreviousUnit()
                                    frac > 0.78f -> goToNextUnit()
                                    else -> {
                                        showControls = !showControls
                                        controlInteractionTick++
                                    }
                                }
                            }
                        }
                        .testTag("reader_tap_surface")
                ) {
                    val activePagerState = if (effectiveWholeChapterMode) chapterPagerState else normalPagerState
                    val activeUnitCount = if (effectiveWholeChapterMode) totalChapters else totalPages

                    // Subtle stacked paper-edges peeking behind the right margin like a physical book
                    if (activeUnitCount > 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 6.dp, top = 4.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 12.dp, bottomEnd = 12.dp))
                                .background(colors.edgeLayer.copy(alpha = 0.7f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 4.dp, top = 2.dp, bottom = 2.dp, end = 2.dp)
                                .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 11.dp, bottomEnd = 11.dp))
                                .background(colors.edgeLayer)
                        )
                    }

                    // Stacked physical-leaf HorizontalPager supporting BOTH Normal Page Swipe & Whole Chapter Swipe
                    HorizontalPager(
                        state = activePagerState,
                        beyondViewportPageCount = 1,
                        key = { idx -> if (effectiveWholeChapterMode) "ch_$idx" else "pg_$idx" },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = if (activeUnitCount > 1) 4.dp else 0.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                            .testTag("reader_pager")
                    ) { pagerIndex ->
                        val pageOffset = (activePagerState.currentPage - pagerIndex) + activePagerState.currentPageOffsetFraction
                        // Lower z-index for incoming page so current turning leaf glides OVER it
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
                                        // Pin the next page underneath so the outgoing leaf peels away from it
                                        translationX = size.width * pageOffset
                                        val scale = 0.985f + 0.015f * (1f - abs(pageOffset))
                                        scaleX = scale
                                        scaleY = scale
                                    } else if (isTurningOut) {
                                        // Subtle hinge curl near the spine as the leaf turns leftward
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        rotationY = -5.5f * pageOffset
                                        translationX = -size.width * pageOffset * 0.08f
                                        alpha = 1f - 0.12f * pageOffset
                                    }
                                }
                                .drawWithContent {
                                    drawContent()
                                    // Soft shadow cast over the underlying page while top leaf peels away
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
                                    // Subtle curled-paper highlight & trailing edge shadow on outgoing leaf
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
                            if (effectiveWholeChapterMode) {
                                val chRange = ReadingNavigationResolver.chapterPageRange(
                                    chapterIndex = pagerIndex,
                                    chapterStartPages = chapterStartPagesList,
                                    totalPages = readyContent?.pages?.size ?: 0,
                                )
                                val chapter = chapterList.getOrNull(pagerIndex)
                                ClassicFullChapterLeaf(
                                    bookTitle = book?.title.orEmpty(),
                                    chapterTitle = chapter?.title.orEmpty(),
                                    chapterIndex = pagerIndex,
                                    totalChapters = totalChapters,
                                    unitSingular = unitSpec.unitSingular,
                                    allPages = readyContent?.pages.orEmpty(),
                                    pageRange = chRange,
                                    isAdminPreview = isAdminPreview,
                                    isBookmarked = pagerIndex in bookmarkedChapterStarts,
                                    fontFamily = readerFontFamily,
                                    fontSizeSp = prefs.readerFontSizeSp,
                                    colors = colors,
                                )
                            } else if (readyContent?.isPdf == true) {
                                PdfBookPageLeaf(
                                    pdfRenderer = pdfRenderer,
                                    pdfCache = pdfCache,
                                    pageIndex = pagerIndex,
                                    totalPages = totalPages,
                                    bookTitle = book?.title.orEmpty(),
                                    isBookmarked = pagerIndex in bookmarkedPages,
                                    colors = colors
                                )
                            } else {
                                val page = readyContent?.pages?.getOrNull(pagerIndex)
                                val pageChapter = readyContent?.chapters
                                    ?.lastOrNull { it.startPageIndex <= pagerIndex }?.title ?: "Chapter"
                                val isChapterStart = chapterStartPages.containsKey(pagerIndex) && pagerIndex > 0
                                ClassicBookPageLeaf(
                                    bookTitle = book?.title.orEmpty(),
                                    chapterTitle = pageChapter,
                                    page = page,
                                    pageIndex = pagerIndex,
                                    totalPages = totalPages,
                                    isChapterStart = isChapterStart,
                                    isAdminPreview = isAdminPreview,
                                    isBookmarked = pagerIndex in bookmarkedPages,
                                    fontFamily = readerFontFamily,
                                    fontSizeSp = prefs.readerFontSizeSp,
                                    colors = colors
                                )
                            }
                        }
                    }
                }
            }
        }

        // Minimal, quiet top bar (strictly NO download, export, or share buttons)
        AnimatedVisibility(
            visible = showControls,
            enter = slideInVertically { -it } + fadeIn(tween(180)),
            exit = slideOutVertically { -it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .testTag("reader_top_bar")
        ) {
            Surface(
                color = colors.bar.copy(alpha = 0.97f),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = colors.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book?.title ?: "Reader",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeChapterTitle,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.3.sp),
                            color = colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Compact EN / Hinglish pill
                    Surface(
                        color = colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.14f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(0.8.dp, colors.accent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .clickable {
                                val nextLang = if (activeLanguage == BookLanguage.ENGLISH) {
                                    BookLanguage.HINGLISH
                                } else {
                                    BookLanguage.ENGLISH
                                }
                                switchEditionLanguage(nextLang)
                            }
                            .testTag("reader_language_btn")
                    ) {
                        Text(
                            text = activeLanguage.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp
                            ),
                            color = colors.ink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    // Quick Light / Dark paper toggle
                    IconButton(
                        onClick = {
                            controlInteractionTick++
                            val nextTheme = if (colors.isDark) ReaderThemeMode.LIGHT else ReaderThemeMode.DARK
                            onSetReaderTheme(nextTheme)
                        },
                        modifier = Modifier.testTag("reader_theme_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (colors.isDark) "Switch to light paper" else "Switch to dark mode",
                            tint = colors.ink
                        )
                    }
                    if (readyContent != null && !readyContent.isPdf) {
                        IconButton(
                            onClick = {
                                controlInteractionTick++
                                showSearchSheet = true
                            },
                            modifier = Modifier.testTag("reader_search_btn")
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search book", tint = colors.ink)
                        }
                    }
                    IconButton(
                        onClick = {
                            controlInteractionTick++
                            showChaptersSheet = true
                        },
                        modifier = Modifier.testTag("reader_chapters_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.List, contentDescription = "Table of contents", tint = colors.ink)
                    }
                    if (!isAdminPreview && readyContent?.isCompleteBook == true) {
                        IconButton(
                            onClick = {
                                controlInteractionTick++
                                if (book != null) {
                                    val targetPg = if (effectiveWholeChapterMode) {
                                        chapterStartPagesList.getOrElse(currentChapterIndex) { 0 }
                                    } else {
                                        currentPage
                                    }
                                    val snippet = readyContent.pages.getOrNull(targetPg)?.text.orEmpty()
                                        .ifBlank { "Page ${targetPg + 1}" }
                                    val bmMode = if (effectiveWholeChapterMode) {
                                        ReadingNavigationMode.WHOLE_CHAPTER_SWIPE
                                    } else {
                                        ReadingNavigationMode.NORMAL_PAGE_SWIPE
                                    }
                                    if (onToggleBookmarkWithMode != null) {
                                        onToggleBookmarkWithMode(
                                            book.id,
                                            targetPg,
                                            activeChapterTitle,
                                            snippet,
                                            isCurrentUnitBookmarked,
                                            activeLanguage,
                                            bmMode,
                                        )
                                    } else {
                                        onToggleBookmark(
                                            book.id,
                                            targetPg,
                                            activeChapterTitle,
                                            snippet,
                                            isCurrentUnitBookmarked,
                                            activeLanguage,
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("reader_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isCurrentUnitBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isCurrentUnitBookmarked) "Remove bookmark" else "Bookmark page",
                                tint = if (isCurrentUnitBookmarked) colors.ribbon else colors.ink
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            controlInteractionTick++
                            showAppearanceSheet = true
                        },
                        modifier = Modifier.testTag("reader_appearance_btn")
                    ) {
                        Icon(Icons.Outlined.TextFields, contentDescription = "Reading appearance", tint = colors.ink)
                    }
                }
            }
        }

        // Calm, slender bottom page navigation bar
        AnimatedVisibility(
            visible = showControls,
            enter = slideInVertically { it } + fadeIn(tween(180)),
            exit = slideOutVertically { it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag("reader_bottom_bar")
        ) {
            Surface(
                color = colors.bar.copy(alpha = 0.97f),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    val unitCount = if (effectiveWholeChapterMode) totalChapters else totalPages
                    val unitIndex = if (effectiveWholeChapterMode) currentChapterIndex else currentPage
                    val progress = ((unitIndex + 1).toFloat() / unitCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                    if (unitCount > 1) {
                        Slider(
                            value = unitIndex.toFloat(),
                            onValueChange = { newVal ->
                                controlInteractionTick++
                                val target = newVal.toInt().coerceIn(0, unitCount - 1)
                                if (effectiveWholeChapterMode) {
                                    if (target != chapterPagerState.currentPage) {
                                        scope.launch { chapterPagerState.scrollToPage(target) }
                                    }
                                } else {
                                    if (target != normalPagerState.currentPage) {
                                        scope.launch { normalPagerState.scrollToPage(target) }
                                    }
                                }
                            },
                            valueRange = 0f..(unitCount - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = colors.muted.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .testTag("reader_page_slider")
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = colors.accent,
                            trackColor = colors.muted.copy(alpha = 0.2f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                controlInteractionTick++
                                goToPreviousUnit()
                            },
                            enabled = unitIndex > 0,
                            modifier = Modifier.testTag("reader_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (unitIndex > 0) colors.ink else colors.muted.copy(alpha = 0.35f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Prev",
                                fontFamily = LoraSerifFamily,
                                color = if (unitIndex > 0) colors.ink else colors.muted.copy(alpha = 0.35f)
                            )
                        }
                        Text(
                            text = if (effectiveWholeChapterMode) {
                                "${unitSpec.unitSingular} ${unitIndex + 1} of $unitCount"
                            } else {
                                "${unitIndex + 1} of $unitCount"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LoraSerifFamily,
                                fontSize = 12.sp,
                                letterSpacing = 0.4.sp
                            ),
                            color = colors.muted,
                            modifier = Modifier.testTag("reader_page_indicator")
                        )
                        TextButton(
                            onClick = {
                                controlInteractionTick++
                                goToNextUnit()
                            },
                            enabled = unitIndex < unitCount - 1,
                            modifier = Modifier.testTag("reader_next_btn")
                        ) {
                            Text(
                                text = "Next",
                                fontFamily = LoraSerifFamily,
                                color = if (unitIndex < unitCount - 1) colors.ink else colors.muted.copy(alpha = 0.35f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (unitIndex < unitCount - 1) colors.ink else colors.muted.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAppearanceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Reading Comfort",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                ReadingNavigationSettingsSection(
                    activeMode = activeNavMode,
                    unitSpec = unitSpec,
                    currentChapterIndex = currentChapterIndex,
                    totalChapters = totalChapters,
                    currentChapterTitle = activeChapterTitle,
                    currentGroupLabel = activeGroup?.label,
                    isCurrentTitleRtl = false,
                    progressFraction = ((currentChapterIndex + 1).toFloat() / totalChapters.coerceAtLeast(1)),
                    canSelectWholeChapter = canUseWholeChapterMode,
                    onSelectMode = ::switchNavigationMode,
                    onPreviousChapter = {
                        if (currentChapterIndex > 0) jumpToChapter(currentChapterIndex - 1)
                    },
                    onNextChapter = {
                        if (currentChapterIndex < totalChapters - 1) jumpToChapter(currentChapterIndex + 1)
                    },
                    onBrowseChapters = {
                        showAppearanceSheet = false
                        showChaptersSheet = true
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Language", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BookLanguage.entries.forEach { lang ->
                        val avail = if (lang == BookLanguage.ENGLISH) book?.hasCompleteContent == true else book?.hasCompleteHinglish == true
                        FilterChip(
                            selected = activeLanguage == lang,
                            onClick = { switchEditionLanguage(lang) },
                            label = {
                                Text(
                                    if (avail) lang.label else "${lang.label} (Soon)",
                                    fontFamily = PlusJakartaSansFamily,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_sheet_lang_${lang.name.lowercase()}")
                        )
                    }
                }
                Text("Reading Theme", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(ReaderThemeMode.LIGHT, ReaderThemeMode.DARK).forEach { mode ->
                        val chipBg = if (mode == ReaderThemeMode.DARK) Color(0xFF17191E) else ReaderIvoryPaper
                        val chipFg = if (mode == ReaderThemeMode.DARK) Color(0xFFE4DFD5) else ReaderIvoryInk
                        val isSelected = prefs.readerThemeMode == mode ||
                            (mode == ReaderThemeMode.LIGHT && prefs.readerThemeMode == ReaderThemeMode.SEPIA)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = chipBg,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) IlluminatedGold else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetReaderTheme(mode) }
                                .testTag("reader_sheet_theme_${mode.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (mode == ReaderThemeMode.LIGHT) "Light Paper" else "Dark Mode",
                                    color = chipFg,
                                    fontFamily = LoraSerifFamily,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Text Size", style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSetFontSize((prefs.readerFontSizeSp - 1.5f).coerceAtLeast(13f)) }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease text size")
                        }
                        Text(
                            text = "${prefs.readerFontSizeSp.toInt()} pt",
                            fontFamily = LoraSerifFamily,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(onClick = { onSetFontSize((prefs.readerFontSizeSp + 1.5f).coerceAtMost(28f)) }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Increase text size")
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = prefs.readerUseSerif,
                        onClick = { onSetUseSerif(true) },
                        label = { Text("Book Serif", fontFamily = LoraSerifFamily) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !prefs.readerUseSerif,
                        onClick = { onSetUseSerif(false) },
                        label = { Text("Clean Sans", fontFamily = PlusJakartaSansFamily) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showChaptersSheet) {
        var selectedSheetTab by remember { mutableIntStateOf(0) }
        ModalBottomSheet(onDismissRequest = { showChaptersSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().height(420.dp).padding(bottom = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Contents",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    IconButton(onClick = { showChaptersSheet = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }
                TabRow(selectedTabIndex = selectedSheetTab) {
                    Tab(
                        selected = selectedSheetTab == 0,
                        onClick = { selectedSheetTab = 0 },
                        text = { Text("Chapters (${readyContent?.chapters?.size ?: 0})") }
                    )
                    Tab(
                        selected = selectedSheetTab == 1,
                        onClick = { selectedSheetTab = 1 },
                        text = { Text("Bookmarks (${bookBookmarks.size})") }
                    )
                }
                if (selectedSheetTab == 0) {
                    val tocListState = rememberLazyListState()
                    val activeGroupIdx = remember(bookGroups, currentChapterIndex) {
                        bookGroups.indexOfFirst { currentChapterIndex in it.startChapterIndex until it.endChapterIndexExclusive }
                    }
                    LaunchedEffect(showChaptersSheet) {
                        if (showChaptersSheet && currentChapterIndex in chapterList.indices) {
                            tocListState.scrollToItem(currentChapterIndex)
                        }
                    }
                    if (bookGroups.size >= 2) {
                        ChapterGroupJumpRow(
                            groups = bookGroups,
                            activeGroupIndex = activeGroupIdx,
                            onSelectGroup = { grp ->
                                scope.launch { tocListState.animateScrollToItem(grp.startChapterIndex) }
                            }
                        )
                    }
                    LazyColumn(state = tocListState, contentPadding = PaddingValues(vertical = 8.dp)) {
                        itemsIndexed(readyContent?.chapters.orEmpty(), key = { idx, _ -> "toc_$idx" }) { idx, chapter ->
                            val isActive = idx == currentChapterIndex
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        jumpToChapter(idx, animate = false)
                                        showChaptersSheet = false
                                    }
                                    .padding(
                                        start = if (chapter.isSubchapter) 38.dp else 20.dp,
                                        end = 20.dp,
                                        top = 13.dp,
                                        bottom = 13.dp
                                    )
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = if (chapter.isSubchapter) "↳ ${chapter.title}" else chapter.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (chapter.isSubchapter) PlusJakartaSansFamily else LoraSerifFamily,
                                            color = if (isActive) IlluminatedGold else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (isActive) FontWeight.Bold else if (chapter.isSubchapter) FontWeight.Normal else FontWeight.Medium
                                        ),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (effectiveWholeChapterMode) "${idx + 1}" else "${chapter.startPageIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LoraSerifFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                } else {
                    if (bookBookmarks.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No bookmarks yet. Tap the bookmark icon to place a ribbon on any page.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                            items(bookBookmarks, key = { it.id }) { bm ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            jumpToCanonicalPage(bm.pageIndex, animate = false)
                                            showChaptersSheet = false
                                        }
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = "Page ${bm.pageIndex + 1} · ${bm.chapterTitle}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = LoraSerifFamily)
                                        )
                                        Icon(Icons.Filled.Bookmark, contentDescription = null, tint = BookmarkRibbonRed, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = bm.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSearchSheet && readyContent != null && !readyContent.isPdf) {
        BookSearchSheet(
            bookId = bookId,
            bookTitle = book?.title.orEmpty(),
            content = readyContent,
            languageLabel = activeLanguage.label,
            onJumpToPage = { pageIdx ->
                showSearchSheet = false
                jumpToCanonicalPage(pageIdx, animate = false)
            },
            onDismiss = { showSearchSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookSearchSheet(
    bookId: String,
    bookTitle: String,
    content: LoadedBookContent,
    languageLabel: String,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember(bookId, content.language) { mutableStateOf("") }
    var hits by remember(bookId, content.language) { mutableStateOf<List<BookSearchHit>>(emptyList()) }
    var suggestions by remember(bookId, content.language) { mutableStateOf<List<BookSearchHit>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(bookId, content.language, content.pages.size) {
        val index = withContext(Dispatchers.Default) {
            BookSearchCache.getOrBuild(bookId, content)
        }
        suggestions = index.chapterSuggestions(limit = 30)
    }

    LaunchedEffect(query, bookId, content.language) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            hits = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(120)
        val found = withContext(Dispatchers.Default) {
            BookSearchCache.getOrBuild(bookId, content).search(trimmed)
        }
        hits = found
        isSearching = false
    }

    val chapterHits = remember(hits) {
        hits.filter { it.kind == BookSearchHitKind.CHAPTER || it.kind == BookSearchHitKind.SECTION }
    }
    val passageHits = remember(hits) {
        hits.filter { it.kind == BookSearchHitKind.PASSAGE }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Search Book",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "$bookTitle · $languageLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close search")
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Chapter 5, heading, or phrase…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = IlluminatedGold) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("reader_search_clear")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reader_search_input")
            )
            Spacer(Modifier.height(12.dp))

            when {
                isSearching -> Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = IlluminatedGold, modifier = Modifier.size(26.dp)) }

                query.trim().isEmpty() -> {
                    Text(
                        text = "Chapters (${content.chapters.size})",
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
                        items(suggestions, key = { "ch_sug_${it.chapterIndex}_${it.pageIndex}" }) { sug ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onJumpToPage(sug.pageIndex) }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (sug.kind == BookSearchHitKind.SECTION) "↳ ${sug.chapterTitle}" else sug.chapterTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "p.${sug.pageIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IlluminatedGold
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }

                hits.isEmpty() -> Text(
                    text = "No matches found for \"$query\" in $languageLabel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )

                else -> LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (chapterHits.isNotEmpty()) {
                        item(key = "hdr_ch") {
                            Text(
                                text = "Matching Chapters & Sections (${chapterHits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = IlluminatedGold,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                            )
                        }
                        items(chapterHits, key = { "ch_${it.chapterIndex}_${it.pageIndex}" }) { hit ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onJumpToPage(hit.pageIndex) }
                                    .testTag("reader_search_chapter_hit_${hit.chapterIndex}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = highlightBookMatch(hit.chapterTitle, query, IlluminatedGold),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = hit.snippet,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "p.${hit.pageIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = IlluminatedGold
                                    )
                                }
                            }
                        }
                    }
                    if (passageHits.isNotEmpty()) {
                        item(key = "hdr_psg") {
                            Text(
                                text = "Matching Passages (${passageHits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = IlluminatedGold,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(top = if (chapterHits.isNotEmpty()) 10.dp else 2.dp, bottom = 4.dp)
                            )
                        }
                        items(passageHits, key = { "psg_${it.pageIndex}_${it.chapterIndex}" }) { hit ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onJumpToPage(hit.pageIndex) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = hit.chapterTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "p.${hit.pageIndex + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IlluminatedGold
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = highlightBookMatch(hit.snippet, query, IlluminatedGold),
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

private fun highlightBookMatch(text: String, query: String, highlightColor: Color) = buildAnnotatedString {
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

@Composable
private fun ClassicBookPageLeaf(
    bookTitle: String,
    chapterTitle: String,
    page: ReaderPage?,
    pageIndex: Int,
    totalPages: Int,
    isChapterStart: Boolean,
    isAdminPreview: Boolean,
    isBookmarked: Boolean,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    colors: ReaderPaperColors,
) {
    val pageScroll = rememberScrollState()
    LaunchedEffect(pageIndex) { pageScroll.scrollTo(0) }

    val paragraphs = remember(page?.text) {
        page?.text.orEmpty()
            .split(Regex("\\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
            .drawWithContent {
                // Ultra-lightweight procedural warm paper fiber grain in Light / Cream mode (0 KB asset cost)
                if (!colors.isDark) {
                    val grainColor = Color(0x096B5332)
                    val cols = 14
                    val rows = 22
                    val cellW = size.width / cols
                    val cellH = size.height / rows
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val hash = ((r * 73856093) xor (c * 19349663) xor (pageIndex * 83492791)) and 0x7FFFFFFF
                            val ox = (hash % 97) / 97f * cellW
                            val oy = ((hash / 97) % 89) / 89f * cellH
                            val rad = 0.7f + (hash % 3) * 0.35f
                            drawCircle(
                                color = grainColor,
                                radius = rad,
                                center = Offset(c * cellW + ox, r * cellH + oy)
                            )
                        }
                    }
                }
                drawContent()
                // Subtle left-margin book spine vignette simulating the bound gutter
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.spineShadow, colors.spineShadow.copy(alpha = 0.04f), Color.Transparent),
                        startX = 0f,
                        endX = 28.dp.toPx()
                    ),
                    topLeft = Offset.Zero,
                    size = Size(28.dp.toPx(), size.height)
                )
                // Delicate hairline paper border
                drawRect(
                    color = colors.muted.copy(alpha = if (colors.isDark) 0.14f else 0.12f),
                    topLeft = Offset.Zero,
                    size = size,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 22.dp, top = 16.dp, bottom = 14.dp)
        ) {
            // Classic Running Header (Book Title · Chapter Title)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bookTitle,
                    fontFamily = LoraSerifFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = chapterTitle.uppercase(),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                    color = colors.muted.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.85f),
                    textAlign = TextAlign.End
                )
            }
            Spacer(Modifier.height(7.dp))
            HorizontalDivider(thickness = 0.6.dp, color = colors.muted.copy(alpha = 0.22f))

            // Scrollable paper body (only scrolls when user selects very large font size)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(pageScroll)
                    .padding(top = 18.dp, bottom = 12.dp)
            ) {
                if (isAdminPreview) {
                    Surface(
                        color = DeepNavy,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = "ADMIN PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(color = BrightGold, letterSpacing = 1.sp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (isChapterStart && chapterTitle.isNotBlank()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(1.dp)
                                .background(colors.accent.copy(alpha = 0.65f))
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = chapterTitle,
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (fontSizeSp + 4f).coerceAtMost(28f).sp,
                            lineHeight = (fontSizeSp + 10f).coerceAtMost(36f).sp,
                            color = colors.ink,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (page?.isHtml == true && !page.rawHtml.isNullOrBlank()) {
                    val textColorInt = colors.ink.toArgb()
                    AndroidView(
                        factory = { ctx ->
                            TextView(ctx).apply {
                                movementMethod = LinkMovementMethod.getInstance()
                                setLineSpacing(5f, 1.56f)
                            }
                        },
                        update = { tv ->
                            tv.setTextColor(textColorInt)
                            tv.textSize = fontSizeSp
                            tv.text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                Html.fromHtml(page.rawHtml, Html.FROM_HTML_MODE_COMPACT)
                            } else {
                                @Suppress("DEPRECATION")
                                Html.fromHtml(page.rawHtml)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    paragraphs.forEachIndexed { idx, para ->
                        val isShortHeading = para.length < 72 && !para.endsWith(".") && !para.endsWith("!") && !para.endsWith("?")
                        val shouldIndent = idx > 0 && !isShortHeading && !isChapterStart && para.length > 100
                        val paragraphStyle = TextStyle(
                            fontFamily = if (isShortHeading && para.length < 48) PlayfairDisplayFamily else fontFamily,
                            fontWeight = if (isShortHeading) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = if (isShortHeading) (fontSizeSp + 1f).sp else fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.68f).sp,
                            color = colors.ink,
                            textAlign = if (para.length >= 110 && !isShortHeading) TextAlign.Justify else TextAlign.Start,
                            textIndent = if (shouldIndent) TextIndent(firstLine = 18.sp) else TextIndent.None,
                            hyphens = Hyphens.Auto,
                            lineBreak = LineBreak.Paragraph,
                            letterSpacing = 0.1.sp,
                        )
                        Text(
                            text = para,
                            style = paragraphStyle,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (idx < paragraphs.lastIndex) {
                            Spacer(Modifier.height(if (isShortHeading) 8.dp else 11.dp))
                        }
                    }
                }
            }

            // Quiet classic printed-book folio footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(0.6.dp)
                        .background(colors.muted.copy(alpha = 0.3f))
                )
                Text(
                    text = "  ${pageIndex + 1}  ",
                    fontFamily = LoraSerifFamily,
                    fontSize = 11.5.sp,
                    color = colors.muted,
                    modifier = Modifier.testTag("reader_folio_${pageIndex}")
                )
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(0.6.dp)
                        .background(colors.muted.copy(alpha = 0.3f))
                )
            }
        }

        // Physical crimson/gold ribbon bookmark peeking from top-right edge when saved
        if (isBookmarked) {
            BookmarkRibbonTab(
                color = colors.ribbon,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 20.dp)
            )
        }
    }
}

/**
 * Full chapter/section leaf for Whole Chapter Swipe mode.
 * Uses a LazyColumn over the chapter's EXISTING slice of `allPages` so zero text
 * is duplicated in memory and even very long chapters scroll smoothly at 60fps.
 */
@Composable
private fun ClassicFullChapterLeaf(
    bookTitle: String,
    chapterTitle: String,
    chapterIndex: Int,
    totalChapters: Int,
    unitSingular: String,
    allPages: List<ReaderPage>,
    pageRange: IntRange,
    isAdminPreview: Boolean,
    isBookmarked: Boolean,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    colors: ReaderPaperColors,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(chapterIndex) { listState.scrollToItem(0) }

    val sliceIndices = remember(pageRange) {
        if (pageRange.isEmpty()) emptyList() else pageRange.toList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
            .drawWithContent {
                if (!colors.isDark) {
                    val grainColor = Color(0x096B5332)
                    val cols = 14
                    val rows = 22
                    val cellW = size.width / cols
                    val cellH = size.height / rows
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val hash = ((r * 73856093) xor (c * 19349663) xor (chapterIndex * 83492791)) and 0x7FFFFFFF
                            val ox = (hash % 97) / 97f * cellW
                            val oy = ((hash / 97) % 89) / 89f * cellH
                            val rad = 0.7f + (hash % 3) * 0.35f
                            drawCircle(
                                color = grainColor,
                                radius = rad,
                                center = Offset(c * cellW + ox, r * cellH + oy)
                            )
                        }
                    }
                }
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.spineShadow, colors.spineShadow.copy(alpha = 0.04f), Color.Transparent),
                        startX = 0f,
                        endX = 28.dp.toPx()
                    ),
                    topLeft = Offset.Zero,
                    size = Size(28.dp.toPx(), size.height)
                )
                drawRect(
                    color = colors.muted.copy(alpha = if (colors.isDark) 0.14f else 0.12f),
                    topLeft = Offset.Zero,
                    size = size,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 22.dp, top = 16.dp, bottom = 14.dp)
        ) {
            // Classic Running Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bookTitle,
                    fontFamily = LoraSerifFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "$unitSingular ${chapterIndex + 1} / $totalChapters".uppercase(),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 9.sp,
                    letterSpacing = 0.9.sp,
                    color = colors.accent.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
            Spacer(Modifier.height(7.dp))
            HorizontalDivider(thickness = 0.6.dp, color = colors.muted.copy(alpha = 0.22f))

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 18.dp, bottom = 20.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                item(key = "ch_header_$chapterIndex") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp)
                    ) {
                        if (isAdminPreview) {
                            Surface(
                                color = DeepNavy,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                Text(
                                    text = "ADMIN PREVIEW",
                                    style = MaterialTheme.typography.labelSmall.copy(color = BrightGold, letterSpacing = 1.sp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(1.dp)
                                .background(colors.accent.copy(alpha = 0.7f))
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = chapterTitle,
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (fontSizeSp + 4f).coerceAtMost(28f).sp,
                            lineHeight = (fontSizeSp + 10f).coerceAtMost(36f).sp,
                            color = colors.ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("reader_chapter_heading_$chapterIndex")
                        )
                    }
                }

                items(sliceIndices, key = { pageIdx -> "ch_${chapterIndex}_p_$pageIdx" }) { pageIdx ->
                    val page = allPages.getOrNull(pageIdx) ?: return@items
                    if (page.isHtml && !page.rawHtml.isNullOrBlank()) {
                        val textColorInt = colors.ink.toArgb()
                        AndroidView(
                            factory = { ctx ->
                                TextView(ctx).apply {
                                    movementMethod = LinkMovementMethod.getInstance()
                                    setLineSpacing(5f, 1.56f)
                                }
                            },
                            update = { tv ->
                                tv.setTextColor(textColorInt)
                                tv.textSize = fontSizeSp
                                tv.text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    Html.fromHtml(page.rawHtml, Html.FROM_HTML_MODE_COMPACT)
                                } else {
                                    @Suppress("DEPRECATION")
                                    Html.fromHtml(page.rawHtml)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 11.dp)
                        )
                    } else {
                        val paras = remember(page.text) {
                            page.text.split(Regex("\\n{2,}"))
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            paras.forEachIndexed { idx, para ->
                                val isShortHeading = para.length < 72 && !para.endsWith(".") && !para.endsWith("!") && !para.endsWith("?")
                                val shouldIndent = !isShortHeading && para.length > 100 && !(pageIdx == sliceIndices.firstOrNull() && idx == 0)
                                Text(
                                    text = para,
                                    style = TextStyle(
                                        fontFamily = if (isShortHeading && para.length < 48) PlayfairDisplayFamily else fontFamily,
                                        fontWeight = if (isShortHeading) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = if (isShortHeading) (fontSizeSp + 1f).sp else fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * 1.68f).sp,
                                        color = colors.ink,
                                        textAlign = if (para.length >= 110 && !isShortHeading) TextAlign.Justify else TextAlign.Start,
                                        textIndent = if (shouldIndent) TextIndent(firstLine = 18.sp) else TextIndent.None,
                                        hyphens = Hyphens.Auto,
                                        lineBreak = LineBreak.Paragraph,
                                        letterSpacing = 0.1.sp,
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(if (isShortHeading) 8.dp else 11.dp))
                            }
                        }
                    }
                }

                item(key = "ch_end_$chapterIndex") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(22.dp).height(0.6.dp).background(colors.accent.copy(alpha = 0.55f)))
                        Text(
                            text = if (chapterIndex < totalChapters - 1) "  End of $unitSingular · Swipe for next  "
                            else "  End of Book  ",
                            fontFamily = LoraSerifFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 11.sp,
                            color = colors.muted
                        )
                        Box(Modifier.width(22.dp).height(0.6.dp).background(colors.accent.copy(alpha = 0.55f)))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(Modifier.width(18.dp).height(0.6.dp).background(colors.muted.copy(alpha = 0.3f)))
                Text(
                    text = "  $unitSingular ${chapterIndex + 1} of $totalChapters  ",
                    fontFamily = LoraSerifFamily,
                    fontSize = 11.5.sp,
                    color = colors.muted,
                    modifier = Modifier.testTag("reader_chapter_folio_$chapterIndex")
                )
                Box(Modifier.width(18.dp).height(0.6.dp).background(colors.muted.copy(alpha = 0.3f)))
            }
        }

        if (isBookmarked) {
            BookmarkRibbonTab(
                color = colors.ribbon,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 20.dp)
            )
        }
    }
}

@Composable
private fun PdfBookPageLeaf(
    pdfRenderer: PdfRenderer?,
    pdfCache: LruCache<Int, Bitmap>,
    pageIndex: Int,
    totalPages: Int,
    bookTitle: String,
    isBookmarked: Boolean,
    colors: ReaderPaperColors,
) {
    var bmp by remember(pageIndex, pdfRenderer) { mutableStateOf(pdfCache.get(pageIndex)) }

    LaunchedEffect(pdfRenderer, pageIndex) {
        if (bmp != null || pdfRenderer == null) return@LaunchedEffect
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                val safe = pageIndex.coerceIn(0, (pdfRenderer.pageCount - 1).coerceAtLeast(0))
                pdfRenderer.openPage(safe).use { page ->
                    val scale = 2
                    val out = Bitmap.createBitmap(
                        (page.width * scale).coerceAtMost(1800),
                        (page.height * scale).coerceAtMost(2600),
                        Bitmap.Config.ARGB_8888
                    )
                    out.eraseColor(android.graphics.Color.WHITE)
                    page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    pdfCache.put(safe, out)
                    out
                }
            }.getOrNull()
        }
        bmp = rendered
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = bookTitle,
                fontFamily = LoraSerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 11.sp,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val loaded = bmp
                if (loaded != null) {
                    Image(
                        bitmap = loaded.asImageBitmap(),
                        contentDescription = "Page ${pageIndex + 1} of $totalPages",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp)
                }
            }
            Text(
                text = "${pageIndex + 1} / $totalPages",
                fontFamily = LoraSerifFamily,
                fontSize = 11.sp,
                color = colors.muted,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)
            )
        }
        if (isBookmarked) {
            BookmarkRibbonTab(
                color = colors.ribbon,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp)
            )
        }
    }
}

@Composable
private fun BookmarkRibbonTab(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.width(18.dp).height(34.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(w / 2f, h * 0.78f)
            lineTo(0f, h)
            close()
        }
        drawPath(path = path, color = color)
    }
}

private data class ReaderPaperColors(
    val desk: Color,
    val paper: Color,
    val bar: Color,
    val ink: Color,
    val muted: Color,
    val edgeLayer: Color,
    val spineShadow: Color,
    val accent: Color,
    val isDark: Boolean,
    val ribbon: Color,
)
