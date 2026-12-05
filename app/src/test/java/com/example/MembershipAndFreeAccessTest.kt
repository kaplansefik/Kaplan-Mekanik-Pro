package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.membership.AdminAccessConfig
import com.example.data.membership.AiCapacityConfig
import com.example.data.membership.FreeAccessRegistry
import com.example.data.membership.UserProfile
import com.example.ui.components.ProvideKaplanLayoutInfo
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.MembershipScreen
import com.example.ui.screens.MembershipUiState
import com.example.ui.theme.KaplanMekanikTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MembershipAndFreeAccessTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allEngineeringModules_areFreeAndUnlocked() {
        val expectedKeys = setOf(
            "gear",
            "reducer",
            "bearing",
            "bearing_catalog",
            "mechanics",
            "keyway",
            "seal_catalog",
            "pulley_belt",
            "tolerance",
            "gdt",
            "motor",
            "materials",
            "unit_converter",
            "history",
            "favorites",
            "notes",
            "pdf_export",
            "assistant",
            "part_recognition",
            "pdf_drawing_ai"
        )
        val modules = FreeAccessRegistry.allModules
        assertTrue(modules.map { it.key }.containsAll(expectedKeys))
        assertTrue(modules.all { it.isFreeUnlocked })

        // Offline engineering modules must declare offline support
        val gearMod = modules.first { it.key == "gear" }
        val notesMod = modules.first { it.key == "notes" }
        val aiMod = modules.first { it.key == "assistant" }
        assertTrue(gearMod.offlineSupported)
        assertTrue(notesMod.offlineSupported)
        assertFalse(aiMod.offlineSupported)
    }

    @Test
    fun adminAccessConfig_requiresVerifiedBootstrapEmail() {
        assertTrue(AdminAccessConfig.isBootstrapAdmin("kaplansefik468@gmail.com", isEmailVerified = true))
        assertTrue(AdminAccessConfig.isBootstrapAdmin("KAPLANSEFIK468@GMAIL.COM", isEmailVerified = true))
        assertFalse(AdminAccessConfig.isBootstrapAdmin("kaplansefik468@gmail.com", isEmailVerified = false))
        assertFalse(AdminAccessConfig.isBootstrapAdmin("other@gmail.com", isEmailVerified = true))
        assertFalse(AdminAccessConfig.isBootstrapAdmin(null, isEmailVerified = true))
    }

    @Test
    fun userProfileModel_defaultsToFreeAllAccessAndActive() {
        val profile = UserProfile()
        assertEquals(UserProfile.MEMBERSHIP_TIER_FREE_ALL_ACCESS, profile.membershipTier)
        assertEquals(UserProfile.ACCOUNT_STATUS_ACTIVE, profile.accountStatus)
        assertEquals(UserProfile.ROLE_MEMBER, profile.role)
        assertTrue(profile.isActive)
        assertFalse(profile.isSuspended)
    }

    @Test
    fun membershipScreen_unauthenticated_showsFreeAccessAndGoogleSignIn_hidesAdminButton() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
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

        composeRule.onNodeWithTag("membership_free_access_banner").assertIsDisplayed()
        composeRule.onNodeWithText("ÜCRETSİZ TAM ERİŞİM AKTİF").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_google_sign_in").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("btn_open_admin_panel").fetchSemanticsNodes().size)
    }

    @Test
    fun membershipScreen_verifiedAdmin_displaysProfileAndAdminPanelButton() {
        val now = Timestamp(Date())
        val adminProfile = UserProfile(
            id = "admin_1",
            userId = "admin_1",
            email = AdminAccessConfig.BOOTSTRAP_ADMIN_EMAIL,
            emailVerified = true,
            displayName = "Şefik Kaplan",
            profession = "Makine Mühendisi",
            company = "Kaplan Mekanik",
            membershipTier = UserProfile.MEMBERSHIP_TIER_FREE_ALL_ACCESS,
            accountStatus = UserProfile.ACCOUNT_STATUS_ACTIVE,
            role = UserProfile.ROLE_ADMIN,
            calculationCount = 12L,
            aiUsageCount = 4L,
            createdAt = now,
            lastLoginAt = now,
            updatedAt = now
        )

        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    MembershipScreen(
                        uiState = MembershipUiState(
                            isSignedIn = true,
                            currentUid = "admin_1",
                            authEmail = AdminAccessConfig.BOOTSTRAP_ADMIN_EMAIL,
                            authDisplayName = "Şefik Kaplan",
                            isEmailVerified = true,
                            isAdmin = true,
                            profile = adminProfile,
                            aiCapacityConfig = AiCapacityConfig()
                        ),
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

        composeRule.onNodeWithTag("membership_profile_card").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_edit_profile")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sign_out")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("membership_lazy_column")
            .performScrollToNode(hasTestTag("membership_admin_card"))
        composeRule.onNodeWithTag("btn_open_admin_panel")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun adminPanelScreen_nonAdmin_displaysUnauthorizedGuard() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
                    AdminPanelScreen(
                        isAuthorizedAdmin = false,
                        currentUid = "regular_user",
                        onNavigateBack = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_unauthorized_card").assertIsDisplayed()
        composeRule.onNodeWithText("Yetkisiz Erişim").assertIsDisplayed()
    }

    @Test
    fun membershipScreen_guestMode_hasNoFakeProfileOrFakeSessions_andShowsRealStatus() {
        composeRule.setContent {
            KaplanMekanikTheme {
                ProvideKaplanLayoutInfo {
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
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Misafir Kullanıcı").assertIsDisplayed()
        composeRule.onNodeWithText("Misafir Modu").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("Windows – Ofis PC", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Laptop – HP Victus", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun profilePreferencesStore_persistsPerUidSeparately() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = com.example.data.membership.ProfilePreferencesStore(ctx)

        store.saveProfileExtras("uid_a", "ali_muhendis", "+90 555 111 2233")
        store.saveSecurityToggles("uid_a", twoFaEnabled = false, biometricEnabled = true, faceUnlockEnabled = false)
        store.savePhoto("uid_a", "", 2)

        store.saveProfileExtras("uid_b", "mehmet_k", "+90 555 999 0000")
        store.saveSecurityToggles("uid_b", twoFaEnabled = true, biometricEnabled = false, faceUnlockEnabled = true)

        val a = store.load("uid_a", defaultHasFingerprint = false)
        val b = store.load("uid_b", defaultHasFingerprint = false)

        assertEquals("ali_muhendis", a.username)
        assertEquals("+90 555 111 2233", a.phone)
        assertEquals(2, a.avatarIndex)
        assertFalse(a.twoFaEnabled)
        assertTrue(a.biometricEnabled)

        assertEquals("mehmet_k", b.username)
        assertEquals("+90 555 999 0000", b.phone)
        assertTrue(b.twoFaEnabled)
        assertFalse(b.biometricEnabled)
        assertTrue(b.faceUnlockEnabled)
    }
}
