package com.thearkspa.owner

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import java.util.concurrent.Executor

private val ArkDeep = Color(0xFF073F2D)
private val ArkGreen = Color(0xFF0D5A41)
private val ArkGold = Color(0xFFC99A3A)
private val ArkLightGold = Color(0xFFE7C66B)
private val ArkCream = Color(0xFFFBF6E9)
private val ArkMuted = Color(0xFFB8C9BE)

private const val ArkWebsiteUrl = "https://the-ark-spa.github.io/the-ark-spa/index.html"\nprivate const val ArkLogoUrl =
    "https://raw.githubusercontent.com/The-Ark-Spa/the-ark-spa/main/assets/ark-logo-reference.png"
private const val ArkBuddhaHeroUrl =
    "https://raw.githubusercontent.com/The-Ark-Spa/the-ark-spa/main/assets/ark-buddha-hero-wide.jpg"

class MainActivity : FragmentActivity() {
    private lateinit var bindingStore: DeviceBindingStore
    private lateinit var biometricPrompt: BiometricPrompt
    private var isUnlocked by mutableStateOf(false)
    private var securityMessage by mutableStateOf("Authenticate to open your private owner app.")
    private var securityReady = false
    private var authenticationInProgress = false
    private var firstEnrollment = false
    private var supportedAuthenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        bindingStore = DeviceBindingStore(applicationContext)
        firstEnrollment = !bindingStore.isBound()

        val executor: Executor = ContextCompat.getMainExecutor(this)
        biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authenticationInProgress = false
                    try {
                        if (firstEnrollment) {
                            bindingStore.bindThisInstall()
                            firstEnrollment = false
                        } else if (!bindingStore.verifyThisInstall()) {
                            securityMessage =
                                "This device authorization could not be verified. Access remains locked. Reinstall the app to enroll this device again."
                            isUnlocked = false
                            return
                        }
                        isUnlocked = true
                        securityMessage = "This device is authorized for the owner app."
                    } catch (_: Exception) {
                        isUnlocked = false
                        securityMessage =
                            "Secure device enrollment failed. Check device security settings and try again."
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authenticationInProgress = false
                    isUnlocked = false
                    securityMessage = "Authentication not completed. $errString"
                }

                override fun onAuthenticationFailed() {
                    securityMessage = "Not recognized. Try again."
                }
            }
        )

        setContent {
            MaterialTheme {
                if (isUnlocked) {
                    ArkOwnerApp()
                } else {
                    OwnerLockScreen(
                        isFirstEnrollment = firstEnrollment,
                        message = securityMessage,
                        onAuthenticate = ::authenticateOwner,
                        onOpenSecuritySettings = {
                            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                        }
                    )
                }
            }
        }
        securityReady = true
    }

    override fun onStart() {
        super.onStart()
        if (securityReady && !isUnlocked) authenticateOwner()
    }

    override fun onStop() {
        if (isUnlocked) {
            isUnlocked = false
            securityMessage = "App locked because it moved to the background."
        }
        authenticationInProgress = false
        super.onStop()
    }

    private fun authenticateOwner() {
        if (!securityReady || authenticationInProgress || isUnlocked) return

        supportedAuthenticators =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            } else {
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            }

        val biometricManager = BiometricManager.from(this)
        when (biometricManager.canAuthenticate(supportedAuthenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                val promptBuilder = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("The Ark Spa — Owner Access")
                    .setSubtitle(
                        if (firstEnrollment) {
                            "Verify to register this device as the owner's device."
                        } else {
                            "Verify your identity to unlock the owner app."
                        }
                    )
                    .setAllowedAuthenticators(supportedAuthenticators)

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                    promptBuilder.setNegativeButtonText("Cancel")
                }

                authenticationInProgress = true
                biometricPrompt.authenticate(promptBuilder.build())
            }
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                securityMessage =
                    "No supported screen-lock or biometric credential is enrolled. Set up device security, then return here."
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                securityMessage =
                    "This device has no supported biometric hardware. Owner access stays locked."
            }
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                securityMessage =
                    "Device authentication is temporarily unavailable. Try again shortly."
            }
            else -> {
                securityMessage =
                    "A secure device credential is required before this app can be opened."
            }
        }
    }
}

private data class ModuleCard(val title: String, val subtitle: String, val icon: ImageVector)

@Composable
private fun OwnerLockScreen(
    isFirstEnrollment: Boolean,
    message: String,
    onAuthenticate: () -> Unit,
    onOpenSecuritySettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0C563D), ArkDeep, Color(0xFF03170F))
                )
            )
            .padding(26.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(25.dp),
                color = ArkCream,
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = ArkLogoUrl,
                        contentDescription = "The Ark Spa logo",
                        modifier = Modifier.padding(7.dp).fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                "THE ARK SPA & SALON",
                color = ArkLightGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (isFirstEnrollment) "Secure this device" else "Owner access locked",
                color = ArkCream,
                fontSize = 25.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            Icon(
                if (isFirstEnrollment) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                contentDescription = null,
                tint = ArkLightGold,
                modifier = Modifier.size(42.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                if (isFirstEnrollment) {
                    "Use your phone's biometric or secure screen credential to bind this app installation to this device."
                } else {
                    "Authenticate with your phone's secure screen credential to continue. The app locks again when sent to the background."
                },
                color = ArkMuted,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(18.dp))
            Surface(
                color = Color(0xFF092D20),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = ArkLightGold)
                    Text(message, color = ArkCream, fontSize = 11.sp, lineHeight = 17.sp)
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAuthenticate,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArkGold,
                    contentColor = Color(0xFF17251D)
                )
            ) {
                Text(
                    if (isFirstEnrollment) "Register This Device" else "Unlock Owner App",
                    fontWeight = FontWeight.Bold
                )
            }
            TextButton(onClick = onOpenSecuritySettings) {
                Text("Open phone security settings", color = ArkLightGold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "OWNER ONLY · DEVICE-BOUND ACCESS",
                color = ArkMuted,
                fontSize = 9.sp,
                letterSpacing = 1.2.sp
            )
        }
    }
}

@Composable
private fun ArkOwnerApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var homeCanGoBack by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val homeWebView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    if (scheme == "http" || scheme == "https") return false
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, request.url))
                    } catch (_: Exception) {
                        // Ignore links that this device cannot open.
                    }
                    return true
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    homeCanGoBack = view.canGoBack()
                }
            }
            loadUrl(ArkWebsiteUrl)
        }
    }
    BackHandler(enabled = selectedTab == 0 && homeCanGoBack) {
        if (homeWebView.canGoBack()) {
            homeWebView.goBack()
            homeCanGoBack = homeWebView.canGoBack()
        }
    }

    val tabs = listOf("Home", "Manage", "Bookings", "Settings")
    val icons = listOf(
        Icons.Rounded.Dashboard,
        Icons.Rounded.Language,
        Icons.Rounded.CalendarMonth,
        Icons.Rounded.Settings
    )
    MaterialTheme {
        Scaffold(
            containerColor = ArkDeep,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF05291E), contentColor = ArkCream) {
                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label, fontSize = 10.sp) }
                        )
                    }
                }
            }
        ) { insets ->
            Surface(
                modifier = Modifier.fillMaxSize().padding(insets),
                color = ArkDeep
            ) {
                when (selectedTab) {
                    0 -> AndroidView(
                        factory = { homeWebView },
                        modifier = Modifier.fillMaxSize(),
                        update = { view ->
                            if (view.url == null) view.loadUrl(ArkWebsiteUrl)
                        }
                    )
                    1 -> PlaceholderScreen(
                        "Website Management",
                        "Manage website content, services, rates, offers, hero artwork and gallery from this private owner app. Live publishing will be connected in the integration phase."
                    )
                    2 -> PlaceholderScreen(
                        "Appointments",
                        "Appointment management is being prepared. The current website booking state remains unchanged and OFF."
                    )
                    else -> PlaceholderScreen(
                        "Owner Settings",
                        "This app is bound to this Android installation and protected by your phone's secure screen credential. Access is locked whenever the app moves to the background."
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxSize().background(ArkDeep).padding(22.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            color = ArkLightGold,
            fontSize = 23.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        Text(description, color = ArkCream, fontSize = 13.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "FEATURE INTEGRATION PENDING",
            color = ArkGold,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}
