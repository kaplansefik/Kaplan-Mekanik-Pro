package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.membership.AdminAccessConfig
import com.example.data.membership.AdminRepository
import com.example.data.membership.AiUsageLog
import com.example.data.membership.MembershipRepository
import com.example.data.membership.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class MembershipRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun ensureOrSyncUserProfile_authenticatedMember_createsFreeAllAccessProfileAndObservesRealtime() = runBlocking {
        val uid = signInTestUser("member_${UUID.randomUUID()}@test.com", markVerifiedInEmulator = true)
        val repository = MembershipRepository(firestore, auth)

        val profileResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.ensureOrSyncUserProfile(
                defaultProfession = "Makine Mühendisi",
                defaultCompany = "Kaplan Makine"
            )
        }
        assertTrue(profileResult.isSuccess)
        val profile = profileResult.getOrThrow()
        assertEquals(uid, profile.userId)
        assertEquals(UserProfile.MEMBERSHIP_TIER_FREE_ALL_ACCESS, profile.membershipTier)
        assertEquals(UserProfile.ACCOUNT_STATUS_ACTIVE, profile.accountStatus)
        assertEquals(UserProfile.ROLE_MEMBER, profile.role)
        assertNotNull(profile.createdAt)

        val observed = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeUserProfile(uid).first { it != null }
        }
        assertEquals(uid, observed?.userId)

        val updateRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.updateProfileDetails(
                displayName = "Güncel Mühendis",
                profession = "Ar-Ge Şefi",
                company = "Kaplan Endüstri"
            )
        }
        assertTrue(updateRes.isSuccess)

        val delRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.requestAccountDeletion("Test silme talebi")
        }
        assertTrue(delRes.isSuccess)
    }

    @Test
    fun getUserProfile_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser("alice_${UUID.randomUUID()}@test.com", markVerifiedInEmulator = true)
        val aliceRepo = MembershipRepository(firestore, auth)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.ensureOrSyncUserProfile().getOrThrow()
        }

        signInTestUser("bob_${UUID.randomUUID()}@test.com", markVerifiedInEmulator = true)
        val bobRepo = MembershipRepository(firestore, auth)
        val crossReadResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.getUserProfile(aliceUid)
        }
        assertTrue(crossReadResult.isFailure)
        val firestoreException = crossReadResult.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull("Expected FirebaseFirestoreException, got ${crossReadResult.exceptionOrNull()}", firestoreException)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException?.code)
    }

    @Test
    fun observeOwnAiLogs_unauthenticatedCaller_failsWithPermissionDenied() = runBlocking {
        val uid = signInTestUser("unauth_test_${UUID.randomUUID()}@test.com")
        auth.signOut()
        val repository = MembershipRepository(firestore, auth)

        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observeUserProfile(uid).first()
            }
            fail("Expected IllegalStateException or PERMISSION_DENIED when unauthenticated")
        } catch (expected: Exception) {
            // Repository fail-fast guard or rules rejection
            assertTrue(
                expected is IllegalStateException ||
                    expected.unwrapFirestoreException()?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            )
        }

        // Also test unauthenticated AdminRepository snapshot flow
        val adminRepo = AdminRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                adminRepo.observeAllUsers().first()
            }
            fail("Expected unauthenticated admin list call to fail")
        } catch (expected: Exception) {
            assertTrue(
                expected is IllegalStateException ||
                    expected.unwrapFirestoreException()?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            )
        }
    }

    @Test
    fun adminRepository_nonAdminMember_failsWithPermissionDenied() = runBlocking {
        signInTestUser("nonadmin_${UUID.randomUUID()}@test.com", markVerifiedInEmulator = true)
        val memberRepo = MembershipRepository(firestore, auth)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            memberRepo.ensureOrSyncUserProfile().getOrThrow()
        }

        val adminRepo = AdminRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                adminRepo.observeAllUsers().first()
            }
            fail("Expected PERMISSION_DENIED for non-admin user")
        } catch (ex: Exception) {
            val fsEx = ex.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $ex", fsEx)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
        }
    }

    @Test
    fun adminRepository_verifiedAdmin_listsUsersSuspendsAccountAndLogsAiUsage() = runBlocking {
        val memberUid = signInTestUser("target_${UUID.randomUUID()}@test.com", markVerifiedInEmulator = true)
        val memberRepo = MembershipRepository(firestore, auth)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            memberRepo.ensureOrSyncUserProfile().getOrThrow()
            memberRepo.logAiUsage(
                feature = AiUsageLog.FEATURE_CHAT,
                status = AiUsageLog.STATUS_SUCCESS,
                latencyMs = 250L,
                summary = "Dişli modül hesabı"
            ).getOrThrow()
        }

        signInTestUser(AdminAccessConfig.BOOTSTRAP_ADMIN_EMAIL, markVerifiedInEmulator = true)
        val adminRepo = AdminRepository(firestore, auth)

        val users = withTimeout(FLOW_TIMEOUT_MS) {
            adminRepo.observeAllUsers().first { list -> list.any { it.userId == memberUid } }
        }
        assertTrue(users.any { it.userId == memberUid })

        val suspendRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.updateUserAccountStatus(memberUid, UserProfile.ACCOUNT_STATUS_SUSPENDED)
        }
        assertTrue(suspendRes.isSuccess)

        val activateRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.updateUserAccountStatus(memberUid, UserProfile.ACCOUNT_STATUS_ACTIVE)
        }
        assertTrue(activateRes.isSuccess)

        val configRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminRepo.saveAiCapacityConfig(
                providerName = "Gemini (Firebase AI Logic)",
                aiServiceEnabled = true,
                dailySoftLimitInfo = "Sağlayıcı günlük hız limitine tabidir.",
                monthlyCapacityNote = "Tüm kullanıcılar için ücretsiz ortak erişim.",
                providerStatusNote = "Normal çalışma durumu."
            )
        }
        assertTrue(configRes.isSuccess)
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
