package com.example.data.local

/**
 * Defines LUMORA's 10 core educational disciplines.
 * Each category holds only verified, complete bilingual (English + Hinglish) offline books (43 total),
 * loaded from app/src/main/assets/books_manifest.json and books/<id>.lbook / books_hinglish/<id>.lbook.
 */
object LumoraSeedData {

    val categories: List<CategoryEntity> = listOf(
        CategoryEntity(
            id = "business",
            name = "Business",
            shortDescription = "Strategy, entrepreneurship, management, operations, and organizational behavior.",
            iconKey = "business",
            targetBookCount = 5,
            colorHex = 0xFF13294B,
            displayOrder = 1
        ),
        CategoryEntity(
            id = "finance",
            name = "Finance",
            shortDescription = "Corporate finance, financial and managerial accounting, and economic principles.",
            iconKey = "finance",
            targetBookCount = 5,
            colorHex = 0xFF183A37,
            displayOrder = 2
        ),
        CategoryEntity(
            id = "science_tech",
            name = "Science & Technology",
            shortDescription = "Biology, chemistry, algebra-based and calculus-based university physics.",
            iconKey = "science",
            targetBookCount = 3,
            colorHex = 0xFF1C2D4A,
            displayOrder = 3
        ),
        CategoryEntity(
            id = "psychology",
            name = "Psychology",
            shortDescription = "Cognition, behavior, perception, memory, social psychology, and foundational texts.",
            iconKey = "psychology",
            targetBookCount = 4,
            colorHex = 0xFF3A243B,
            displayOrder = 4
        ),
        CategoryEntity(
            id = "history",
            name = "History",
            shortDescription = "Ancient chronicles, classical civilizations, and comprehensive world histories.",
            iconKey = "history",
            targetBookCount = 3,
            colorHex = 0xFF4A2E20,
            displayOrder = 5
        ),
        CategoryEntity(
            id = "space_astronomy",
            name = "Space & Astronomy",
            shortDescription = "Solar system science, stars, galaxies, selenography, and sky observation.",
            iconKey = "space",
            targetBookCount = 4,
            colorHex = 0xFF0A1426,
            displayOrder = 6
        ),
        CategoryEntity(
            id = "medicine",
            name = "Medicine",
            shortDescription = "Anatomy, physiology, microbiology, clinical assessment, nursing skills, and nutrition.",
            iconKey = "medicine",
            targetBookCount = 4,
            colorHex = 0xFF1B3B4B,
            displayOrder = 7
        ),
        CategoryEntity(
            id = "politics_governance",
            name = "Politics & Governance",
            shortDescription = "Political philosophy, constitutional design, civic institutions, and governance.",
            iconKey = "politics",
            targetBookCount = 5,
            colorHex = 0xFF3B1F2B,
            displayOrder = 8
        ),
        CategoryEntity(
            id = "engineering",
            name = "Engineering",
            shortDescription = "Strength of materials, statics, thermodynamics, control systems, and materials science.",
            iconKey = "engineering",
            targetBookCount = 5,
            colorHex = 0xFF243442,
            displayOrder = 9
        ),
        CategoryEntity(
            id = "nature_environment",
            name = "Nature & Environment",
            shortDescription = "Earth systems, physical geology, natural history, ecology, and environmental observation.",
            iconKey = "nature",
            targetBookCount = 5,
            colorHex = 0xFF1E3A2F,
            displayOrder = 10
        ),
    )

    val books: List<BookEntity> = emptyList()
}
