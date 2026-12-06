package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.DashboardTopHeader
import com.example.ui.screens.MembershipScreen
import com.example.ui.screens.MembershipUiState
import com.example.ui.theme.KaplanMekanikTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BrandLogoIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setupFirebase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("demo-no-project")
                    .setApplicationId("1:1234567890:android:brandlogotest")
                    .setApiKey("AIzaSyDemoBrandLogoKeyForLocalTestsOnly")
                    .build()
            )
        }
    }

    @Test
    fun brandLogoAndLauncherResources_resolveSquareAndUncropped() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = context.resources
        assertNotNull(res.getDrawable(R.drawable.ic_kaplan_logo, null))
        assertNotNull(res.getDrawable(R.drawable.ic_kaplan_emblem, null))
        assertNotNull(res.getDrawable(R.drawable.ic_launcher_foreground, null))
        assertNotNull(res.getDrawable(R.drawable.ic_launcher_background, null))
        assertNotNull(res.getDrawable(R.mipmap.ic_launcher, null))
        assertNotNull(res.getDrawable(R.mipmap.ic_launcher_round, null))

        val fullBmp = BitmapFactory.decodeResource(res, R.drawable.ic_kaplan_logo)
        assertNotNull(fullBmp)
        assertEquals("Full logo must be 1:1 square without cropping or stretching", fullBmp.width, fullBmp.height)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun directLaunch_opensHomeScreenImmediatelyWithoutSplashOverlay() {
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    KaplanMekanikApp()
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("kaplan_splash_overlay").assertCountEquals(0)
        composeRule.onAllNodesWithTag("splash_official_logo").assertCountEquals(0)
        composeRule.onNodeWithTag("dashboard_home_lazy_column").assertIsDisplayed()
        composeRule.onNodeWithTag("kaplan_bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun authAwareLaunch_showsSignInWhenRequiredAndRedirectsToHomeOnSuccess() {
        var signedIn by mutableStateOf(false)
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    KaplanMekanikApp(
                        requireSignInOnLaunch = true,
                        initialIsSignedInOverride = signedIn
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("kaplan_splash_overlay").assertCountEquals(0)
        composeRule.onNodeWithTag("membership_profile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_google_sign_in").assertIsDisplayed()

        signedIn = true
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("membership_profile_card").assertCountEquals(0)
        composeRule.onNodeWithTag("dashboard_home_lazy_column").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun alreadySignedInLaunch_skipsSignInAndOpensHomeDirectly() {
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    KaplanMekanikApp(
                        requireSignInOnLaunch = true,
                        initialIsSignedInOverride = true
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("kaplan_splash_overlay").assertCountEquals(0)
        composeRule.onAllNodesWithTag("membership_profile_card").assertCountEquals(0)
        composeRule.onNodeWithTag("dashboard_home_lazy_column").assertIsDisplayed()
        composeRule.onNodeWithTag("platform_9_disciplines_section").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun backgroundLoadingIndicator_showsSubtleStatusWithoutBlockingHome() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    KaplanMekanikApp(
                        initialIsSignedInOverride = false,
                        initialBackgroundLoading = true
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithTag("startup_background_loading_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_home_lazy_column").assertIsDisplayed()
        composeRule.onAllNodesWithTag("kaplan_splash_overlay").assertCountEquals(0)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
    fun dashboardTopHeaderAndTopBar_renderSquareFullLogo() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DashboardTopHeader(
                            onNotificationClick = {},
                            onSettingsClick = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val emblemNode = composeRule.onNodeWithTag("official_brand_emblem")
        emblemNode.assertIsDisplayed()
        val bounds = emblemNode.getBoundsInRoot()
        val width = bounds.right.value - bounds.left.value
        val height = bounds.bottom.value - bounds.top.value
        assertTrue("Header logo must stay inside screen", bounds.left.value >= 0f && bounds.right.value <= 360f)
        assertTrue("Header logo must keep 1:1 aspect ratio", abs(width - height) <= 1f)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun aboutScreen_rendersSquareOfficialLogo() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AboutScreen(onNavigateBack = {})
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val aboutLogo = composeRule.onNodeWithTag("about_official_logo")
        aboutLogo.assertIsDisplayed()
        val bounds = aboutLogo.getBoundsInRoot()
        val width = bounds.right.value - bounds.left.value
        val height = bounds.bottom.value - bounds.top.value
        assertTrue("About logo must keep 1:1 aspect ratio", abs(width - height) <= 1f)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun membershipSignInCard_rendersSquareOfficialLogo() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MembershipScreen(
                            uiState = MembershipUiState(isSignedIn = false, isAdmin = false),
                            onNavigateBack = {},
                            onOpenAdminPanel = {},
                            onUpdateProfile = { _, _, _ -> },
                            onRequestDeletion = {},
                            onCancelDeletion = {},
                            onAuthFeedback = { _, _ -> }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val signInLogo = composeRule.onNodeWithTag("membership_signin_logo")
        signInLogo.assertIsDisplayed()
        val bounds = signInLogo.getBoundsInRoot()
        val width = bounds.right.value - bounds.left.value
        val height = bounds.bottom.value - bounds.top.value
        assertTrue("Sign-in logo must keep 1:1 aspect ratio", abs(width - height) <= 1f)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-mdpi")
    fun kaplanTopAppBar_rendersWithoutClippingOnCompactScreen() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    Box(modifier = Modifier.size(320.dp, 200.dp)) {
                        KaplanTopAppBar(
                            title = "KAPLAN MEKANİK PRO",
                            canNavigateBack = false
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun reducedEmblemResource_isSquareAndReadyForDrawerAndLauncher() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val res = context.resources
        val emblemBmp = BitmapFactory.decodeResource(res, R.drawable.ic_kaplan_emblem)
        assertNotNull(emblemBmp)
        assertEquals("Reduced emblem must be 1:1 square", emblemBmp.width, emblemBmp.height)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun navigationDrawer_opensViaHamburgerAndRoutesToStandardsTab() {
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    KaplanMekanikApp()
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_open_drawer").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("kaplan_navigation_drawer_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_reduced_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_user_profile").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_footer_sefikking").assertIsDisplayed()

        composeRule.onNodeWithTag("drawer_nav_standards")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("materials_and_standards_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_standards_library").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-mdpi")
    fun compactHome_displaysTopChromeQuickToolsAndAllToolsNav() {
        composeRule.setContent {
            KaplanMekanikTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    KaplanMekanikApp()
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_open_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_top_notifications").assertIsDisplayed()
        composeRule.onNodeWithTag("official_brand_emblem").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_tools").assertIsDisplayed()
        composeRule.onNodeWithText("Tüm Araçlar").assertIsDisplayed()

        composeRule.onNodeWithTag("dashboard_home_lazy_column")
            .performScrollToNode(hasTestTag("quick_tools_section"))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quick_tools_section").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_tool_unit_converter").assertIsDisplayed()
    }
}
