package com.example.cybershield

import android.app.Application
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.example.cybershield.core.theme.AppAppearance
import com.example.cybershield.core.theme.CyberShieldTheme
import com.example.cybershield.core.util.PasswordStrength
import com.example.cybershield.data.repository.HistoryRepository
import com.example.cybershield.navigation.CyberShieldNavGraph
import com.example.cybershield.navigation.Screen
import com.example.cybershield.ui.auth.ThemeViewModel
import com.example.cybershield.ui.auth.AuthViewModel
import com.example.cybershield.ui.auth.LoginScreen
import com.example.cybershield.ui.auth.RegisterScreen
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PresentationCaptureTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val controller = AtomicReference<NavHostController>()

    private fun waitText(label: String) = device.wait(Until.findObject(By.textContains(label)), 12_000L)
        ?: error("Screen element missing: " + label)

    private fun take(name: String) {
        device.waitForIdle(1500L)
        Thread.sleep(400)
        val dir = requireNotNull(instrumentation.targetContext.getExternalFilesDir("demo-captures"))
        check(device.takeScreenshot(File(dir, name + ".png")))
    }

    private fun open(theme: ThemeViewModel): ActivityScenario<MainActivity> {
        controller.set(null)
        return ActivityScenario.launch(MainActivity::class.java).also { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    val nav = rememberNavController()
                    SideEffect { controller.set(nav) }
                    CyberShieldTheme(AppAppearance.DARK) { CyberShieldNavGraph(theme, nav) }
                }
            }
        }
    }

    private fun go(scenario: ActivityScenario<MainActivity>, route: String, title: String) {
        scenario.onActivity { requireNotNull(controller.get()).navigate(route) }
        waitText(title)
    }

    private fun fill(value: String, fieldIndex: Int = 0) {
        device.wait(Until.hasObject(By.clazz("android.widget.EditText")), 9_000L)
        val field = device.findObjects(By.clazz("android.widget.EditText")).getOrNull(fieldIndex) ?: error("Editor missing")
        field.click()
        field.text = value
        device.pressBack()
    }

    @Test
    fun captureCurrentScreens() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("presentationCapture") == "true")
        val app = instrumentation.targetContext.applicationContext as Application
        FirebaseApp.getInstance().delete()
        FirebaseApp.initializeApp(app, FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:0123456789abcdef")
            .setApiKey("fake-api-key").setProjectId("demo-cybershield").build())
        val auth = FirebaseAuth.getInstance().apply { useEmulator("10.0.2.2", 9099) }
        FirebaseFirestore.getInstance().useEmulator("10.0.2.2", 8080)
        auth.signOut()
        val theme = withContext(Dispatchers.Main) {
            ThemeViewModel(app).apply { setOnboardingCompleted(true) }
        }
        withTimeout(15_000) { theme.onboardingCompleted.first { it == true } }

        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    CyberShieldTheme(AppAppearance.DARK) {
                        LoginScreen(onLoginSuccess = {}, onNavigateToRegister = {}, authViewModel = androidx.lifecycle.viewmodel.compose.viewModel<AuthViewModel>())
                    }
                }
            }
            waitText("Sign in")
            runCatching { fill("teamc@example.com") }
            take("01-login")
            scenario.onActivity { activity ->
                activity.setContent {
                    CyberShieldTheme(AppAppearance.DARK) {
                        RegisterScreen(onRegisterSuccess = {}, onNavigateToLogin = {}, authViewModel = androidx.lifecycle.viewmodel.compose.viewModel<AuthViewModel>())
                    }
                }
            }
            waitText("Create Account")
            runCatching { fill("Hamad") }
            take("02-register")
        }

        val demoUser = requireNotNull(auth.createUserWithEmailAndPassword(
            "teamc@example.com", "Demo-capture-only-42"
        ).await().user)
        demoUser.updateProfile(userProfileChangeRequest { displayName = "Hamad" }).await()

        val history = HistoryRepository()
        val now = System.currentTimeMillis()
        history.saveUrl("https://malware.testcategory.com", "Phishing", "cloudflare_dns", now).getOrThrow()
        history.saveQuiz(4, 5, now, "presentation-quiz").getOrThrow()
        history.savePasswordStrength(PasswordStrength.STRONG).getOrThrow()

        open(theme).use { scenario ->
            waitText("Check before")
            take("03-home")
            go(scenario, Screen.Phishing.createRoute("http://example.com"), "Phishing & URL Scanner")
            waitText("SCAN URL").click()
            waitText("Risk Score:")
            take("04-link-check")

            go(scenario, Screen.Password.route, "Password tools")
            fill("Abc12345")
            waitText("STRENGTH RATING")
            take("05-password-check")
            waitText("Generator").click()
            waitText("Words for your passphrase")
            fill("coffee river")
            waitText("Generate").click()
            waitText("Generated passphrase")
            take("06-generator")

            go(scenario, Screen.Learn.route, "Take the quiz")
            take("07-learn")
            go(scenario, Screen.Quiz.route, "Question 1 of 5")
            take("08-quiz")
            go(scenario, Screen.EmailBreach.route, "Email breach demo")
            waitText("Use sample email").click()
            waitText("Check sample data").click()
            waitText("Sample breach match")
            take("09-breach")

        }

        demoUser.updateProfile(userProfileChangeRequest { displayName = "Faizan" }).await()
        open(theme).use { scenario ->
            waitText("Check before")
            go(scenario, Screen.Profile.route, "My profile")
            waitText("Faizan")
            waitText("80%")
            take("10-profile")
            go(scenario, Screen.History.route, "Activity & Scan History")
            waitText("Password strength")
            take("11-history")
            waitText("Quiz Results").click()
            waitText("80% SCORE")
            take("12-quiz-history")
        }
    }
}
