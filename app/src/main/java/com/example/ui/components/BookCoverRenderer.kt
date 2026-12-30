package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily

/**
 * Exact compile-time mapping of all 43 bilingual books to their individually commissioned,
 * subject-matched original illustrated WebP cover artwork.
 * Identical artwork is displayed for both English and Hinglish editions.
 */
val illustratedCoverResById: Map<String, Int> = mapOf(
    // 1. Business
    "biz_wealth_of_nations" to R.drawable.cover_biz_wealth_of_nations,
    "biz_scientific_mgmt" to R.drawable.cover_biz_scientific_mgmt,
    "biz_intro_business" to R.drawable.cover_biz_intro_business,
    "biz_org_behavior" to R.drawable.cover_biz_org_behavior,
    "biz_entrepreneurship" to R.drawable.cover_biz_entrepreneurship,
    // 2. Finance
    "fin_principles_finance" to R.drawable.cover_fin_principles_finance,
    "fin_financial_accounting" to R.drawable.cover_fin_financial_accounting,
    "fin_managerial_accounting" to R.drawable.cover_fin_managerial_accounting,
    "fin_economics_3e" to R.drawable.cover_fin_economics_3e,
    "fin_economic_consequences" to R.drawable.cover_fin_economic_consequences,
    // 3. Science & Technology
    "sci_chemistry_2e" to R.drawable.cover_sci_chemistry_2e,
    "sci_univ_physics_v1" to R.drawable.cover_sci_univ_physics_v1,
    "sci_concepts_biology" to R.drawable.cover_sci_concepts_biology,
    // 4. Psychology
    "psy_psychology_2e" to R.drawable.cover_psy_psychology_2e,
    "psy_interpretation_dreams" to R.drawable.cover_psy_interpretation_dreams,
    "psy_the_crowd" to R.drawable.cover_psy_the_crowd,
    "psy_angell_intro" to R.drawable.cover_psy_angell_intro,
    // 5. History
    "his_herodotus" to R.drawable.cover_his_herodotus,
    "his_peloponnesian" to R.drawable.cover_his_peloponnesian,
    "his_short_history_world" to R.drawable.cover_his_short_history_world,
    // 6. Space & Astronomy
    "spc_story_heavens" to R.drawable.cover_spc_story_heavens,
    "spc_astronomy_amateurs" to R.drawable.cover_spc_astronomy_amateurs,
    "spc_wonders_heavens" to R.drawable.cover_spc_wonders_heavens,
    "spc_the_moon" to R.drawable.cover_spc_the_moon,
    // 7. Medicine
    "med_microbiology" to R.drawable.cover_med_microbiology,
    "med_vital_signs" to R.drawable.cover_med_vital_signs,
    "med_clinical_nursing" to R.drawable.cover_med_clinical_nursing,
    "med_human_nutrition" to R.drawable.cover_med_human_nutrition,
    // 8. Politics & Governance
    "pol_republic" to R.drawable.cover_pol_republic,
    "pol_aristotle_politics" to R.drawable.cover_pol_aristotle_politics,
    "pol_social_contract" to R.drawable.cover_pol_social_contract,
    "pol_american_gov_3e" to R.drawable.cover_pol_american_gov_3e,
    "pol_federalist_papers" to R.drawable.cover_pol_federalist_papers,
    // 9. Engineering
    "eng_strength_materials" to R.drawable.cover_eng_strength_materials,
    "eng_statics" to R.drawable.cover_eng_statics,
    "eng_thermodynamics" to R.drawable.cover_eng_thermodynamics,
    "eng_control_systems" to R.drawable.cover_eng_control_systems,
    "eng_materials_science" to R.drawable.cover_eng_materials_science,
    // 10. Nature & Environment
    "nat_physical_geology" to R.drawable.cover_nat_physical_geology,
    "nat_origin_species" to R.drawable.cover_nat_origin_species,
    "nat_voyage_beagle" to R.drawable.cover_nat_voyage_beagle,
    "nat_walden" to R.drawable.cover_nat_walden,
    "nat_selborne" to R.drawable.cover_nat_selborne,
)

/**
 * Light antique-parchment illustrated covers require deep charcoal/espresso ink
 * and burnished antique gold rules instead of cream/ivory ink.
 */
private val lightParchmentCoverIds = setOf(
    "nat_origin_species",
    "nat_selborne",
    "sci_concepts_biology",
    "med_human_nutrition",
)

/**
 * Renders a classic, museum-grade printed book cover combining bespoke full-bleed
 * WebP illustration artwork with crisp, scale-adaptive serif typography for the
 * exact book title and author name.
 */
@Composable
fun EditorialBookCover(
    book: BookEntity,
    category: CategoryEntity?,
    modifier: Modifier = Modifier,
    showSubtitle: Boolean = false,
) {
    @DrawableRes val artRes = illustratedCoverResById[book.id]
    val spec = bookCoverSpecsById[book.id]
    val isLightBg = book.id in lightParchmentCoverIds
    val titleColor = if (isLightBg) Color(0xFF211811) else Color(0xFFF8F3E6)
    val authorColor = if (isLightBg) Color(0xFF4C3C2E) else Color(0xFFE5DAC4)
    val ruleColor = if (isLightBg) Color(0xFF8A6228) else Color(0xFFDDBB6E)
    val shortAuthor = rememberShortAuthor(book.author)

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(0.68f)
            .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 8.dp, bottomEnd = 8.dp))
            .background(spec?.primaryBg ?: Color(0xFF1A2230))
    ) {
        val coverW = maxWidth
        val isCompact = coverW < 90.dp
        val isHero = showSubtitle || coverW >= 160.dp

        if (artRes != null) {
            Image(
                painter = painterResource(id = artRes),
                contentDescription = "${book.title} by ${book.author} cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        // Subtle top/bottom vignette scrim so title & author remain crisp over any edge
                        if (!isCompact) {
                            val scrimBase = if (isLightBg) Color(0xFFF4EDE0) else Color(0xFF0A0D12)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to scrimBase.copy(alpha = if (isLightBg) 0.62f else 0.50f),
                                    0.24f to scrimBase.copy(alpha = if (isLightBg) 0.18f else 0.16f),
                                    0.34f to Color.Transparent,
                                    0.76f to Color.Transparent,
                                    0.88f to scrimBase.copy(alpha = if (isLightBg) 0.22f else 0.22f),
                                    1.0f to scrimBase.copy(alpha = if (isLightBg) 0.65f else 0.58f),
                                )
                            )
                        }
                        // Realistic hardcover spine crease along left margin
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0x52000000),
                                    Color(0x1C000000),
                                    Color(0x28FFFFFF),
                                    Color.Transparent
                                ),
                                startX = 0f,
                                endX = size.width * 0.095f
                            )
                        )
                        // Hairline cover trim border
                        drawRect(
                            color = (if (isLightBg) Color(0x302C1E10) else Color(0x32F6EFE0)),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                        )
                    }
            )
        } else {
            // Clean fallback for future admin-added books without custom cover art
            val base = spec?.primaryBg ?: Color(category?.colorHex ?: 0xFF1A2538)
            val secondary = spec?.secondaryBg ?: Color(0xFF0D131F)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(base, secondary)))
            )
        }

        // Crisp typographic title band (top) & author folio (bottom) leaving the center illustration clear
        if (!isCompact) {
            val topPad = if (isHero) 14.dp else 10.dp
            val hPad = if (isHero) 14.dp else 10.dp
            val titleSize = when {
                isHero && book.title.length > 42 -> 12.sp
                isHero && book.title.length > 26 -> 13.5.sp
                isHero -> 16.sp
                book.title.length > 42 -> 9.sp
                book.title.length > 26 -> 10.sp
                else -> 11.5.sp
            }
            val authorSize = if (isHero) 9.sp else 7.5.sp
            val textShadow = if (isLightBg) null else Shadow(
                color = Color(0xAA000000),
                offset = Offset(0f, 1.5f),
                blurRadius = 3f
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = hPad + 3.dp, end = hPad, top = topPad, bottom = if (isHero) 11.dp else 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = book.title.uppercase(),
                        style = TextStyle(
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = titleSize,
                            lineHeight = (titleSize.value * 1.18f).sp,
                            letterSpacing = if (isHero) 0.8.sp else 0.4.sp,
                            color = titleColor,
                            shadow = textShadow,
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = if (isHero) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(if (isHero) 5.dp else 3.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isHero) 28.dp else 18.dp)
                            .height(1.dp)
                            .background(ruleColor.copy(alpha = 0.85f))
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isHero) 22.dp else 14.dp)
                            .height(0.8.dp)
                            .background(ruleColor.copy(alpha = 0.72f))
                    )
                    Spacer(Modifier.height(if (isHero) 4.dp else 2.5.dp))
                    Text(
                        text = shortAuthor.uppercase(),
                        style = TextStyle(
                            fontFamily = if (isHero) LoraSerifFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = authorSize,
                            letterSpacing = 0.9.sp,
                            color = authorColor,
                            shadow = textShadow,
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            // Compact list-row thumbnail (60dp): let the unique illustration shine with a micro spine shadow
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .align(Alignment.CenterStart)
                    .background(Color(0x28000000))
            )
        }
    }
}

private fun rememberShortAuthor(raw: String): String {
    val cleaned = raw.trim()
    val commaIdx = cleaned.indexOf(',')
    val ampIdx = cleaned.indexOf('&')
    val first = when {
        cleaned.contains("Wikibooks", ignoreCase = true) -> "Wikibooks"
        commaIdx > 0 && cleaned.length > 24 -> cleaned.substring(0, commaIdx).trim() + " et al."
        ampIdx > 0 && cleaned.length > 28 -> cleaned.substring(0, ampIdx).trim() + " et al."
        else -> cleaned
    }
    return first.take(28)
}
