package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.insights.ReadingInsightsCalculator
import com.example.data.insights.ReadingInsightsRepository
import com.example.data.insights.ReadingInsightsSummary
import com.example.data.insights.ReadingSessionTracker
import com.example.data.local.AppThemeMode
import com.example.data.local.BookEntity
import com.example.data.local.BookLanguage
import com.example.data.local.BookSortOption
import com.example.data.local.BookmarkEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ChapterEntity
import com.example.data.local.ReaderThemeMode
import com.example.data.local.ReadingModeProgressEntity
import com.example.data.preferences.LumoraPreferences
import com.example.data.preferences.UserPreferences
import com.example.data.reader.AssetTocItem
import com.example.data.reader.LoadedBookContent
import com.example.data.reader.ReadingNavigationMode
import com.example.data.religious.CompanionBook
import com.example.data.religious.CompanionEdition
import com.example.data.religious.CompanionVolume
import com.example.data.religious.LoadedScriptureContent
import com.example.data.religious.QuranSearchResult
import com.example.data.religious.ReligiousCategory
import com.example.data.religious.ReligiousRepository
import com.example.data.religious.ScriptureBookmarkEntity
import com.example.data.religious.ScriptureEdition
import com.example.data.religious.ScripturePage
import com.example.data.religious.ScripturePreferenceEntity
import com.example.data.religious.ScriptureProgressEntity
import com.example.data.religious.ScriptureSearchHit
import com.example.data.religious.SurahMetadata
import com.example.data.religious.TafsirLookupResult
import com.example.data.repository.LumoraRepository
import com.example.security.AdminSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LumoraUiState(
    val isLoading: Boolean = true,
    val categories: List<CategoryEntity> = emptyList(),
    val allBooks: List<BookEntity> = emptyList(),
    val chaptersByBook: Map<String, List<ChapterEntity>> = emptyMap(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val modeProgressList: List<ReadingModeProgressEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val isAdminUnlocked: Boolean = false,
    val isBusyImporting: Boolean = false,
    val busyBookId: String? = null,
) {
    fun modeProgressFor(
        bookId: String,
        language: BookLanguage,
        navigationMode: ReadingNavigationMode,
    ): ReadingModeProgressEntity? = modeProgressList.firstOrNull {
        it.contentType == "BOOK" &&
            it.contentId == bookId &&
            it.languageCode == language.name &&
            it.navigationMode == navigationMode.name
    }
    val categoryMap: Map<String, CategoryEntity>
        get() = categories.associateBy { it.id }

    /** Public user-facing catalog: strictly published books only. */
    val books: List<BookEntity>
        get() = allBooks.filter { it.isPublished }

    val featuredBooks: List<BookEntity>
        get() = books.filter { it.isFeatured }.sortedByDescending { it.hasCompleteContent }

    val popularBooks: List<BookEntity>
        get() = books.filter { it.isPopular }.sortedByDescending { it.hasCompleteContent }

    val completeBooks: List<BookEntity>
        get() = books.filter { it.hasCompleteContent }

    val recentlyAddedBooks: List<BookEntity>
        get() = books.sortedByDescending { it.hasCompleteContent }.take(8)

    val continueReadingBooks: List<BookEntity>
        get() = books.filter { it.latestReadAt > 0L }.sortedByDescending { it.latestReadAt }

    val savedLibraryBooks: List<BookEntity>
        get() = books.filter { it.isSavedInLibrary }.sortedByDescending { it.latestReadAt }

    val favoriteBooks: List<BookEntity>
        get() = books.filter { it.isFavorite }

    fun chapterCountFor(bookId: String): Int = chaptersByBook[bookId]?.size ?: 0

    fun booksInCategory(
        categoryId: String,
        sort: BookSortOption = BookSortOption.RECENT,
        completeOnly: Boolean = false,
    ): List<BookEntity> {
        val filtered = books.filter { book ->
            book.categoryId == categoryId && (!completeOnly || book.hasCompleteContent)
        }
        return when (sort) {
            BookSortOption.TITLE -> filtered.sortedBy { it.title.lowercase() }
            BookSortOption.AUTHOR -> filtered.sortedBy { it.author.lowercase() }
            BookSortOption.YEAR_DESC -> filtered.sortedByDescending { extractYear(it.publicationYear) }
            BookSortOption.YEAR_ASC -> filtered.sortedBy { extractYear(it.publicationYear) }
            BookSortOption.RECENT -> filtered.sortedWith(
                compareByDescending<BookEntity> { it.hasCompleteContent }.thenBy { it.addedOrder }
            )
        }
    }

    fun searchBooks(
        query: String,
        categoryId: String? = null,
        publicDomainOnly: Boolean = false,
        completeOnly: Boolean = false,
    ): List<BookEntity> {
        val q = query.trim().lowercase()
        val catMap = categoryMap
        return books.filter { book ->
            val catName = catMap[book.categoryId]?.name.orEmpty().lowercase()
            val matchesQuery = q.isEmpty() ||
                book.title.lowercase().contains(q) ||
                book.subtitle.lowercase().contains(q) ||
                book.author.lowercase().contains(q) ||
                book.subject.lowercase().contains(q) ||
                book.keywords.lowercase().contains(q) ||
                catName.contains(q) ||
                book.licenseName.lowercase().contains(q)
            val matchesCategory = categoryId == null || book.categoryId == categoryId
            val matchesPd = !publicDomainOnly || book.copyrightStatus.contains("Public Domain", ignoreCase = true)
            val matchesComplete = !completeOnly || book.hasCompleteContent
            matchesQuery && matchesCategory && matchesPd && matchesComplete
        }
    }

    private fun extractYear(raw: String): Int {
        return Regex("\\d{4}").find(raw)?.value?.toIntOrNull() ?: 0
    }
}

sealed interface ReaderContentState {
    data object Loading : ReaderContentState
    data class Ready(val content: LoadedBookContent) : ReaderContentState
    data class Error(val message: String) : ReaderContentState
}

sealed interface ScriptureReaderContentState {
    data object Loading : ScriptureReaderContentState
    data class Ready(val content: LoadedScriptureContent) : ScriptureReaderContentState
    data class Error(val message: String) : ScriptureReaderContentState
}

data class ReligiousLibraryState(
    val categories: List<ReligiousCategory> = emptyList(),
    val companionBooks: List<CompanionBook> = emptyList(),
    val additionalScriptures: List<ReligiousCategory> = emptyList(),
    val surahs: List<SurahMetadata> = emptyList(),
    val progressList: List<ScriptureProgressEntity> = emptyList(),
    val modeProgressList: List<ReadingModeProgressEntity> = emptyList(),
    val bookmarks: List<ScriptureBookmarkEntity> = emptyList(),
    val preferencesByScripture: Map<String, ScripturePreferenceEntity> = emptyMap(),
) {
    fun progressFor(scriptureId: String, languageCode: String): ScriptureProgressEntity? =
        progressList.firstOrNull { it.scriptureId == scriptureId && it.languageCode == languageCode }

    fun modeProgressFor(
        scriptureId: String,
        languageCode: String,
        navigationMode: ReadingNavigationMode,
    ): ReadingModeProgressEntity? = modeProgressList.firstOrNull {
        it.contentType == "SCRIPTURE" &&
            it.contentId == scriptureId &&
            it.languageCode == languageCode &&
            it.navigationMode == navigationMode.name
    }

    fun latestProgressFor(scriptureId: String): ScriptureProgressEntity? =
        progressList.filter { it.scriptureId == scriptureId && it.lastReadAt > 0L }
            .maxByOrNull { it.lastReadAt }

    fun bookmarksFor(scriptureId: String, languageCode: String): List<ScriptureBookmarkEntity> =
        bookmarks.filter { it.scriptureId == scriptureId && it.languageCode == languageCode }
            .sortedBy { it.pageIndex }

    fun preferenceFor(scriptureId: String): ScripturePreferenceEntity? =
        preferencesByScripture[scriptureId]

    fun companionBookFor(religionId: String): CompanionBook? =
        companionBooks.firstOrNull { it.religionId == religionId }

    fun companionBooksFor(religionId: String): List<CompanionBook> =
        companionBooks.filter { it.religionId == religionId }

    fun companionBookById(bookId: String): CompanionBook? =
        companionBooks.firstOrNull { it.bookId == bookId }

    fun additionalScripturesFor(religionId: String): List<ReligiousCategory> =
        additionalScriptures.filter { it.religionId == religionId }

    fun resolveScripture(religionId: String, scriptureId: String? = null): ReligiousCategory? {
        if (!scriptureId.isNullOrBlank()) {
            additionalScriptures.firstOrNull { it.scriptureId == scriptureId }?.let { return it }
            categories.firstOrNull { it.scriptureId == scriptureId }?.let { return it }
        }
        return categories.firstOrNull { it.religionId == religionId }
    }

    fun totalAssetBytes(): Long =
        categories.flatMap { it.editions }.filter { it.available }.sumOf { it.sizeBytes } +
            additionalScriptures.flatMap { it.editions }.filter { it.available }.sumOf { it.sizeBytes } +
            companionBooks.flatMap { it.editions }.filter { it.available }.sumOf { it.sizeBytes }
}

class LumoraViewModel(
    private val repository: LumoraRepository,
    private val preferences: LumoraPreferences,
    private val religiousRepository: ReligiousRepository,
    private val readingInsightsRepository: ReadingInsightsRepository,
) : ViewModel() {

    val readingSessionTracker = ReadingSessionTracker(
        persist = { session -> readingInsightsRepository.saveSession(session) },
        scope = viewModelScope,
    )

    val readingInsights: StateFlow<ReadingInsightsSummary> = combine(
        readingInsightsRepository.allSessions,
        repository.allBooks,
        religiousRepository.allProgress,
    ) { sessions, books, scriptureProgress ->
        ReadingInsightsCalculator.compute(
            sessions = sessions,
            books = books,
            scriptureProgress = scriptureProgress,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReadingInsightsSummary(),
    )

    private val _isLoading = MutableStateFlow(true)
    private val _adminUnlocked = MutableStateFlow(false)
    private val _isBusyImporting = MutableStateFlow(false)
    private val _busyBookId = MutableStateFlow<String?>(null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _readerState = MutableStateFlow<ReaderContentState>(ReaderContentState.Loading)
    val readerState: StateFlow<ReaderContentState> = _readerState.asStateFlow()

    private val _religiousCategories = MutableStateFlow<List<ReligiousCategory>>(emptyList())
    private val _additionalScriptures = MutableStateFlow<List<ReligiousCategory>>(emptyList())
    private val _companionBooks = MutableStateFlow<List<CompanionBook>>(emptyList())
    private val _surahMetadata = MutableStateFlow<List<SurahMetadata>>(emptyList())
    private val _scriptureReaderState = MutableStateFlow<ScriptureReaderContentState>(ScriptureReaderContentState.Loading)
    val scriptureReaderState: StateFlow<ScriptureReaderContentState> = _scriptureReaderState.asStateFlow()

    val religiousState: StateFlow<ReligiousLibraryState> = combine(
        combine(_religiousCategories, _additionalScriptures, _companionBooks, _surahMetadata) { cats, addl, comp, surahs ->
            listOf(cats, addl, comp, surahs)
        },
        combine(religiousRepository.allProgress, religiousRepository.allModeProgress) { prog, modeProg ->
            prog to modeProg
        },
        religiousRepository.allBookmarks,
        religiousRepository.allPreferences,
    ) { parts, (progress, modeProgress), bms, prefs ->
        @Suppress("UNCHECKED_CAST")
        ReligiousLibraryState(
            categories = parts[0] as List<ReligiousCategory>,
            additionalScriptures = parts[1] as List<ReligiousCategory>,
            companionBooks = parts[2] as List<CompanionBook>,
            surahs = parts[3] as List<SurahMetadata>,
            progressList = progress,
            modeProgressList = modeProgress,
            bookmarks = bms,
            preferencesByScripture = prefs.associateBy { it.scriptureId },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReligiousLibraryState(),
    )

    val uiState: StateFlow<LumoraUiState> = combine(
        combine(repository.categories, repository.allBooks, repository.allChapters) { cats, books, chs ->
            Triple(cats, books, chs.groupBy { it.bookId })
        },
        combine(repository.allBookmarks, repository.allModeProgress, preferences.preferencesFlow) { bms, modeProg, prefs ->
            Triple(bms, modeProg, prefs)
        },
        combine(_adminUnlocked, _isLoading, _isBusyImporting, _busyBookId) { unlocked, loading, busy, busyId ->
            listOf(unlocked, loading, busy, busyId)
        },
    ) { (cats, books, chMap), (bms, modeProg, prefs), flags ->
        LumoraUiState(
            isLoading = flags[1] as Boolean,
            categories = cats,
            allBooks = books,
            chaptersByBook = chMap,
            bookmarks = bms,
            modeProgressList = modeProg,
            preferences = prefs,
            isAdminUnlocked = flags[0] as Boolean,
            isBusyImporting = flags[2] as Boolean,
            busyBookId = flags[3] as String?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LumoraUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            runCatching { readingInsightsRepository.recoverStaleSessions() }
        }
        viewModelScope.launch {
            runCatching { repository.ensureSeeded() }
                .onFailure { _messages.tryEmit("Library initialization error: ${it.message}") }
            _isLoading.value = false
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val manifest = religiousRepository.loadManifest()
                val surahs = religiousRepository.loadSurahMetadata()
                manifest to surahs
            }
                .onSuccess { (manifest, surahs) ->
                    _religiousCategories.value = manifest.categories
                    _additionalScriptures.value = manifest.additionalScriptures
                    _companionBooks.value = manifest.companionBooks
                    _surahMetadata.value = surahs
                }
                .onFailure { _messages.tryEmit("Religious Library error: ${it.message}") }
        }
    }

    // ---- Reader ----

    fun loadReaderBook(book: BookEntity, language: BookLanguage = BookLanguage.ENGLISH) {
        _readerState.value = ReaderContentState.Loading
        viewModelScope.launch {
            runCatching {
                repository.loadReaderBook(book, language)
            }.onSuccess { loaded ->
                _readerState.value = ReaderContentState.Ready(loaded)
            }.onFailure { err ->
                _readerState.value = ReaderContentState.Error(err.message ?: "Unable to open this book.")
            }
        }
    }

    suspend fun loadBookToc(book: BookEntity, language: BookLanguage = BookLanguage.ENGLISH): List<AssetTocItem> {
        return repository.loadTocForBook(book, language)
    }

    fun toggleSavedInLibrary(book: BookEntity) {
        viewModelScope.launch {
            repository.toggleSavedInLibrary(book)
            _messages.tryEmit(if (book.isSavedInLibrary) "Removed from My Library" else "Saved to My Library")
        }
    }

    fun toggleFavorite(book: BookEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(book)
            _messages.tryEmit(if (book.isFavorite) "Removed from Favourites" else "Added to Favourites")
        }
    }

    fun saveReadingProgress(
        bookId: String,
        pageIndex: Int,
        totalPages: Int,
        chapterIndex: Int,
        language: BookLanguage = BookLanguage.ENGLISH,
        totalChapters: Int = 0,
        navigationMode: ReadingNavigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        viewModelScope.launch {
            repository.updateReadingProgress(
                bookId = bookId,
                page = pageIndex,
                totalPages = totalPages,
                chapterIndex = chapterIndex,
                language = language,
                totalChapters = totalChapters,
                navigationMode = navigationMode,
            )
        }
    }

    fun setBookPreferredLanguage(bookId: String, language: BookLanguage) {
        viewModelScope.launch {
            repository.setBookPreferredLanguage(bookId, language)
            preferences.setPreferredReadingLanguage(language)
        }
    }

    fun toggleBookmark(
        bookId: String,
        pageIndex: Int,
        chapterTitle: String,
        snippet: String,
        currentlyBookmarked: Boolean,
        language: BookLanguage = BookLanguage.ENGLISH,
        navigationMode: ReadingNavigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        viewModelScope.launch {
            repository.toggleBookmark(
                bookId = bookId,
                pageIndex = pageIndex,
                chapterTitle = chapterTitle,
                snippet = snippet,
                currentlyBookmarked = currentlyBookmarked,
                language = language,
                navigationMode = navigationMode,
            )
            _messages.tryEmit(
                if (currentlyBookmarked) "Bookmark removed"
                else if (navigationMode == ReadingNavigationMode.WHOLE_CHAPTER_SWIPE) "Section bookmarked"
                else "Page ${pageIndex + 1} bookmarked"
            )
        }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmarkId)
            _messages.tryEmit("Bookmark removed")
        }
    }

    // ---- Preferences ----

    fun setAppTheme(mode: AppThemeMode) {
        viewModelScope.launch { preferences.setAppTheme(mode) }
    }

    fun setReaderTheme(mode: ReaderThemeMode) {
        viewModelScope.launch { preferences.setReaderTheme(mode) }
    }

    fun setPreferredLanguage(language: BookLanguage) {
        viewModelScope.launch { preferences.setPreferredReadingLanguage(language) }
    }

    fun setReaderFontSize(sizeSp: Float) {
        viewModelScope.launch { preferences.setReaderFontSize(sizeSp) }
    }

    fun setReaderUseSerif(useSerif: Boolean) {
        viewModelScope.launch { preferences.setReaderUseSerif(useSerif) }
    }

    fun setReaderFullScreen(fullScreen: Boolean) {
        viewModelScope.launch { preferences.setReaderFullScreen(fullScreen) }
    }

    fun setReadingNavigationMode(mode: ReadingNavigationMode) {
        viewModelScope.launch { preferences.setReadingNavigationMode(mode) }
    }

    // ---- Secure Admin Passphrase (Zero Hardcoded Credentials) ----

    suspend fun setupAdminPassphrase(passphrase: String): Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            val hashed = AdminSecurity.createCredential(passphrase)
            preferences.saveAdminCredential(hashed.saltBase64, hashed.hashBase64)
            _adminUnlocked.value = true
            _messages.tryEmit("Admin passphrase set. Welcome, ROZAN.")
            Unit
        }
    }

    suspend fun unlockAdmin(passphrase: String): Boolean = withContext(Dispatchers.Default) {
        val prefs = uiState.value.preferences
        val ok = AdminSecurity.verify(passphrase, prefs.adminPassphraseSalt, prefs.adminPassphraseHash)
        if (ok) {
            _adminUnlocked.value = true
            _messages.tryEmit("Admin Book Manager unlocked.")
        }
        ok
    }

    fun lockAdmin() {
        _adminUnlocked.value = false
        _messages.tryEmit("Admin session locked.")
    }

    // ---- Protected Admin Book Manager CRUD ----

    suspend fun saveAdminBook(book: BookEntity): Result<BookEntity> {
        return runCatching {
            val saved = repository.saveAdminBook(book)
            _messages.tryEmit("Saved \"${saved.title}\"")
            saved
        }.onFailure {
            _messages.tryEmit("Save failed: ${it.message}")
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            repository.deleteBook(book)
            _messages.tryEmit("Deleted \"${book.title}\"")
        }
    }

    fun setBookPublished(book: BookEntity, published: Boolean) {
        viewModelScope.launch {
            if (published && !book.rightsVerified) {
                _messages.tryEmit("Verify copyright & embedding permissions before publishing.")
                return@launch
            }
            if (published && !book.hasCompleteContent) {
                _messages.tryEmit("Add chapters or import content before publishing a complete book.")
                return@launch
            }
            repository.setBookPublished(book.id, published)
            _messages.tryEmit(if (published) "Published \"${book.title}\"" else "Unpublished \"${book.title}\"")
        }
    }

    fun attachCoverImage(bookId: String, uri: Uri) {
        viewModelScope.launch {
            repository.saveBookCoverFromUri(bookId, uri)
                .onSuccess { _messages.tryEmit("Cover image updated.") }
                .onFailure { _messages.tryEmit("Cover update failed: ${it.message}") }
        }
    }

    fun saveChapter(chapter: ChapterEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.saveChapter(chapter) }
                .onSuccess {
                    _messages.tryEmit("Saved chapter \"${chapter.title}\"")
                    onDone()
                }
                .onFailure { _messages.tryEmit("Chapter save failed: ${it.message}") }
        }
    }

    fun deleteChapter(chapter: ChapterEntity) {
        viewModelScope.launch {
            repository.deleteChapter(chapter)
            _messages.tryEmit("Deleted \"${chapter.title}\"")
        }
    }

    fun moveChapter(bookId: String, chapterId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveChapterOrder(bookId, chapterId, moveUp)
        }
    }

    fun importContentForBook(book: BookEntity, uri: Uri) {
        viewModelScope.launch {
            _isBusyImporting.value = true
            _busyBookId.value = book.id
            repository.importContentForBook(book, uri)
                .onSuccess { count ->
                    _messages.tryEmit("Imported $count ${if (count == 1) "section" else "chapters"} into \"${book.title}\"")
                }
                .onFailure { err ->
                    _messages.tryEmit("Import failed: ${err.message}")
                }
            _isBusyImporting.value = false
            _busyBookId.value = null
        }
    }

    fun fetchAuthorizedOnlineBook(book: BookEntity, overrideUrl: String? = null) {
        viewModelScope.launch {
            _isBusyImporting.value = true
            _busyBookId.value = book.id
            repository.fetchAuthorizedOnlineContent(book, overrideUrl)
                .onSuccess { count ->
                    _messages.tryEmit("Loaded $count chapters from authorized source.")
                }
                .onFailure { err ->
                    _messages.tryEmit("Online fetch failed: ${err.message}")
                }
            _isBusyImporting.value = false
            _busyBookId.value = null
        }
    }

    // ---- Religious Library ----

    fun loadScripture(category: ReligiousCategory, edition: ScriptureEdition) {
        _scriptureReaderState.value = ScriptureReaderContentState.Loading
        viewModelScope.launch {
            religiousRepository.loadEditionContent(category, edition)
                .onSuccess { loaded ->
                    _scriptureReaderState.value = ScriptureReaderContentState.Ready(loaded)
                }
                .onFailure { err ->
                    _scriptureReaderState.value = ScriptureReaderContentState.Error(
                        err.message ?: "Unable to open this scripture edition."
                    )
                }
        }
    }

    fun loadCompanionVolume(book: CompanionBook, edition: CompanionEdition, volume: CompanionVolume) {
        _scriptureReaderState.value = ScriptureReaderContentState.Loading
        viewModelScope.launch {
            religiousRepository.loadCompanionVolumeContent(book, edition, volume)
                .onSuccess { loaded ->
                    _scriptureReaderState.value = ScriptureReaderContentState.Ready(loaded)
                }
                .onFailure { err ->
                    _scriptureReaderState.value = ScriptureReaderContentState.Error(
                        err.message ?: "Unable to open this volume."
                    )
                }
        }
    }

    fun searchSurahs(query: String): List<QuranSearchResult> =
        religiousRepository.searchSurahs(query)

    fun findPageForAyah(content: LoadedScriptureContent, surahNumber: Int, ayahNumber: Int?): Int =
        religiousRepository.findPageForAyah(content, surahNumber, ayahNumber)

    fun extractFirstAyahOnPage(page: ScripturePage): Int =
        religiousRepository.extractFirstAyahOnPage(page)

    fun lookupTafsirForAyah(surahNumber: Int, ayahNumber: Int): TafsirLookupResult? =
        religiousRepository.lookupTafsirForAyah(surahNumber, ayahNumber)

    suspend fun searchInScripture(
        content: LoadedScriptureContent,
        query: String,
    ): List<ScriptureSearchHit> = withContext(Dispatchers.Default) {
        religiousRepository.searchInScripture(content, query)
    }

    suspend fun smartSearchScripture(
        content: LoadedScriptureContent,
        query: String,
    ): List<com.example.data.religious.ScriptureNavHit> = withContext(Dispatchers.Default) {
        religiousRepository.smartSearchScripture(content, query)
    }

    suspend fun getScriptureSuggestions(
        content: LoadedScriptureContent,
    ): List<com.example.data.religious.ScriptureNavHit> = withContext(Dispatchers.Default) {
        religiousRepository.getScriptureSuggestions(content)
    }

    fun saveScriptureProgress(
        scriptureId: String,
        languageCode: String,
        pageIndex: Int,
        totalPages: Int,
        chapterIndex: Int,
        totalChapters: Int = 0,
        navigationMode: ReadingNavigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        viewModelScope.launch {
            religiousRepository.saveProgress(
                scriptureId = scriptureId,
                languageCode = languageCode,
                pageIndex = pageIndex,
                totalPages = totalPages,
                chapterIndex = chapterIndex,
                totalChapters = totalChapters,
                navigationMode = navigationMode,
            )
        }
    }

    fun toggleScriptureBookmark(
        scriptureId: String,
        languageCode: String,
        pageIndex: Int,
        chapterIndex: Int,
        chapterTitle: String,
        snippet: String,
        currentlyBookmarked: Boolean,
        navigationMode: ReadingNavigationMode = ReadingNavigationMode.NORMAL_PAGE_SWIPE,
    ) {
        viewModelScope.launch {
            religiousRepository.toggleBookmark(
                scriptureId = scriptureId,
                languageCode = languageCode,
                pageIndex = pageIndex,
                chapterIndex = chapterIndex,
                chapterTitle = chapterTitle,
                snippet = snippet,
                currentlyBookmarked = currentlyBookmarked,
                navigationMode = navigationMode,
            )
            _messages.tryEmit(if (currentlyBookmarked) "Bookmark removed" else "Bookmark saved")
        }
    }

    fun deleteScriptureBookmark(id: Long) {
        viewModelScope.launch {
            religiousRepository.deleteBookmarkById(id)
            _messages.tryEmit("Bookmark removed")
        }
    }

    fun toggleScriptureSaved(scriptureId: String, currentlySaved: Boolean) {
        viewModelScope.launch {
            religiousRepository.setSavedInLibrary(scriptureId, !currentlySaved)
            _messages.tryEmit(if (currentlySaved) "Removed from saved scriptures" else "Saved scripture")
        }
    }

    fun toggleScriptureFavorite(scriptureId: String, currentlyFavorite: Boolean) {
        viewModelScope.launch {
            religiousRepository.setFavorite(scriptureId, !currentlyFavorite)
            _messages.tryEmit(if (currentlyFavorite) "Removed from favourites" else "Added to favourites")
        }
    }

    fun setScripturePreferredLanguage(scriptureId: String, languageCode: String) {
        viewModelScope.launch {
            religiousRepository.setPreferredLanguage(scriptureId, languageCode)
        }
    }

    override fun onCleared() {
        readingSessionTracker.stopAndFlush()
        super.onCleared()
    }

    class Factory(
        private val repository: LumoraRepository,
        private val preferences: LumoraPreferences,
        private val religiousRepository: ReligiousRepository,
        private val readingInsightsRepository: ReadingInsightsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LumoraViewModel(
                repository = repository,
                preferences = preferences,
                religiousRepository = religiousRepository,
                readingInsightsRepository = readingInsightsRepository,
            ) as T
        }
    }
}
