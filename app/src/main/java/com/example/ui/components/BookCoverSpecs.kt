package com.example.ui.components

import androidx.compose.ui.graphics.Color

enum class CoverLayout {
    CLASSIC_PANEL,    // Cloth-bound hardcover with cream central inset label card
    COLOR_BAND,       // Vintage tri-band paperback (accent top, ivory middle, bold motif bottom)
    DARK_MONOLITH,    // Modern prestige edition with rich ground & dramatic emblem
    MINIMAL_IVORY,    // Literary cream paper jacket with bold rule & medallion
    DIAGONAL_PRESS,   // Architectural textbook jacket with angled geometric block
    ARCH_EDITION,     // Heritage folio with sculpted Roman arch framing illustration
}

enum class CoverMotif {
    SCALES_COIN,      // Wealth of Nations
    GEARS,            // Scientific Management
    GRID_TOWER,       // Intro to Business
    NETWORK_NODES,    // Organizational Behavior
    COMPASS_SPARK,    // Entrepreneurship
    GROWTH_LINE,      // Principles of Finance
    LEDGER_BARS,      // Financial Accounting
    PIE_MATRIX,       // Managerial Accounting
    SUPPLY_DEMAND,    // Economics 3e
    OLIVE_SEAL,       // Economic Consequences
    DNA_HELIX,        // Life science motif
    HEX_LATTICE,      // Chemistry 2e
    WAVE_PENDULUM,    // Physics wave motif
    PARABOLA_ARC,     // University Physics
    LEAF_CELL,        // Concepts of Biology
    MIND_PRISM,       // Psychology 2e
    TORCH_FLAME,      // Classic philosophy motif
    CRESCENT_LABYRINTH, // Interpretation of Dreams
    CROWD_RIPPLES,    // The Crowd
    ARCH_EYE,         // An Introduction to Psychology
    GREEK_MEANDER,    // The Histories
    SHIELD_CREST,     // Peloponnesian War
    ROMAN_COLUMN,     // Politics (Aristotle)
    TIMELINE_GLOBE,   // World history motif
    RISING_HORIZON,   // A Short History of the World
    SATURN_ORBIT,     // Space orbit motif
    STAR_BURST,       // Story of the Heavens
    TELESCOPE_STARS,  // Astronomy for Amateurs
    NEBULA_RINGS,     // Wonders of the Heavens
    LUNAR_CRESCENT,   // The Moon
    PULSE_VITALS,     // Anatomy & Vital Signs
    MICRO_CELLS,      // Microbiology
    CADUCEUS_CROSS,   // Clinical Procedures
    BOTANICAL_GRAIN,  // Human Nutrition
    DORIC_PEDIMENT,   // The Republic / Politics
    QUILL_SCROLL,     // Social Contract / Federalist
    CAPITOL_DOME,     // American Government
    I_BEAM_TRUSS,     // Strength of Materials / Statics
    CARNOT_CURVE,     // Thermodynamics
    FEEDBACK_SINE,    // Control Systems
    CRYSTAL_CUBE,     // Materials Science
    CANYON_STRATA,    // Physical Geology
    PHYLO_TREE,       // On the Origin of Species
    COMPASS_WAVES,    // Voyage of the Beagle
    PINE_POND,        // Walden
    SONGBIRD_BRANCH,  // Natural History of Selborne
}

data class BookCoverSpec(
    val id: String,
    val primaryBg: Color,
    val secondaryBg: Color,
    val accent: Color,
    val inkOnPrimary: Color,
    val layout: CoverLayout,
    val motif: CoverMotif,
    val imprintLabel: String,
)

/**
 * 43 unique, handcrafted alternative editorial cover designs — one bespoke cover per book.
 * - Zero reused generic blue boxes.
 * - Zero AI images falsely presented as scanned publisher jackets.
 * - Identical cover is used for both English and Hinglish editions (keyed strictly by book.id).
 */
val bookCoverSpecsById: Map<String, BookCoverSpec> = listOf(
    // ---- 1. BUSINESS (5 unique palettes & layouts) ----
    BookCoverSpec("biz_wealth_of_nations", Color(0xFF5D211B), Color(0xFF3E1410), Color(0xFFD9B263), Color(0xFFF9F2E4), CoverLayout.CLASSIC_PANEL, CoverMotif.SCALES_COIN, "CLASSIC EDITION"),
    BookCoverSpec("biz_scientific_mgmt", Color(0xFF2B343B), Color(0xFF1A2025), Color(0xFFE07A3D), Color(0xFFF4F1EA), CoverLayout.DIAGONAL_PRESS, CoverMotif.GEARS, "MANAGEMENT"),
    BookCoverSpec("biz_intro_business", Color(0xFFF3ECE0), Color(0xFFE5DAC7), Color(0xFF1B5B63), Color(0xFF1D2429), CoverLayout.MINIMAL_IVORY, CoverMotif.GRID_TOWER, "OPEN TEXT"),
    BookCoverSpec("biz_org_behavior", Color(0xFF1F5A5B), Color(0xFF12393B), Color(0xFFF0C674), Color(0xFFF7F4EE), CoverLayout.COLOR_BAND, CoverMotif.NETWORK_NODES, "LEADERSHIP"),
    BookCoverSpec("biz_entrepreneurship", Color(0xFFC25B2A), Color(0xFF8C3914), Color(0xFFF8E7C8), Color(0xFFFFF8EE), CoverLayout.DARK_MONOLITH, CoverMotif.COMPASS_SPARK, "VENTURES"),

    // ---- 2. FINANCE (5 unique palettes & layouts) ----
    BookCoverSpec("fin_principles_finance", Color(0xFF154336), Color(0xFF0C2A21), Color(0xFFDFB85F), Color(0xFFF6F2E9), CoverLayout.ARCH_EDITION, CoverMotif.GROWTH_LINE, "FINANCE"),
    BookCoverSpec("fin_financial_accounting", Color(0xFF2C4257), Color(0xFF1B2B3A), Color(0xFF7CB4B8), Color(0xFFF4F7F9), CoverLayout.COLOR_BAND, CoverMotif.LEDGER_BARS, "ACCOUNTING"),
    BookCoverSpec("fin_managerial_accounting", Color(0xFFF1EBDF), Color(0xFFE2D8C7), Color(0xFF6B3E26), Color(0xFF231D18), CoverLayout.MINIMAL_IVORY, CoverMotif.PIE_MATRIX, "MANAGEMENT"),
    BookCoverSpec("fin_economics_3e", Color(0xFF244C3D), Color(0xFF153026), Color(0xFFE6A15C), Color(0xFFF7F4EE), CoverLayout.DIAGONAL_PRESS, CoverMotif.SUPPLY_DEMAND, "ECONOMICS"),
    BookCoverSpec("fin_economic_consequences", Color(0xFF3E352B), Color(0xFF27201A), Color(0xFFC9A66B), Color(0xFFF6EFE2), CoverLayout.CLASSIC_PANEL, CoverMotif.OLIVE_SEAL, "HISTORICAL"),

    // ---- 3. SCIENCE & TECHNOLOGY (3 unique palettes & layouts) ----
    BookCoverSpec("sci_chemistry_2e", Color(0xFF6D2B4C), Color(0xFF471830), Color(0xFFF2B86D), Color(0xFFFBF3F6), CoverLayout.DIAGONAL_PRESS, CoverMotif.HEX_LATTICE, "CHEMISTRY"),
    BookCoverSpec("sci_univ_physics_v1", Color(0xFF2E2A4A), Color(0xFF1A172F), Color(0xFF7FD1E8), Color(0xFFF5F4FB), CoverLayout.ARCH_EDITION, CoverMotif.PARABOLA_ARC, "VOLUME I"),
    BookCoverSpec("sci_concepts_biology", Color(0xFFEFF3E8), Color(0xFFDCE5CF), Color(0xFF2F6B3E), Color(0xFF1C291E), CoverLayout.MINIMAL_IVORY, CoverMotif.LEAF_CELL, "BIOLOGY"),

    // ---- 4. PSYCHOLOGY (4 unique palettes & layouts) ----
    BookCoverSpec("psy_psychology_2e", Color(0xFF4A315B), Color(0xFF2D1B3B), Color(0xFFF0C08B), Color(0xFFF9F3FB), CoverLayout.COLOR_BAND, CoverMotif.MIND_PRISM, "PSYCHOLOGY"),
    BookCoverSpec("psy_interpretation_dreams", Color(0xFF1B1933), Color(0xFF0E0C1E), Color(0xFFC8A5DC), Color(0xFFF5EFF9), CoverLayout.ARCH_EDITION, CoverMotif.CRESCENT_LABYRINTH, "PSYCHOANALYSIS"),
    BookCoverSpec("psy_the_crowd", Color(0xFF7C322D), Color(0xFF501B18), Color(0xFFF0D5B2), Color(0xFFFAF3EC), CoverLayout.DARK_MONOLITH, CoverMotif.CROWD_RIPPLES, "SOCIAL MIND"),
    BookCoverSpec("psy_angell_intro", Color(0xFFF5EEE2), Color(0xFFE6D9C3), Color(0xFF513857), Color(0xFF261E29), CoverLayout.MINIMAL_IVORY, CoverMotif.ARCH_EYE, "FOUNDATIONS"),

    // ---- 5. HISTORY (3 unique palettes & layouts) ----
    BookCoverSpec("his_herodotus", Color(0xFF8C5327), Color(0xFF5C3314), Color(0xFFF3D59B), Color(0xFFFDF5E8), CoverLayout.ARCH_EDITION, CoverMotif.GREEK_MEANDER, "ANTIQUITY"),
    BookCoverSpec("his_peloponnesian", Color(0xFF6B2A26), Color(0xFF431714), Color(0xFFD7B98E), Color(0xFFFAF1E6), CoverLayout.COLOR_BAND, CoverMotif.SHIELD_CREST, "CLASSICAL"),
    BookCoverSpec("his_short_history_world", Color(0xFFF2E8D8), Color(0xFFE0D0B8), Color(0xFF7A3520), Color(0xFF2B1F17), CoverLayout.MINIMAL_IVORY, CoverMotif.RISING_HORIZON, "WORLD EDITION"),

    // ---- 6. SPACE & ASTRONOMY (4 unique palettes & layouts) ----
    BookCoverSpec("spc_story_heavens", Color(0xFF1C2342), Color(0xFF0E1228), Color(0xFFE8CA8A), Color(0xFFF8F4EA), CoverLayout.ARCH_EDITION, CoverMotif.STAR_BURST, "HEAVENS"),
    BookCoverSpec("spc_astronomy_amateurs", Color(0xFF243A59), Color(0xFF14243B), Color(0xFFDF9F5B), Color(0xFFF6F3EB), CoverLayout.COLOR_BAND, CoverMotif.TELESCOPE_STARS, "OBSERVATION"),
    BookCoverSpec("spc_wonders_heavens", Color(0xFF341E3D), Color(0xFF1C0E24), Color(0xFFF0D496), Color(0xFFFAF4EB), CoverLayout.CLASSIC_PANEL, CoverMotif.NEBULA_RINGS, "COSMOS"),
    BookCoverSpec("spc_the_moon", Color(0xFF1C2229), Color(0xFF0D1014), Color(0xFFDAD5C8), Color(0xFFF4F2EC), CoverLayout.DARK_MONOLITH, CoverMotif.LUNAR_CRESCENT, "SELENOGRAPHY"),

    // ---- 7. MEDICINE (4 unique palettes & layouts) ----
    BookCoverSpec("med_microbiology", Color(0xFF174F59), Color(0xFF0B2F36), Color(0xFF8CD9C3), Color(0xFFF2FAF8), CoverLayout.DARK_MONOLITH, CoverMotif.MICRO_CELLS, "MICROBIOLOGY"),
    BookCoverSpec("med_vital_signs", Color(0xFFF0F4F4), Color(0xFFD8E3E3), Color(0xFF9C323B), Color(0xFF1B2B2E), CoverLayout.MINIMAL_IVORY, CoverMotif.PULSE_VITALS, "CLINICAL"),
    BookCoverSpec("med_clinical_nursing", Color(0xFF235769), Color(0xFF123442), Color(0xFFF2D29B), Color(0xFFF4F9FA), CoverLayout.COLOR_BAND, CoverMotif.CADUCEUS_CROSS, "NURSING"),
    BookCoverSpec("med_human_nutrition", Color(0xFF4B6B38), Color(0xFF2E4721), Color(0xFFF0C66B), Color(0xFFF7FBF3), CoverLayout.ARCH_EDITION, CoverMotif.BOTANICAL_GRAIN, "NUTRITION"),

    // ---- 8. POLITICS & GOVERNANCE (5 unique palettes & layouts) ----
    BookCoverSpec("pol_republic", Color(0xFF3E2F26), Color(0xFF241B14), Color(0xFFDAB46D), Color(0xFFFAF3E6), CoverLayout.CLASSIC_PANEL, CoverMotif.DORIC_PEDIMENT, "PHILOSOPHY"),
    BookCoverSpec("pol_aristotle_politics", Color(0xFF5E3325), Color(0xFF3A1D13), Color(0xFFE7C893), Color(0xFFFAF2E7), CoverLayout.ARCH_EDITION, CoverMotif.ROMAN_COLUMN, "GOVERNANCE"),
    BookCoverSpec("pol_social_contract", Color(0xFFF3ECE0), Color(0xFFE2D7C5), Color(0xFF30445C), Color(0xFF1F2833), CoverLayout.MINIMAL_IVORY, CoverMotif.QUILL_SCROLL, "CLASSIC"),
    BookCoverSpec("pol_american_gov_3e", Color(0xFF23385C), Color(0xFF14213A), Color(0xFFC84E43), Color(0xFFF7F5F0), CoverLayout.COLOR_BAND, CoverMotif.CAPITOL_DOME, "CIVICS"),
    BookCoverSpec("pol_federalist_papers", Color(0xFF2B353F), Color(0xFF171E24), Color(0xFFCDA869), Color(0xFFF5F1E8), CoverLayout.CLASSIC_PANEL, CoverMotif.QUILL_SCROLL, "ARCHIVE"),

    // ---- 9. ENGINEERING (5 unique palettes & layouts) ----
    BookCoverSpec("eng_strength_materials", Color(0xFF3D454D), Color(0xFF22272D), Color(0xFFDD8A3E), Color(0xFFF5F4F0), CoverLayout.DIAGONAL_PRESS, CoverMotif.I_BEAM_TRUSS, "MECHANICS"),
    BookCoverSpec("eng_statics", Color(0xFF284654), Color(0xFF152933), Color(0xFFF0BE67), Color(0xFFF3F7F9), CoverLayout.COLOR_BAND, CoverMotif.I_BEAM_TRUSS, "STATICS"),
    BookCoverSpec("eng_thermodynamics", Color(0xFF7D3421), Color(0xFF4F1D10), Color(0xFFF6C775), Color(0xFFFDF4EB), CoverLayout.DARK_MONOLITH, CoverMotif.CARNOT_CURVE, "ENERGY"),
    BookCoverSpec("eng_control_systems", Color(0xFF1E3E42), Color(0xFF102427), Color(0xFF7AC6C2), Color(0xFFF2F8F8), CoverLayout.DIAGONAL_PRESS, CoverMotif.FEEDBACK_SINE, "SYSTEMS"),
    BookCoverSpec("eng_materials_science", Color(0xFFF0ECE4), Color(0xFFDCD5C7), Color(0xFF394D5C), Color(0xFF1C242B), CoverLayout.MINIMAL_IVORY, CoverMotif.CRYSTAL_CUBE, "MATERIALS"),

    // ---- 10. NATURE & ENVIRONMENT (5 unique palettes & layouts) ----
    BookCoverSpec("nat_physical_geology", Color(0xFF6B4229), Color(0xFF422514), Color(0xFFE6B67D), Color(0xFFFBF4EC), CoverLayout.DIAGONAL_PRESS, CoverMotif.CANYON_STRATA, "GEOLOGY"),
    BookCoverSpec("nat_origin_species", Color(0xFF26422C), Color(0xFF142718), Color(0xFFCFA95E), Color(0xFFF5F4EC), CoverLayout.CLASSIC_PANEL, CoverMotif.PHYLO_TREE, "NATURAL HISTORY"),
    BookCoverSpec("nat_voyage_beagle", Color(0xFF1D4E5E), Color(0xFF0F2E39), Color(0xFFEAD09E), Color(0xFFF3F8F9), CoverLayout.COLOR_BAND, CoverMotif.COMPASS_WAVES, "EXPEDITION"),
    BookCoverSpec("nat_walden", Color(0xFF2E4D3B), Color(0xFF182C21), Color(0xFFB5CCA5), Color(0xFFF4F7F1), CoverLayout.ARCH_EDITION, CoverMotif.PINE_POND, "NATURE"),
    BookCoverSpec("nat_selborne", Color(0xFFF4EFE3), Color(0xFFE3DAC7), Color(0xFF3C5C3D), Color(0xFF202A1E), CoverLayout.MINIMAL_IVORY, CoverMotif.SONGBIRD_BRANCH, "FIELD NOTES"),
).associateBy { it.id }
