package com.thearkspa.owner

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.webkit.*
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import java.util.concurrent.Executor
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val ArkDeep = Color(0xFF073F2D)
private val ArkGreen = Color(0xFF0D5A41)
private val ArkGold = Color(0xFFC99A3A)
private val ArkLightGold = Color(0xFFE7C66B)
private val ArkCream = Color(0xFFFBF6E9)
private val ArkInk = Color(0xFF30271F)
private val ArkMuted = Color(0xFF786C5D)
private const val ArkWebsiteUrl = "https://the-ark-spa.github.io/the-ark-spa/index.html"
private const val ArkLogoUrl = "https://raw.githubusercontent.com/The-Ark-Spa/the-ark-spa/main/assets/ark-logo-reference.png"
private const val ArkBuddhaHeroUrl = "https://raw.githubusercontent.com/The-Ark-Spa/the-ark-spa/main/assets/ark-buddha-hero-wide.jpg"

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
        biometricPrompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                authenticationInProgress = false
                try {
                    if (firstEnrollment) {
                        bindingStore.bindThisInstall()
                        firstEnrollment = false
                    } else if (!bindingStore.verifyThisInstall()) {
                        securityMessage = "This device authorization could not be verified. Access remains locked."
                        isUnlocked = false
                        return
                    }
                    isUnlocked = true
                    securityMessage = "This device is authorized for the owner app."
                } catch (_: Exception) {
                    isUnlocked = false
                    securityMessage = "Secure device enrollment failed. Check device security settings and try again."
                }
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                authenticationInProgress = false
                isUnlocked = false
                securityMessage = "Authentication not completed. " + errString
            }
            override fun onAuthenticationFailed() { securityMessage = "Not recognized. Try again." }
        })
        setContent {
            MaterialTheme {
                if (isUnlocked) ArkOwnerApp(onLock = { isUnlocked = false; securityMessage = "Owner app locked by request." })
                else OwnerLockScreen(firstEnrollment, securityMessage, ::authenticateOwner) {
                    startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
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
        supportedAuthenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else BiometricManager.Authenticators.BIOMETRIC_STRONG
        when (BiometricManager.from(this).canAuthenticate(supportedAuthenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                val builder = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("The Ark Spa — Owner Access")
                    .setSubtitle(if (firstEnrollment) "Verify to register this device as the owner's device." else "Verify your identity to unlock the owner app.")
                    .setAllowedAuthenticators(supportedAuthenticators)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) builder.setNegativeButtonText("Cancel")
                authenticationInProgress = true
                biometricPrompt.authenticate(builder.build())
            }
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> securityMessage = "No supported screen-lock or biometric credential is enrolled."
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> securityMessage = "This device has no supported biometric hardware. Owner access stays locked."
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> securityMessage = "Device authentication is temporarily unavailable. Try again shortly."
            else -> securityMessage = "A secure device credential is required before this app can be opened."
        }
    }
}

private class LocalAdminRepository(context: Context) {
    private val prefs = context.getSharedPreferences("ark_admin_records_v1", Context.MODE_PRIVATE)
    fun all(section: String): List<JSONObject> {
        val raw = prefs.getString(section, "[]") ?: "[]"
        return try { val a = JSONArray(raw); (0 until a.length()).mapNotNull { a.optJSONObject(it) } } catch (_: Exception) { emptyList() }
    }
    fun save(section: String, id: String?, values: Map<String, String>): String {
        val records = all(section).toMutableList()
        val key = id ?: UUID.randomUUID().toString()
        val obj = JSONObject().put("id", key).put("updatedAt", System.currentTimeMillis())
        values.forEach { (k, v) -> obj.put(k, v) }
        val index = records.indexOfFirst { it.optString("id") == key }
        if (index >= 0) records[index] = obj else records.add(0, obj)
        val array = JSONArray(); records.forEach { array.put(it) }
        prefs.edit().putString(section, array.toString()).apply()
        return key
    }
    fun delete(section: String, id: String) {
        val array = JSONArray(); all(section).filterNot { it.optString("id") == id }.forEach { array.put(it) }
        prefs.edit().putString(section, array.toString()).apply()
    }
    fun exportAll(): String { val root = JSONObject(); prefs.all.forEach { (key, value) -> if (value is String) try { root.put(key, JSONArray(value)) } catch (_: Exception) { } }; return root.toString(2) }
    fun importAll(raw: String) {
        val root = JSONObject(raw)
        val entries = mutableListOf<Pair<String, String>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val array = root.optJSONArray(key) ?: throw IllegalArgumentException("Invalid backup section: $key")
            val ids = mutableSetOf<String>()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: throw IllegalArgumentException("Invalid record in $key")
                val id = item.optString("id")
                if (id.isBlank() || !ids.add(id)) throw IllegalArgumentException("Missing or duplicate record ID in $key")
            }
            entries.add(key to array.toString())
        }
        val editor = prefs.edit()
        prefs.all.forEach { (key, value) -> if (value is String) editor.remove(key) }
        entries.forEach { (key, value) -> editor.putString(key, value) }
        if (!editor.commit()) throw IllegalStateException("Backup restore could not be committed")
    }
}

private data class AdminSection(val id: String, val title: String, val subtitle: String, val icon: ImageVector)
private val adminSections = listOf(
    AdminSection("therapies", "Therapies & Services", "Treatments, services and details", Icons.Rounded.Spa),
    AdminSection("rates", "Rates & Pricing", "Prices, packages and duration", Icons.Rounded.AttachMoney),
    AdminSection("offers", "Offers & Discounts", "Promotions and validity", Icons.Rounded.LocalOffer),
    AdminSection("gallery", "Gallery & Media", "Website photos and media", Icons.Rounded.PhotoLibrary),
    AdminSection("content", "Website Content", "Headings, text and sections", Icons.Rounded.Article),
    AdminSection("forms", "Forms Management", "Website form labels and messages", Icons.Rounded.Description),
    AdminSection("hours", "Business Hours", "Opening, closing and special hours", Icons.Rounded.Schedule),
    AdminSection("contact", "Contact & Social", "Phone, WhatsApp, map and links", Icons.Rounded.ContactPhone),
    AdminSection("branding", "Branding & Images", "Logo, Buddha hero and banners", Icons.Rounded.Palette),
    AdminSection("footer", "Footer & Sections", "Footer text, links and visibility", Icons.Rounded.ViewQuilt)
)

@Composable
private fun OwnerLockScreen(first: Boolean, message: String, authenticate: () -> Unit, settings: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(ArkGreen, ArkDeep, Color(0xFF03170F)))).padding(26.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AsyncImage(ArkLogoUrl, "The Ark Spa logo", Modifier.size(76.dp), contentScale = ContentScale.Fit)
            Spacer(Modifier.height(20.dp))
            Text("THE ARK SPA & SALON", color = ArkLightGold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text(if (first) "Secure this device" else "Owner access locked", color = ArkCream, fontSize = 25.sp, fontFamily = FontFamily.Serif)
            Icon(Icons.Rounded.Fingerprint, null, tint = ArkLightGold, modifier = Modifier.size(42.dp))
            Text(message, color = ArkCream, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            Button(onClick = authenticate, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArkGold, contentColor = ArkInk)) {
                Text(if (first) "Register This Device" else "Unlock Owner App")
            }
            TextButton(onClick = settings) { Text("Open phone security settings", color = ArkLightGold) }
            Text("OWNER ONLY · DEVICE-BOUND ACCESS", color = ArkCream, fontSize = 9.sp)
        }
    }
}

@Composable
private fun ArkOwnerApp(onLock: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val stack = remember { mutableStateListOf("dashboard") }
    val page = stack.last()
    var canWebBack by remember { mutableStateOf(false) }
    var webLoading by remember { mutableStateOf(true) }
    var webError by remember { mutableStateOf<String?>(null) }
    var dataRevision by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val web = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.setSupportZoom(false)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    val host = request.url.host?.lowercase()
                    if ((scheme == "http" || scheme == "https") && host == "the-ark-spa.github.io") return false
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, request.url)) } catch (_: Exception) { }
                    return true
                }
                override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                    webLoading = true
                    webError = null
                }
                override fun onPageFinished(view: WebView, url: String?) {
                    webLoading = false
                    canWebBack = view.canGoBack()
                }
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) {
                        webLoading = false
                        webError = error.description.toString()
                    }
                }
            }
            loadUrl(ArkWebsiteUrl)
        }
    }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    BackHandler(enabled = (tab == 1 && stack.size > 1) || (tab == 0 && canWebBack)) {
        if (stack.size > 1) back()
        else if (web.canGoBack()) { web.goBack(); canWebBack = web.canGoBack() }
    }
    val labels = listOf("Home", "Manage", "Bookings", "Settings")
    val icons = listOf(Icons.Rounded.Home, Icons.Rounded.Tune, Icons.Rounded.CalendarMonth, Icons.Rounded.Settings)
    Scaffold(containerColor = ArkDeep, bottomBar = {
        NavigationBar(containerColor = Color(0xFF05291E), contentColor = ArkCream) {
            labels.forEachIndexed { i, label ->
                NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(icons[i], label) }, label = { Text(label, fontSize = 10.sp) })
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).background(ArkCream)) {
            when (tab) {
                0 -> Box(Modifier.fillMaxSize()) {
                    AndroidView(factory = { web }, modifier = Modifier.fillMaxSize(), update = { if (it.url == null) it.loadUrl(ArkWebsiteUrl) })
                    if (webLoading) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter), color = ArkGold)
                    if (webError != null) {
                        Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.CloudOff, null, tint = ArkGold, modifier = Modifier.size(36.dp))
                            Text("Website could not be loaded", color = ArkInk, fontWeight = FontWeight.Bold)
                            Text(webError.orEmpty(), color = ArkMuted, fontSize = 11.sp)
                            Button(onClick = { webError = null; webLoading = true; web.reload() }, colors = ButtonDefaults.buttonColors(containerColor = ArkGreen)) { Text("Retry") }
                        }
                    }
                }
                1 -> AdminRouter(page, ::back, { stack.add(it) }, { dataRevision++ }, dataRevision)
                2 -> BookingManager(context)
                else -> SettingsManager(context, onLock)
            }
        }
    }
}

@Composable
private fun BrandHeader(title: String, subtitle: String, back: (() -> Unit)? = null) {
    Box(Modifier.fillMaxWidth().height(116.dp).background(Brush.horizontalGradient(listOf(Color(0xFF120F0C), ArkDeep, Color(0xFF302012))))) {
        AsyncImage(ArkBuddhaHeroUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.22f)
        Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (back != null) IconButton(onClick = back) { Icon(Icons.Rounded.ArrowBack, "Back", tint = ArkCream) }
                Spacer(Modifier.weight(1f))
                AsyncImage(ArkLogoUrl, "The Ark Spa logo", Modifier.size(38.dp), contentScale = ContentScale.Fit)
                Spacer(Modifier.weight(1f))
                if (back != null) Spacer(Modifier.width(48.dp))
            }
            Text("THE ARK SPA", color = ArkLightGold, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text(title, color = ArkCream, fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(0xFFEADCC3), fontSize = 10.sp)
        }
    }
}

@Composable
private fun AdminRouter(page: String, back: () -> Unit, open: (String) -> Unit, onSaved: () -> Unit, dataRevision: Int) {
    when {
        page == "dashboard" -> MainControlCenter(open)
        page == "overview" -> OverviewPage(back)
        page.startsWith("section:") -> {
            val section = adminSections.firstOrNull { it.id == page.removePrefix("section:") }
            if (section != null) SectionPage(section, back, { open(it) }, dataRevision)
        }
        page.startsWith("form:") -> { val parts = page.split(":"); EditPage(parts.getOrElse(1) { "" }, parts.getOrNull(2)?.takeIf { it != "new" }, back, parts.getOrNull(3), onSaved) }
        else -> MainControlCenter(open)
    }
}

@Composable
private fun MainControlCenter(open: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(ArkCream).verticalScroll(rememberScrollState())) {
        BrandHeader("Admin Main Control Center", "Complete Website & Business Management")
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            PremiumCard(Modifier.fillMaxWidth(), { open("overview") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Dashboard, null, tint = ArkGreen, modifier = Modifier.size(35.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Overview", color = ArkInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Connectivity, management summary and activity", color = ArkMuted, fontSize = 10.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = ArkGreen)
                }
            }
            Text("MANAGEMENT SECTIONS", color = ArkDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            adminSections.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { item ->
                        PremiumCard(Modifier.weight(1f), { open("section:" + item.id) }) {
                            Icon(item.icon, null, tint = ArkGold, modifier = Modifier.size(27.dp))
                            Spacer(Modifier.height(7.dp))
                            Text(item.title, color = ArkInk, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)
                            Text(item.subtitle, color = ArkMuted, fontSize = 10.sp, lineHeight = 14.sp)
                            Text("OPEN  ›", color = ArkGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewPage(back: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { LocalAdminRepository(context) }
    val therapies = remember { repository.all("therapies") }
    val services = therapies.count { it.optString("Type", it.optString("Category")).contains("service", true) }
    val offers = remember { repository.all("offers") }
    val gallery = remember { repository.all("gallery") }
    val recent = remember {
        (adminSections.flatMap { section -> repository.all(section.id).map { section.title to it } })
            .sortedByDescending { it.second.optLong("updatedAt") }
            .take(3)
    }
    val pendingCount = remember { adminSections.sumOf { repository.all(it.id).size } }
    Column(Modifier.fillMaxSize().background(ArkCream).verticalScroll(rememberScrollState())) {
        BrandHeader("Overview", "Business status at a glance", back)
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            PremiumCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = ArkGold)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Connectivity & System Health", color = ArkInk, fontWeight = FontWeight.Bold)
                        Text("Live checks activate with GitHub integration", color = ArkMuted, fontSize = 10.sp)
                    }
                }
                listOf(
                    "Main Website" to "Not verified from app",
                    "Web Admin Panel" to "Not connected",
                    "GitHub" to "Not connected",
                    "Owner Android App" to "Running locally"
                ).forEach { (system, status) ->
                    Divider(color = Color(0xFFEDE2D1))
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                        Text(system, color = ArkInk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(status, color = if (system == "Owner Android App") ArkGreen else ArkMuted, fontSize = 10.sp)
                    }
                    Text(
                        when (system) {
                            "Main Website" -> "Last checked: Not available · Remote monitoring is deferred."
                            "Web Admin Panel" -> "Last successful sync: Never · No app connection is configured."
                            "GitHub" -> "Last successful sync: Never · No token or repository connection is configured."
                            else -> "Last checked: Local app process · No local error reported."
                        },
                        color = ArkMuted,
                        fontSize = 9.sp
                    )
                }
                Text("These are honest local connection states, not live remote health checks. No external connection is attempted.", color = ArkMuted, fontSize = 9.sp)
            }
            Text("MANAGEMENT SUMMARY", color = ArkDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("Therapies", therapies.size - services, Icons.Rounded.Spa, Modifier.weight(1f))
                SummaryTile("Services", services, Icons.Rounded.Handshake, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile("Offers", offers.size, Icons.Rounded.LocalOffer, Modifier.weight(1f))
                SummaryTile("Gallery", gallery.size, Icons.Rounded.PhotoLibrary, Modifier.weight(1f))
            }
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("Recent Changes", color = ArkInk, fontWeight = FontWeight.Bold)
                if (recent.isEmpty()) Text("No local changes recorded yet.", color = ArkMuted, fontSize = 11.sp)
                recent.forEach { (section, record) ->
                    Text("• $section — " + record.keys().asSequence().firstOrNull { it !in listOf("id", "updatedAt") }?.let { record.optString(it) }.orEmpty(), color = ArkMuted, fontSize = 10.sp)
                }
            }
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("Pending Changes", color = ArkInk, fontWeight = FontWeight.Bold)
                Text("$pendingCount local record(s) are stored on this device and are not yet published to GitHub.", color = ArkMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun SectionPage(item: AdminSection, back: () -> Unit, open: (String) -> Unit, dataRevision: Int) {
    val context = LocalContext.current
    val repository = remember { LocalAdminRepository(context) }
    var refresh by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<JSONObject?>(null) }
    val records = remember(item.id, refresh, dataRevision) { repository.all(item.id) }
    var search by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    val choices = when (item.id) {
        "therapies" -> listOf("Therapies", "Services")
        "content" -> listOf("Home", "About Us", "Therapies", "Services", "Offers", "Contact")
        "forms" -> listOf("Contact Form", "Booking Form")
        else -> emptyList()
    }
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this record?") },
            text = { Text("This removes the saved record from this device. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete?.let { repository.delete(item.id, it.optString("id")) }
                    pendingDelete = null
                    refresh++
                }) { Text("Delete", color = Color(0xFF9B3E32)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
    Column(Modifier.fillMaxSize().background(ArkCream)) {
        BrandHeader(item.title, item.subtitle, back)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            if (choices.isNotEmpty()) ScrollableTabRow(selectedTabIndex = tab, containerColor = Color(0xFFFFF9EF), contentColor = ArkGreen) {
                choices.forEachIndexed { i, label -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, fontSize = 11.sp) }) }
            }
            OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search...") }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, shape = RoundedCornerShape(13.dp))
            val visibleRecords = records.filter { obj ->
                val type = obj.optString("Type", obj.optString("Category"))
                when (item.id) { "therapies" -> if (tab == 1) type.equals("Service", true) else !type.equals("Service", true); "content" -> obj.optString("Page / Section").equals(choices.getOrNull(tab), true); "forms" -> obj.optString("Form Type").equals(choices.getOrNull(tab), true); else -> true }
            }
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("Manage " + (choices.getOrNull(tab) ?: item.title), color = ArkInk, fontWeight = FontWeight.Bold)
                Text(description(item.id), color = ArkMuted, fontSize = 11.sp, lineHeight = 16.sp)
                Text("${visibleRecords.size} ${choices.getOrNull(tab)?.lowercase() ?: "saved"} record(s) on this device", color = ArkGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Button(onClick = { open("form:" + item.id + ":new" + if (item.id in listOf("therapies", "content", "forms")) ":" + when (item.id) { "therapies" -> if (tab == 1) "Service" else "Therapy"; "content" -> choices[tab]; else -> choices[tab] } else "") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArkGreen), shape = RoundedCornerShape(13.dp)) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Add New")
            }
            if (visibleRecords.isEmpty()) {
                PremiumCard(Modifier.fillMaxWidth()) {
                    Text("No records yet", color = ArkInk, fontWeight = FontWeight.Bold)
                    Text("Tap Add New to create the first entry. Saved entries remain available on this device.", color = ArkMuted, fontSize = 11.sp)
                }
            }
            visibleRecords.filter { obj -> search.isBlank() || obj.toString().contains(search, true) }.forEach { record ->
                val display = if (item.id == "therapies") "Name" else record.keys().asSequence().firstOrNull { it !in listOf("id", "updatedAt") && record.optString(it).isNotBlank() }
                val imageValue = record.keys().asSequence().firstOrNull { it.contains("image", true) || it.contains("url", true) }?.let { record.optString(it) }
                PremiumCard(Modifier.fillMaxWidth()) {
                    if (!imageValue.isNullOrBlank()) AsyncImage(model = imageValue, contentDescription = "Record image", modifier = Modifier.fillMaxWidth().height(112.dp), contentScale = ContentScale.Crop)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(display?.let { record.optString(it) } ?: "Untitled record", color = ArkInk, fontWeight = FontWeight.Bold)
                            Text("Updated locally · " + record.optString("updatedAt"), color = ArkMuted, fontSize = 9.sp)
                        }
                        IconButton(onClick = { open("form:" + item.id + ":" + record.optString("id")) }) { Icon(Icons.Rounded.Edit, "Edit", tint = ArkGreen) }
                        IconButton(onClick = { pendingDelete = record }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFF9B3E32)) }
                    }
                    if (item.id == "rates") {
                        val isManual = record.optString("Rate Mode", "Default").equals("Manual", true)
                        val permanent = record.optString("Permanent Default Rate (₹)")
                        val manual = record.optString("Manual Rate (₹)")
                        Text("Permanent default: " + permanent.ifBlank { "Not set" }, color = ArkMuted, fontSize = 11.sp)
                        Text("Website rate: " + effectiveRate(permanent, manual, record.optString("Rate Mode", "Default")).ifBlank { "Not set" }, color = ArkGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isManual) "Manual Rate" else "Default Rate", color = ArkInk, modifier = Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Switch(checked = isManual, onCheckedChange = { enabled ->
                                val fields = record.keys().asSequence().filter { it !in listOf("id", "updatedAt") }.associateWith { record.optString(it) }.toMutableMap()
                                updateRateMode(fields, enabled)
                                repository.save("rates", record.optString("id"), fields)
                                refresh++
                            })
                        }
                        if (isManual) TextButton(onClick = {
                            val fields = record.keys().asSequence().filter { it !in listOf("id", "updatedAt") && it != "Manual Rate (₹)" }.associateWith { record.optString(it) }.toMutableMap()
                            fields["Rate Mode"] = "Default"
                            repository.save("rates", record.optString("id"), fields)
                            refresh++
                        }) { Text("Remove manual rate · Restore default", color = ArkGreen) }
                    }
                    }
                }
            }
        }
    }

@Composable
private fun EditPage(id: String, recordId: String?, back: () -> Unit, initialType: String? = null, onSaved: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { LocalAdminRepository(context) }
    val section = adminSections.firstOrNull { it.id == id }
    val title = section?.title ?: "Edit Details"
    val fields = when (id) {
        "therapies" -> listOf("Type", "Name", "Description", "Benefits", "Duration", "Price (₹)", "Image URL", "Visible on Website", "Display Order")
        "rates" -> listOf("Item / Package Name", "Permanent Default Rate (₹)", "Manual Rate (₹)", "Duration", "Description")
        "offers" -> listOf("Offer Title", "Description", "Discount Type", "Discount Value", "Valid From", "Valid Until", "Image URL")
        "gallery" -> listOf("Image Title", "Description", "Category", "Image URL", "Display Order")
        "content" -> listOf("Page / Section", "Section Heading", "Subheading", "Main Text", "Button Text", "Button Link")
        "forms" -> listOf("Form Type", "Form Title", "Field Labels", "Instructions", "Submit Button Text", "Success Message", "Error Message")
        "hours" -> listOf("Day", "Opening Time", "Closing Time", "Special Hours")
        "contact" -> listOf("Phone", "WhatsApp", "Address", "Google Maps Link", "Email", "Social Links")
        "branding" -> listOf("Logo Image", "Buddha Hero Image", "Banner Image")
        else -> listOf("Footer Text", "Copyright Text", "Links", "Section Visibility", "Display Order")
    }
    val existing = remember(id, recordId) { recordId?.let { key -> repository.all(id).firstOrNull { it.optString("id") == key } } }
    val values = remember(id, recordId) { mutableStateMapOf<String, String>().apply {
        existing?.keys()?.forEach { key -> if (key !in listOf("id", "updatedAt")) put(key, existing.optString(key)) }
        if (id == "therapies" && existing == null) put("Type", initialType ?: "Therapy")
        if (id == "content" && existing == null) put("Page / Section", initialType ?: "Home")
        if (id == "forms" && existing == null) put("Form Type", initialType ?: "Contact Form")
        if (id == "rates" && existing == null) put("Rate Mode", "Default")
    } }
    var message by remember { mutableStateOf("") }
    var showPreview by remember { mutableStateOf(false) }
    var imageField by remember { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            imageField?.let { values[it] = uri.toString() }
        }
        imageField = null
    }
    if (showPreview) AlertDialog(onDismissRequest = { showPreview = false }, title = { Text("Local Preview · " + title) }, text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { fields.forEach { field -> val value = values[field].orEmpty(); if (value.isNotBlank()) { Text(field, color = ArkMuted, fontSize = 10.sp); Text(value, color = ArkInk, fontSize = 13.sp) } } } }, confirmButton = { TextButton(onClick = { showPreview = false }) { Text("Close") } })
    Column(Modifier.fillMaxSize().background(ArkCream)) {
        BrandHeader("Edit " + title, "Update information", back)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            fields.forEach { field ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(field, color = ArkInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (field.contains("image", true) || field.contains("url", true)) TextButton(onClick = { imageField = field; imagePicker.launch(arrayOf("image/*")) }) { Icon(Icons.Rounded.PhotoLibrary, null); Text("Choose image") }
                    }
                    OutlinedTextField(value = values[field] ?: "", onValueChange = { values[field] = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text(if (id == "therapies" && field == "Type") "Therapy or Service" else "Enter " + field.lowercase()) }, minLines = if (field.contains("Description") || field.contains("Text") || field.contains("Message") || field.contains("Labels")) 2 else 1, shape = RoundedCornerShape(12.dp))
                    if ((field.contains("image", true) || field.contains("url", true)) && !values[field].isNullOrBlank()) AsyncImage(model = values[field], contentDescription = field + " preview", modifier = Modifier.fillMaxWidth().height(130.dp), contentScale = ContentScale.Crop)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showPreview = true }, modifier = Modifier.weight(1f)) { Icon(Icons.Rounded.Visibility, null); Text("Preview") }
                Button(onClick = {
                    val requiredMissing = when (id) {
                        "therapies" -> values["Name"].isNullOrBlank()
                        "rates" -> values["Item / Package Name"].isNullOrBlank() || values["Permanent Default Rate (₹)"].orEmpty().replace(",", "").toDoubleOrNull() == null || (values["Rate Mode"].equals("Manual", true) && values["Manual Rate (₹)"].orEmpty().replace(",", "").toDoubleOrNull() == null)
                        "offers" -> values["Offer Title"].isNullOrBlank() || values["Discount Value"].orEmpty().replace("%", "").replace(",", "").toDoubleOrNull() == null
                        "gallery" -> values["Image Title"].isNullOrBlank() || values["Image URL"].isNullOrBlank()
                        "content" -> values["Page / Section"].isNullOrBlank() || values["Section Heading"].isNullOrBlank()
                        "forms" -> values["Form Title"].isNullOrBlank()
                        "hours" -> values["Day"].isNullOrBlank() || (values["Special Hours"].isNullOrBlank() && (values["Opening Time"].isNullOrBlank() || values["Closing Time"].isNullOrBlank()))
                        "contact" -> values["Phone"].isNullOrBlank() && values["WhatsApp"].isNullOrBlank()
                        "branding" -> values.values.none { it.isNotBlank() }
                        else -> false
                    }
                    val invalidValues = when (id) {
                        "therapies" -> !isValidOptionalPositiveAmount(values["Price (₹)"].orEmpty())
                        "rates" -> !isPositiveAmount(values["Permanent Default Rate (₹)"].orEmpty()) ||
                            (values["Rate Mode"].equals("Manual", true) && !isPositiveAmount(values["Manual Rate (₹)"].orEmpty()))
                        "offers" -> !isValidDiscountValue(values["Discount Value"].orEmpty(), values["Discount Type"].orEmpty()) ||
                            !isValidOfferDateRange(values["Valid From"].orEmpty(), values["Valid Until"].orEmpty())
                        "hours" -> values["Special Hours"].isNullOrBlank() &&
                            !isValidTimeRange(values["Opening Time"].orEmpty(), values["Closing Time"].orEmpty())
                        "contact" -> (!values["Phone"].isNullOrBlank() && !isValidIndianMobile(values["Phone"].orEmpty())) ||
                            (!values["WhatsApp"].isNullOrBlank() && !isValidIndianMobile(values["WhatsApp"].orEmpty()))
                        else -> false
                    }
                    if (requiredMissing) message = when (id) {
                        "therapies" -> "Please enter a therapy or service name."
                        "rates" -> "Enter an item name and valid numeric default rate. Manual mode also needs a valid manual rate."
                        "offers" -> "Enter an offer title and a valid numeric discount value."
                        "gallery" -> "Enter an image title and choose or enter an image."
                        "content" -> "Choose a page/section and enter its heading."
                        "forms" -> "Enter a form title."
                        "hours" -> "Enter a day and opening/closing times, or special hours."
                        "contact" -> "Enter at least a phone number or WhatsApp number."
                        "branding" -> "Choose at least one branding image."
                        else -> "Please complete the required fields."
                    }
                    else if (invalidValues) message = when (id) {
                        "therapies" -> "Price must be a positive number when provided."
                        "rates" -> "Default and Manual rates must be positive numbers."
                        "offers" -> "Enter a valid discount (percentage cannot exceed 100) and valid YYYY-MM-DD dates."
                        "hours" -> "Enter valid opening and closing times; closing must be later than opening."
                        "contact" -> "Enter a valid 10-digit mobile number (or 91 + 10 digits)."
                        else -> "Please correct the entered values."
                    }
                    else {
                        if (id == "therapies") values["Type"] = if (values["Type"].equals("Service", true)) "Service" else "Therapy"
                        if (id == "rates") values["Rate Mode"] = if (values["Rate Mode"].equals("Manual", true)) "Manual" else "Default"
                        repository.save(id, recordId, values.toMap())
                        onSaved()
                        back()
                    }
                }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = ArkGreen)) { Icon(Icons.Rounded.Save, null); Text("Save") }
            }
            if (message.isNotBlank()) Text(message, color = ArkGreen, fontSize = 11.sp)
        }
    }
}

@Composable
private fun BookingManager(context: Context) {
    val repo = remember { LocalAdminRepository(context) }
    var refresh by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var service by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    var bookingSearch by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    val records = remember(refresh) { repo.all("appointments") }
    val visibleBookings = records.filter { item ->
        val matchesSearch = bookingSearch.isBlank() || item.toString().contains(bookingSearch, true)
        val matchesStatus = statusFilter == "All" || item.optString("Status", "Pending").equals(statusFilter, true)
        matchesSearch && matchesStatus
    }
    if (pendingDeleteId != null) AlertDialog(
        onDismissRequest = { pendingDeleteId = null },
        title = { Text("Delete appointment?") },
        text = { Text("This appointment will be removed from this device.") },
        confirmButton = { TextButton(onClick = { pendingDeleteId?.let { repo.delete("appointments", it) }; pendingDeleteId = null; refresh++ }) { Text("Delete", color = Color(0xFF9B3E32)) } },
        dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text("Cancel") } }
    )
    Column(Modifier.fillMaxSize().background(ArkCream).verticalScroll(rememberScrollState())) {
        BrandHeader("Bookings & Appointments", "Owner appointment register")
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("Booking destinations", color = ArkInk, fontWeight = FontWeight.Bold)
                Text("Choose the owner-managed booking channels. These switches are saved locally; live website delivery is not connected.", color = ArkMuted, fontSize = 10.sp)
                listOf("WhatsApp Booking", "Website Appointment").forEach { label ->
                    val saved = repo.all("booking_preferences").firstOrNull { it.optString("Destination") == label }
                    var enabled by remember(label) { mutableStateOf(saved?.optString("Enabled")?.toBooleanStrictOrNull() ?: (label == "WhatsApp Booking")) }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = ArkInk, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        Switch(checked = enabled, onCheckedChange = { value -> enabled = value; val current = repo.all("booking_preferences").firstOrNull { it.optString("Destination") == label }; repo.save("booking_preferences", current?.optString("id"), mapOf("Destination" to label, "Enabled" to value.toString())) })
                    }
                }
                val activeModes = listOf("WhatsApp Booking", "Website Appointment").filter { label ->
                    val saved = repo.all("booking_preferences").firstOrNull { it.optString("Destination") == label }
                    saved?.optString("Enabled")?.toBooleanStrictOrNull() ?: (label == "WhatsApp Booking")
                }
                Text("Active booking mode: " + if (activeModes.isEmpty()) "Disabled" else activeModes.joinToString(" + "), color = ArkGreen, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            }
            PremiumCard(Modifier.fillMaxWidth()) {
                Text(if (editingId == null) "Add appointment" else "Edit appointment", color = ArkInk, fontWeight = FontWeight.Bold)
                OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Customer name") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Mobile number") }, singleLine = true)
                OutlinedTextField(service, { service = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Therapy / Service") }, singleLine = true)
                OutlinedTextField(date, { date = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(time, { time = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Time") }, singleLine = true)
                OutlinedTextField(note, { note = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Notes") })
                Button(onClick = {
                    val validPhone = isValidIndianMobile(phone)
                    val validDate = isValidBookingDate(date)
                    val validTime = isValidBookingTime(time)
                    if (name.isBlank() || phone.isBlank() || date.isBlank() || time.isBlank()) message = "Name, phone, date and time are required."
                    else if (!validPhone) message = "Enter a valid 10-digit mobile number (or 91 + 10 digits)."
                    else if (!validDate) message = "Enter the date in YYYY-MM-DD format."
                    else if (!validTime) message = "Enter a valid time, for example 10:30 or 14:00."
                    else {
                        repo.save("appointments", editingId, mapOf("Customer" to name, "Phone" to phone, "Service" to service, "Date" to date, "Time" to time, "Notes" to note, "Status" to (editingId?.let { key -> records.firstOrNull { it.optString("id") == key }?.optString("Status") } ?: "Pending")))
                        name = ""; phone = ""; service = ""; date = ""; time = ""; note = ""; editingId = null; message = "Appointment saved on this device."; refresh++
                    }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArkGreen)) { Text("Save Appointment") }
                if (editingId != null) TextButton(onClick = { name = ""; phone = ""; service = ""; date = ""; time = ""; note = ""; editingId = null }) { Text("Cancel edit", color = ArkMuted) }
                if (message.isNotBlank()) Text(message, color = ArkGreen, fontSize = 11.sp)
            }
            Text("Appointment Register (" + records.size + ")", color = ArkDeep, fontWeight = FontWeight.Bold)
            OutlinedTextField(bookingSearch, { bookingSearch = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search customer, phone or service") }, leadingIcon = { Icon(Icons.Rounded.Search, null) })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Filter status", color = ArkInk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Box {
                    TextButton(onClick = { statusMenuExpanded = true }) { Text(statusFilter + " ▾", color = ArkGreen) }
                    DropdownMenu(expanded = statusMenuExpanded, onDismissRequest = { statusMenuExpanded = false }) {
                        (listOf("All", "Pending", "Confirmed", "Completed", "Cancelled")).forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = { statusFilter = option; statusMenuExpanded = false })
                        }
                    }
                }
            }
            if (visibleBookings.isEmpty()) Text(if (records.isEmpty()) "No appointments have been added yet." else "No appointments match this search or filter.", color = ArkMuted, fontSize = 11.sp)
            visibleBookings.forEach { item ->
                PremiumCard(Modifier.fillMaxWidth()) {
                    Text(item.optString("Customer"), color = ArkInk, fontWeight = FontWeight.Bold)
                    Text(item.optString("Phone") + " · " + item.optString("Service"), color = ArkMuted, fontSize = 11.sp)
                    Text(item.optString("Date") + " at " + item.optString("Time"), color = ArkMuted, fontSize = 11.sp)
                    if (item.optString("Notes").isNotBlank()) Text("Notes: " + item.optString("Notes"), color = ArkMuted, fontSize = 10.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        var expanded by remember(item.optString("id")) { mutableStateOf(false) }
                        Box {
                            TextButton(onClick = { expanded = true }) { Text("Status: " + item.optString("Status", "Pending")) }
                            DropdownMenu(expanded, { expanded = false }) {
                                listOf("Pending", "Confirmed", "Completed", "Cancelled").forEach { status ->
                                    DropdownMenuItem(text = { Text(status) }, onClick = {
                                        val fields = item.keys().asSequence().filter { it != "id" && it != "updatedAt" && it != "Status" }.associateWith { item.optString(it) } + ("Status" to status)
                                        repo.save("appointments", item.optString("id"), fields); refresh++; expanded = false
                                    })
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { editingId = item.optString("id"); name = item.optString("Customer"); phone = item.optString("Phone"); service = item.optString("Service"); date = item.optString("Date"); time = item.optString("Time"); note = item.optString("Notes"); message = "Editing selected appointment." }) { Icon(Icons.Rounded.Edit, "Edit appointment", tint = ArkGreen) }
                        IconButton(onClick = { pendingDeleteId = item.optString("id") }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFF9B3E32)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsManager(context: Context, onLock: () -> Unit) {
    val repo = remember { LocalAdminRepository(context) }
    var message by remember { mutableStateOf("") }
    var restoreText by remember { mutableStateOf("") }
    var confirmRestore by remember { mutableStateOf(false) }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { output -> output.write(repo.exportAll().toByteArray(Charsets.UTF_8)) }
                message = "Backup file saved successfully."
            } catch (_: Exception) { message = "Could not save backup file. Try another location." }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                restoreText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                message = if (restoreText.isNotBlank()) "Backup file loaded. Review and tap Restore Backup." else "Selected backup file is empty."
            } catch (_: Exception) { message = "Could not read the selected backup file." }
        }
    }
    if (confirmRestore) AlertDialog(
        onDismissRequest = { confirmRestore = false },
        title = { Text("Replace local app data?") },
        text = { Text("Restoring this backup replaces the current local records on this device. Export a backup first if you may need the existing data.") },
        confirmButton = {
            TextButton(onClick = {
                try { repo.importAll(restoreText); message = "Backup restored on this device."; restoreText = "" }
                catch (_: Exception) { message = "Invalid backup JSON. No data was changed." }
                confirmRestore = false
            }) { Text("Restore") }
        },
        dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } }
    )
    Column(Modifier.fillMaxSize().background(ArkCream).verticalScroll(rememberScrollState())) {
        BrandHeader("Owner Settings", "Security, backup and recovery")
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("Device security", color = ArkInk, fontWeight = FontWeight.Bold)
                Text("System biometric / device credential lock is enabled. App locks when moved to background. Screenshots are blocked.", color = ArkMuted, fontSize = 11.sp)
                Text("Fingerprint or secure device PIN/pattern is verified by Android; this app does not store biometric data or your PIN.", color = ArkMuted, fontSize = 10.sp)
                OutlinedButton(onClick = onLock, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Lock, null); Text("Lock Owner App Now") }
            }
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("Live Connection Monitor", color = ArkInk, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("GitHub", color = ArkInk, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    Text("Not connected", color = ArkMuted, fontSize = 10.sp)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Website data", color = ArkInk, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    Text("Not connected", color = ArkMuted, fontSize = 10.sp)
                }
                Text("Connection health: Warning · Last check: Not available · No remote check or sync is enabled in this local-only phase.", color = ArkMuted, fontSize = 10.sp)
            }
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("GitHub connection", color = ArkInk, fontWeight = FontWeight.Bold)
                Text("Not connected. No API key or GitHub token is required or stored for the current local-only app. Repository publishing and website sync are deferred.", color = ArkMuted, fontSize = 11.sp)
            }
            PremiumCard(Modifier.fillMaxWidth()) {
                Text("Backup & Restore", color = ArkInk, fontWeight = FontWeight.Bold)
                Text("This backup contains app-local records only, not website data.", color = ArkMuted, fontSize = 10.sp)
                Button(onClick = { backupExportLauncher.launch("the-ark-spa-owner-backup.json") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = ArkGreen)) { Icon(Icons.Rounded.Backup, null); Text("Save Backup File") }
                OutlinedButton(onClick = { backupImportLauncher.launch(arrayOf("application/json", "text/json", "text/plain")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.FolderOpen, null); Text("Choose Backup File") }
                OutlinedTextField(restoreText, { restoreText = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Backup JSON · loaded file or paste") }, minLines = 3)
                OutlinedButton(onClick = { confirmRestore = true }, modifier = Modifier.fillMaxWidth(), enabled = restoreText.isNotBlank()) { Icon(Icons.Rounded.Restore, null); Text("Restore Backup") }
                if (message.isNotBlank()) Text(message, color = ArkGreen, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun UtilityPage(title: String, description: String) {
    Column(Modifier.fillMaxSize().background(ArkCream)) {
        BrandHeader(title, "THE ARK SPA · OWNER APP")
        Column(Modifier.padding(16.dp)) {
            PremiumCard(Modifier.fillMaxWidth()) {
                Text(title, color = ArkInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(description, color = ArkMuted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun SummaryTile(title: String, count: Int, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = Color(0xFFFFF0D9), shape = RoundedCornerShape(15.dp), shadowElevation = 2.dp) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = ArkGold, modifier = Modifier.size(23.dp))
            Text(count.toString(), color = ArkInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(title, color = ArkMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun PremiumCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier), color = Color(0xFFFFFCF6), shape = RoundedCornerShape(17.dp), shadowElevation = 3.dp) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp), content = content)
    }
}

private fun description(id: String): String = when (id) {
    "therapies" -> "Manage therapy and service names, descriptions, benefits, duration, prices, images, visibility and order."
    "rates" -> "Manage individual rates, packages, duration-based pricing and price display."
    "offers" -> "Create promotions, discount values, validity dates, images and active status."
    "gallery" -> "Add, replace, organise and remove website gallery images with titles and categories."
    "content" -> "Edit website headings, paragraphs, buttons, links and section images."
    "forms" -> "Manage form titles, field labels, instructions, options and response messages."
    "hours" -> "Set opening and closing times by day, closed days and special business hours."
    "contact" -> "Update phone, WhatsApp, address, map link, email and social profiles."
    "branding" -> "Manage official logo, Buddha hero artwork, banners and website images."
    else -> "Manage footer text, copyright, links, section visibility and display order."
}
