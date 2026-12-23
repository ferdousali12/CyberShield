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
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.net.URL
import org.json.JSONObject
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
        Thread.sleep(550)
        val dir = requireNotNull(instrumentation.targetContext.getExternalFilesDir("demo-captures"))
        check(device.takeScreenshot(File(dir, name + ".png")))
        Thread.sleep(950)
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

    private fun fill(index: Int, value: String) {
        val fields = device.findObjects(By.clazz("android.widget.EditText"))
        check(fields.size > index) { "Editor $index is missing" }
        fields[index].text = value
    }

    private fun signIn(email: String, password: String) {
        waitText("Sign in")
        fill(0, email)
        fill(1, password)
        val button = device.wait(Until.findObject(By.text("Login")), 12_000L) ?: error("Login button missing")
        button.click()
        waitText("Check now")
    }

    private inline fun section(name: String, capture: () -> Unit) {
        try { capture() }
        catch (e: Exception) { android.util.Log.w("CyberShieldCapture", "$name: ${e.message}") }
    }

    @Test
    fun captureWalkthrough() = runBlocking<Unit> {
        assumeTrue(InstrumentationRegistry.getArguments().getString("presentationCapture") == "true")
        val app = instrumentation.targetContext.applicationContext as Application
        FirebaseApp.getInstance().delete()
        FirebaseApp.initializeApp(app, FirebaseOptions.Builder()
            .setApplicationId("1:1234567890:android:0123456789abcdef")
            .setApiKey("fake-api-key").setProjectId("demo-cybershield").build())
        val auth = FirebaseAuth.getInstance().apply { useEmulator("10.0.2.2", 9099) }
        FirebaseFirestore.getInstance().useEmulator("10.0.2.2", 8080)
        val theme = withContext(Dispatchers.Main) {
            ThemeViewModel(app).apply { setOnboardingCompleted(true) }
        }


        val email = "teamc@example.com"
        val password = "Demo-capture-only-42"
        val demoUser = requireNotNull(auth.createUserWithEmailAndPassword(email, password).await().user)
        demoUser.updateProfile(userProfileChangeRequest { displayName = "Hamad" }).await()
        demoUser.sendEmailVerification().await()
        val code = withContext(Dispatchers.IO) {
            val raw = URL("http://10.0.2.2:9099/emulator/v1/projects/demo-cybershield/oobCodes").readText()
            JSONObject(raw).getJSONArray("oobCodes").getJSONObject(0).getString("oobCode")
        }
        auth.applyActionCode(code).await()
        val history = HistoryRepository()
        val now = System.currentTimeMillis()
        history.saveQuiz(4, 5, now, "presentation-quiz").getOrThrow()
        history.savePasswordStrength(PasswordStrength.STRONG).getOrThrow()
        auth.signOut()

        open(theme).use { scenario ->
            withTimeout(45_000) {
                theme.setOnboardingCompleted(true)
                theme.onboardingCompleted.first { it == true }
            }
            if (device.wait(Until.findObject(By.textContains("Sign in")), 4000L) == null) {
                scenario.onActivity { requireNotNull(controller.get()).navigate(Screen.Splash.route) }
            }
            waitText("Sign in")
            device.executeShellCommand("touch /sdcard/Download/cybershield-record-ready")
            Thread.sleep(2000)
            take("01-login")
            section("Register") {
                waitText("Register here").click()
                waitText("Create Account")
                take("02-register")
                scenario.onActivity { requireNotNull(controller.get()).popBackStack() }
            }
            signIn(email, password)
            take("03-home")

            section("Link") {
                go(scenario, Screen.Phishing.createRoute("http://example.com"), "Phishing & URL Scanner")
                waitText("Risk score:")
                take("04-link")
            }
            section("QR") {
                scenario.onActivity { requireNotNull(controller.get()).navigate(Screen.QrScanner.route) }
                device.wait(Until.findObject(By.text("Don’t allow")), 1700L)?.click()
                waitText("QR scanner")
                waitText("Enter QR content")
                fill(0, "https://example.com")
                waitText("Check content").click()
                device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4,
                    device.displayWidth / 2, device.displayHeight / 3, 22)
                waitText("QR link")
                take("05-qr")
            }
            section("Password") {
                go(scenario, Screen.Password.route, "Password tools")
                fill(0, "Abc12345")
                waitText("Strength rating")
                take("06-password")
                waitText("Generator").click()
                waitText("Words for your passphrase")
                fill(0, "coffee river")
                waitText("Generate").click()
                waitText("Generated passphrase")
                take("07-generator")
            }
            section("Learn") {
                go(scenario, Screen.Learn.route, "Take the quiz")
                take("08-learn")
                go(scenario, Screen.Quiz.route, "Question 1 of 5")
                take("09-quiz")
            }
            section("Breach") {
                go(scenario, Screen.EmailBreach.route, "Email breach demo")
                waitText("Try a match").click()
                waitText("Sample breach match")
                take("10-breach")
            }
            section("Profile and history") {
                requireNotNull(auth.currentUser).updateProfile(userProfileChangeRequest { displayName = "Faizan" }).await()
                go(scenario, Screen.Profile.route, "Account")
                waitText("Faizan")
                take("11-profile")
                go(scenario, Screen.History.route, "Activity & Scan History")
                waitText("Password strength")
                take("12-history")
                go(scenario, Screen.SecurityScore.route, "Personal Security Score")
                waitText("/ 100")
                take("13-checkup")
            }
            section("Sign out and sign back in") {
                go(scenario, Screen.Profile.route, "Account")
                repeat(3) {
                    device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4,
                        device.displayWidth / 2, device.displayHeight / 3, 18)
                }
                waitText("Sign out").click()
                waitText("Are you sure")
                device.findObjects(By.text("Sign out")).last().click()
                waitText("Sign in")
                take("14-sign-out")
                signIn(email, password)
                take("15-signed-back-in")
            }
        }
    }
}
