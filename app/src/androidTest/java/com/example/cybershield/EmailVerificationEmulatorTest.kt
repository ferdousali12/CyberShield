package com.example.cybershield

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cybershield.data.repository.AuthRepository
import com.example.cybershield.ui.auth.AuthViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class EmailVerificationEmulatorTest {
    @Test
    fun accountMustVerifyBeforeEnteringHome() = runBlocking<Unit> {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("emailVerification") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val project = "demo-cybershield"
        FirebaseApp.getInstance().delete()
        FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder().setApplicationId("1:1234567890:android:0123456789abcdef")
                .setApiKey("fake-api-key").setProjectId(project).build()
        )
        val auth = FirebaseAuth.getInstance().apply { useEmulator("10.0.2.2", 9099) }
        val repo = AuthRepository()
        val email = "verify-${UUID.randomUUID()}@example.com"
        val password = "emulator-only-password"
        val registered = AtomicInteger()
        val home = AtomicInteger()
        val viewModel = withContext(Dispatchers.Main) { AuthViewModel(repo) }
        try {
            withTimeout(35_000) {
                withContext(Dispatchers.Main) {
                    viewModel.register("Inbox test", email, password, password) { registered.incrementAndGet() }
                }
                val registration = viewModel.uiState.first { !it.isLoading &&
                    (it.verificationMessage != null || it.errorMessage != null || it.emailError != null) }
                assertNull("Registration failed: ${registration.errorMessage ?: registration.emailError}", registration.errorMessage ?: registration.emailError)
                withContext(Dispatchers.Main) { assertEquals(1, registered.get()) }
                assertFalse(viewModel.uiState.value.isAuthenticated)
                assertNull(auth.currentUser)

                withContext(Dispatchers.Main) { viewModel.login(email, password) { home.incrementAndGet() } }
                val rejected = viewModel.uiState.first { !it.isLoading &&
                    (it.errorMessage != null || it.emailError != null || it.isAuthenticated) }
                assertTrue("Expected verification gate. Received: ${rejected.errorMessage ?: rejected.emailError}", rejected.offerResend)
                assertEquals(0, home.get())
                assertNull(auth.currentUser)

                withContext(Dispatchers.Main) { viewModel.resendVerification(email, password) }
                val resent = viewModel.uiState.first { !it.isLoading &&
                    (it.verificationMessage != null || it.errorMessage != null || it.emailError != null) }
                assertTrue("Resend failed: ${resent.errorMessage ?: resent.emailError}",
                    resent.verificationMessage?.startsWith("Verification email sent") == true)
                assertNull(auth.currentUser)

                auth.applyActionCode(verificationCode(project, email)).await()
                withContext(Dispatchers.Main) { viewModel.login(email, password) { home.incrementAndGet() } }
                val login = viewModel.uiState.first { !it.isLoading &&
                    (it.isAuthenticated || it.errorMessage != null || it.emailError != null) }
                assertTrue("Verified sign-in failed: ${login.errorMessage ?: login.emailError}", login.isAuthenticated)
                withContext(Dispatchers.Main) { assertEquals(1, home.get()) }
                assertTrue(auth.currentUser?.isEmailVerified == true)
            }
        } finally {
            auth.signOut()
        }
    }

    private suspend fun verificationCode(project: String, email: String): String = withContext(Dispatchers.IO) {
        val endpoint = URL("http://10.0.2.2:9099/emulator/v1/projects/$project/oobCodes")
        val connection = endpoint.openConnection() as HttpURLConnection
        connection.connectTimeout = 5_000
        connection.readTimeout = 5_000
        try {
            val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            val codes = json.getJSONArray("oobCodes")
            (codes.length() - 1 downTo 0).map { codes.getJSONObject(it) }
                .first { it.optString("email") == email }.getString("oobCode")
        } finally {
            connection.disconnect()
        }
    }
}
