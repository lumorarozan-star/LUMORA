package com.example

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.buildLumoraContactEmailIntent
import com.example.ui.theme.LumoraTheme
import com.example.viewmodel.LumoraUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeContactSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `contact email intent targets official address with sendto action`() {
        val intent = buildLumoraContactEmailIntent(
            email = "lumora.rozan@gmail.com",
            subject = "LUMORA — Question, Feedback or Support",
        )
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto:lumora.rozan@gmail.com", intent.dataString)
        assertEquals(
            "LUMORA — Question, Feedback or Support",
            intent.getStringExtra(Intent.EXTRA_SUBJECT),
        )
    }

    @Test
    fun `home screen displays compact official contact section with email and action button`() {
        composeRule.setContent {
            LumoraTheme(darkTheme = true) {
                HomeScreen(
                    uiState = LumoraUiState(isLoading = false),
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

        composeRule.onAllNodes(hasScrollToNodeAction())[0]
            .performScrollToNode(hasTestTag("home_contact_section"))
        composeRule.onNodeWithText("Get in Touch").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Have a question, suggestion, feedback or need assistance? We'd love to hear from you."
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("home_contact_email").assertIsDisplayed()
        composeRule.onNodeWithTag("home_contact_button").assertIsDisplayed()
    }
}
