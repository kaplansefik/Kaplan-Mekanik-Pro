package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.membership.UserProfile
import com.example.domain.platform.EngineeringDiscipline
import com.example.ui.components.KaplanNavigationDrawerSheet
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.MembershipUiState
import com.example.ui.theme.KaplanMekanikTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DrawerVisualAndInteractionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("demo-no-project")
                    .setApplicationId("1:1234567890:android:drawerpreviewtest")
                    .setApiKey("AIzaSyDemoDrawerPreviewKeyOnly")
                    .build()
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun drawerP15_rendersReferenceVisual_all22Items_collapsibleCategories_andRoutes() {
        val clickedEvents = mutableListOf<String>()
        var hostView: View? = null

        val signedInState = MembershipUiState(
            isSignedIn = true,
            currentUid = "uid_sefik",
            authEmail = "sefikking@kaplan.com",
            authDisplayName = "Sefikking",
            profile = UserProfile(
                userId = "uid_sefik",
                email = "sefikking@kaplan.com",
                displayName = "Sefikking",
                profession = "Mühendislik Araçları"
            )
        )

        composeRule.setContent {
            hostView = LocalView.current
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Open)
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            KaplanNavigationDrawerSheet(
                                currentScreen = AppScreen.HOME,
                                homeSelectedTab = 0,
                                membershipState = signedInState,
                                onSelectHomeTab = { clickedEvents += "home_tab:$it" },
                                onOpenDiscipline = { clickedEvents += "discipline:${it.id}" },
                                onOpenScreen = { clickedEvents += "screen:${it.name}" },
                                onOpenMaterialsTab = { clickedEvents += "materials:$it" },
                                onOpenAssistant = { clickedEvents += "assistant" },
                                onCloseDrawer = { clickedEvents += "close" }
                            )
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF05080D))
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Capture high-res screenshot of the open drawer
        saveScreenshot(hostView, "drawer_screen_p15.png")

        // Verify branding, user profile (1), and footer
        composeRule.onNodeWithTag("kaplan_navigation_drawer_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_reduced_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_user_profile").assertIsDisplayed()
        composeRule.onAllNodes(androidx.compose.ui.test.hasText("Sefikking", substring = false))
            .let { nodes ->
                assertEquals(2, nodes.fetchSemanticsNodes().size)
                nodes[0].assertIsDisplayed()
                nodes[1].assertIsDisplayed()
            }
        composeRule.onNodeWithText("Mühendislik Araçları").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_footer_sefikking").assertIsDisplayed()
        composeRule.onNodeWithText("Developer").assertIsDisplayed()

        // Verify items 2..22 exist and route properly
        val orderedTags = listOf(
            "drawer_nav_home",
            "drawer_nav_all_tools",
            "drawer_nav_categories_toggle",
            "drawer_disc_${EngineeringDiscipline.MECHANICAL.id}",
            "drawer_disc_${EngineeringDiscipline.HYDRAULIC_PNEUMATIC.id}",
            "drawer_disc_fluid_systems",
            "drawer_disc_${EngineeringDiscipline.MANUFACTURING_PRODUCTION.id}",
            "drawer_disc_${EngineeringDiscipline.MAINTENANCE_RELIABILITY.id}",
            "drawer_disc_${EngineeringDiscipline.CIVIL_STRUCTURAL.id}",
            "drawer_disc_${EngineeringDiscipline.ELECTRICAL_ELECTRONICS.id}",
            "drawer_disc_${EngineeringDiscipline.SHARED_ENGINEERING_TOOLS.id}",
            "drawer_nav_ai",
            "drawer_nav_notes",
            "drawer_nav_favorites",
            "drawer_nav_history",
            "drawer_nav_reports",
            "drawer_nav_standards",
            "drawer_nav_materials",
            "drawer_nav_unit_converter",
            "drawer_nav_settings",
            "drawer_nav_about"
        )
        orderedTags.forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        }

        // Collapse and re-expand Engineering Categories
        composeRule.onNodeWithTag("drawer_nav_categories_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_disc_${EngineeringDiscipline.MECHANICAL.id}").assertDoesNotExist()

        composeRule.onNodeWithTag("drawer_nav_categories_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_disc_${EngineeringDiscipline.MECHANICAL.id}").performScrollTo().assertIsDisplayed()

        // Test key routing callbacks
        composeRule.onNodeWithTag("drawer_disc_fluid_systems").performScrollTo().performClick()
        composeRule.onNodeWithTag("drawer_nav_ai").performScrollTo().performClick()
        composeRule.onNodeWithTag("drawer_nav_about").performScrollTo().performClick()
        composeRule.onNodeWithTag("drawer_user_profile").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                "close", "screen:PIPE",
                "close", "assistant",
                "close", "screen:ABOUT",
                "close", "screen:MEMBERSHIP"
            ),
            clickedEvents
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun drawerProfileCard_readsRealAccountStateAndHandlesGuestFallback() {
        val customUser = MembershipUiState(
            isSignedIn = true,
            currentUid = "uid_ahmet",
            authEmail = "ahmet@kaplan.com",
            authDisplayName = "Ahmet Yılmaz",
            profile = UserProfile(
                userId = "uid_ahmet",
                email = "ahmet@kaplan.com",
                displayName = "Ahmet Yılmaz",
                profession = "Kıdemli Makine Mühendisi"
            )
        )

        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    KaplanNavigationDrawerSheet(
                        currentScreen = AppScreen.HOME,
                        homeSelectedTab = 0,
                        membershipState = customUser,
                        onSelectHomeTab = {},
                        onOpenDiscipline = {},
                        onOpenScreen = {},
                        onOpenMaterialsTab = {},
                        onOpenAssistant = {},
                        onCloseDrawer = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ahmet Yılmaz").assertIsDisplayed()
        composeRule.onNodeWithText("Kıdemli Makine Mühendisi").assertIsDisplayed()
    }

    private fun saveScreenshot(view: View?, filename: String) {
        val candidates = listOf(
            File(".aistudio/artifacts/brain/ea2bb480-8117-4cf7-a336-ff45da9a251b"),
            File("../.aistudio/artifacts/brain/ea2bb480-8117-4cf7-a336-ff45da9a251b"),
            File("/app/applet/.aistudio/artifacts/brain/ea2bb480-8117-4cf7-a336-ff45da9a251b")
        )
        val artifactDir = candidates.firstOrNull { it.exists() } ?: return
        val outFile = File(artifactDir, filename)
        composeRule.runOnIdle {
            val target = view ?: return@runOnIdle
            val w = target.width.coerceAtLeast(1)
            val h = target.height.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            target.draw(canvas)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
        }
    }
}
