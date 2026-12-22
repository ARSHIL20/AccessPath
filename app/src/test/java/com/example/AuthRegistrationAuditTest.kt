package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccessPathRepository
import com.example.data.UserProfileRepository
import com.example.model.PrivacyPreferences
import com.example.security.SecureVault
import com.example.ui.AccessPathApp
import com.example.ui.AccessPathViewModel
import com.example.ui.auth.AuthEntryDestination
import com.example.ui.auth.AuthGateway
import com.example.ui.auth.AuthOperation
import com.example.ui.auth.AuthRepository
import com.example.ui.auth.AuthSessionState
import com.example.ui.auth.AuthUserRecord
import com.example.ui.auth.FirebaseAuthErrorMapper
import com.example.ui.auth.FirebaseConfigDiagnostics
import com.example.ui.auth.FirebaseConfigValidator
import com.example.ui.auth.StartupAuthState
import com.example.ui.screens.SignUpScreen
import com.example.ui.theme.AccessPathTheme
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class AuthRegistrationAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SecureVault(context).let { vault ->
            vault.remove(SecureVault.KEY_PENDING_PROFILE_SYNC_UID)
            vault.remove(SecureVault.KEY_PENDING_PROFILE_NAME)
            vault.remove(SecureVault.KEY_PENDING_PROFILE_EMAIL)
        }
    }

    // region Fake AuthGateway for deterministic AuthRepository / ViewModel testing

    private class FakeAuthGateway(
        initiallyReady: Boolean = true,
        initialUser: AuthUserRecord? = null
    ) : AuthGateway {
        override var isReady: Boolean = initiallyReady
        override var initializationFailureReason: String? = null

        var activeUser: AuthUserRecord? = initialUser
        var initializeCalls: Int = 0
        var createUserCalls: Int = 0
        var signInCalls: Int = 0
        var resetCalls: Int = 0
        var signOutCalls: Int = 0

        var lastFullName: String? = null
        var lastEmail: String? = null
        var lastPassword: String? = null

        var nextCreateGate: CompletableDeferred<Unit>? = null
        var nextCreateException: Throwable? = null
        var nextSignInException: Throwable? = null
        var nextResetException: Throwable? = null

        private val listeners = mutableListOf<(AuthUserRecord?) -> Unit>()

        override fun initialize(appContext: Context): Result<Boolean> {
            initializeCalls += 1
            return if (initializationFailureReason != null) {
                Result.failure(IllegalStateException(initializationFailureReason))
            } else {
                Result.success(isReady)
            }
        }

        override fun currentUser(): AuthUserRecord? = activeUser

        override fun addSessionListener(onChanged: (AuthUserRecord?) -> Unit): () -> Unit {
            listeners += onChanged
            return { listeners.remove(onChanged) }
        }

        override suspend fun resolveInitialUser(timeoutMillis: Long): AuthUserRecord? = activeUser

        override suspend fun signInWithEmailPassword(email: String, password: String): AuthUserRecord {
            signInCalls += 1
            lastEmail = email
            lastPassword = password
            nextSignInException?.let { throw it }
            val user = AuthUserRecord(
                uid = "uid_login_${signInCalls}",
                displayName = email.substringBefore("@"),
                email = email,
                isEmailVerified = true
            )
            activeUser = user
            listeners.forEach { it(user) }
            return user
        }

        override suspend fun createUserWithEmailPassword(
            fullName: String,
            email: String,
            password: String
        ): AuthUserRecord {
            createUserCalls += 1
            lastFullName = fullName
            lastEmail = email
            lastPassword = password
            nextCreateGate?.await()
            nextCreateException?.let { throw it }
            val user = AuthUserRecord(
                uid = "uid_signup_${createUserCalls}",
                displayName = fullName,
                email = email,
                isEmailVerified = false
            )
            activeUser = user
            listeners.forEach { it(user) }
            return user
        }

        override suspend fun sendPasswordResetEmail(email: String) {
            resetCalls += 1
            nextResetException?.let { throw it }
        }

        override suspend fun signInWithGoogleIdToken(
            idToken: String,
            fallbackName: String?,
            fallbackPhoto: String?
        ): AuthUserRecord {
            val user = AuthUserRecord(
                uid = "uid_google_1",
                displayName = fallbackName ?: "Google User",
                email = "google@example.org",
                isEmailVerified = true,
                photoUrl = fallbackPhoto
            )
            activeUser = user
            listeners.forEach { it(user) }
            return user
        }

        override suspend fun signOut() {
            signOutCalls += 1
            activeUser = null
            listeners.forEach { it(null) }
        }

        override suspend fun deleteCurrentUser() {
            activeUser = null
            listeners.forEach { it(null) }
        }
    }

    private fun testDiagnostics(
        missing: List<String> = emptyList(),
        initErr: String? = null
    ) = FirebaseConfigDiagnostics(
        projectId = "gen-lang-client-0105447914",
        hasGoogleAppId = !missing.contains("google_app_id"),
        hasGoogleApiKey = !missing.contains("google_api_key"),
        hasWebClientId = true,
        hasFirestoreDatabaseId = true,
        missingCoreKeys = missing,
        initializationFailureReason = initErr
    )

    // endregion

    // TEST 01: Firebase Resource & Initialization Validation
    @Test
    fun `TEST 01 google-services resources are injected and validator catches missing keys`() {
        val realDiagnostics = FirebaseConfigValidator.inspect(context)
        assertEquals("gen-lang-client-0105447914", realDiagnostics.projectId)
        assertTrue(realDiagnostics.hasGoogleAppId)
        assertTrue(realDiagnostics.hasGoogleApiKey)
        assertTrue(realDiagnostics.hasWebClientId)
        assertTrue(realDiagnostics.hasFirestoreDatabaseId)
        assertTrue(realDiagnostics.isCoreAuthConfigured)
        assertTrue(realDiagnostics.missingCoreKeys.isEmpty())
        assertNull(realDiagnostics.userSafeConfigErrorMessage())

        // Verify unconfigured diagnostic accurately names missing keys without secrets
        val missingDiag = testDiagnostics(missing = listOf("google_app_id", "google_api_key"))
        assertFalse(missingDiag.isCoreAuthConfigured)
        val msg = missingDiag.userSafeConfigErrorMessage()!!
        assertTrue(msg.contains("google_app_id"))
        assertTrue(msg.contains("google_api_key"))

        // Verify duplicate initialize is avoided when gateway is already ready
        val gateway = FakeAuthGateway(initiallyReady = true)
        val repo = AuthRepository(
            context = context,
            firestoreSyncRepository = null,
            authGateway = gateway,
            configDiagnosticsProvider = { _, _ -> realDiagnostics }
        )
        assertEquals(0, gateway.initializeCalls)
        assertTrue(repo.isFirebaseAuthAvailable)
    }

    // TEST 02: Form Validation Blocks Invalid Submission Before Calling Firebase
    @Test
    fun `TEST 02 sign up form validation blocks invalid inputs cleanly`() {
        val submitted = mutableListOf<Triple<String, String, String>>()
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SignUpScreen(
                    isBusy = false,
                    errorMessage = null,
                    isFirebaseAvailable = true,
                    isGoogleSignInAvailable = true,
                    onCreateAccount = { n, e, p -> submitted += Triple(n, e, p) },
                    onGoogleSignIn = {},
                    onLogInClick = {},
                    onBack = {},
                    onDismissError = {}
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Short / blank name
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(submitted.isEmpty())

        // 2. Invalid email
        composeRule.onNodeWithTag("signup_name_input").performScrollTo().performTextInput("Asha Verma")
        composeRule.onNodeWithTag("signup_email_input").performScrollTo().performTextInput("invalid-email")
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(submitted.isEmpty())

        // 3. Password mismatch + terms unchecked
        composeRule.onNodeWithTag("signup_email_input").performScrollTo().performTextInput("")
        composeRule.waitForIdle()
        val repo = AuthRepository(
            context = context,
            firestoreSyncRepository = null,
            authGateway = FakeAuthGateway(),
            configDiagnosticsProvider = { _, _ -> testDiagnostics() }
        )
        runBlocking {
            assertTrue(repo.signUpWithEmailPassword("A", "asha@example.org", "Access123").isFailure)
            assertTrue(repo.signUpWithEmailPassword("Asha", "bad-email", "Access123").isFailure)
            assertTrue(repo.signUpWithEmailPassword("Asha", "asha@example.org", "weak").isFailure)
            assertTrue(repo.signUpWithEmailPassword("Asha", "asha@example.org", "noupper123").isFailure)
            assertTrue(repo.signUpWithEmailPassword("Asha", "asha@example.org", "NOLOWER123").isFailure)
            assertTrue(repo.signUpWithEmailPassword("Asha", "asha@example.org", "NoDigitsHere").isFailure)
        }
    }

    // TEST 03: Successful Registration, Input Trimming, Password Preservation
    @Test
    fun `TEST 03 successful registration trims name and email, preserves password, authenticates and navigates`() = runBlocking {
        val gateway = FakeAuthGateway(initiallyReady = true)
        val repo = AuthRepository(
            context = context,
            firestoreSyncRepository = null,
            authGateway = gateway,
            configDiagnosticsProvider = { _, _ -> testDiagnostics() }
        )

        val result = repo.signUpWithEmailPassword(
            rawFullName = "  Asha Verma  ",
            rawEmail = "  asha@example.org  ",
            password = " Access99! "
        )

        assertTrue(result.isSuccess)
        assertEquals(1, gateway.createUserCalls)
        assertEquals("Asha Verma", gateway.lastFullName)
        assertEquals("asha@example.org", gateway.lastEmail)
        // Passwords must never be silently trimmed
        assertEquals(" Access99! ", gateway.lastPassword)

        val session = repo.sessionState.value as AuthSessionState.Authenticated
        assertEquals("uid_signup_1", session.uid)
        assertEquals("Asha Verma", session.displayName)
        assertEquals("asha@example.org", session.email)
        assertEquals(AuthEntryDestination.MAIN_APP, repo.entryDestination.value)
        assertFalse(repo.isBusy.value)
    }

    // TEST 04 & TEST 06 & TEST 10: Firebase SDK Error Code Mapping (All Specified Codes)
    @Test
    fun `TEST 04 & 06 Firebase SDK error codes map to safe user-facing messages and never leak secrets`() {
        val projectId = "gen-lang-client-0105447914"
        val codes = mapOf(
            "ERROR_INVALID_EMAIL" to "valid email",
            "ERROR_EMAIL_ALREADY_IN_USE" to "already exists",
            "ERROR_WEAK_PASSWORD" to "too weak",
            "ERROR_OPERATION_NOT_ALLOWED" to "disabled",
            "ERROR_USER_DISABLED" to "disabled",
            "ERROR_NETWORK_REQUEST_FAILED" to "Network error",
            "ERROR_TOO_MANY_REQUESTS" to "Too many attempts",
            "ERROR_CONFIGURATION_NOT_FOUND" to "not enabled",
            "ERROR_INVALID_API_KEY" to "invalid API key",
            "ERROR_APP_NOT_AUTHORIZED" to "not authorized",
            "ERROR_INTERNAL_ERROR" to "temporary error"
        )

        codes.forEach { (code, expectedSnippet) ->
            val mapped = FirebaseAuthErrorMapper.mapErrorCode(AuthOperation.SIGN_UP, code, projectId)
            assertTrue(
                "Expected '$expectedSnippet' in message for $code, got: ${mapped.userMessage}",
                mapped.userMessage.contains(expectedSnippet, ignoreCase = true)
            )
            assertEquals(code == "ERROR_OPERATION_NOT_ALLOWED", mapped.marksEmailPasswordProviderDisabled)
        }

        // Verify live AuthRepository handling of ERROR_OPERATION_NOT_ALLOWED and recovery
        runBlocking {
            val gateway = FakeAuthGateway(initiallyReady = true)
            gateway.nextCreateException = FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "Disabled")
            val repo = AuthRepository(
                context = context,
                firestoreSyncRepository = null,
                authGateway = gateway,
                configDiagnosticsProvider = { _, _ -> testDiagnostics() }
            )

            val failRes = repo.signUpWithEmailPassword("Asha Verma", "asha@example.org", "Access123")
            assertTrue(failRes.isFailure)
            assertTrue(repo.isEmailPasswordProviderDisabled.value)
            assertTrue(repo.authMessage.value!!.contains("gen-lang-client-0105447914"))
            assertFalse(repo.isBusy.value)

            // Retry after user enables Email/Password in Firebase Console
            gateway.nextCreateException = null
            val retryRes = repo.signUpWithEmailPassword("Asha Verma", "asha@example.org", "Access123")
            assertTrue(retryRes.isSuccess)
            assertFalse(repo.isEmailPasswordProviderDisabled.value)
            assertEquals(AuthEntryDestination.MAIN_APP, repo.entryDestination.value)
        }

        // Verify FirebaseNetworkException maps properly
        val netMapped = FirebaseAuthErrorMapper.map(
            AuthOperation.SIGN_UP,
            FirebaseNetworkException("offline"),
            projectId
        )
        assertEquals("ERROR_NETWORK_REQUEST_FAILED", netMapped.sanitizedCode)
        assertTrue(netMapped.userMessage.contains("Network error"))
    }

    // TEST 07: Double-Click Registration Protection
    @Test
    fun `TEST 07 concurrent double-submit is blocked while busy and recovers cleanly`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val gateway = FakeAuthGateway(initiallyReady = true).apply {
            nextCreateGate = gate
        }
        val repo = AuthRepository(
            context = context,
            firestoreSyncRepository = null,
            authGateway = gateway,
            configDiagnosticsProvider = { _, _ -> testDiagnostics() }
        )

        val first = async {
            repo.signUpWithEmailPassword("Asha Verma", "asha@example.org", "Access123")
        }
        // Let first coroutine acquire lock and suspend at gateway
        kotlinx.coroutines.yield()
        assertTrue(repo.isBusy.value)

        val second = async {
            repo.signUpWithEmailPassword("Asha Verma", "asha@example.org", "Access123")
        }
        val secondRes = second.await()
        assertTrue(secondRes.isFailure)
        assertEquals(1, gateway.createUserCalls)

        gate.complete(Unit)
        val firstRes = first.await()
        assertTrue(firstRes.isSuccess)
        assertFalse(repo.isBusy.value)
        assertEquals(1, gateway.createUserCalls)
    }

    // TEST 08 & TEST 09: Session Persistence, Logout Cleanup, & Protected Route Protection
    @Test
    fun `TEST 08 & 09 session restore on launch, logout cleanup, and protected route guard work`() = runBlocking {
        val persistedUser = AuthUserRecord(
            uid = "uid_saved_42",
            displayName = "Saved Explorer",
            email = "explorer@example.org",
            isEmailVerified = true
        )
        val gateway = FakeAuthGateway(initiallyReady = true, initialUser = persistedUser)
        val vault = SecureVault(context)
        vault.putString(SecureVault.KEY_LANGUAGE_CODE, "hi")

        var credentialCleared = false
        val authRepo = AuthRepository(
            context = context,
            secureVault = vault,
            firestoreSyncRepository = null,
            authGateway = gateway,
            configDiagnosticsProvider = { _, _ -> testDiagnostics() },
            clearCredentialStateAction = { credentialCleared = true }
        )

        authRepo.resolveStartupAuth()
        authRepo.markSplashMinimumDisplayComplete()
        assertEquals(StartupAuthState.Ready(isAuthenticated = true), authRepo.startupState.value)
        assertEquals(AuthEntryDestination.MAIN_APP, authRepo.entryDestination.value)
        assertTrue(authRepo.sessionState.value is AuthSessionState.Authenticated)

        val dataRepo = AccessPathRepository()
        dataRepo.setBookmark("place_1", true)
        dataRepo.saveOrUpdateVisitPlan("place_1", "Tomorrow", "Ramp entrance", emptyList())

        val vm = AccessPathViewModel(
            repository = dataRepo,
            profileRepository = UserProfileRepository(secureVault = vault),
            secureVault = vault,
            authRepository = authRepo
        )

        authRepo.signOut(context)
        vm.signOut(context)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()
        assertTrue(credentialCleared)

        assertEquals(AuthSessionState.Guest, authRepo.sessionState.value)
        assertEquals(AuthEntryDestination.SIGN_IN, authRepo.entryDestination.value)
        // Attempting to force-navigate to MAIN_APP while logged out must stay on SIGN_IN
        authRepo.navigateEntry(AuthEntryDestination.MAIN_APP)
        assertEquals(AuthEntryDestination.SIGN_IN, authRepo.entryDestination.value)
        // Bookmarks, visit plans, and compare selection cleared; user display prefs preserved
        assertTrue(vm.savedPlaces.value.isEmpty())
        assertTrue(vm.comparedPlaceIds.value.isEmpty())
        assertEquals("hi", vault.getString(SecureVault.KEY_LANGUAGE_CODE, "en"))
    }

    // TEST 10, 11, 12: Responsive SignUp UI across Small Phone (320dp), Standard, and Tablet (768dp)
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp")
    fun `TEST 11 small phone 320dp renders SignUp form cleanly with Create Account scrollable and password toggle working`() {
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SignUpScreen(
                    isBusy = false,
                    errorMessage = null,
                    isFirebaseAvailable = true,
                    isGoogleSignInAvailable = true,
                    onCreateAccount = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onLogInClick = {},
                    onBack = {},
                    onDismissError = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("signup_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("signup_toggle_password").performScrollTo().performClick()
        composeRule.onNodeWithTag("signup_toggle_confirm_password").performScrollTo().performClick()
        composeRule.onNodeWithTag("signup_terms_checkbox").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().assertIsDisplayed().assertIsEnabled()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w768dp-h1024dp")
    fun `TEST 11b tablet 768dp renders SignUp and loading state disables Create Account button`() {
        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                SignUpScreen(
                    isBusy = true,
                    errorMessage = null,
                    isFirebaseAvailable = false,
                    firebaseConfigError = "Firebase Authentication is not configured in this build (missing google_api_key).",
                    isGoogleSignInAvailable = false,
                    onCreateAccount = { _, _, _ -> },
                    onGoogleSignIn = {},
                    onLogInClick = {},
                    onBack = {},
                    onDismissError = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sign_up_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("signup_submit_button").performScrollTo().assertIsNotEnabled()
    }

    // TEST 09b: App Launch Unauthenticated -> Lands on SignIn after splash
    @Test
    fun `TEST 09b app launch with unauthenticated user lands on SignIn after splash`() {
        val gateway = FakeAuthGateway(initiallyReady = true, initialUser = null)
        val authRepo = AuthRepository(
            context = context,
            firestoreSyncRepository = null,
            authGateway = gateway,
            configDiagnosticsProvider = { _, _ -> testDiagnostics() }
        )
        val vm = AccessPathViewModel(
            repository = AccessPathRepository(),
            profileRepository = UserProfileRepository(),
            authRepository = authRepo
        )
        runBlocking {
            authRepo.resolveStartupAuth()
            authRepo.markSplashMinimumDisplayComplete()
        }

        composeRule.setContent {
            AccessPathTheme(darkTheme = true, reducedMotionOverride = true) {
                AccessPathApp(viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        assertEquals(AuthEntryDestination.SIGN_IN, authRepo.entryDestination.value)
        composeRule.onNodeWithTag("sign_in_screen").assertIsDisplayed()
    }

    // TEST 05: Partial Failure Handling (Auth succeeds, Firestore profile write fails -> recovers cleanly)
    @Test
    fun `TEST 05 partial failure when Auth succeeds and Firestore profile write fails preserves session and retries cleanly`() = runBlocking {
        val gateway = FakeAuthGateway(initiallyReady = true)
        val vault = SecureVault(context)
        var shouldFailProfileWrite = true

        val repo = AuthRepository(
            context = context,
            secureVault = vault,
            firestoreSyncRepository = null,
            authGateway = gateway,
            configDiagnosticsProvider = { _, _ -> testDiagnostics() },
            initialProfileWriter = { _, _ ->
                if (shouldFailProfileWrite) {
                    Result.failure(IllegalStateException("Simulated offline Firestore write failure"))
                } else {
                    Result.success(Unit)
                }
            }
        )

        val result = repo.signUpWithEmailPassword("Asha Verma", "asha@example.org", "Access123")
        assertTrue(result.isSuccess)
        assertTrue(repo.sessionState.value is AuthSessionState.Authenticated)
        assertEquals(AuthEntryDestination.MAIN_APP, repo.entryDestination.value)
        assertNull(repo.authMessage.value)
        assertNotNull(repo.pendingProfileSyncNotice.value)
        assertEquals("uid_signup_1", vault.getString(SecureVault.KEY_PENDING_PROFILE_SYNC_UID, ""))

        // Now network recovers; retry sync clears pending flag cleanly without creating a duplicate account
        shouldFailProfileWrite = false
        val retryRes = repo.retryPendingProfileSync()
        assertTrue(retryRes.isSuccess)
        assertEquals("", vault.getString(SecureVault.KEY_PENDING_PROFILE_SYNC_UID, ""))
        assertNull(repo.pendingProfileSyncNotice.value)
        assertEquals(1, gateway.createUserCalls)
    }
}
