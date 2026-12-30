package com.example.ui.navigation

enum class LumoraTab(val label: String) {
    HOME("Home"),
    EXPLORE("Explore"),
    SEARCH("Search"),
    LIBRARY("Library"),
}

sealed class LumoraDestination {
    data class TabRoot(val tab: LumoraTab) : LumoraDestination()
    data class CategoryDetail(val categoryId: String) : LumoraDestination()
    data class BookDetail(val bookId: String) : LumoraDestination()
    data class Reader(
        val bookId: String,
        val initialPage: Int? = null,
        val initialChapterIndex: Int? = null,
        val isAdminPreview: Boolean = false,
        val language: String? = null,
    ) : LumoraDestination()
    data object Settings : LumoraDestination()
    data object ReadingInsights : LumoraDestination()
    data object AboutLegal : LumoraDestination()
    data object AdminGate : LumoraDestination()
    data object AdminManager : LumoraDestination()
    data class AdminBookEditor(val bookId: String?) : LumoraDestination()
    data class AdminChapters(val bookId: String) : LumoraDestination()
    data class ReligiousCategory(
        val religionId: String,
        val scriptureId: String? = null,
    ) : LumoraDestination()
    data class ReligiousReader(
        val religionId: String,
        val languageCode: String? = null,
        val initialPage: Int? = null,
        val initialChapterIndex: Int? = null,
        val initialAyah: Int? = null,
        val scriptureId: String? = null,
    ) : LumoraDestination()
    data class TafsirDetail(val bookId: String) : LumoraDestination()
    data class TafsirReader(
        val bookId: String,
        val volumeNumber: Int,
        val languageCode: String = "ar",
        val initialPage: Int? = null,
        val initialChapterIndex: Int? = null,
    ) : LumoraDestination()
}
