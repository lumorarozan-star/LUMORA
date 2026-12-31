package com.example.ui.screens.religious

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

@DrawableRes
fun scriptureCoverRes(coverDrawable: String): Int {
    return when (coverDrawable) {
        "img_scripture_quran" -> R.drawable.img_scripture_quran
        "img_scripture_bible" -> R.drawable.img_scripture_bible
        "img_scripture_gita" -> R.drawable.img_scripture_gita
        "img_scripture_rigveda" -> R.drawable.img_scripture_rigveda
        "img_scripture_samaveda" -> R.drawable.img_scripture_samaveda
        "img_scripture_yajurveda" -> R.drawable.img_scripture_yajurveda
        "img_scripture_atharvaveda" -> R.drawable.img_scripture_atharvaveda
        "img_scripture_dhammapada" -> R.drawable.img_scripture_dhammapada
        "img_scripture_torah" -> R.drawable.img_scripture_torah
        else -> R.drawable.img_scripture_quran
    }
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF16335B)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

/**
 * Renders a 3D hardcover scripture book cover with spine crease, subtle gold rim, and elevation.
 */
@Composable
fun ScriptureCoverArt(
    coverDrawable: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    accentHex: String = "#16335B",
    goldHex: String = "#C9A24B",
    elevation: Dp = 8.dp,
    cornerRadius: Dp = 8.dp,
) {
    val shape = RoundedCornerShape(
        topStart = 3.dp,
        bottomStart = 3.dp,
        topEnd = cornerRadius,
        bottomEnd = cornerRadius,
    )
    val accentColor = parseHexColor(accentHex)
    val goldColor = parseHexColor(goldHex, Color(0xFFC9A24B))

    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(accentColor)
            .border(width = 0.8.dp, color = goldColor.copy(alpha = 0.55f), shape = shape)
    ) {
        Image(
            painter = painterResource(id = scriptureCoverRes(coverDrawable)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle 3D leather spine shading along the left edge
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(12.dp)
                .align(Alignment.CenterStart)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.42f),
                            Color.Black.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                        )
                    )
                )
        )
        // Fine inner gold hairline border for archival look
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, top = 6.dp, end = 6.dp, bottom = 6.dp)
                .border(
                    width = 0.5.dp,
                    color = goldColor.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(cornerRadius - 3.dp)
                )
        )
    }
}

/**
 * Dignified cloth-bound archival cover for Quran commentaries (no external image needed).
 */
@Composable
fun TafsirBookCover(
    volumeLabel: String? = null,
    modifier: Modifier = Modifier,
    elevation: Dp = 8.dp,
    cornerRadius: Dp = 8.dp,
    arabicTitle: String = "تذكير القرآن",
    englishTitle: String = "TAZKIRUL QURAN",
    topColor: Color = Color(0xFF143C34),
    baseColor: Color = Color(0xFF0E2B26),
    bottomColor: Color = Color(0xFF091E1B),
) {
    val shape = RoundedCornerShape(
        topStart = 3.dp,
        bottomStart = 3.dp,
        topEnd = cornerRadius,
        bottomEnd = cornerRadius,
    )
    val gold = Color(0xFFC9A24B)
    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(topColor, baseColor, bottomColor)
                )
            )
            .border(0.8.dp, gold.copy(alpha = 0.6f), shape)
    ) {
        // Spine shading
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(12.dp)
                .align(Alignment.CenterStart)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Black.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                        )
                    )
                )
        )
        // Double gold archival frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, top = 10.dp, end = 10.dp, bottom = 10.dp)
                .border(0.7.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.layout.Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                androidx.compose.material3.Text(
                    text = arabicTitle,
                    color = Color(0xFFE9CD82),
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
                androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 6.dp))
                androidx.compose.material3.HorizontalDivider(
                    color = gold.copy(alpha = 0.45f),
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 6.dp))
                androidx.compose.material3.Text(
                    text = englishTitle,
                    color = Color(0xFFF3EFE4),
                    fontFamily = com.example.ui.theme.PlayfairDisplayFamily,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall
                )
                if (!volumeLabel.isNullOrBlank()) {
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 4.dp))
                    androidx.compose.material3.Text(
                        text = volumeLabel,
                        color = gold.copy(alpha = 0.9f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
