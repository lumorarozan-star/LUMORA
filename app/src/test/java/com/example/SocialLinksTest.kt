package com.example

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.example.ui.screens.AboutLegalScreen
import com.example.ui.screens.LumoraSocialLinks
import com.example.ui.screens.buildLumoraExternalUrlIntent
import com.example.ui.theme.LumoraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SocialLinksTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `instagram and whatsapp intents use exact unmodified official urls`() {
        val igIntent = buildLumoraExternalUrlIntent(LumoraSocialLinks.INSTAGRAM_URL)
        assertEquals(Intent.ACTION_VIEW, igIntent.action)
        assertEquals(
            "https://www.instagram.com/lumora.insta?evlk=c25jMHU4bnRsODgz",
            igIntent.dataString,
        )
        assertTrue(igIntent.hasCategory(Intent.CATEGORY_BROWSABLE))

        val waIntent = buildLumoraExternalUrlIntent(LumoraSocialLinks.WHATSAPP_CHANNEL_URL)
        assertEquals(Intent.ACTION_VIEW, waIntent.action)
        assertEquals(
            "https://whatsapp.com/channel/0029VbEpU5c77qVR3BB1Yg3T",
            waIntent.dataString,
        )
        assertTrue(waIntent.hasCategory(Intent.CATEGORY_BROWSABLE))
    }

    @Test
    fun `about screen renders connect with lumora section and both social cards`() {
        composeRule.setContent {
            LumoraTheme(darkTheme = true) {
                AboutLegalScreen(
                    catalogCount = 43,
                    categoryCount = 10,
                    religiousCategories = emptyList(),
                    additionalScriptures = emptyList(),
                    companionBooks = emptyList(),
                    onBack = {},
                )
            }
        }

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Connect With LUMORA"))
        composeRule.onNodeWithText("Connect With LUMORA").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(
                hasText("Follow LUMORA for more knowledge, educational content and updates.")
            )
        composeRule.onNodeWithText(
            "Follow LUMORA for more knowledge, educational content and updates."
        ).assertIsDisplayed()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("social_instagram_card"))
        composeRule.onNodeWithTag("social_instagram_card").assertIsDisplayed()
        composeRule.onNodeWithText("Instagram", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("@lumora.insta", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Follow us for more knowledge and updates.", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("social_whatsapp_card"))
        composeRule.onNodeWithTag("social_whatsapp_card").assertIsDisplayed()
        composeRule.onNodeWithText("WhatsApp Channel", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Join our official channel for more knowledge and updates.",
            useUnmergedTree = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `home screen shows connect with lumora and both cards immediately without scrolling`() {
        composeRule.setContent {
            LumoraTheme(darkTheme = true) {
                com.example.ui.screens.HomeScreen(
                    uiState = com.example.viewmodel.LumoraUiState(isLoading = false),
                    onBookClick = {},
                    onReadBook = {},
                    onCategoryClick = {},
                    onExploreAllClick = {},
                    onSearchClick = {},
                    onLibraryClick = {},
                    onSettingsClick = {},
                )
            }
        }

        // Assert directly without calling scroll — verifies above-the-fold front visibility
        composeRule.onNodeWithTag("home_connect_section").assertIsDisplayed()
        composeRule.onNodeWithText("CONNECT WITH LUMORA").assertIsDisplayed()
        composeRule.onNodeWithText("Follow us for more knowledge, discoveries and updates.").assertIsDisplayed()
        composeRule.onNodeWithTag("home_social_instagram_card").assertIsDisplayed()
        composeRule.onNodeWithText("@lumora.insta", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Follow Us", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_social_whatsapp_card").assertIsDisplayed()
        composeRule.onNodeWithText("LUMORA WhatsApp Channel", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Join Channel", useUnmergedTree = true).assertIsDisplayed()
    }
}
