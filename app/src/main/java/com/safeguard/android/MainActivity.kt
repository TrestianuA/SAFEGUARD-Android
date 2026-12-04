package com.safeguard.android

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import java.text.Normalizer
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.lifecycle.ViewModelProvider
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val notificationAccess = mutableStateOf(false)
    private val events = mutableStateOf<List<NotificationEvent>>(emptyList())
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val phoneSession = ViewModelProvider(this)[PhoneCheckSessionViewModel::class.java].session
        phoneSession.interruptAttempt()
        setContent {
            FoniWiseTheme {
                // Keep the native branded launch drawable behind an opaque Compose root.
                // Pages retain their own colors and layout; transparent areas must never
                // expose the launch logo. Propagate the original viewport constraints.
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.White),
                    propagateMinConstraints = true
                ) {
                    SafeguardScreen(
                        notificationAccess.value,
                        events.value,
                        ::refreshNotifications,
                        phoneSession
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshNotifications()
    }

    private fun refreshNotifications() {
        notificationAccess.value = NotificationAccess.isEnabled(this)
        events.value = NotificationLogStore(this).readRecent()
    }
}

// Bind the actual variable-font weight axis rather than synthesizing bold.
@OptIn(ExperimentalTextApi::class)
private val nunitoSans = FontFamily(
    *listOf(400, 500, 600, 700, 800).map { weight ->
        Font(R.font.nunito_sans, weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
    }.toTypedArray()
)

private val green = Color(0xFF087C26)
private val navy = Color(0xFF064D2B)
private val paleBlue = Color(0xFFF3FBF2)
private val paleGreen = Color(0xFFE7F8DB)

@Composable
private fun FoniWiseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        typography = MaterialTheme.typography.let { base ->
            androidx.compose.material3.Typography(
                displayLarge = base.displayLarge.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                displayMedium = base.displayMedium.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                displaySmall = base.displaySmall.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                headlineLarge = base.headlineLarge.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                headlineMedium = base.headlineMedium.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                headlineSmall = base.headlineSmall.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                titleLarge = base.titleLarge.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                titleMedium = base.titleMedium.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                titleSmall = base.titleSmall.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                bodyLarge = base.bodyLarge.copy(fontFamily = nunitoSans, fontWeight = FontWeight.Medium),
                bodyMedium = base.bodyMedium.copy(fontFamily = nunitoSans, fontWeight = FontWeight.Medium),
                bodySmall = base.bodySmall.copy(fontFamily = nunitoSans, fontWeight = FontWeight.Medium),
                labelLarge = base.labelLarge.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                labelMedium = base.labelMedium.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold),
                labelSmall = base.labelSmall.copy(fontFamily = nunitoSans, fontWeight = FontWeight.SemiBold)
            )
        },
        colorScheme = lightColorScheme(
            primary = green,
            onPrimary = Color.White,
            primaryContainer = paleGreen,
            onPrimaryContainer = navy,
            secondary = navy,
            onSecondary = Color.White,
            secondaryContainer = paleGreen,
            onSecondaryContainer = navy,
            tertiary = green,
            onTertiary = Color.White,
            tertiaryContainer = paleGreen,
            onTertiaryContainer = navy,
            background = paleBlue,
            onBackground = navy,
            surface = Color.White,
            onSurface = Color(0xFF202820),
            surfaceVariant = paleGreen,
            onSurfaceVariant = navy,
            surfaceContainer = paleBlue,
            surfaceContainerHigh = paleGreen,
            surfaceContainerHighest = paleGreen,
            outline = Color(0xFF526D51),
            outlineVariant = Color(0xFFB4C9AD)
        )
    ) {
        content()
    }
}

internal fun validFoniWiseLanguage(value: String?): String? = value?.takeIf { it == "ro" || it == "en" }

internal fun foniWiseLanguageActionLabel(english: Boolean): String =
    if (english) "Switch language to Romanian" else "Schimbă limba în engleză"

// Secondary pages share the same parent for system Back and the header arrow.
internal fun foniWiseParentTab(tab: Int): Int? = when (tab) {
    3, 4 -> 0
    5 -> 1
    6 -> 2
    else -> null
}

// Save independent scroll positions for the library index, category and lesson.
internal fun foniWisePageKey(tab: Int, category: Int, topic: Int, english: Boolean,
    recommendation: RecommendationCategory? = null, recommendationDetail: String? = null): String = when (tab) {
    1, 5 -> "$tab:$category:$topic:$english"
    2 -> "$tab:${recommendation?.name ?: "root"}:$english" +
        (if (recommendation != null && recommendationDetail != null) ":$recommendationDetail" else "")
    else -> "$tab:$english"
}

internal enum class FoniWiseReturnOrigin { RECOMMENDATIONS, AUTONOMY }

internal fun foniWiseContextualReturn(tab: Int, origin: FoniWiseReturnOrigin?): FoniWiseReturnOrigin? =
    when {
        origin == FoniWiseReturnOrigin.RECOMMENDATIONS && tab in listOf(1, 3) -> origin
        origin == FoniWiseReturnOrigin.AUTONOMY && tab == 1 -> origin
        else -> null
    }

// Keep technical identifiers in archived artwork, not in the displayed label.
internal fun foniWiseDisplayLabel(value: String): String =
    value.replaceFirst(Regex("^V[0-9]{1,2}\\s*—\\s*"), "")

@Composable
internal fun foniWiseSimulationChipColors(): SelectableChipColors =
    FilterChipDefaults.filterChipColors(
        containerColor = paleGreen,
        labelColor = navy,
        selectedContainerColor = Color(0xFFB5F52C),
        selectedLabelColor = navy
    )

internal fun foniWisePatchDate(value: String, english: Boolean): String =
    if (english) value else runCatching {
        java.time.LocalDate.parse(value).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.uuuu"))
    }.getOrDefault(value)

internal fun foniWiseNotificationLabel(count: Int, english: Boolean): String =
    if (english) { if (count == 1) "notification" else "notifications" }
    else { if (count == 1) "notificare" else "notificări" }

internal enum class FoniWiseScanPhase { NONE, RUNNING, RESULT, FAILED }
internal enum class FoniWiseScanNotice { INTERRUPTED, RESULT_LOST, UNAVAILABLE }

/** A restored marker describes availability, never the contents of a security scan. */
internal fun foniWiseScanNotice(phase: String, scanning: Boolean, hasReport: Boolean): FoniWiseScanNotice? {
    if (scanning || hasReport) return null
    return when (phase) {
        FoniWiseScanPhase.RUNNING.name -> FoniWiseScanNotice.INTERRUPTED
        FoniWiseScanPhase.RESULT.name -> FoniWiseScanNotice.RESULT_LOST
        FoniWiseScanPhase.FAILED.name -> FoniWiseScanNotice.UNAVAILABLE
        else -> null
    }
}

@Composable
private fun SafeguardScreen(
    notificationAccessEnabled: Boolean,
    notificationEvents: List<NotificationEvent>,
    onRefreshNotifications: () -> Unit,
    phoneSession: PhoneCheckSession
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanConsent by rememberSaveable { mutableStateOf(false) }
    var showConsent by remember { mutableStateOf(false) }
    var showNotificationConsent by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<ScanReport?>(null) }
    // Inventory navigation is session-only; never save package names in a Bundle.
    var scanGroup by remember { mutableStateOf<ScanAppGroup?>(null) }
    var scanAppPackage by remember { mutableStateOf<String?>(null) }
    // Save only a non-sensitive phase marker, not the inventory or report.
    var scanPhase by rememberSaveable { mutableStateOf(FoniWiseScanPhase.NONE.name) }
    val pageStateHolder = rememberSaveableStateHolder()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var recommendationCategory by rememberSaveable { mutableStateOf<RecommendationCategory?>(null) }
    var recommendationDetail by rememberSaveable { mutableStateOf<String?>(null) }
    var returnOrigin by rememberSaveable { mutableStateOf<FoniWiseReturnOrigin?>(null) }
    var autonomyReturnTab by rememberSaveable { mutableIntStateOf(2) }
    var autonomyFromTests by rememberSaveable { mutableStateOf(false) }
    var pendingCheckId by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(selectedTab) {
        if (selectedTab == 4) onRefreshNotifications()
    }
    var libraryCategory by rememberSaveable { mutableIntStateOf(-1) }
    var libraryTopic by rememberSaveable { mutableStateOf(-1) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var showCacheGuide by rememberSaveable { mutableStateOf(false) }
    var showPermissionsGuide by rememberSaveable { mutableStateOf(false) }
    var showFraudGuide by rememberSaveable { mutableStateOf(false) }
    var showSecuritySteps by rememberSaveable { mutableStateOf(false) }
    var showDeveloperGuide by rememberSaveable { mutableStateOf(false) }
    var showRamInfo by rememberSaveable { mutableStateOf(false) }
    var showUpdateInfo by rememberSaveable { mutableStateOf(false) }
    var showBatteryGuide by rememberSaveable { mutableStateOf(false) }
    var guideRamSnapshot by remember { mutableStateOf<ActivityManager.MemoryInfo?>(null) }
    var showPhoneTests by rememberSaveable { mutableStateOf(false) }
    var showAutonomy by rememberSaveable { mutableStateOf(false) }
    var showPrivacyGuide by rememberSaveable { mutableStateOf(false) }
    var showSecondHandGuide by rememberSaveable { mutableStateOf(false) }
    var showBackupGuide by rememberSaveable { mutableStateOf(false) }
    val guideOpen = scanGroup != null || showAutonomy || showBackupGuide || showPrivacyGuide || showSecondHandGuide || showPhoneTests || showHelp || showCacheGuide || showPermissionsGuide || showFraudGuide ||
        showSecuritySteps || showDeveloperGuide || showRamInfo || showUpdateInfo || showBatteryGuide
    val languagePreferences = remember(context) {
        context.applicationContext.getSharedPreferences("foniwise_language", Context.MODE_PRIVATE)
    }
    var showLaunchScreen by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(900L)
        showLaunchScreen = false
    }
    if (showLaunchScreen) {
        FoniWiseLaunchScreen()
        return
    }
    val savedLanguage = remember(languagePreferences) { validFoniWiseLanguage(languagePreferences.getString("language", null)) }
    var chosenLanguage by remember { mutableStateOf(savedLanguage) }
    var helpEnglish by rememberSaveable { mutableStateOf(savedLanguage == "en") }
    fun chooseLanguage(english: Boolean) {
        helpEnglish = english
        chosenLanguage = if (english) "en" else "ro"
        languagePreferences.edit().putString("language", chosenLanguage).apply()
    }
    if (chosenLanguage == null) {
        FoniWiseLanguageWelcome(onChooseLanguage = ::chooseLanguage)
        return
    }

    fun openRecommendationLesson(category: Int, topic: Int) {
        returnOrigin = FoniWiseReturnOrigin.RECOMMENDATIONS
        selectedTab = 1; libraryCategory = category; libraryTopic = topic
    }
    fun backFromPage() {
        when (foniWiseContextualReturn(selectedTab, returnOrigin)) {
            FoniWiseReturnOrigin.RECOMMENDATIONS -> {
                returnOrigin = null; selectedTab = 2; return
            }
            FoniWiseReturnOrigin.AUTONOMY -> {
                returnOrigin = null; selectedTab = autonomyReturnTab; showAutonomy = true; return
            }
            null -> Unit
        }
        if (selectedTab == 2 && recommendationDetail != null) { recommendationDetail = null; return }
        if (selectedTab == 2 && recommendationCategory != null) { recommendationCategory = null; return }
        val parent = foniWiseParentTab(selectedTab)
        if (parent != null) selectedTab = parent
        else if (selectedTab == 1 && libraryCategory >= 0) {
            if (libraryTopic >= 0) libraryTopic = -1 else libraryCategory = -1
        }
    }
    androidx.activity.compose.BackHandler(enabled = !guideOpen &&
        (foniWiseParentTab(selectedTab) != null || (selectedTab == 1 && libraryCategory >= 0) || (selectedTab == 2 && recommendationCategory != null)),
        onBack = ::backFromPage)

    fun startScan() {
        if (scanning) return
        scanning = true
        scanPhase = FoniWiseScanPhase.RUNNING.name
        scanGroup = null; scanAppPackage = null
        report = null
        scope.launch {
            try {
                report = withContext(Dispatchers.IO) {
                    SecurityScanner(context.applicationContext).scan()
                }
                scanPhase = FoniWiseScanPhase.RESULT.name
            } catch (cancelled: CancellationException) {
                // Cancellation is not a completed or failed security check.
                throw cancelled
            } catch (exception: Exception) {
                scanPhase = FoniWiseScanPhase.FAILED.name
            } finally {
                scanning = false
            }
        }
    }

    if (!guideOpen) {
        Scaffold(
            containerColor = Color.White,
            bottomBar = {
                if (selectedTab in 0..2 || selectedTab == 6) Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(0.dp),
                    color = navy,
                    shadowElevation = 7.dp,
                    border = BorderStroke(1.dp, green)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = if (helpEnglish) listOf("My phone", "Learn about\nyour phone", "Recommendations\nand actions") else listOf("Telefonul meu", "Învață despre\ntelefon", "Recomandări\nși acțiuni")
                        val icons = listOf(Icons.Filled.Smartphone, Icons.Filled.Assessment, Icons.Filled.Settings)
                        val originalIcons = listOf("foniwise_nav_phone", "foniwise_nav_learn", "foniwise_nav_recommendations")
                        tabs.forEachIndexed { index, title ->
                            val active = selectedTab == index || (index == 0 && (selectedTab == 3 || selectedTab == 4)) || (index == 1 && selectedTab == 5) || (index == 2 && selectedTab == 6)
                            Surface(
                                onClick = {
                                    val returningToRecommendations = index == 2 &&
                                        (returnOrigin == FoniWiseReturnOrigin.RECOMMENDATIONS || (selectedTab == 6 && recommendationDetail != null))
                                    returnOrigin = null; autonomyFromTests = false
                                    selectedTab = index
                                    if (index == 1) { libraryCategory = -1; libraryTopic = -1 }
                                    if (index == 2 && !returningToRecommendations) {
                                        recommendationCategory = null; recommendationDetail = null
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 78.dp).semantics { selected = active },
                                shape = RoundedCornerShape(0.dp),
                                color = Color.Transparent,
                                contentColor = if (active) Color(0xFFB5F52C) else Color.White
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (active) Box(Modifier.width(32.dp).height(4.dp).background(Color(0xFFB5F52C), RoundedCornerShape(3.dp)))
                                    else Spacer(Modifier.height(4.dp))
                                    if (index == 0) ApprovedCanvaIcon(originalIcons[index], icons[index], Modifier.size(25.dp), tintFallback = if (active) Color(0xFFB5F52C) else Color.White)
                                    else Icon(icons[index], contentDescription = null, modifier = Modifier.size(25.dp), tint = if (active) Color(0xFFB5F52C) else Color.White)
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        // Let the label wrap naturally when Android font scaling is large.
                                        // A fixed two-line limit could hide the third navigation title.
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            val pageKey = foniWisePageKey(selectedTab, libraryCategory, libraryTopic, helpEnglish, recommendationCategory, recommendationDetail)
            pageStateHolder.SaveableStateProvider(pageKey) {
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab in 0..2) {
                    FoniWiseHeader(onHelp = { showHelp = true }, onLanguage = { chooseLanguage(!helpEnglish) }, helpEnglish = helpEnglish, showLanguage = selectedTab == 0)
                } else {
                    Surface(color = navy, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            FoniWiseNeonIconButton(onClick = ::backFromPage, focusBackground = navy) {
                                Icon(Icons.Filled.ArrowBack, contentDescription = if (helpEnglish) "Back" else "Înapoi", tint = Color.White)
                            }
                            Text(
                                when (selectedTab) {
                                    3 -> if (helpEnglish) "Security scan" else "Scanare de securitate"
                                    4 -> if (helpEnglish) "Notification inspector" else "Inspector notificări"
                                    5 -> if (helpEnglish) "Dictionary" else "Dicționar"
                                    6 -> if (helpEnglish) "Performance" else "Performanță"
                                    else -> "FoniWise"
                                },
                                modifier = Modifier.weight(1f), color = Color.White,
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (selectedTab == 0) {
                DashboardOverview(helpEnglish)
                Text(if (helpEnglish) "Quick access" else "Acces rapid", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = navy)
                // Four full-width quick-access cards, in a stable single-column layout.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DashboardTile(Icons.Filled.Security, "foniwise_icon_security", if (helpEnglish) "Security scan" else "Scanare securitate",
                            if (helpEnglish) "Review apps and permissions with your consent" else "Verifică aplicațiile și permisiunile, cu acordul tău",
                            if (helpEnglish) "Helps you review visible apps, sensitive permissions and special access. The scan is informational and does not replace antivirus protection." else "Te ajută să verifici aplicațiile vizibile, permisiunile sensibile și accesările speciale. Scanarea are rol informativ și nu înlocuiește protecția antivirus.",
                            helpEnglish, Modifier.fillMaxWidth()) { selectedTab = 3 }
                            DashboardTile(Icons.Filled.Notifications, "foniwise_icon_notifications", if (helpEnglish) "Notification inspector" else "Inspector notificări",
                            if (helpEnglish) "Optional access" else "Acces opțional",
                            if (helpEnglish) "Helps you review notifications made available by Android. Requires your permission." else "Te ajută să examinezi notificările oferite de Android. Necesită acordul tău.",
                            helpEnglish, Modifier.fillMaxWidth()) { selectedTab = 4 }
                            DashboardTile(Icons.Filled.BatteryChargingFull, "foniwise_icon_battery", if (helpEnglish) "Battery" else "Baterie",
                            if (helpEnglish) "Android information and settings" else "Informații și setări Android",
                            if (helpEnglish) "Helps you check battery usage and decide which settings deserve attention." else "Te ajută să verifici consumul bateriei și să decizi ce setări merită atenție.",
                            helpEnglish, Modifier.fillMaxWidth()) {
                            launchSettings(context, Intent("android.intent.action.POWER_USAGE_SUMMARY"))
                            }
                            DashboardTile(Icons.Filled.Smartphone, "foniwise_icon_phone_tests", if (helpEnglish) "Test your phone" else "Testează telefonul",
                            if (helpEnglish) "Check how components respond" else "Verifică funcționarea componentelor",
                            if (helpEnglish) "Interactive checks of components, battery, connectivity, performance and storage." else "Verificări interactive ale componentelor, bateriei, conectivității, performanței și stocării.",
                            helpEnglish, Modifier.fillMaxWidth()) { showPhoneTests = true }
                }
                }
                if (selectedTab == 1 || selectedTab == 5) {
                    EducationalLibrary(helpEnglish, libraryCategory, libraryTopic,
                        onCategory = { libraryCategory = it; libraryTopic = -1 },
                        onTopic = { libraryTopic = it }, onBack = ::backFromPage,
                        contextualBack = foniWiseContextualReturn(selectedTab, returnOrigin))
                }
                if (selectedTab == 2) {
                    FoniWiseRecommendationsPage(
                        en = helpEnglish,
                        category = recommendationCategory,
                        detailKey = recommendationDetail,
                        results = phoneSession.recommendationResults,
                        device = phoneSession.recommendationDevice,
                        scan = report,
                        autonomy = phoneSession.autonomy,
                        onCategory = { recommendationCategory = it; recommendationDetail = null },
                        onDetail = { recommendationDetail = it },
                        onClear = { phoneSession.clearRecommendationInputs() },
                        onAction = { action ->
                            when (action) {
                                RecommendationAction.AUTONOMY -> { autonomyFromTests = false; showAutonomy = true }
                                RecommendationAction.PERFORMANCE -> selectedTab = 6
                                RecommendationAction.BACKUP -> showBackupGuide = true
                                RecommendationAction.PHONE_GUIDE -> showSecondHandGuide = true
                                RecommendationAction.BACKUP_LESSON -> openRecommendationLesson(4, 5)
                                RecommendationAction.RESET_LESSON -> openRecommendationLesson(8, 4)
                                RecommendationAction.SECURITY_STEPS -> showSecuritySteps = true
                                RecommendationAction.PRIVACY_GUIDE -> showPrivacyGuide = true
                                RecommendationAction.CACHE -> showCacheGuide = true
                                RecommendationAction.PERMISSIONS_LESSON -> openRecommendationLesson(5, 0)
                                RecommendationAction.APPS_SETTINGS -> launchSettings(context, Intent(Settings.ACTION_APPLICATION_SETTINGS))
                                RecommendationAction.STORAGE_SETTINGS -> launchSettings(context, Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                                RecommendationAction.WIFI_SETTINGS -> launchSettings(context, Intent(Settings.ACTION_WIFI_SETTINGS))
                                RecommendationAction.BATTERY_SETTINGS -> launchSettings(context, Intent("android.intent.action.POWER_USAGE_SUMMARY"))
                                RecommendationAction.BATTERY_LESSON -> openRecommendationLesson(3, 0)
                                RecommendationAction.RAM_LESSON -> openRecommendationLesson(4, 0)
                                RecommendationAction.SCAN -> { returnOrigin = FoniWiseReturnOrigin.RECOMMENDATIONS; selectedTab = 3 }
                                RecommendationAction.TESTS -> { pendingCheckId = null; showPhoneTests = true }
                                RecommendationAction.TOUCH_CHECK, RecommendationAction.DISPLAY_CHECK,
                                RecommendationAction.SENSORS_CHECK, RecommendationAction.MULTITOUCH_CHECK,
                                RecommendationAction.MIC_CHECK -> {
                                    pendingCheckId = recommendationCheckId(action); showPhoneTests = true
                                }
                            }
                        }
                    )
                }
                if (selectedTab == 6) {
                    Text(if (helpEnglish) "Android readings are informational, not a diagnosis." else "Valorile raportate de Android sunt orientative, nu un diagnostic.", color = navy)
                    DeviceHealthCards(
                        context, helpEnglish,
                        onCacheGuide = { showCacheGuide = true },
                        onUpdateInfo = { showUpdateInfo = true },
                        onRamInfo = { snapshot -> guideRamSnapshot = snapshot; showRamInfo = true },
                        onBatteryGuide = { showBatteryGuide = true },
                        onShareReadings = { readings ->
                            phoneSession.shareDeviceReadings(readings)
                            if (recommendationCategory != RecommendationCategory.PERFORMANCE) recommendationDetail = null
                            selectedTab = 2; recommendationCategory = RecommendationCategory.PERFORMANCE
                        }
                    )
                }
                if (selectedTab == 3) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = paleGreen)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (helpEnglish) "Local security scan" else "Scanare de securitate locală", fontWeight = FontWeight.Bold, color = green)
                        Text(if (helpEnglish) "Discover which apps visible through Android have access to sensitive phone features and which special access settings Android reports." else "Descoperă ce aplicații vizibile prin Android au acces la funcțiile sensibile ale telefonului și ce accesări speciale sunt raportate de Android.")
                        HorizontalDivider(color = navy.copy(alpha = 0.18f))
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = green, modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(if (helpEnglish) "Your privacy is protected" else "Confidențialitatea ta este protejată", fontWeight = FontWeight.Bold, color = navy)
                                Text(if (helpEnglish) "The analysis runs locally, without transmitting data or accessing personal content: messages, photos, files or browsing history." else "Analiza se desfășoară local, fără transmiterea datelor și fără accesarea conținutului personal: mesaje, fotografii, fișiere sau istoricul navigării.", style = MaterialTheme.typography.bodySmall, color = navy)
                            }
                        }
                        Text(if (helpEnglish) "The scan is informational and does not replace antivirus protection." else "Scanarea are rol informativ și nu înlocuiește protecția antivirus.", style = MaterialTheme.typography.bodySmall, color = navy)
                    }
                }
                FoniWiseNeonButton(
                    onClick = { if (scanConsent) startScan() else showConsent = true },
                    enabled = !scanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (scanning) (if (helpEnglish) "Scanning…" else "Se scanează…") else if (report == null) (if (helpEnglish) "Start scan" else "Începe scanarea") else (if (helpEnglish) "Scan again" else "Scanează din nou"))
                }
                when (foniWiseScanNotice(scanPhase, scanning, report != null)) {
                    FoniWiseScanNotice.INTERRUPTED -> InfoCard(if (helpEnglish)
                        "The previous scan was interrupted. No current result is available. Start a new scan when ready."
                        else "Scanarea anterioară a fost întreruptă. Nu există un rezultat actual. Pornește o nouă scanare când dorești.")
                    FoniWiseScanNotice.RESULT_LOST -> InfoCard(if (helpEnglish)
                        "The previous report is no longer available. Reports are temporary and are not saved to files. Start a new scan for current results."
                        else "Raportul anterior nu mai este disponibil. Rapoartele sunt temporare și nu sunt salvate în fișiere. Pornește o nouă scanare pentru rezultate actuale.")
                    FoniWiseScanNotice.UNAVAILABLE -> InfoCard(if (helpEnglish)
                        "Scan unavailable. No current result is available. Please try again."
                        else "Scanare indisponibilă. Nu există un rezultat actual. Încearcă din nou.")
                    null -> Unit
                }
                report?.let { scan ->
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (helpEnglish) "Device information" else "Informații despre dispozitiv", color = green, fontWeight = FontWeight.Bold)
                            Text(scan.deviceModel, fontWeight = FontWeight.Bold)
                            Text("Android ${scan.androidRelease} (API ${scan.sdkInt})")
                            Text((if (helpEnglish) "Security patch: " else "Patch de securitate: ") + foniWisePatchDate(scan.securityPatch, helpEnglish))
                            Text(if (helpEnglish) "${scan.installedApps} visible apps · ${scan.userApps} third-party apps" else "${scan.installedApps} aplicații vizibile · ${scan.userApps} aplicații terțe")
                        }
                    }
                    Section(if (helpEnglish) "Special access" else "Accesări speciale", if (helpEnglish) "These are not automatically threats. Check whether you recognize the apps." else "Nu reprezintă automat amenințări. Verifică dacă recunoști aplicațiile.")
                    val specialChecks = ScanCheck.values().filter { it != ScanCheck.PERMISSIONS }
                    val specialUnknown = specialChecks.any { scan.coverageFor(it).hasUnknown() }
                    Surface(color = paleGreen, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (helpEnglish) "Check coverage" else "Acoperirea verificărilor", fontWeight = FontWeight.Bold, color = navy)
                            specialChecks.forEach { check ->
                                val coverage = scan.coverageFor(check)
                                Text((if (helpEnglish) check.en else check.ro) + " — " + coverage.label(helpEnglish), color = navy)
                            }
                            if (specialUnknown) Text(if (helpEnglish) "Android did not provide a conclusive result for every check. Review the incomplete categories in Settings."
                                else "Android nu a oferit un rezultat concludent pentru toate verificările. Consultă în Setări categoriile incomplete.", color = navy)
                        }
                    }
                    if (scan.specialAccess.isEmpty()) InfoCard(if (specialUnknown) {
                        if (helpEnglish) "No special access confirmed by available readings. Some checks are incomplete or unavailable."
                        else "Niciun acces special confirmat prin citirile disponibile. Unele verificări sunt incomplete sau indisponibile."
                    } else {
                        if (helpEnglish) "No special access reported within the checked scope."
                        else "Nu a fost raportat acces special în limitele analizei."
                    })
                    else InfoCard(if (helpEnglish) "Needs attention: review the reported configurations. They are not necessarily threats."
                        else "Necesită atenție: analizează configurările raportate. Nu sunt neapărat amenințări.")
                    if (scan.specialAccess.isNotEmpty()) {
                        val specialAppCount = scan.specialAccess.map { it.packageName }.distinct().size
                        Text(if (helpEnglish) "${scan.specialAccess.size} reported special access entries" else "${scan.specialAccess.size} intrări de acces special raportate",
                            style = MaterialTheme.typography.bodySmall)
                        ScanGroupTile(helpEnglish, ScanAppGroup.SPECIAL, specialAppCount) {
                            scanGroup = ScanAppGroup.SPECIAL; scanAppPackage = null
                        }
                    }
                    Section(if (helpEnglish) "Granted sensitive permissions" else "Permisiuni sensibile acordate", if (helpEnglish) "Some permissions are necessary for apps to function normally. This check covers visible apps that are not part of the system, excluding FoniWise itself." else "Unele permisiuni sunt necesare pentru funcționarea normală a aplicațiilor. Această verificare privește aplicațiile vizibile care nu fac parte din sistem, cu excepția FoniWise.")
                    FoniWiseNeonOutlinedButton(onClick = {
                        selectedTab = 1
                                libraryCategory = 5
                                libraryTopic = 0
                    }) {
                        Text(if (helpEnglish) "Understand what permissions mean" else "Înțelege ce înseamnă permisiunile")
                    }
                    val permissionCoverage = scan.coverageFor(ScanCheck.PERMISSIONS)
                    InfoCard(permissionCoverage.label(helpEnglish))
                    if (permissionCoverage.hasUnknown()) InfoCard(if (helpEnglish) "Some permission readings are inconclusive. The displayed list may be incomplete."
                        else "Unele citiri ale permisiunilor sunt neconcludente. Lista afișată poate fi incompletă.")
                    if (scan.permissionApps.isEmpty()) InfoCard(if (permissionCoverage.hasUnknown()) {
                        if (helpEnglish) "No granted permission confirmed by the available readings."
                        else "Nicio permisiune acordată confirmată prin citirile disponibile."
                    } else if (permissionCoverage.state == ScanCoverageState.NOT_APPLICABLE) {
                        if (helpEnglish) "No visible third-party apps in scope." else "Nu există aplicații terțe vizibile în limitele analizei."
                    } else {
                        if (helpEnglish) "No granted sensitive permissions reported within the checked scope."
                        else "Nu au fost raportate permisiuni sensibile acordate în limitele analizei."
                    })
                    if (scan.permissionApps.isNotEmpty()) ScanGroupOverview(helpEnglish, scan) { group ->
                        scanGroup = group; scanAppPackage = null
                    }
                    InfoCard(if (helpEnglish) "The results help you understand the settings and access that Android reports. The analysis is informational: it does not inspect app code, detect malware or confirm that the device is free of threats." else "Rezultatele te ajută să înțelegi setările și accesările raportate de Android. Analiza are rol informativ: nu examinează codul aplicațiilor, nu detectează programe rău intenționate și nu confirmă absența amenințărilor.")
                }

                }
                if (selectedTab == 4) {
                Section(if (helpEnglish) "Notification activity" else "Activitatea notificărilor", if (helpEnglish) "Notification inspector: identifies notification sources locally." else "Inspectorul notificărilor: identifică local sursele notificărilor.")
                Card {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (notificationAccessEnabled) (if (helpEnglish) "Notification access enabled" else "Acces la notificări activ") else (if (helpEnglish) "Notification access disabled or unavailable" else "Acces la notificări dezactivat sau indisponibil"),
                            fontWeight = FontWeight.Bold,
                            color = green
                        )
                        Text(if (helpEnglish) "With Android access enabled, the inspector can record in the background. Up to 100 local records, no older than 24 hours at the next history access: source package and time only. Expired records are removed when the history is accessed. Detected access revocation clears the history. No notification titles, message text or senders are read." else "Cu accesul Android activ, inspectorul poate înregistra în fundal. Maximum 100 de înregistrări locale, cu vechime de cel mult 24 de ore la următoarea accesare: numai pachetul-sursă și ora. Înregistrările expirate sunt eliminate la accesarea istoricului. Retragerea accesului, când este detectată, șterge istoricul. Nu citim titlul, textul sau expeditorul notificării.", style = MaterialTheme.typography.bodySmall)
                        if (!notificationAccessEnabled) {
                            FoniWiseNeonButton(onClick = { showNotificationConsent = true }) { Text(if (helpEnglish) "Set up inspector" else "Configurează inspectorul") }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FoniWiseNeonOutlinedButton(onClick = onRefreshNotifications) { Text(if (helpEnglish) "Refresh" else "Reîmprospătează") }
                                FoniWiseNeonTextButton(onClick = {
                                    launchSettings(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                }) { Text(if (helpEnglish) "Manage access" else "Gestionează accesul") }
                            }
                        }
                        if (notificationEvents.isEmpty()) {
                            Text(if (helpEnglish) "No local records." else "Nu există înregistrări locale.")
                        } else {
                            Text(if (helpEnglish) "${notificationEvents.size} local records" else "${notificationEvents.size} înregistrări locale")
                            FoniWiseNeonTextButton(onClick = { showDeleteConfirmation = true }) { Text(if (helpEnglish) "Clear history" else "Șterge istoricul") }
                            val sources = NotificationFrequencyAnalyzer.recentSources(notificationEvents, System.currentTimeMillis())
                            Text(if (helpEnglish) "Recorded sources in the last 15 minutes (at refresh)" else "Surse înregistrate în ultimele 15 minute (la reîmprospătare)", fontWeight = FontWeight.Bold)
                            if (sources.isEmpty()) Text(if (helpEnglish) "No recent events." else "Nu există evenimente recente.")
                            sources.take(5).forEach { source ->
                                Text("${source.packageName}: ${source.count} " + foniWiseNotificationLabel(source.count, helpEnglish) +
                                    if (source.count >= NotificationFrequencyAnalyzer.NOTICE_THRESHOLD) (if (helpEnglish) " · High frequency" else " · Frecvență ridicată") else "")
                            }
                            Text(if (helpEnglish) "High notification frequency does not automatically indicate malware." else "Frecvența ridicată nu indică automat malware.", style = MaterialTheme.typography.bodySmall)
                            notificationEvents.take(20).forEach { event ->
                                Text("${event.packageName} · ${java.text.SimpleDateFormat(if (helpEnglish) "yyyy-MM-dd HH:mm:ss" else "dd.MM.yyyy HH:mm:ss", Locale.ROOT).format(java.util.Date(event.postedAtMillis))}",
                                    style = MaterialTheme.typography.bodySmall)
                                FoniWiseNeonTextButton(onClick = { openAppDetails(context, event.packageName) }) { Text(if (helpEnglish) "App details" else "Detalii aplicație") }
                            }
                        }
                    }
                }
                }
                Text(if (helpEnglish) "FoniWise 0.7.3-rc1 • local analysis • no account or ads" else "FoniWise 0.7.3-rc1 • analiză locală • fără cont și fără reclame", style = MaterialTheme.typography.labelSmall)
            }
            }
        }

    } else if (scanGroup != null) {
        val group = scanGroup!!
        val scan = report
        val row = remember(scan, scanAppPackage) { scan?.let { scanAppRows(it).firstOrNull { app -> app.packageName == scanAppPackage } } }
        if (scan == null) {
            FoniWiseGuidePage(if (helpEnglish) "Security scan" else "Scanare de securitate", helpEnglish,
                onBack = { scanGroup = null; scanAppPackage = null },
                text = { InfoCard(if (helpEnglish) "No current report. Return and start a new scan." else "Nu există raport actual. Revino și pornește o nouă scanare.") },
                actions = {})
        } else if (row != null) {
            FoniWiseGuidePage(if (helpEnglish) "App details" else "Detalii aplicație", helpEnglish,
                onBack = { scanAppPackage = null },
                text = {
                    ScanAppDetailContent(helpEnglish, row, scan.appInstallInfo[row.packageName],
                        translateSpecial = { if (helpEnglish) translateScanLabel(it) else it },
                        onSpecial = { openSettingsFor(context, it) })
                },
                actions = {
                    FoniWiseNeonButton(onClick = { openAppDetails(context, row.packageName) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (helpEnglish) "Open app settings" else "Deschide setările aplicației")
                    }
                })
        } else {
            // Fixed group key contains no package names. Preserve position on return from detail.
            val groupKey = "scan-group-" + group.name
            pageStateHolder.SaveableStateProvider(groupKey) {
                ScanGroupPage(helpEnglish, scan, group,
                    onBack = { pageStateHolder.removeState(groupKey); scanGroup = null; scanAppPackage = null },
                    onApp = { scanAppPackage = it })
            }
        }
    } else if (showBackupGuide) {
        FoniWiseBackupGuide(en = helpEnglish, onBack = { showBackupGuide = false },
            onSettings = { launchSettings(context, Intent(Settings.ACTION_SETTINGS)) })
    } else if (showAutonomy) {
        FoniWiseAutonomyPage(en = helpEnglish, session = phoneSession.autonomy,
            onBack = {
                showAutonomy = false
                if (autonomyFromTests) { autonomyFromTests = false; showPhoneTests = true }
            }, onLesson = {
                autonomyReturnTab = selectedTab
                returnOrigin = FoniWiseReturnOrigin.AUTONOMY
                showAutonomy = false; selectedTab = 1; libraryCategory = 3; libraryTopic = 0
            }, onSettings = { launchSettings(context, Intent(it)) })
    } else if (showPhoneTests) {
        FoniWisePhoneTestsPage(english = helpEnglish, session = phoneSession,
            initialCheckId = pendingCheckId, onInitialCheckConsumed = { pendingCheckId = null },
            onBack = { pendingCheckId = null; showPhoneTests = false },
            onAutonomy = { showPhoneTests = false; autonomyFromTests = true; showAutonomy = true },
            onAnalyze = {
                showPhoneTests = false; returnOrigin = null
                if (showSecondHandGuide) {
                    pageStateHolder.removeState("second-hand-guide"); showSecondHandGuide = false
                }
                if (selectedTab != 2) recommendationCategory = null
                recommendationDetail = null
                selectedTab = 2
            })
    } else if (showPrivacyGuide) {
        FoniWisePrivacyGuide(en = helpEnglish, scan = report, onBack = { showPrivacyGuide = false },
            onSettings = { launchSettings(context, Intent(it)) }, onApp = { openAppDetails(context, it) })
    } else if (showSecondHandGuide) {
        pageStateHolder.SaveableStateProvider("second-hand-guide") {
            FoniWiseSecondHandGuide(en = helpEnglish, onBack = {
                pageStateHolder.removeState("second-hand-guide")
                showSecondHandGuide = false
            }, onHardware = { showPhoneTests = true }, onPrivacy = { showPrivacyGuide = true },
                onBackup = { showBackupGuide = true })
        }
    } else if (showDeveloperGuide) {
        DeveloperOptionsGuidePage(
            english = helpEnglish,
            onDismiss = { showDeveloperGuide = false },
            onSettings = { launchSettings(context, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
        )
    } else if (showSecuritySteps) {
        SecurityStepsPage(
            english = helpEnglish,
            onDismiss = { showSecuritySteps = false },
            onSettings = { step ->
                val action = when (step) {
                    0 -> Settings.ACTION_SECURITY_SETTINGS
                    1 -> "android.settings.SYSTEM_UPDATE_SETTINGS"
                    2 -> Settings.ACTION_APPLICATION_SETTINGS
                    else -> Settings.ACTION_SETTINGS
                }
                launchSettings(context, Intent(action))
            }
        )
    } else if (showFraudGuide) {
        SafeguardInfoPage(
            titleRo = "Ghid antifraudă și antiphishing",
            titleEn = "Fraud and phishing safety guide",
            summaryRo = "Escrocii pot imita bănci, curieri, instituții sau persoane cunoscute prin SMS, e-mail, mesaje și apeluri. Un mesaj urgent, o amenințare sau o ofertă prea bună pot fi semne de alarmă.",
            summaryEn = "Scammers may impersonate banks, delivery services, institutions or people you know via texts, emails, messages and calls. Urgency, threats or offers that seem too good to be true can be warning signs.",
            doesRo = "Înainte de a deschide un link: 1. Oprește-te dacă mesajul cere acțiune imediată. 2. Verifică atent adresa și expeditorul; numele afișat poate fi falsificat. 3. Intră separat în aplicația sau site-ul oficial, fără să folosești linkul primit. 4. Nu introduce parole, PIN-uri sau coduri de autentificare dintr-un mesaj neașteptat.",
            doesEn = "Before opening a link: 1. Pause if the message demands immediate action. 2. Check the address and sender carefully; displayed names can be spoofed. 3. Open the official app or website independently, not through the received link. 4. Do not enter passwords, PINs or verification codes requested by an unexpected message.",
            limitsRo = "FoniWise nu citește automat SMS-uri, conversații sau e-mailuri și nu poate garanta că un mesaj ori un link este sigur. Acest ghid este educativ, nu un detector automat de fraude.",
            limitsEn = "FoniWise does not automatically read texts, chats or emails and cannot guarantee that a message or link is safe. This is an educational guide, not an automatic fraud detector.",
            adviceRo = "Dacă cineva îți cere un cod bancar sau să transferi urgent bani, închide apelul și contactează instituția prin numărul din aplicația oficială sau de pe card. Dacă ai introdus deja date sensibile, schimbă parola prin canalul oficial și contactează imediat banca atunci când sunt implicate date bancare. Nu instala aplicații de control la distanță la cererea unui apelant necunoscut.",
            adviceEn = "If someone asks for a banking code or an urgent transfer, end the call and contact the institution using the number in its official app or on your card. If you already shared sensitive information, change the password through the official channel and contact your bank immediately if banking data is involved. Never install remote-control apps at an unknown caller's request.",
            english = helpEnglish,
            onDismiss = { showFraudGuide = false },
            onSettings = null
        )
    } else if (showPermissionsGuide) {
        SafeguardInfoPage(
            titleRo = "Ghid pentru permisiunile aplicațiilor",
            titleEn = "App permissions guide",
            summaryRo = "O permisiune permite unei aplicații să folosească anumite funcții sau date. Camera face fotografii, microfonul înregistrează sunete, locația indică poziția, contactele oferă acces la agenda ta, iar notificările permit afișarea de alerte. Accesul la citirea notificărilor este separat de permisiunea de a le afișa.",
            summaryEn = "Permissions allow an app to use features or data. Camera captures images, microphone records audio, location indicates position, contacts provide access to your address book, and notification permission allows alerts. Reading other apps' notifications requires separate special access.",
            doesRo = "FoniWise te ajută să înțelegi ce să verifici. Deschide Setări → Aplicații → alege o aplicație → Permisiuni. Verifică dacă fiecare acces este necesar pentru funcția folosită.",
            doesEn = "FoniWise helps explain what to review. Open Settings → Apps → choose an app → Permissions. Consider whether each access is needed for the features you use.",
            limitsRo = "O permisiune acordată nu dovedește că aplicația este periculoasă. FoniWise nu revocă automat permisiuni și nu poate vedea toate aplicațiile sau toate utilizările unei permisiuni pe orice telefon.",
            limitsEn = "A granted permission does not prove an app is dangerous. FoniWise does not revoke permissions automatically and cannot see every app or every use of a permission on all phones.",
            adviceRo = "Exemplu: dacă o aplicație de lanternă cere microfonul, întreabă-te ce funcție îl justifică. Pentru cameră și microfon verifică dacă sunt necesare; pentru locație poți alege accesul doar în timpul folosirii, dacă Android oferă opțiunea; pentru contacte și notificări verifică dacă recunoști motivul. Nu dezactiva la întâmplare permisiuni necesare funcționării.",
            adviceEn = "Example: if a flashlight app asks for microphone access, consider which feature needs it. Review camera and microphone access; for location, choose while-in-use access when Android offers it; for contacts and notifications, check whether the reason makes sense. Do not randomly disable permissions needed for an app to work.",
            english = helpEnglish,
            onDismiss = { showPermissionsGuide = false },
            onSettings = {
                launchSettings(context, Intent(Settings.ACTION_APPLICATION_SETTINGS))
            }
        )
    } else if (showCacheGuide) {
        SafeguardInfoPage(
            titleRo = "Cache Advisor",
            titleEn = "Cache Advisor",
            summaryRo = "Cache-ul conține imagini și alte fișiere temporare care ajută aplicațiile să se deschidă mai repede. Dacă ocupă mult spațiu, îl poți goli manual pentru o aplicație, atunci când Android permite.",
            summaryEn = "A cache holds images and other temporary files that help apps open faster. If it uses a lot of storage, you can clear an app's cache manually when Android allows it.",
            doesRo = "FoniWise îți explică pașii pentru a curăța manual cache-ul unei aplicații. Poți deschide lista aplicațiilor Android, alege aplicația dorită, apoi căuta Stocare → Șterge cache. Numele opțiunilor diferă între telefoane.",
            doesEn = "FoniWise explains how to clear an app's cache manually. Open the Android app list, choose an app, then look for Storage → Clear cache. The labels vary by phone.",
            limitsRo = "FoniWise nu șterge automat cache-ul altor aplicații și nu garantează că telefonul va deveni mai rapid. Atenție: «Șterge datele» sau «Golire stocare» este altă acțiune și poate elimina setări ori sesiuni de conectare.",
            limitsEn = "FoniWise does not automatically clear other apps' caches and cannot guarantee a faster phone. Warning: Clear data or Clear storage is a different action and may remove settings or signed-in sessions.",
            adviceRo = "Curăță cache-ul doar dacă o aplicație ocupă prea mult spațiu sau nu funcționează corect. Începe cu aplicația care are problema și verifică spațiul liber după aceea. Nu este necesar să ștergi cache-ul tuturor aplicațiilor în fiecare zi. Aplicația poate crea din nou fișiere temporare la următoarea utilizare, iar unele imagini sau fișiere vor trebui descărcate din nou, folosind date mobile dacă nu ești conectat la Wi-Fi. Spațiul eliberat poate fi temporar.",
            adviceEn = "Clear cache only when an app uses too much storage or is not working correctly. Start with the affected app and check available storage afterward. You do not need to clear every app's cache each day. The app may recreate temporary files, and some images or files may need to download again, using mobile data if you are not on Wi-Fi. Freed space may be temporary.",
            english = helpEnglish,
            onDismiss = { showCacheGuide = false },
            onSettings = { launchSettings(context, Intent(Settings.ACTION_APPLICATION_SETTINGS)) },
            cacheGuide = true
        )
    } else if (showHelp) {
        SafeguardInfoPage(
            titleRo = "Despre FoniWise",
            titleEn = "About FoniWise",
            summaryRo = "FoniWise te ajută să înțelegi anumite setări și riscuri ale telefonului. Verificările se fac pe dispozitiv, fără să fie nevoie de un cont.",
            summaryEn = "FoniWise helps you understand some phone settings and possible risks. Checks run on your device, without requiring an account.",
            doesRo = "Poate analiza aplicațiile pe care Android îi permite să le vadă și unele permisiuni importante. O permisiune este un drept acordat unei aplicații, de exemplu accesul la cameră sau locație. Rezultatele te ajută să decizi ce merită verificat în setările telefonului.",
            doesEn = "It can examine apps that Android allows it to see and some important permissions. A permission is access granted to an app, such as the camera or location. The results help you decide what to review in your phone settings.",
            limitsRo = "FoniWise are rol informativ și te ajută să înțelegi setările telefonului. Analiza nu examinează fișierele personale, nu poate confirma absența amenințărilor și nu blochează automat aplicațiile. Nu oferă protecție antivirus în timp real și nu înlocuiește protecția antivirus.",
            limitsEn = "FoniWise is informational and helps you understand phone settings. The analysis does not inspect personal files, cannot confirm the absence of threats and does not automatically block apps. It does not provide real-time antivirus protection or replace antivirus protection.",
            adviceRo = "Rulează verificarea după instalarea unei aplicații noi sau când observi un comportament neobișnuit. Dacă apare o permisiune pe care nu o înțelegi, deschide detaliile aplicației în setările Android și verifică dacă are nevoie de ea. Nu elimina permisiuni la întâmplare: unele sunt necesare funcționării aplicației.",
            adviceEn = "Run a check after installing a new app or if your phone behaves unexpectedly. If a permission seems unfamiliar, open that app’s details in Android settings and decide whether it needs the access. Do not remove permissions at random: some are needed for the app to work.",
            english = helpEnglish,
            onDismiss = { showHelp = false }
        )
    } else if (showUpdateInfo) {
        SafeguardInfoPage(
            titleRo = "ⓘ Android și securitate",
            titleEn = "ⓘ Android and security",
            summaryRo = "Versiunea Android identifică sistemul instalat. Data patch-ului indică nivelul actualizărilor de securitate raportat de dispozitiv.",
            summaryEn = "The Android version identifies the installed system. The security patch date is the security update level reported by the device.",
            doesRo = "FoniWise afișează aceste valori oferite de Android și deschide Setările Android, unde poți căuta opțiunea de actualizare.",
            doesEn = "FoniWise displays the values provided by Android and opens Android Settings, where you can look for the software update option.",
            limitsRo = "O dată mai veche nu înseamnă automat că telefonul este nesigur. FoniWise nu poate garanta securitatea dispozitivului și nu instalează actualizări.",
            limitsEn = "An older date does not automatically mean the phone is unsafe. FoniWise cannot guarantee device security and does not install updates.",
            adviceRo = "Verifică periodic actualizările oferite de producător. Dacă nu se deschide pagina dedicată, caută «Actualizare software» în Setările Android.",
            adviceEn = "Check periodically for updates from your manufacturer. If the dedicated page does not open, look for Software update in Android Settings.",
            english = helpEnglish,
            onDismiss = { showUpdateInfo = false },
            onSettings = {
                launchSettings(context, Intent(Settings.ACTION_SETTINGS))
            }
        )
    } else if (showRamInfo) {
        val memorySnapshot = guideRamSnapshot
        SafeguardInfoPage(
            titleRo = "ⓘ Memorie RAM",
            titleEn = "ⓘ RAM Monitor",
            summaryRo = "RAM este memoria de lucru temporară a telefonului. Android o folosește pentru aplicațiile deschise și pentru a le porni mai repede. Nu este același lucru cu spațiul pentru poze și fișiere. Valorile sunt afișate în GiB (1 GiB = 1.024 MiB).",
            summaryEn = "RAM is your phone's temporary working memory. Android uses it for open apps and to launch them faster. It is different from the storage used for photos and files. Values are shown in GiB (1 GiB = 1,024 MiB).",
            doesRo = "FoniWise citește de la Android câtă memorie RAM există, câtă este disponibilă și dacă sistemul semnalează lipsă de memorie. Poți apăsa «Actualizează RAM» pentru o nouă citire.",
            doesEn = "FoniWise reads Android's total and available RAM and whether the system reports low memory. Tap Refresh RAM to take another reading.",
            limitsRo = "Memoria ocupată nu înseamnă automat o problemă: Android o gestionează singur. FoniWise nu închide aplicații în locul tău și nu poate elibera forțat RAM.",
            limitsEn = "Used memory does not automatically mean a problem: Android manages RAM itself. FoniWise does not close apps for you or forcibly free RAM.",
            adviceRo = if (memorySnapshot != null && hasValidRamReading(memorySnapshot) && memorySnapshot.lowMemory)
                "Android raportează presiune asupra memoriei. Dacă telefonul este lent, închide doar aplicațiile pe care nu le mai folosești și verifică dacă problema persistă. Poți reporni telefonul dacă încetinirea continuă."
                else if (!hasValidRamReading(memorySnapshot)) "Măsurarea RAM nu este disponibilă acum. Apasă «Actualizează RAM» pentru a încerca din nou. FoniWise nu poate aprecia presiunea asupra memoriei fără o citire validă." else "Android nu raportează acum lipsă critică de memorie. Dacă telefonul funcționează bine, nu trebuie să închizi aplicații doar pentru a vedea mai mult RAM liber. Dacă apar încetiniri, actualizează măsurătoarea.",
            adviceEn = if (memorySnapshot != null && hasValidRamReading(memorySnapshot) && memorySnapshot.lowMemory)
                "Android reports memory pressure. If your phone is slow, close only apps you no longer need and see whether the problem continues. Restarting the phone may help if it remains slow."
                else if (!hasValidRamReading(memorySnapshot)) "RAM readings are unavailable right now. Tap Refresh RAM to try again. FoniWise cannot assess memory pressure without a valid reading." else "Android is not currently reporting critically low memory. If your phone works well, there is no need to close apps just to show more free RAM. Refresh the reading if you notice slowdowns.",
            english = helpEnglish,
            onDismiss = { showRamInfo = false }
        )
    } else if (showBatteryGuide) {
        SafeguardInfoPage(
            titleRo = "Consilier pentru baterie",
            titleEn = "Battery advisor",
            summaryRo = "Bateria alimentează telefonul. Procentul afișat de Android arată încărcarea curentă, nu gradul exact de uzură.",
            summaryEn = "The battery powers your phone. Android's percentage shows the current charge, not precise battery wear.",
            doesRo = "Pentru a găsi aplicațiile cu consum ridicat, deschide Setări → Baterie → Utilizarea bateriei și verifică aplicațiile din listă. Denumirile diferă între telefoane.",
            doesEn = "To find apps using more power, open Settings → Battery → Battery usage and review the listed apps. Menu names vary between phones.",
            limitsRo = "FoniWise nu măsoară precis uzura bateriei pe orice telefon, nu poate identifica singur aplicațiile care consumă cel mai mult și nu promite creșteri miraculoase ale autonomiei.",
            limitsEn = "FoniWise cannot precisely measure battery wear on every phone, cannot independently identify the highest-drain apps and does not promise dramatic battery-life gains.",
            adviceRo = "Dacă ai nevoie de autonomie suplimentară, caută în Setări → Baterie opțiunea Economisire energie. Poate reduce activitatea în fundal și unele funcții. Activeaz-o când ai baterie puțină sau nu poți încărca telefonul; dezactiveaz-o dacă limitează funcții de care ai nevoie. Nu restricționa aplicații importante fără să înțelegi efectele.",
            adviceEn = "If you need longer battery life, look for Power saving in Settings → Battery. It may limit background activity and some features. Enable it when charge is low or charging is unavailable; turn it off if it limits features you need. Do not restrict important apps without understanding the effects.",
            english = helpEnglish,
            onDismiss = { showBatteryGuide = false },
            onSettings = {
                launchSettings(context, Intent("android.intent.action.POWER_USAGE_SUMMARY"))
            }
        )
    }

    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text(if (helpEnglish) "Consent for local scan" else "Acord pentru scanarea locală") },
            text = { Text(if (helpEnglish) "FoniWise will locally check visible apps, granted permissions of apps that are not part of the system (excluding FoniWise itself), and certain special access settings, and read available installation/update dates, version, category, description, installer and app status/type for reported apps. App icons are loaded from Android. Your app inventory is sensitive; the report stays in memory and is not transmitted or saved. Continue?" else "FoniWise va verifica local aplicațiile vizibile, permisiunile acordate aplicațiilor care nu fac parte din sistem (cu excepția FoniWise) și unele setări de acces special și va citi datele disponibile de instalare/actualizare, versiunea, categoria, descrierea, instalatorul și starea/tipul aplicațiilor raportate. Pictogramele sunt preluate din Android. Inventarul aplicațiilor este sensibil; raportul rămâne în memorie, fără transmitere sau salvare. Continui?") },
            confirmButton = {
                FoniWiseNeonTextButton(onClick = { scanConsent = true; showConsent = false; startScan() }) { Text(if (helpEnglish) "Accept and scan" else "Accept și scanează") }
            },
            dismissButton = { FoniWiseNeonTextButton(onClick = { showConsent = false }) { Text(if (helpEnglish) "Cancel" else "Anulează") } }
        )
    }
    if (showNotificationConsent) {
        AlertDialog(
            onDismissRequest = { showNotificationConsent = false },
            title = { Text(if (helpEnglish) "Special notification access" else "Acces special la notificări") },
            text = { Text(if (helpEnglish) "Android warns that notification services may access notification content. With your permission, FoniWise can record in the background even when the app is not open. Only source package and post time are stored locally: up to 100 events, at most 24 hours old at the next history access. Expired records are removed on access. Detected revocation clears history. You can also clear it manually. Enable access only through Android Settings." else "Android avertizează că serviciile de notificări pot vedea conținutul notificărilor. Cu acordul tău, FoniWise poate înregistra în fundal chiar când aplicația nu este deschisă. Păstrăm local numai pachetul-sursă și ora: maximum 100 de evenimente, cu vechime de cel mult 24 de ore la următoarea accesare a istoricului. Înregistrările expirate sunt eliminate la accesare. Retragerea accesului, când este detectată, șterge istoricul. Îl poți șterge și manual. Accesul se activează numai din Setările Android.") },
            confirmButton = {
                FoniWiseNeonTextButton(onClick = {
                    showNotificationConsent = false
                    launchSettings(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }) { Text(if (helpEnglish) "Open Settings" else "Deschide Setări") }
            },
            dismissButton = { FoniWiseNeonTextButton(onClick = { showNotificationConsent = false }) { Text(if (helpEnglish) "Not now" else "Renunță") } }
        )
    }
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(if (helpEnglish) "Delete local history?" else "Ștergi istoricul local?") },
            text = { Text(if (helpEnglish) "All existing notification records stored by FoniWise will be deleted. New records can appear while notification access is enabled. To stop collection, revoke access in Android Settings." else "Vor fi șterse toate înregistrările existente ale notificărilor păstrate de FoniWise. Pot apărea înregistrări noi cât timp accesul la notificări este activ. Pentru a opri colectarea, retrage accesul din Setările Android.") },
            confirmButton = {
                FoniWiseNeonTextButton(onClick = {
                    NotificationLogStore(context).clear()
                    showDeleteConfirmation = false
                    onRefreshNotifications()
                }) { Text(if (helpEnglish) "Delete" else "Șterge") }
            },
            dismissButton = { FoniWiseNeonTextButton(onClick = { showDeleteConfirmation = false }) { Text(if (helpEnglish) "Keep" else "Păstrează") } }
        )
    }
}

@Composable
private fun FoniWiseLaunchScreen() {
    // Brief branded transition after the native Android launch window.
    // Uses the exact same approved drawable as the app icon and header.
    Column(
        modifier = Modifier.fillMaxSize().background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().weight(0.16f).background(navy)
        )
        Surface(
            modifier = Modifier.fillMaxWidth().weight(0.64f).padding(horizontal = 16.dp),
            shape = RoundedCornerShape(32.dp),
            color = Color(0xFFF0FCEB)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                BrandLogo(172.dp)
                Spacer(Modifier.height(20.dp))
                Text("FoniWise", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = navy)
                Spacer(Modifier.height(6.dp))
                Text("Know Your Phone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = navy)
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().weight(0.20f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = green, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(12.dp))
            Text("Se încarcă… / Loading…", color = navy, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun FoniWiseLanguageWelcome(onChooseLanguage: (Boolean) -> Unit) {
    var english by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(paleBlue), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = green),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BrandLogo(108.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("FoniWise", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(if (english) "Know Your Phone" else "Cunoaște-ți telefonul", color = Color.White)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("Alege limba / Choose your language", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = navy, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(if (english) "You can change your language at any time." else "Poți schimba limba oricând.", color = navy, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            listOf(false to "🇷🇴 Română", true to "🇬🇧 English").forEach { (optionEnglish, label) ->
                FoniWiseNeonSurface(
                    active = english == optionEnglish,
                    onClick = { english = optionEnglish },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = if (english == optionEnglish) paleGreen else Color.White,
                    border = BorderStroke(if (english == optionEnglish) 2.dp else 1.dp, green)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = english == optionEnglish, onClick = { english = optionEnglish })
                        Spacer(Modifier.width(10.dp))
                        Text(label, color = navy, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            FoniWiseNeonButton(
                onClick = { onChooseLanguage(english) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9EEA47), contentColor = navy)
            ) {
                Text(if (english) "Continue" else "Continuă", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BrandLogo(size: androidx.compose.ui.unit.Dp) {
    Image(
        painter = painterResource(R.drawable.foniwise_symbol_original_approved),
        contentDescription = null, // Brand name is already announced by adjacent text.
        modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp)),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun DashboardOverview(english: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = paleGreen),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, Color(0xFFC5E9B6))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (english) "Welcome to FoniWise!" else "Bun venit în FoniWise!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = navy
            )
            Text(
                if (english) "Understand your phone, step by step." else "Înțelege-ți telefonul, pas cu pas.",
                style = MaterialTheme.typography.bodyMedium,
                color = navy
            )

        }
    }
}

/**
 * Prefer the eight original Canva PNGs when present in drawable-nodpi.
 * The fallback keeps the test branch buildable until the exact exports arrive.
 * Original artwork is rendered without tint or cropping.
 */
@Composable
private fun ApprovedCanvaIcon(
    drawableName: String,
    fallback: ImageVector,
    modifier: Modifier,
    tintFallback: Color
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val resourceId = remember(context, drawableName) {
        context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    }
    if (resourceId != 0) {
        Image(
            painter = painterResource(resourceId),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        Icon(fallback, contentDescription = null, modifier = modifier, tint = tintFallback)
    }
}

@Composable
private fun DashboardTile(
    symbol: ImageVector,
    originalIconName: String,
    title: String,
    subtitle: String,
    howItHelps: String,
    english: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FoniWiseNeonCard(
        onClick = onClick,
        modifier = modifier.heightIn(min = 78.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE7F8DB)),
        border = BorderStroke(1.dp, Color(0xFFC5E9B6))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Match the educational category medals; original Canva artwork remains archived.
            Box(Modifier.size(48.dp).background(green, CircleShape), contentAlignment = Alignment.Center) {
                Icon(symbol, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = navy, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = Color(0xFF4D4D4D), style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = navy)
        }
    }
}

private fun normalizeGuideSearch(value: String): String =
    Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("[\\u0300-\\u036f]"), "")
        .replace("ș", "s").replace("ş", "s")
        .replace("ț", "t").replace("ţ", "t")

@Composable
private fun FoniWiseGuidePage(
    pageTitle: String,
    english: Boolean,
    onBack: () -> Unit,
    scroll: androidx.compose.foundation.ScrollState = rememberScrollState(),
    header: @Composable () -> Unit = {},
    text: @Composable () -> Unit,
    actions: @Composable () -> Unit
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        // Keep actions reachable in landscape and at larger system font sizes.
        val compact = maxHeight < 460.dp || LocalConfiguration.current.fontScale > 1.3f
        Column(Modifier.fillMaxSize()) {
            Surface(color = navy, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    FoniWiseNeonIconButton(onClick = onBack, focusBackground = navy) {
                        Icon(Icons.Filled.ArrowBack,
                            contentDescription = if (english) "Back" else "Înapoi",
                            tint = Color.White)
                    }
                    Text(pageTitle, modifier = Modifier.weight(1f).padding(end = 8.dp),
                        color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                header()
                text()
                if (compact) {
                    HorizontalDivider()
                    actions()
                }
            }
            if (!compact) {
                HorizontalDivider()
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    actions()
                }
            }
        }
    }
}

@Composable
private fun DeveloperOptionsGuidePage(
    english: Boolean,
    onDismiss: () -> Unit,
    onSettings: () -> Unit
) {
    val topics = if (english) listOf(
        "What is this menu?" to "Developer options are advanced Android controls intended mainly for testing and troubleshooting. They are usually hidden. You do not need to enable them for everyday phone use.",
        "How to find it" to "On many phones, go to Settings → About phone → Software information → Build number and tap it seven times. Enter your screen lock if asked. On Samsung, Developer options usually appears near the bottom of Settings. Paths differ by model; do not activate this menu without a reason.",
        "Animation scales" to "Window, transition and animator duration scales control interface animation length. At 0.5x, transitions may feel faster, but CPU power and physical RAM do not increase. Write down the original values and restore them if needed.",
        "USB and wireless debugging" to "These features allow development tools to communicate with the phone after authorization or pairing. Keep them off unless actively using trusted tools. Never approve an unfamiliar computer or pairing request; turn debugging off when finished.",
        "Background process limit" to "Restricting background processes can interrupt notifications, music, syncing and switching between apps. Android already manages memory. Keep the default unless you are deliberately testing an app.",
        "Graphics and GPU settings" to "Options such as Force 4x MSAA may affect battery use, heat, graphics quality or compatibility. They are not universal performance boosts. Leave defaults unchanged without a specific reason.",
        "OEM unlocking" to "This advanced option relates to bootloader unlocking on supported phones. Actually unlocking a bootloader can erase data and change security protections. Seeing the option does not mean the phone is unlocked. Do not use it as a routine optimization.",
        "Stay awake while charging" to "Keeps the display on while the phone is charging, mainly for testing. It can increase power use and leave private content visible. Leave it off unless you need it briefly.",
        "Running services" to "Shows services and processes currently running, which can help developers investigate resource use. A running service is not automatically suspicious. Avoid stopping unfamiliar system services.",
        "Memory statistics" to "Shows memory use over time for apps and the system. High RAM usage alone does not mean the phone is slow: Android uses memory for caching. Investigate only alongside a real problem.",
        "Show taps" to "Displays a visual marker wherever you touch the screen, useful for demonstrations and recordings. It does not improve touch accuracy. Turn it off after testing if distracting.",
        "Pointer location" to "Overlays touch coordinates and gesture traces for input testing. It can clutter the screen and reveal interaction patterns in recordings. Keep it off for normal use.",
        "Show layout bounds" to "Draws outlines around interface elements so developers can inspect layouts. It does not repair app display problems. Disable it when you finish inspecting.",
        "Simulate color space" to "Previews how an interface may look with different color perception conditions. It changes the display preview, not the actual colors stored in photos. Restore Disabled after testing.",
        "Force dark mode" to "May attempt to apply a dark appearance to apps that do not support it, depending on Android version. Some text or controls may become hard to read. Revert it if an app looks wrong.",
        "Default USB configuration" to "Controls the initial USB connection mode, such as charging or file transfer, when supported. File transfer can expose phone files to a connected trusted computer after unlocking. Prefer charging by default.",
        "Bluetooth audio codec" to "Lets compatible devices negotiate audio formats. Available codecs depend on both phone and headphones. Forcing an unsupported choice may revert or interrupt audio; Auto/default is usually best.",
        "Bluetooth sample rate" to "Changes an audio parameter only when the selected codec and connected device support it. Higher numbers do not guarantee better sound and can affect stability. Keep the default unless troubleshooting.",
        "Smallest width" to "Changes the display density layout measured in dp, affecting the apparent size of text and controls. Extreme values can make the interface difficult to use. Record the original number before any experiment.",
        "Show refresh rate" to "Displays the screen refresh rate for testing smoothness. It is an indicator, not a speed boost, and may vary with content and device. Turn off the overlay after checking.",
        "Force peak refresh rate" to "On supported devices, may keep the display at a higher refresh rate more often. This can increase battery use and may not affect every app. Prefer the regular display settings unless testing.",
        "Bluetooth HCI snoop log" to "Records technical Bluetooth traffic for troubleshooting. Logs may contain sensitive connection information. Do not enable it routinely or share logs publicly.",
        "Select mock location app" to "Lets a designated testing app provide simulated locations. Useful for developers, but navigation and location-based services may show misleading results. Disable the test setup afterwards.",
        "USB debugging authorizations" to "Lets you revoke previously trusted computers for USB debugging. Useful after using a shared or untrusted computer. Revoking access does not erase your files or automatically fix other security issues.",
        "Wireless display certification" to "Adds testing controls for wireless displays on supported phones. It does not improve Wi-Fi speed or picture quality by itself. Keep it disabled unless diagnosing casting problems.",
        "Strict mode enabled" to "May flash the screen when an app performs certain slow operations on its main thread. This is a developer diagnostic, not a phone acceleration feature. Turn it off outside testing.",
        "Do not keep activities" to "Destroys app screens when you leave them to test lifecycle behavior. It can cause frequent reloads or lost unsaved state. Leave it off for daily use.",
        "Safe approach" to "Change only one setting at a time, note its original value and observe the result. If unsure, leave it alone. FoniWise does not enable Developer options or change these settings automatically."
    ) else listOf(
        "Ce este acest meniu?" to "Opțiunile pentru dezvoltatori sunt controale Android avansate, destinate în principal testării și depanării. De obicei sunt ascunse. Nu trebuie activate pentru utilizarea obișnuită a telefonului.",
        "Cum îl găsești" to "Pe multe telefoane: Setări → Despre telefon → Informații software → Număr versiune (Build number), apoi apasă de șapte ori. Introdu codul de blocare dacă este cerut. Pe Samsung, meniul apare de obicei spre finalul Setărilor. Traseul diferă după model; nu activa meniul fără un motiv.",
        "Scara animațiilor" to "Scara animațiilor ferestrelor, tranzițiilor și animatorului controlează durata efectelor vizuale. La 0,5x, trecerile pot părea mai rapide, dar puterea procesorului și memoria RAM fizică nu cresc. Notează valorile inițiale și revino la ele dacă este nevoie.",
        "Depanare USB și wireless" to "Aceste funcții permit instrumentelor de dezvoltare să comunice cu telefonul după autorizare sau asociere. Lasă-le dezactivate dacă nu folosești activ instrumente de încredere. Nu aproba computere sau cereri de asociere necunoscute; oprește depanarea când termini.",
        "Limita proceselor în fundal" to "Restricționarea proceselor poate întrerupe notificările, muzica, sincronizarea și trecerea între aplicații. Android gestionează deja memoria. Păstrează valoarea implicită dacă nu testezi intenționat o aplicație.",
        "Setări grafice și GPU" to "Opțiuni precum Forțează 4x MSAA pot afecta consumul bateriei, temperatura, calitatea grafică sau compatibilitatea. Nu sunt soluții universale pentru performanță. Păstrează valorile implicite fără un motiv concret.",
        "Deblocare OEM" to "Această opțiune avansată privește deblocarea bootloaderului pe telefoanele compatibile. Deblocarea efectivă poate șterge date și modifica protecțiile de securitate. Prezența opțiunii nu înseamnă că telefonul este deblocat. Nu o folosi pentru optimizări obișnuite.",
        "Ecran activ la încărcare" to "Menține ecranul aprins în timpul încărcării, mai ales pentru testare. Poate crește consumul și poate lăsa informații personale la vedere. Lasă opțiunea dezactivată dacă nu ai nevoie temporar de ea.",
        "Servicii în execuție" to "Arată servicii și procese active, utile dezvoltatorilor pentru investigarea resurselor. Un serviciu activ nu este automat suspect. Nu opri servicii de sistem necunoscute.",
        "Statistici de memorie" to "Prezintă utilizarea memoriei de către aplicații și sistem în timp. Mult RAM ocupat nu înseamnă automat telefon lent: Android folosește memoria și pentru cache. Investighează doar dacă există o problemă reală.",
        "Afișare atingeri" to "Arată un marcaj acolo unde atingi ecranul, util în demonstrații și înregistrări. Nu îmbunătățește precizia ecranului tactil. Dezactivează-l după test dacă te deranjează.",
        "Locația indicatorului" to "Suprapune coordonatele atingerilor și traseele gesturilor pentru testare. Poate aglomera ecranul și dezvălui gesturi în înregistrări. Păstreaz-o dezactivată în utilizarea obișnuită.",
        "Afișare limite aspect" to "Desenează contururi în jurul elementelor interfeței pentru verificarea aspectului aplicațiilor. Nu repară problemele de afișare. Dezactivează opțiunea după verificare.",
        "Simulare spațiu de culoare" to "Permite previzualizarea interfeței pentru diferite moduri de percepție a culorilor. Schimbă previzualizarea ecranului, nu culorile stocate în fotografii. Revino la Dezactivat după test.",
        "Forțare mod întunecat" to "Poate încerca să aplice o temă întunecată aplicațiilor care nu o oferă, în funcție de versiunea Android. Unele texte sau butoane pot deveni greu de citit. Revino la setarea inițială dacă apar probleme.",
        "Configurație USB implicită" to "Stabilește modul inițial al conexiunii USB, precum încărcare sau transfer de fișiere, când telefonul permite. Transferul poate expune fișiere unui computer de încredere conectat după deblocare. Preferă încărcarea implicită.",
        "Codec audio Bluetooth" to "Permite alegerea formatelor audio compatibile. Codecurile disponibile depind de telefon și căști. Forțarea unei opțiuni incompatibile poate fi ignorată sau întrerupe sunetul; setarea automată este de obicei potrivită.",
        "Rată de eșantionare Bluetooth" to "Schimbă un parametru audio numai dacă dispozitivul și codecul îl acceptă. Valori mai mari nu garantează sunet mai bun și pot afecta stabilitatea. Păstrează setarea implicită fără un motiv concret.",
        "Lățime minimă" to "Schimbă densitatea logică a interfeței, exprimată în dp, influențând mărimea aparentă a textelor și butoanelor. Valorile extreme pot face telefonul greu de folosit. Notează cifra inițială înainte de test.",
        "Afișare rată de reîmprospătare" to "Afișează frecvența de actualizare a ecranului pentru verificarea fluidității. Este un indicator, nu o accelerare a telefonului, și poate varia după conținut. Oprește afișajul după verificare.",
        "Forțare rată maximă de reîmprospătare" to "Pe telefoanele compatibile poate menține mai des o rată de reîmprospătare ridicată. Poate crește consumul bateriei și nu afectează orice aplicație. Preferă setările normale ale ecranului.",
        "Jurnalizare Bluetooth HCI" to "Înregistrează trafic Bluetooth tehnic pentru depanare. Jurnalele pot conține informații sensibile despre conexiuni. Nu activa funcția permanent și nu publica jurnalele.",
        "Selectare aplicație pentru locații simulate" to "Permite unei aplicații de test să furnizeze locații simulate. Este utilă dezvoltatorilor, dar navigația și serviciile bazate pe locație pot afișa rezultate greșite. Dezactivează configurația după test.",
        "Revocare autorizări depanare USB" to "Îți permite să retragi încrederea acordată anterior computerelor pentru depanare USB. Util după conectarea la un computer comun sau nesigur. Nu șterge fișiere și nu rezolvă automat alte riscuri.",
        "Certificare afișaj wireless" to "Oferă controale de test pentru afișaje wireless pe telefoanele compatibile. Nu mărește automat viteza Wi-Fi sau calitatea imaginii. Las-o dezactivată dacă nu investighezi probleme de transmitere.",
        "Mod strict activat" to "Poate face ecranul să clipească atunci când o aplicație execută operații lente pe firul principal. Este un instrument de diagnostic, nu o metodă de accelerare. Dezactivează-l în afara testelor.",
        "Nu păstra activitățile" to "Închide ecranele aplicațiilor când le părăsești pentru testarea comportamentului acestora. Poate provoca reîncărcări frecvente sau pierderea datelor nesalvate. Lasă opțiunea dezactivată în utilizarea zilnică.",
        "Cum procedezi în siguranță" to "Schimbă o singură setare pe rând, notează valoarea inițială și observă rezultatul. Dacă nu ești sigur, las-o neschimbată. FoniWise nu activează Opțiunile pentru dezvoltatori și nu modifică automat aceste setări."
    )
    val groups = if (english) listOf(
        "Start here" to listOf(0, 1, 27),
        "Screen and interface" to listOf(2, 7, 10, 11, 12, 13, 14, 18, 19, 20),
        "Performance and memory" to listOf(4, 5, 8, 9, 25, 26),
        "Connections and debugging" to listOf(3, 15, 16, 17, 21, 23, 24),
        "Security and location" to listOf(6, 22)
    ) else listOf(
        "Începe de aici" to listOf(0, 1, 27),
        "Ecran și interfață" to listOf(2, 7, 10, 11, 12, 13, 14, 18, 19, 20),
        "Performanță și memorie" to listOf(4, 5, 8, 9, 25, 26),
        "Conexiuni și depanare" to listOf(3, 15, 16, 17, 21, 23, 24),
        "Securitate și locație" to listOf(6, 22)
    )
    var selectedGroup by rememberSaveable { mutableIntStateOf(-1) }
    var selectedTopic by rememberSaveable { mutableIntStateOf(-1) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSettingsInstructions by rememberSaveable { mutableStateOf(false) }
    val categoryIndices = if (selectedGroup >= 0) groups[selectedGroup].second else emptyList()
    val normalizedQuery = normalizeGuideSearch(searchQuery.trim())
    val searchResults = if (normalizedQuery.isBlank()) emptyList() else topics.indices.filter { index ->
        normalizeGuideSearch(topics[index].first).contains(normalizedQuery) ||
            normalizeGuideSearch(topics[index].second).contains(normalizedQuery)
    }
    val scroll = rememberScrollState()
    LaunchedEffect(selectedGroup, selectedTopic) { scroll.scrollTo(0) }
    FoniWiseGuidePage(
        pageTitle = if (english) "Developer options explained" else "Opțiuni pentru dezvoltatori, explicate",
        english = english,
        onBack = {
            when {
                selectedTopic >= 0 -> { selectedTopic = -1; showSettingsInstructions = false }
                searchQuery.isNotBlank() -> { searchQuery = ""; selectedGroup = -1 }
                selectedGroup >= 0 -> selectedGroup = -1
                else -> onDismiss()
            }
        },
        scroll = scroll,
        text = {
            key(selectedGroup, selectedTopic) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (selectedTopic >= 0) {
                        FoniWiseNeonOutlinedButton(onClick = { selectedTopic = -1 }) {
                            Text(if (english) "Back to topics" else "Înapoi la subiecte")
                        }
                        val activeGroup = groups.getOrNull(selectedGroup)
                        val activePosition = activeGroup?.second?.indexOf(selectedTopic) ?: -1
                        if (activeGroup != null && activePosition >= 0) {
                            Text(
                                activeGroup.first + " • " +
                                    (if (english) "Topic " else "Subiectul ") +
                                    (activePosition + 1) + "/" + activeGroup.second.size,
                                color = green, style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(topics[selectedTopic].first, color = green, fontWeight = FontWeight.Bold)
                        Text(topics[selectedTopic].second, color = navy)
                        Text(if (english) "FoniWise cannot check or change this setting for you."
                            else "FoniWise nu poate verifica sau modifica această setare în locul tău.",
                            color = navy, style = MaterialTheme.typography.bodySmall)
                        FoniWiseNeonTextButton(onClick = { showSettingsInstructions = !showSettingsInstructions }) {
                            Text(if (english)
                                (if (showSettingsInstructions) "Hide Android settings steps" else "How to check this on my phone")
                                else (if (showSettingsInstructions) "Ascunde pașii pentru setările Android" else "Cum verific pe telefon"))
                        }
                        if (showSettingsInstructions) {
                            HorizontalDivider()
                            Text(if (english) "If you want to check it on your phone:"
                                else "Dacă vrei să verifici opțiunea pe telefon:",
                                color = green, fontWeight = FontWeight.Bold)
                        Text(if (english)
                            "1. Read the explanation and note any original value before changing anything.\n2. Use Open Android settings below. If your phone does not open Developer options directly, look for the menu in Settings; names vary by model.\n3. Return to FoniWise with Back or Recent apps. This explanation should still be here. Compare what you saw; FoniWise cannot confirm that a change was made."
                            else
                            "1. Citește explicația și notează valoarea inițială înainte să modifici ceva.\n2. Folosește Deschide setările Android de mai jos. Dacă telefonul nu deschide direct Opțiunile pentru dezvoltatori, caută meniul în Setări; denumirile diferă după model.\n3. Revino în FoniWise folosind Înapoi sau Aplicații recente. Explicația ar trebui să rămână aici. Compară ce ai observat; FoniWise nu poate confirma că ai schimbat o setare.",
                            color = navy, style = MaterialTheme.typography.bodySmall)
                        }
                        val navigationIndices = if (searchQuery.isNotBlank()) searchResults else categoryIndices
                        val position = navigationIndices.indexOf(selectedTopic)
                        if (position >= 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FoniWiseNeonOutlinedButton(
                                    onClick = { navigationIndices.getOrNull(position - 1)?.let { selectedTopic = it } },
                                    enabled = position > 0,
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (english) "Previous" else "Anterior") }
                                FoniWiseNeonOutlinedButton(
                                    onClick = { navigationIndices.getOrNull(position + 1)?.let { selectedTopic = it } },
                                    enabled = position < navigationIndices.lastIndex,
                                    modifier = Modifier.weight(1f)
                                ) { Text(if (english) "Next" else "Următor") }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text(if (english) "Search topics and explanations" else "Caută subiecte și explicații") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (searchQuery.isNotBlank()) {
                            FoniWiseNeonTextButton(onClick = { searchQuery = ""; selectedGroup = -1 }) {
                                Text(if (english) "Clear search" else "Șterge căutarea")
                            }
                            Text(if (english) "Matching topics: ${searchResults.size}" else "Subiecte găsite: ${searchResults.size}",
                                color = navy, style = MaterialTheme.typography.bodySmall)
                            searchResults.forEach { index ->
                                FoniWiseNeonOutlinedButton(onClick = {
                                    selectedGroup = groups.indexOfFirst { (_, indices) -> index in indices }
                                    selectedTopic = index
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Column {
                                        Text(topics[index].first)
                                        val groupName = groups.firstOrNull { (_, indices) -> index in indices }?.first
                                        if (groupName != null) {
                                            Text(groupName, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            if (searchResults.isEmpty()) {
                                Text(if (english) "No matching option. Try another word."
                                    else "Nu am găsit opțiunea. Încearcă alt cuvânt.", color = navy)
                            }
                        } else if (selectedGroup >= 0) {
                            FoniWiseNeonOutlinedButton(onClick = { selectedGroup = -1 }) {
                                Text(if (english) "All categories" else "Toate categoriile")
                            }
                            Text(groups[selectedGroup].first, color = green, fontWeight = FontWeight.Bold)
                            categoryIndices.forEach { index ->
                                FoniWiseNeonOutlinedButton(onClick = { selectedTopic = index }, modifier = Modifier.fillMaxWidth()) {
                                    Text(topics[index].first)
                                }
                            }
                        } else {
                            Text(if (english) "Choose a category. Some settings may be absent or named differently on your phone."
                                else "Alege o categorie. Unele setări pot lipsi sau pot avea alte denumiri pe telefonul tău.",
                                color = navy, style = MaterialTheme.typography.bodySmall)
                            groups.forEachIndexed { index, group ->
                                FoniWiseNeonOutlinedButton(onClick = { selectedGroup = index }, modifier = Modifier.fillMaxWidth()) {
                                    Text(group.first + " (" + group.second.size + ")")
                                }
                            }
                        }
                    }
                }
            }
        },
        actions = {
            Column(Modifier.fillMaxWidth()) {
                FoniWiseNeonButton(onClick = onSettings, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = green)) {
                    Text(if (english) "Open Android settings" else "Deschide setările Android")
                }
                FoniWiseNeonTextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(if (english) "Close" else "Închide")
                }
            }
        }
    )
}

@Composable
private fun GuideNumberedSteps(steps: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        steps.forEachIndexed { index, (heading, detail) ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.sizeIn(minWidth = 30.dp, minHeight = 30.dp).background(green, CircleShape).padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${index + 1}", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(heading, color = navy, fontWeight = FontWeight.Bold)
                    Text(detail, color = navy)
                }
            }
        }
    }
}

@Composable
private fun CacheGuideSteps(english: Boolean) {
    Text(if (english) "How to clear cache" else "Cum eliberezi spațiul ocupat de cache?",
        color = green, fontWeight = FontWeight.Bold)
    GuideNumberedSteps(if (english) listOf(
        "Open the app list" to "Tap the button below this guide. If the main Settings page opens, choose Apps.",
        "Choose an app" to "For example, Chrome, Facebook or Instagram.",
        "Open Storage" to "Find Storage in the app information screen.",
        "Tap Clear cache" to "This removes temporary files. Do not select Clear data or Clear storage.",
        "Return to FoniWise" to "You can repeat the operation for another app if needed."
    ) else listOf(
        "Deschide lista aplicațiilor" to "Apasă butonul de jos. Dacă se deschide pagina principală Setări, alege Aplicații.",
        "Alege o aplicație" to "De exemplu, Chrome, Facebook sau Instagram.",
        "Accesează Stocare" to "Caută Stocare sau Spațiu de stocare în informațiile aplicației.",
        "Apasă Golire cache" to "Se elimină fișiere temporare. Nu alege Golire date, Șterge datele sau Golire stocare.",
        "Revino la FoniWise" to "Poți repeta operațiunea pentru altă aplicație, dacă este necesar."
    ))
    Surface(color = Color(0xFFFFF4DB), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(if (english) "Important" else "Atenție!", color = Color(0xFF795000), fontWeight = FontWeight.Bold)
            Text(if (english) "Clear data or Clear storage may remove saved information, settings and sign-in sessions." else
                "Golirea datelor sau a stocării poate elimina informațiile salvate, setările și sesiunile de conectare.", color = navy)
        }
    }
    Surface(
        color = paleBlue, shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFC5E9B6)), modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = navy)
                Text(if (english) "Storage" else "Spațiu de stocare", fontWeight = FontWeight.Bold, color = navy)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Apps, contentDescription = null, tint = green)
                Text(if (english) "Example app" else "Aplicație exemplu", fontWeight = FontWeight.SemiBold, color = navy)
            }
            val values = listOf(
                (if (english) "App" else "Aplicație") to "180 MB",
                (if (english) "Data" else "Date") to "95 MB",
                "Cache" to "250 MB",
                "Total" to "525 MB"
            )
            values.forEach { (label, amount) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(label, Modifier.weight(1f), color = navy)
                    Text(amount, color = navy, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp),
                    color = Color.White, border = BorderStroke(1.dp, Color.Gray)
                ) {
                    Text(if (english) "Clear data" else "Golire date", Modifier.padding(8.dp),
                        textAlign = TextAlign.Center, color = navy)
                }
                Surface(
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp),
                    color = paleGreen, border = BorderStroke(2.dp, green)
                ) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (english) "Clear cache" else "Golire cache", fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, color = navy)
                        Text(if (english) "Choose this" else "Apasă aici", color = green,
                            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(if (english) "Illustrative example. These are not measurements of your phone. Menu labels may vary." else
                "Exemplu informativ. Valorile nu sunt măsurători ale telefonului tău. Denumirile meniurilor pot diferi.",
                color = navy, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SecurityStepsPage(
    english: Boolean,
    onDismiss: () -> Unit,
    onSettings: (Int) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val headingsRo = listOf("Protejează accesul la telefon", "Verifică actualizările telefonului", "Verifică accesurile speciale ale aplicațiilor")
    val headingsEn = listOf("Protect access to your phone", "Check phone updates", "Review special app access")
    val stepsRo = listOf(
        listOf(
            "Deschide setările de securitate" to "Caută Ecran de blocare sau Securitate și confidențialitate.",
            "Alege Tip blocare ecran" to "Verifică metoda de deblocare afișată.",
            "Verifică protecția" to "Un PIN, o parolă sau un model protejează accesul la telefon. Dacă apare Glisare sau Niciuna, verifică opțiunile de blocare."
        ),
        listOf(
            "Deschide actualizările de sistem" to "Dacă ajungi în Setări, caută Actualizare software sau Sistem → Actualizări.",
            "Caută actualizări" to "Alege Descărcare și instalare sau Verifică actualizările, dacă opțiunea există.",
            "Citește rezultatul" to "Android îți spune dacă există o actualizare disponibilă. Urmează instrucțiunile telefonului dacă alegi să o instalezi."
        ),
        listOf(
            "Deschide setările aplicațiilor" to "Caută Acces special sau Acces special aplicații. Poate fi în meniul cu trei puncte.",
            "Verifică accesul la notificări" to "Vezi ce aplicații pot citi notificările și dacă recunoști motivul pentru care au acces.",
            "Verifică instalarea din surse necunoscute" to "Caută Instalare aplicații necunoscute și verifică ce aplicații au acest drept. Nu modifica permisiuni dacă nu înțelegi efectul."
        )
    )
    val stepsEn = listOf(
        listOf(
            "Open Security settings" to "Look for Lock screen or Security and privacy.",
            "Choose Screen lock type" to "Check which unlock method is shown.",
            "Check protection" to "A PIN, password or pattern protects access to your phone. If Swipe or None is shown, review the lock options."
        ),
        listOf(
            "Open system updates" to "If Settings opens, look for Software update or System → Updates.",
            "Check for updates" to "Choose Download and install or Check for updates, if available.",
            "Read the result" to "Android shows whether an update is available. Follow the phone's instructions if you choose to install it."
        ),
        listOf(
            "Open Apps settings" to "Look for Special access or Special app access. It may be in the three-dot menu.",
            "Review notification access" to "See which apps can read notifications and whether you recognize why they need access.",
            "Review installation from unknown sources" to "Find Install unknown apps and check which apps have this access. Do not change permissions if you are unsure of the effect."
        )
    )
    val scroll = rememberScrollState()
    LaunchedEffect(step) { scroll.scrollTo(0) }
    FoniWiseGuidePage(
        pageTitle = if (english) "Security assistant" else "Asistent de securitate",
        english = english,
        onBack = onDismiss,
        scroll = scroll,
        header = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (english) "Step ${step + 1} of 3" else "Pasul ${step + 1} din 3",
                    color = green, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (english) headingsEn[step] else headingsRo[step],
                    color = navy, fontWeight = FontWeight.Bold)
                GuideNumberedSteps(if (english) stepsEn[step] else stepsRo[step])
                Text(if (english) "Menu names may vary by phone." else "Denumirile meniurilor pot diferi între telefoane.",
                    style = MaterialTheme.typography.bodySmall, color = navy)
                Surface(color = paleGreen, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        if (english) when (step) {
                            0 -> "Example: if the screen unlocks without a PIN, password or other lock, review the available screen-lock methods. FoniWise cannot read every lock setting automatically."
                            1 -> "Tip: on Samsung phones, look for Software update in Settings. Available updates depend on the manufacturer, model and region; the patch date alone is not a safety verdict."
                            else -> "Example: an app you no longer use may still have notification access. First consider which feature would stop working if you removed it; do not disable permissions indiscriminately. FoniWise cannot verify every special access setting automatically."
                        } else when (step) {
                            0 -> "Exemplu: dacă ecranul se deblochează fără PIN, parolă sau altă metodă de blocare, verifică opțiunile disponibile. FoniWise nu poate citi automat toate setările de blocare."
                            1 -> "Sfat: pe telefoanele Samsung, caută Actualizare software în Setări. Actualizările disponibile depind de producător, model și regiune; data patch-ului nu este singură un verdict de siguranță."
                            else -> "Exemplu: o aplicație pe care nu o mai folosești poate avea încă acces la notificări. Verifică întâi ce funcție ar pierde dacă ai retrage accesul; nu dezactiva permisiuni la întâmplare. FoniWise nu poate confirma automat toate accesările speciale."
                        },
                        modifier = Modifier.padding(12.dp), color = navy,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    if (english) when (step) {
                        0 -> "After checking the screen-lock options, return to FoniWise and choose Next step. This is a manual check, not an automatic confirmation."
                        1 -> "If the update page does not open directly, find Software update in Android Settings. Return to FoniWise afterwards; the app does not install updates for you."
                        else -> "After reviewing each special access, return here and choose Finish. Finishing this guide does not certify the phone as secure."
                    } else when (step) {
                        0 -> "După verificarea opțiunilor de blocare, revino în FoniWise și apasă Pasul următor. Verificarea este manuală, nu o confirmare automată."
                        1 -> "Dacă pagina de actualizări nu se deschide direct, caută Actualizare software în Setările Android. Revino apoi în FoniWise; aplicația nu instalează actualizări în locul tău."
                        else -> "După verificarea fiecărui acces special, revino aici și apasă Finalizează. Încheierea ghidului nu certifică telefonul ca fiind sigur."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = navy
                )
            }
        },
        actions = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FoniWiseNeonButton(onClick = { onSettings(step) }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = green)) {
                    Text(if (english) (if (step == 0) "Open Security settings" else if (step == 1) "Open system updates" else "Open Apps settings")
                        else (if (step == 0) "Deschide setările de securitate" else if (step == 1) "Deschide actualizările de sistem" else "Deschide setările aplicațiilor"))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    FoniWiseNeonTextButton(onClick = { if (step > 0) step-- else onDismiss() }) {
                        Text(if (step > 0) (if (english) "Previous" else "Înapoi") else (if (english) "Close" else "Închide"))
                    }
                    FoniWiseNeonTextButton(onClick = { if (step < 2) step++ else onDismiss() }) {
                        Text(if (step == 2) (if (english) "Finish" else "Finalizează") else (if (english) "Next step" else "Pasul următor"))
                    }
                }
            }
        }
    )
}

@Composable
private fun SafeguardInfoPage(
    titleRo: String,
    titleEn: String,
    summaryRo: String,
    summaryEn: String,
    doesRo: String,
    doesEn: String,
    limitsRo: String,
    limitsEn: String,
    adviceRo: String,
    adviceEn: String,
    english: Boolean,
    onDismiss: () -> Unit,
    onSettings: (() -> Unit)? = null,
    cacheGuide: Boolean = false
) {
    FoniWiseGuidePage(
        pageTitle = if (english) titleEn else titleRo,
        english = english,
        onBack = onDismiss,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(color = paleGreen, shape = RoundedCornerShape(16.dp)) {
                    Text(if (english) summaryEn else summaryRo, modifier = Modifier.padding(14.dp), color = navy)
                }
                if (cacheGuide) {
                    CacheGuideSteps(english)
                } else {
                    Text(if (english) doesEn else doesRo)
                }
                Text(if (english) "Keep in mind" else "De reținut", fontWeight = FontWeight.Bold, color = green)
                Text(if (english) limitsEn else limitsRo)
                Text(if (english) "Recommendation" else "Recomandare", fontWeight = FontWeight.Bold, color = green)
                Text(if (english) adviceEn else adviceRo)
            }
        },
        actions = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (cacheGuide) {
                    Text(
                        if (english) "Choose Clear cache, not Clear data." else "Alege Golire cache, nu Golire date.",
                        color = Color(0xFF795000), fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (cacheGuide && onSettings != null) {
                    FoniWiseNeonButton(onClick = onSettings, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = green)) {
                        Text(if (english) "Open app list" else "Deschide lista aplicațiilor")
                    }
                    FoniWiseNeonTextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text(if (english) "Close" else "Închide")
                    }
                } else {
                    if (onSettings != null) {
                        FoniWiseNeonTextButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                            Text(if (english) "Open Android settings" else "Deschide setările Android")
                        }
                    }
                    FoniWiseNeonButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = green)) {
                        Text(if (english) "Got it" else "Am înțeles")
                    }
                }
            }
        }
    )
}

@Composable
private fun FoniWiseHeader(onHelp: () -> Unit, onLanguage: () -> Unit, helpEnglish: Boolean, showLanguage: Boolean = true) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = navy),
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BrandLogo(54.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text("FoniWise", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Text(if (helpEnglish) "Know Your Phone" else "Cunoaște-ți telefonul", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD1F5C5))
            }
            FoniWiseNeonIconButton(onClick = onHelp, focusBackground = navy) { Icon(Icons.Filled.Settings, contentDescription = if (helpEnglish) "About and settings" else "Despre și setări", tint = Color.White, modifier = Modifier.size(30.dp)) }
            if (showLanguage) FoniWiseNeonTextButton(onClick = onLanguage, contentPadding = PaddingValues(2.dp), focusBackground = navy) {
                Text(if (helpEnglish) "EN" else "RO", color = Color.White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = foniWiseLanguageActionLabel(helpEnglish) })
            }
        }
    }
}

@Composable
private fun Section(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun InfoCard(message: String) {
    Card { Text(message, Modifier.padding(14.dp)) }
}

internal fun hasValidStorageReading(totalBytes: Long, availableBytes: Long): Boolean =
    totalBytes > 0L && availableBytes >= 0L && availableBytes <= totalBytes

private fun readDeviceMemory(context: Context): ActivityManager.MemoryInfo? =
    runCatching {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
    }.getOrNull()

internal fun hasValidRamReading(totalBytes: Long, availableBytes: Long): Boolean =
    totalBytes > 0L && availableBytes >= 0L && availableBytes <= totalBytes

private fun hasValidRamReading(info: ActivityManager.MemoryInfo?): Boolean =
    info != null && hasValidRamReading(info.totalMem, info.availMem)

/** Returns a percentage only for valid Android battery level/scale readings. */
internal fun batteryPercentage(level: Int, scale: Int): Int? =
    if (level < 0 || scale <= 0 || level > scale) null
    else (level.toLong() * 100L / scale).toInt()

@Composable
private fun DeviceHealthCards(
    context: Context,
    helpEnglish: Boolean,
    onCacheGuide: () -> Unit,
    onUpdateInfo: () -> Unit,
    onRamInfo: (ActivityManager.MemoryInfo?) -> Unit,
    onBatteryGuide: () -> Unit,
    onShareReadings: (RecommendationDeviceReadings) -> Unit
) {
    var memory by remember { mutableStateOf(readDeviceMemory(context)) }
    val memorySnapshot = memory
    fun readBatteryLevel(): Int? = runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        batteryPercentage(level, scale)
    }.getOrNull()
    var battery by remember { mutableStateOf(readBatteryLevel()) }
    fun readInternalStorage(): Pair<Long, Long>? = runCatching {
        val fs = StatFs(Environment.getDataDirectory().absolutePath)
        Pair(fs.totalBytes, fs.availableBytes)
    }.getOrNull()
    var storage by remember { mutableStateOf(readInternalStorage()) }
    val storageSnapshot = storage
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (helpEnglish) "Android and security updates" else "Android și actualizări de securitate",
                    fontWeight = FontWeight.Bold, color = green, modifier = Modifier.weight(1f))
                FoniWiseNeonIconButton(onClick = onUpdateInfo,
                    modifier = Modifier.semantics {
                        contentDescription = if (helpEnglish) "Information about Android updates" else "Informații despre actualizările Android"
                    }) {
                    Text("ⓘ", color = navy, style = MaterialTheme.typography.titleLarge)
                }
            }
            Text((if (helpEnglish) "Android version: " else "Versiune Android: ") + Build.VERSION.RELEASE)
            val patch = Build.VERSION.SECURITY_PATCH.takeIf { it.isNotBlank() }
            Text((if (helpEnglish) "Security patch: " else "Patch de securitate: ") +
                (patch?.let { foniWisePatchDate(it, helpEnglish) } ?: if (helpEnglish) "Not reported by Android" else "Neraportat de Android"))
            Text(if (helpEnglish) "These values are reported by Android; they do not by themselves confirm whether the phone is secure." else "Aceste valori sunt raportate de Android; ele nu confirmă singure dacă telefonul este sigur.", style = MaterialTheme.typography.bodySmall)
            FoniWiseNeonOutlinedButton(onClick = { launchSettings(context, Intent(Settings.ACTION_SETTINGS)) }) {
                Text(if (helpEnglish) "Check for updates in Android settings" else "Verifică actualizările în setările Android")
            }
        }
    }

    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (helpEnglish) "RAM Monitor" else "Memorie RAM", fontWeight = FontWeight.Bold, color = green, modifier = Modifier.weight(1f))
                FoniWiseNeonIconButton(onClick = { onRamInfo(memorySnapshot) }, modifier = Modifier.semantics { contentDescription = if (helpEnglish) "RAM Monitor information" else "Informații despre memoria RAM" }) {
                    Text("ⓘ", color = navy, style = MaterialTheme.typography.titleLarge)
                }
            }
            if (memorySnapshot != null && hasValidRamReading(memorySnapshot)) {
                Text((if (helpEnglish) "Available: %.1f GiB of %.1f GiB" else "Disponibil: %.1f GiB din %.1f GiB").format(memorySnapshot.availMem / 1073741824.0, memorySnapshot.totalMem / 1073741824.0))
            } else Text(if (helpEnglish) "Data unavailable" else "Date indisponibile")
            if (memorySnapshot != null && hasValidRamReading(memorySnapshot)) {
                Text(if (helpEnglish) "What this reading means:" else "Ce înseamnă această măsurătoare:", fontWeight = FontWeight.SemiBold, color = green)
                Text(
                    if (memorySnapshot.lowMemory)
                        if (helpEnglish) "Android reports memory pressure. Review resource-heavy apps and close only those you no longer need. If the phone stays slow, consider restarting it." else "Android semnalează presiune asupra memoriei. Verifică aplicațiile care consumă resurse și închide doar ce nu mai folosești. Dacă telefonul rămâne lent, poți încerca o repornire."
                    else
                        if (helpEnglish) "Android does not report critical memory pressure. There is no need to force-close apps just to increase available RAM." else "Android nu semnalează presiune critică asupra memoriei. Nu este necesar să forțezi închiderea aplicațiilor doar pentru a mări RAM-ul disponibil.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            FoniWiseNeonOutlinedButton(onClick = { memory = readDeviceMemory(context) }) { Text(if (helpEnglish) "Refresh RAM" else "Actualizează RAM") }
            FoniWiseNeonOutlinedButton(onClick = { launchSettings(context, Intent(Settings.ACTION_APPLICATION_SETTINGS)) }) { Text(if (helpEnglish) "Review apps" else "Verifică aplicațiile") }
        }
    }

    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (helpEnglish) "Battery" else "Baterie", fontWeight = FontWeight.Bold, color = green)
            Text(if (battery == null) (if (helpEnglish) "Data unavailable" else "Date indisponibile") else (if (helpEnglish) "Battery level: $battery%" else "Nivel baterie: $battery%"))
            Text(if (helpEnglish) "The percentage shows current charge, not battery health or which app uses the most power." else "Procentul arată încărcarea curentă, nu sănătatea bateriei sau ce aplicație consumă cel mai mult.", style = MaterialTheme.typography.bodySmall)
            FoniWiseNeonOutlinedButton(onClick = onBatteryGuide) {
                Text(if (helpEnglish) "Understand battery usage and power saving" else "Înțelege consumul și economisirea bateriei")
            }
            FoniWiseNeonOutlinedButton(onClick = { battery = readBatteryLevel() }) { Text(if (helpEnglish) "Refresh battery" else "Actualizează bateria") }
            FoniWiseNeonOutlinedButton(onClick = { launchSettings(context, Intent("android.intent.action.POWER_USAGE_SUMMARY")) }) { Text(if (helpEnglish) "Battery settings" else "Setările bateriei") }
        }
    }

    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (helpEnglish) "Storage" else "Stocare", fontWeight = FontWeight.Bold, color = green)
            if (storageSnapshot != null && hasValidStorageReading(storageSnapshot.first, storageSnapshot.second)) {
                Text((if (helpEnglish) "Used: %.1f GiB of %.1f GiB" else "Utilizați: %.1f GiB din %.1f GiB").format(
                    (storageSnapshot.first - storageSnapshot.second) / 1073741824.0,
                    storageSnapshot.first / 1073741824.0
                ))
            } else Text(if (helpEnglish) "Data unavailable" else "Date indisponibile")
            Text(if (helpEnglish) "Shows used and total internal storage so you can notice when space is running low. The reading does not identify which app or file uses the space." else "Arată spațiul intern utilizat și total, ca să observi când rămâne puțin spațiu liber. Măsurarea nu identifică aplicația sau fișierul care ocupă spațiul.", style = MaterialTheme.typography.bodySmall)
            FoniWiseNeonOutlinedButton(onClick = onCacheGuide) {
                Text(if (helpEnglish) "Understand storage and safe cache cleaning" else "Înțelege stocarea și curățarea sigură a cache-ului")
            }
            FoniWiseNeonOutlinedButton(onClick = { storage = readInternalStorage() }) { Text(if (helpEnglish) "Refresh storage" else "Actualizează stocarea") }
            FoniWiseNeonOutlinedButton(onClick = { launchSettings(context, Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }) { Text(if (helpEnglish) "Storage settings" else "Setările stocării") }
        }
    }
    val validMemory = memorySnapshot?.takeIf { hasValidRamReading(it) }
    val validStorage = storageSnapshot?.takeIf { hasValidStorageReading(it.first, it.second) }
    if (validMemory != null || validStorage != null) {
        FoniWiseNeonButton(onClick = { onShareReadings(RecommendationDeviceReadings(validMemory?.lowMemory, validStorage?.first, validStorage?.second)) },
            modifier = Modifier.fillMaxWidth()) {
            Text(if (helpEnglish) "Use these readings in recommendations" else "Folosește citirile în recomandări")
        }
        Text(if (helpEnglish) "Shares only memory pressure and storage totals for this session, not app or file names."
            else "Partajează numai starea presiunii RAM și totalurile stocării pentru această sesiune, nu nume de aplicații sau fișiere.",
            style = MaterialTheme.typography.bodySmall, color = navy)
    }
}


// Display-only translation: scanner findings remain unchanged and are never rescanned on language switch.
private val scanLabelEnglish = mapOf(
    "Cameră" to "Camera",
    "Microfon" to "Microphone",
    "Locație precisă" to "Precise location",
    "Locație aproximativă" to "Approximate location",
    "Locație în fundal" to "Background location",
    "Contacte" to "Contacts",
    "Modificare contacte" to "Edit contacts",
    "Citire SMS" to "Read SMS",
    "Primire SMS" to "Receive SMS",
    "Primire MMS" to "Receive MMS",
    "Primire mesaje WAP Push" to "Receive WAP Push messages",
    "Trimitere SMS" to "Send SMS",
    "Citire calendar" to "Read calendar",
    "Modificare calendar" to "Edit calendar",
    "Istoric apeluri" to "Call history",
    "Modificare istoric apeluri" to "Edit call history",
    "Stare telefon" to "Phone state",
    "Numere de telefon" to "Phone numbers",
    "Inițiere apeluri" to "Make phone calls",
    "Preluare apeluri" to "Answer phone calls",
    "Senzori corporali" to "Body sensors",
    "Senzori corporali în fundal" to "Background body sensors",
    "Recunoașterea activității fizice" to "Physical activity recognition",
    "Scanare dispozitive Bluetooth" to "Scan Bluetooth devices",
    "Conectare dispozitive Bluetooth" to "Connect Bluetooth devices",
    "Detectabilitate Bluetooth" to "Bluetooth discoverability",
    "Dispozitive Wi-Fi din apropiere" to "Nearby Wi-Fi devices",
    "Citire stocare partajată (vechi)" to "Read shared storage (legacy)",
    "Modificare stocare partajată (vechi)" to "Modify shared storage (legacy)",
    "Fotografii" to "Photos",
    "Videoclipuri" to "Videos",
    "Fișiere audio" to "Audio files",
    "Fotografii/video selectate" to "Selected photos/videos",
    "Trimitere notificări (nu citire)" to "Post notifications (not read them)",
    "Serviciu Accessibility activ" to "Active accessibility service",
    "Acces la notificări activ" to "Notification access enabled",
    "Administrator dispozitiv activ" to "Active device administrator",
    "Afișare peste alte aplicații" to "Display over other apps",
    "Permisiune de solicitare instalare APK" to "Permission to request APK installation",
    "Acces la toate fișierele" to "All-files access",
    "Acces la datele de utilizare" to "Usage access",
    "Un serviciu Accessibility poate observa sau interacționa cu interfața. Unele servicii legitime au nevoie de acest acces." to "An accessibility service can observe or interact with the interface. Some legitimate services need this access.",
    "Aplicația poate primi notificările afișate de sistem. Verifică dacă recunoști aplicația și motivul accesului." to "The app can receive notifications shown by Android. Check whether you recognize the app and why it has access.",
    "Administratorii dispozitivului pot avea drepturi speciale de administrare. Nu dezactiva un profil de serviciu sau de securitate fără să știi ce controlează." to "Device administrators can have special management rights. Do not disable a work or security profile without understanding what it controls.",
    "Permite afișarea de ferestre peste alte aplicații. Este folosit și legitim de unele aplicații; verifică dacă îl recunoști." to "Allows windows to appear over other apps. Some legitimate apps use this; check whether you recognize it.",
    "Aplicația poate solicita instalarea altor pachete. Această setare nu înseamnă că a instalat ceva fără acord." to "The app can request installation of other packages. This does not mean it installed anything without your consent.",
    "Aplicația poate gestiona o mare parte din fișierele partajate. Unele aplicații de fișiere sau backup au motive legitime; verifică dacă recunoști aplicația." to "The app can manage much of shared storage. File managers and backup apps may have legitimate reasons; check whether you recognize the app.",
    "Aplicația poate vedea informații despre utilizarea altor aplicații. Accesul poate fi legitim pentru control parental, automatizare sau monitorizare acceptată." to "The app can see information about other apps' usage. This may be legitimate for parental controls, automation or monitoring you have agreed to."
)

private fun translateScanLabel(label: String): String = scanLabelEnglish[label] ?: label

private fun launchSettings(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
}

private fun openAppDetails(context: Context, packageName: String) {
    launchSettings(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    )
}

private fun openSettingsFor(context: Context, item: SpecialAccessItem) {
    val intent = when (item.settingsTarget) {
        SettingsTarget.APP_DETAILS -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${item.packageName}"))
        SettingsTarget.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        SettingsTarget.NOTIFICATION_LISTENERS -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        SettingsTarget.DEVICE_SECURITY -> Intent(Settings.ACTION_SECURITY_SETTINGS)
        SettingsTarget.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${item.packageName}"))
        SettingsTarget.UNKNOWN_APP_SOURCES -> Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${item.packageName}"))
        SettingsTarget.ALL_FILES_ACCESS -> Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${item.packageName}"))
        SettingsTarget.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }
    launchSettings(context, intent)
}

private data class EducationEntry(val icon: ImageVector, val ro: List<String>, val en: List<String>)
private val educationEntries = listOf(
    EducationEntry(Icons.Filled.Smartphone, listOf("Cum funcționează telefonul", "Android", "Android este sistemul de operare al telefonului.", "Android coordonează hardware-ul și aplicațiile prin servicii de sistem.", "Ecranul principal este o interfață Android."), listOf("How your phone works", "Android", "Android is the phone's operating system.", "Android coordinates hardware and apps through system services.", "The home screen is an Android interface.")),
    EducationEntry(Icons.Filled.Security, listOf("Securitate și confidențialitate", "Blocarea ecranului", "Blocarea ecranului limitează accesul la telefon.", "Android verifică acreditările înainte de a permite accesul la sesiune.", "Un cod PIN poate debloca ecranul."), listOf("Security and privacy", "Screen lock", "Screen lock restricts access to the phone.", "Android verifies credentials before allowing session access.", "A PIN can unlock the screen.")),
    EducationEntry(Icons.Filled.Warning, listOf("Fraude și înșelătorii", "Phishing", "Phishingul este o tentativă de a obține date prin înșelăciune.", "Atacatorii imită servicii legitime pentru a determina divulgarea datelor.", "Un mesaj fals poate imita o bancă."), listOf("Fraud and scams", "Phishing", "Phishing is an attempt to obtain data through deception.", "Attackers impersonate legitimate services to induce disclosure.", "A fake message may impersonate a bank.")),
    EducationEntry(Icons.Filled.BatteryChargingFull, listOf("Baterie și autonomie", "Bateria", "Bateria stochează energia folosită de telefon.", "Celulele litiu-ion transformă energia chimică în energie electrică.", "Ecranul aprins consumă energie."), listOf("Battery and endurance", "Battery", "The battery stores energy used by the phone.", "Lithium-ion cells convert chemical energy into electrical energy.", "An illuminated screen uses energy.")),
    EducationEntry(Icons.Filled.Storage, listOf("Memorie și stocare", "Memoria RAM", "RAM este memoria temporară folosită de aplicații.", "RAM este volatilă; Android gestionează alocarea și eliberarea memoriei proceselor.", "O aplicație recentă poate rămâne în memorie."), listOf("Memory and storage", "RAM", "RAM is temporary memory used by apps.", "RAM is volatile; Android manages process memory allocation and reclamation.", "A recent app may remain in memory.")),
    EducationEntry(Icons.Filled.Apps, listOf("Aplicații și permisiuni", "Permisiunile aplicațiilor", "Permisiunile controlează accesul aplicațiilor la funcții și date.", "Android aplică reguli de acces, inclusiv permisiuni acordate în timpul utilizării.", "O aplicație foto poate cere acces la cameră."), listOf("Apps and permissions", "App permissions", "Permissions control app access to features and data.", "Android enforces access rules, including runtime permissions.", "A photo app may request camera access.")),
    EducationEntry(Icons.Filled.Wifi, listOf("Internet și conectivitate", "Wi-Fi", "Wi-Fi conectează telefonul la o rețea fără cablu.", "Wi-Fi transmite date prin unde radio conform standardelor IEEE 802.11.", "Telefonul se poate conecta la routerul de acasă."), listOf("Internet and connectivity", "Wi-Fi", "Wi-Fi connects the phone to a network wirelessly.", "Wi-Fi transmits data over radio using IEEE 802.11 standards.", "The phone can connect to a home router.")),
    EducationEntry(Icons.Filled.Notifications, listOf("Notificări", "Notificarea", "O notificare este o informare afișată de sistem sau aplicație.", "Android organizează notificările aplicațiilor în canale configurabile.", "Un calendar poate afișa un memento."), listOf("Notifications", "Notification", "A notification is a message displayed by the system or an app.", "Android organizes app notifications into configurable channels.", "A calendar can display a reminder.")),
    EducationEntry(Icons.Filled.Refresh, listOf("Sistem și actualizări", "Actualizările Android", "Actualizările modifică software-ul telefonului.", "Actualizările pot include remedieri de securitate și modificări ale componentelor sistemului.", "O actualizare poate corecta o eroare."), listOf("System and updates", "Android updates", "Updates change the phone's software.", "Updates can include security fixes and system component changes.", "An update may fix a bug.")),
    EducationEntry(Icons.Filled.Accessibility, listOf("Accesibilitate", "Dimensiunea textului", "Dimensiunea textului modifică mărimea literelor afișate.", "Android oferă scalare tipografică pe baza preferințelor utilizatorului.", "Un text mai mare poate fi mai ușor de citit."), listOf("Accessibility", "Text size", "Text size changes the size of displayed letters.", "Android provides font scaling based on user preferences.", "Larger text may be easier to read.")),
    EducationEntry(Icons.Filled.Settings, listOf("Setări avansate", "Opțiuni pentru dezvoltatori", "Aceste opțiuni sunt setări Android destinate în principal dezvoltatorilor.", "Ele includ instrumente de depanare, monitorizare și configurare a comportamentului sistemului.", "Depanarea USB permite comunicarea cu instrumente de dezvoltare."), listOf("Advanced settings", "Developer options", "These Android settings are mainly intended for developers.", "They include debugging, monitoring and system behavior controls.", "USB debugging enables communication with development tools.")),
    EducationEntry(Icons.Filled.MenuBook, listOf("Dicționar de termeni", "Cache", "Cache-ul păstrează temporar date pentru acces mai rapid.", "Cache-ul reutilizează rezultate sau resurse pentru a reduce operațiile repetate.", "Un browser poate păstra imagini deja încărcate."), listOf("Glossary", "Cache", "A cache temporarily stores data for faster access.", "A cache reuses results or resources to reduce repeated operations.", "A browser may retain previously loaded images."))
)

private data class LibraryLesson(val category: Int, val ro: List<String>, val en: List<String>)
private val libraryLessons = educationEntries.mapIndexed { index, entry -> LibraryLesson(index, entry.ro.drop(1), entry.en.drop(1)) } + listOf(
    LibraryLesson(0, listOf("Procesor", "Procesorul execută instrucțiunile aplicațiilor.", "Nucleele procesorului prelucrează operații, iar frecvența lor poate varia cu sarcina.", "Când deschizi o fotografie, procesorul ajută la decodarea ei."), listOf("Processor", "The processor executes app instructions.", "Processor cores execute operations and their frequency can vary with workload.", "When you open a photo, the processor helps decode it.")),
    LibraryLesson(0, listOf("Senzori", "Senzorii măsoară lucruri din jurul telefonului.", "Accelerometrul măsoară accelerația, iar giroscopul măsoară rotația.", "Rotirea telefonului poate schimba orientarea ecranului."), listOf("Sensors", "Sensors measure things around the phone.", "An accelerometer measures acceleration and a gyroscope measures rotation.", "Rotating the phone can change screen orientation.")),
    LibraryLesson(1, listOf("Criptare", "Criptarea transformă datele într-o formă greu de citit fără cheia potrivită.", "Android folosește criptarea bazată pe fișiere pe dispozitivele moderne compatibile.", "Fotografiile stocate pot fi protejate prin criptarea dispozitivului."), listOf("Encryption", "Encryption transforms data into a form difficult to read without the correct key.", "Android uses file-based encryption on compatible modern devices.", "Stored photos can be protected by device encryption.")),
    LibraryLesson(1, listOf("Autentificare în doi pași", "Identitatea este verificată prin două etape.", "Factorii independenți pot reduce riscul asociat compromiterii unei parole.", "După parolă, un serviciu poate solicita confirmarea pe telefon."), listOf("Two-step verification", "Identity is checked in two steps.", "Independent factors can reduce the risk of a compromised password.", "After a password, a service may request confirmation on your phone.")),
    LibraryLesson(2, listOf("Smishing", "Smishingul este phishing prin mesaje text.", "Mesajele pot imita expeditori legitimi și pot conține linkuri înșelătoare.", "Un SMS fals poate pretinde că un colet așteaptă plata unei taxe."), listOf("Smishing", "Smishing is phishing through text messages.", "Messages may impersonate legitimate senders and contain deceptive links.", "A fake SMS may claim a parcel requires a fee.")),
    LibraryLesson(2, listOf("Vishing", "Vishingul este o înșelătorie prin apeluri vocale.", "Identitatea afișată a apelantului poate fi falsificată.", "Un apelant poate pretinde că reprezintă banca."), listOf("Vishing", "Vishing is a scam using voice calls.", "Caller ID can be spoofed.", "A caller may pretend to represent a bank.")),
    LibraryLesson(3, listOf("Capacitate (mAh)", "mAh este o unitate pentru cantitatea de sarcină electrică a bateriei.", "Energia în Wh depinde atât de capacitatea în Ah, cât și de tensiune.", "Două baterii cu aceeași capacitate pot avea autonomii diferite în telefoane diferite."), listOf("Capacity (mAh)", "mAh is a unit of battery electric charge capacity.", "Energy in Wh depends on both capacity in Ah and voltage.", "Two batteries with equal capacity can yield different runtimes in different phones.")),
    LibraryLesson(3, listOf("Cicluri de încărcare", "Un ciclu echivalent înseamnă utilizarea cumulată a unei capacități complete.", "Uzura celulelor depinde și de temperatură, timp și condițiile de încărcare.", "Două utilizări de câte 50% însumează aproximativ un ciclu."), listOf("Charge cycles", "An equivalent cycle means cumulative use of one full capacity.", "Cell aging also depends on temperature, time and charging conditions.", "Two uses of 50% add up to approximately one cycle.")),
    LibraryLesson(4, listOf("Memorie internă", "Memoria internă păstrează aplicații și fișiere chiar după oprirea telefonului.", "Memoria flash nevolatilă stochează date fără alimentare continuă.", "O fotografie rămâne salvată după repornire."), listOf("Internal storage", "Internal storage retains apps and files even when the phone is off.", "Nonvolatile flash memory stores data without continuous power.", "A photo remains saved after restarting.")),
    LibraryLesson(4, listOf("Memorie cache", "Cache-ul păstrează copii temporare ale datelor folosite frecvent.", "Reutilizarea datelor reduce accesările repetate ale sursei originale.", "O aplicație poate reutiliza miniaturile fotografiilor."), listOf("Cache memory", "A cache keeps temporary copies of frequently used data.", "Reusing data reduces repeated access to the original source.", "An app may reuse photo thumbnails.")),
    LibraryLesson(5, listOf("APK", "Un APK este un pachet de instalare pentru aplicații Android.", "Pachetul conține cod, resurse și un manifest; Android verifică semnătura la instalare.", "O aplicație distribuită direct poate veni ca fișier APK."), listOf("APK", "An APK is an Android app installation package.", "The package contains code, resources and a manifest; Android verifies its signature during installation.", "A directly distributed app may come as an APK file.")),
    LibraryLesson(5, listOf("Procese în fundal", "Unele aplicații pot efectua activități fără a fi afișate pe ecran.", "Android limitează execuția în fundal în funcție de versiune și tipul activității.", "O aplicație de muzică poate continua redarea când ecranul este stins."), listOf("Background processes", "Some apps can perform activities without being displayed.", "Android restricts background execution depending on version and activity type.", "A music app may continue playback when the screen is off.")),
    LibraryLesson(6, listOf("Bluetooth", "Bluetooth conectează dispozitive apropiate fără cablu.", "Bluetooth folosește unde radio în banda de 2,4 GHz și include moduri cu consum redus.", "Căștile wireless primesc sunet de la telefon."), listOf("Bluetooth", "Bluetooth connects nearby devices wirelessly.", "Bluetooth uses radio waves in the 2.4 GHz band and includes low-energy modes.", "Wireless headphones receive audio from the phone.")),
    LibraryLesson(6, listOf("NFC", "NFC permite comunicarea fără fir la distanțe foarte mici.", "Tehnologia utilizează cuplaj electromagnetic la 13,56 MHz.", "Un telefon compatibil poate comunica cu un terminal de plată apropiat."), listOf("NFC", "NFC enables wireless communication over very short distances.", "The technology uses electromagnetic coupling at 13.56 MHz.", "A compatible phone can communicate with a nearby payment terminal.")),
    LibraryLesson(7, listOf("Canale de notificări", "Canalele grupează notificările unei aplicații după tip.", "Android permite configurarea importanței canalelor începând cu Android 8.", "O aplicație poate separa mesajele de promoții."), listOf("Notification channels", "Channels group an app's notifications by type.", "Android supports configurable channel importance starting with Android 8.", "An app may separate messages from promotions.")),
    LibraryLesson(7, listOf("Notificări silențioase", "Aceste notificări pot apărea fără sunet.", "Comportamentul depinde de importanța canalului și setările sistemului.", "O informare meteo poate apărea fără alertă sonoră."), listOf("Silent notifications", "These notifications may appear without sound.", "Behavior depends on channel importance and system settings.", "A weather update may appear without an audible alert.")),
    LibraryLesson(8, listOf("Actualizări de securitate", "Aceste actualizări corectează probleme de securitate ale software-ului.", "Remedierile pot viza componente Android, nucleul sistemului sau componente ale producătorului.", "O actualizare poate remedia o vulnerabilitate dintr-o componentă multimedia."), listOf("Security updates", "These updates fix software security issues.", "Fixes may target Android components, the kernel or manufacturer components.", "An update may fix a vulnerability in a media component.")),
    LibraryLesson(8, listOf("Firmware", "Firmware-ul este software care controlează componentele dispozitivului.", "Poate include cod pentru modem, pornire și alte subsisteme hardware.", "O actualizare poate modifica software-ul modemului."), listOf("Firmware", "Firmware is software that controls device components.", "It may include code for the modem, boot process and other hardware subsystems.", "An update may change modem software.")),
    LibraryLesson(9, listOf("TalkBack", "TalkBack citește și descrie elementele interfeței.", "Cititorul de ecran utilizează informații de accesibilitate oferite de aplicații.", "Un buton poate fi anunțat vocal când primește focalizarea."), listOf("TalkBack", "TalkBack reads and describes interface elements.", "The screen reader uses accessibility information provided by apps.", "A button may be spoken aloud when it receives focus.")),
    LibraryLesson(9, listOf("Mărirea ecranului", "Mărirea ecranului afișează o zonă a interfeței la scară mai mare.", "Sistemul poate mări imaginea fără a modifica dimensiunile originale ale elementelor.", "Un detaliu mic dintr-o imagine poate deveni mai vizibil."), listOf("Screen magnification", "Magnification displays an area of the interface at a larger scale.", "The system can enlarge the image without changing original element dimensions.", "A small detail in an image may become more visible.")),
    LibraryLesson(10, listOf("Depanare USB", "Depanarea USB permite comunicarea cu instrumente de dezvoltare.", "ADB comunică cu dispozitivul printr-un serviciu de depanare și mecanisme de autorizare.", "Un dezvoltator poate consulta jurnalele propriei aplicații."), listOf("USB debugging", "USB debugging enables communication with development tools.", "ADB communicates with the device through a debugging service and authorization mechanisms.", "A developer can inspect logs from their own app.")),
    LibraryLesson(10, listOf("Animații", "Animațiile creează tranziții vizuale între elemente.", "Scările de animație pot modifica durata unor tranziții Android.", "Deschiderea unei ferestre poate fi însoțită de o tranziție."), listOf("Animations", "Animations create visual transitions between elements.", "Animation scales can change the duration of some Android transitions.", "Opening a window may include a transition.")),
    LibraryLesson(0, listOf("Ecran tactil", "Ecranul tactil afișează imagini și detectează atingerea.", "Majoritatea telefoanelor folosesc senzori capacitivi care detectează modificări ale câmpului electric.", "Când mărești o fotografie cu două degete, ecranul detectează ambele atingeri."), listOf("Touchscreen", "A touchscreen displays images and detects touch.", "Most phones use capacitive sensors that detect changes in an electric field.", "When you zoom into a photo with two fingers, the screen detects both touches.")),
    LibraryLesson(0, listOf("Camera foto", "Camera transformă lumina în imagini digitale.", "Senzorul de imagine măsoară lumina, iar procesorul prelucrează semnalul.", "Într-o cameră întunecată, fotografia poate avea mai mult zgomot vizual."), listOf("Camera", "A camera converts light into digital images.", "The image sensor measures light and the processor processes the signal.", "In a dark room, a photo may have more visual noise.")),
    LibraryLesson(0, listOf("Microfon", "Microfonul transformă sunetele în semnale electrice.", "Microfoanele MEMS folosesc structuri microscopice sensibile la presiunea acustică.", "În timpul unui apel, vocea ta este captată de microfon."), listOf("Microphone", "A microphone converts sound into electrical signals.", "MEMS microphones use microscopic structures sensitive to acoustic pressure.", "During a call, your voice is captured by the microphone.")),
    LibraryLesson(1, listOf("Biometrie", "Biometria folosește caracteristici fizice pentru verificarea identității.", "Sistemul compară caracteristici măsurate cu un model biometric înregistrat; precizia diferă între tehnologii.", "Un senzor de amprentă poate permite deblocarea telefonului."), listOf("Biometrics", "Biometrics uses physical characteristics to verify identity.", "The system compares measured features with an enrolled biometric template; accuracy varies by technology.", "A fingerprint sensor may unlock the phone.")),
    LibraryLesson(1, listOf("Parolă și PIN", "Parola și PIN-ul sunt secrete folosite pentru verificarea accesului.", "Un PIN folosește cifre, iar o parolă poate include mai multe tipuri de caractere; sistemele pot limita încercările.", "După repornire, telefonul poate solicita PIN-ul în locul amprentei."), listOf("Password and PIN", "Passwords and PINs are secrets used to verify access.", "A PIN uses digits, while a password may include more character types; systems can limit attempts.", "After restarting, a phone may request a PIN instead of a fingerprint.")),
    LibraryLesson(2, listOf("Coduri QR frauduloase", "Un cod QR poate ascunde o adresă către o pagină înșelătoare.", "Codul reprezintă date, nu o garanție a autenticității destinației.", "Un autocolant fals poate înlocui codul de plată de pe un afiș."), listOf("Fraudulent QR codes", "A QR code can conceal an address leading to a deceptive page.", "The code represents data, not a guarantee of the destination's authenticity.", "A fake sticker may replace a payment code on a sign.")),
    LibraryLesson(2, listOf("Deepfake", "Un deepfake este un material audio sau vizual generat ori modificat pentru a imita o persoană.", "Modelele generative pot sintetiza vocea și aspectul unei persoane din exemple.", "O înregistrare falsă poate imita vocea unei persoane cunoscute."), listOf("Deepfake", "A deepfake is audio or visual material generated or altered to imitate a person.", "Generative models can synthesize a person's voice and appearance from examples.", "A fake recording may imitate a familiar person's voice.")),
    LibraryLesson(3, listOf("Încărcare rapidă", "Încărcarea rapidă permite transferul energiei la o putere mai mare în condiții compatibile.", "Telefonul și încărcătorul pot negocia tensiunea și curentul; puterea variază cu temperatura și nivelul bateriei.", "Încărcarea poate încetini când bateria se apropie de 100%."), listOf("Fast charging", "Fast charging transfers energy at higher power under compatible conditions.", "The phone and charger may negotiate voltage and current; power varies with temperature and battery level.", "Charging may slow as the battery approaches 100%.")),
    LibraryLesson(3, listOf("Degradarea bateriei", "În timp, bateria poate stoca mai puțină energie decât atunci când era nouă.", "Reacțiile chimice secundare reduc capacitatea disponibilă și pot crește rezistența internă.", "Un telefon vechi poate avea autonomie mai mică la aceeași utilizare."), listOf("Battery aging", "Over time, a battery may store less energy than when new.", "Secondary chemical reactions reduce available capacity and may increase internal resistance.", "An older phone may have shorter runtime under the same use.")),
    LibraryLesson(4, listOf("Card microSD", "Un card microSD este un suport de stocare detașabil pentru telefoanele compatibile.", "Cardul folosește memorie flash, iar viteza depinde de card și de interfața dispozitivului.", "Fotografiile pot fi salvate pe card dacă telefonul și aplicația permit."), listOf("microSD card", "A microSD card is removable storage for compatible phones.", "The card uses flash memory, and speed depends on the card and device interface.", "Photos may be saved to the card if the phone and app support it.")),
    LibraryLesson(4, listOf("Memorie virtuală", "Memoria virtuală permite sistemului să gestioneze memoria disponibilă aplicațiilor.", "Android poate utiliza compresie în RAM prin zRAM; unele dispozitive folosesc și stocarea pentru extensii de memorie.", "O funcție numită RAM Plus poate utiliza mecanisme diferite în funcție de model."), listOf("Virtual memory", "Virtual memory lets the system manage memory available to apps.", "Android can use compressed RAM through zRAM; some devices also use storage for memory extensions.", "A feature called RAM Plus may use different mechanisms depending on the model.")),
    LibraryLesson(4, listOf("Copii de siguranță (Backup)", "O copie separată a datelor pentru recuperare.", "Backup local sau în cloud, diferit de sincronizare.", "O fotografie poate exista în două copii independente."), listOf("Backups", "A separate copy of data for recovery.", "Local or cloud backup, distinct from sync.", "A photo may exist in two independent copies.")),
    LibraryLesson(5, listOf("Aplicații de sistem", "Aplicațiile de sistem sunt furnizate împreună cu software-ul telefonului.", "Unele sunt instalate în partiții de sistem și pot avea privilegii speciale, în funcție de configurație.", "Aplicația Setări este de obicei o aplicație de sistem."), listOf("System apps", "System apps are supplied with the phone software.", "Some are installed in system partitions and may have special privileges depending on configuration.", "The Settings app is usually a system app.")),
    LibraryLesson(5, listOf("Dezinstalare", "Dezinstalarea elimină o aplicație de pe dispozitiv pentru utilizatorul respectiv.", "Android gestionează pachetul și datele private; fișierele partajate sau datele online pot rămâne.", "Ștergerea unei aplicații de mesagerie nu înseamnă automat ștergerea contului online."), listOf("Uninstallation", "Uninstallation removes an app from the device for the relevant user.", "Android manages the package and private data; shared files or online data may remain.", "Removing a messaging app does not automatically delete its online account.")),
    LibraryLesson(6, listOf("GPS", "GPS ajută telefonul să determine poziția folosind semnale de la sateliți.", "Receptorul estimează poziția din timpii de propagare ai semnalelor; telefoanele pot combina mai multe sisteme GNSS.", "O hartă poate afișa poziția telefonului în aer liber."), listOf("GPS", "GPS helps a phone determine its location using satellite signals.", "The receiver estimates position from signal travel times; phones may combine multiple GNSS systems.", "A map may display the phone's position outdoors.")),
    LibraryLesson(6, listOf("Date mobile", "Datele mobile conectează telefonul la internet prin rețeaua operatorului.", "Modemul comunică cu stații de bază prin tehnologii precum LTE sau 5G.", "Un videoclip poate fi redat în autobuz fără Wi-Fi."), listOf("Mobile data", "Mobile data connects a phone to the internet through a carrier network.", "The modem communicates with base stations through technologies such as LTE or 5G.", "A video may play on a bus without Wi-Fi.")),
    LibraryLesson(6, listOf("Hotspot", "Un hotspot permite altor dispozitive să folosească o conexiune a telefonului.", "Telefonul poate funcționa ca punct de acces Wi-Fi și poate partaja conexiunea mobilă.", "Un laptop poate accesa internetul prin hotspotul telefonului."), listOf("Hotspot", "A hotspot lets other devices use a phone's connection.", "The phone can act as a Wi-Fi access point and share its mobile connection.", "A laptop may access the internet through the phone's hotspot.")),
    LibraryLesson(6, listOf("DNS", "DNS traduce numele site-urilor în adrese utilizabile de rețea.", "Rezolvarea DNS consultă servere și poate utiliza rezultate memorate temporar.", "Când introduci numele unui site, DNS ajută la găsirea adresei sale."), listOf("DNS", "DNS translates website names into addresses usable by the network.", "DNS resolution queries servers and may use cached results.", "When you enter a website name, DNS helps find its address.")),
    LibraryLesson(7, listOf("Notificări push", "Notificările push pot informa telefonul despre evenimente de la un serviciu online.", "Un serviciu de mesagerie push poate livra date către aplicații fără interogări permanente din partea lor.", "O aplicație poate anunța sosirea unui mesaj nou."), listOf("Push notifications", "Push notifications can inform a phone about events from an online service.", "A push messaging service can deliver data to apps without constant polling by them.", "An app may announce a new message.")),
    LibraryLesson(8, listOf("Google Play Services", "Google Play Services oferă funcții comune aplicațiilor pe dispozitivele compatibile.", "Componenta oferă interfețe pentru servicii precum localizarea și autentificarea.", "O aplicație poate folosi serviciile Google pentru autentificare."), listOf("Google Play services", "Google Play services provides shared features to apps on compatible devices.", "The component provides APIs for services such as location and authentication.", "An app may use Google services for sign-in.")),
    LibraryLesson(8, listOf("Revenirea la setările din fabrică", "Resetare completă: elimină datele personale locale.", "Diferă de repornire și de resetarea anumitor setări; implică protecția FRP și copii de siguranță.", "Un telefon poate reveni la configurarea inițială."), listOf("Factory reset", "Factory reset removes local personal data.", "It differs from restart and selected settings reset; FRP and backups matter.", "A phone can return to initial setup.")),
    LibraryLesson(9, listOf("Subtitrări", "Subtitrările afișează text asociat conținutului audio.", "Unele funcții folosesc recunoașterea automată a vorbirii, în funcție de dispozitiv și limbă.", "Un videoclip poate fi urmărit cu textul dialogului pe ecran."), listOf("Captions", "Captions display text associated with audio content.", "Some features use automatic speech recognition, depending on device and language.", "A video can be watched with dialogue text on screen.")),
    LibraryLesson(10, listOf("Bootloader", "Bootloaderul este software-ul care pregătește pornirea sistemului.", "Pe dispozitivele compatibile, pornirea verificată controlează integritatea componentelor încărcate.", "La pornire, telefonul verifică și încarcă software-ul necesar sistemului."), listOf("Bootloader", "The bootloader is software that prepares the system to start.", "On compatible devices, verified boot checks the integrity of loaded components.", "At startup, the phone checks and loads software needed by the system."))
)

private data class DetailedLesson(val ro: List<String>, val en: List<String>)
private val detailedLessons = mapOf(
    "Copii de siguranță (Backup)" to DetailedLesson(listOf("O copie de siguranță (backup) este o copie a datelor păstrată separat de original, pentru a putea recupera informațiile dacă telefonul se pierde, se defectează sau este resetat.\n\nImaginează-ți o fotografie de familie pe care o păstrezi în două albume aflate în locuri diferite: dacă unul se pierde, celălalt poate rămâne disponibil.", "O copie locală poate fi păstrată pe un calculator sau pe o memorie externă. O copie în cloud înseamnă date stocate pe serverele unui serviciu online, accesibile printr-un cont. O copie nu este același lucru cu sincronizarea: sincronizarea poate transmite și modificări sau ștergeri între dispozitive. Unele servicii păstrează versiuni anterioare, dar nu toate.\n\nCopia are valoare numai dacă datele necesare au fost incluse, sunt accesibile și pot fi restaurate. Copierea fotografiilor nu înseamnă salvarea conversațiilor, setărilor sau tuturor datelor aplicațiilor. Criptarea transformă datele astfel încât citirea lor necesită cheia corespunzătoare.", "De exemplu, o fotografie este copiată pe calculator și într-un cont online. Dacă originalul dispare din memoria telefonului, o copie independentă, intactă și accesibilă poate permite recuperarea. Dacă ștergerea se propagă prin sincronizare, copia online poate să nu mai fie disponibilă; copia locală separată poate avea atunci o importanță deosebită.", "Un backup este un ansamblu de date și eventual metadate (informații despre fișiere și organizarea lor) păstrate pentru restaurarea ulterioară. Poate fi complet pentru un anumit set de date sau parțial. O copie completă a fișierelor accesibile utilizatorului nu echivalează cu o imagine completă a sistemului Android.", "Android izolează datele private ale aplicațiilor, iar mecanismele oficiale de backup respectă regulile sistemului, ale aplicațiilor și ale producătorului. Datele de autentificare, aplicațiile bancare, conversațiile și fișierele protejate pot avea proceduri proprii. Restaurarea depinde de compatibilitatea versiunilor, de format, de integritatea copiei și de cheile sau conturile necesare. O copie criptată fără cheia corectă poate fi inutilizabilă. Sincronizarea urmărește menținerea datelor în concordanță, în timp ce un backup independent poate păstra o stare anterioară.", "De exemplu, un telefon conține 1.000 de fotografii și conversații într-o aplicație de mesagerie. Copierea celor 1.000 de fotografii pe un suport extern salvează acel set de fișiere, dar nu demonstrează salvarea conversațiilor. O copie separată realizată de aplicația de mesagerie poate permite restaurarea lor, în condițiile impuse de aplicație. Numărul fișierelor și accesibilitatea unor exemple pot oferi indicii despre copie, fără să garanteze integritatea întregului backup."), listOf("A backup is a copy of data kept separately from the original so information may be recovered if a phone is lost, damaged or reset.\n\nImagine a family photograph kept in two albums in different places: if one is lost, the other may remain available.", "A local copy can be stored on a computer or external storage. A cloud copy means data stored on an online service's servers and accessed through an account. A copy is not the same as synchronization: sync can propagate changes and deletions between devices. Some services retain previous versions, but not all do.\n\nA backup is useful only if the required data was included, is accessible and can be restored. Copying photos does not mean saving conversations, settings or all app data. Encryption transforms data so the corresponding key is needed to read it.", "For example, a photo is copied to a computer and an online account. If the original disappears from the phone's storage, an independent, intact and accessible copy may allow recovery. If deletion propagates through sync, the online copy may no longer be available; the separate local copy may then be especially important.", "A backup is a collection of data and possibly metadata (information about files and their organization) retained for later restoration. It may be complete for a particular data set or partial. A complete copy of user-accessible files is not equivalent to a full image of the Android system.", "Android isolates private app data, and official backup mechanisms follow system, app and manufacturer rules. Authentication credentials, banking apps, conversations and protected files may have their own procedures. Restoration depends on version compatibility, format, backup integrity and required keys or accounts. An encrypted copy without the correct key may be unusable. Synchronization aims to keep data consistent, whereas an independent backup may retain an earlier state.", "For example, a phone holds 1,000 photos and conversations in a messaging app. Copying all 1,000 photos to external storage saves that file set but does not demonstrate that conversations were backed up. A separate messaging-app backup may allow restoration under that app's requirements. File counts and the accessibility of sample files can provide evidence about a copy without guaranteeing the integrity of the entire backup.")),
    "Revenirea la setările din fabrică" to DetailedLesson(listOf("Revenirea la setările din fabrică, numită și resetare completă, readuce telefonul la starea de configurare inițială prin eliminarea datelor personale din memoria internă. Nu este același lucru cu repornirea.\n\nImaginează-ți o locuință mobilată pe care o eliberezi pentru un nou locatar: clădirea rămâne, dar obiectele personale sunt scoase.", "Repornirea închide și pornește din nou sistemul fără a șterge datele personale. Resetarea anumitor setări readuce doar opțiunile vizate la valorile implicite. Resetarea completă elimină aplicațiile instalate, fotografiile și fișierele locale, conturile de pe telefon și setările personale. Android și actualizările sistemului rămân, în general; telefonul nu revine neapărat la versiunea Android din ziua cumpărării. Copiile online deja salvate nu sunt șterse prin resetarea telefonului. Cardurile microSD și profilurile eSIM pot fi tratate diferit, în funcție de model și de opțiunile alese.\n\nO copie de siguranță este o copie a datelor păstrată separat. Nu toate aplicațiile și fișierele sunt incluse automat. Datele locale fără o copie pot fi pierdute definitiv.", "Un telefon poate conține fotografii, aplicații și conturi. Dacă a fost preluat de la alt proprietar, poate conține și contul acestuia. După o resetare completă autorizată, aceste date nu mai sunt disponibile local, iar telefonul pornește configurarea inițială. Dacă protecția dispozitivului cere contul Google sincronizat anterior, proprietarul autorizat trebuie să îl confirme. Resetarea nu dovedește că telefonul nu poate fi monitorizat.", "Resetarea completă elimină datele și configurația utilizatorului din spațiul de stocare destinat acestora. Nu reprezintă, în mod obișnuit, o reinstalare a firmware-ului, adică a software-ului care controlează componentele telefonului.", "Pe dispozitivele moderne cu criptare, resetarea implică eliminarea datelor utilizatorului și a cheilor de criptare asociate, în funcție de implementare. Partițiile sistemului, adică zonele logice rezervate sistemului de operare, rămân de regulă intacte. Factory Reset Protection (FRP) este protecția împotriva folosirii neautorizate după resetare: în anumite condiții Android poate cere blocarea ecranului sau autentificarea într-un cont Google sincronizat anterior. FRP nu este o eroare și nu trebuie ocolită.\n\nDatele sincronizate online rămân supuse securității contului respectiv. O resetare poate elimina multe aplicații nedorite, dar nu remediază neapărat un firmware compromis, un cont accesat de altcineva sau reinstalarea unei aplicații nesigure din backup.", "De exemplu, o fotografie locală fără copie se pierde după resetare, în timp ce o fotografie deja salvată în contul online poate fi recuperată după autentificare. Un telefon resetat poate rămâne blocat de FRP dacă fostul proprietar nu a finalizat transferul autorizat. În caz de suspiciune de monitorizare, resetarea poate distruge dovezi și nu certifică absența urmăririi."), listOf("A factory reset returns the phone to initial setup by removing personal data from internal storage. It is not the same as restarting.\n\nImagine clearing a furnished home for a new resident: the building remains, but personal belongings are removed.", "Restarting shuts down and starts the system again without erasing personal data. Resetting selected settings restores only the targeted options to defaults. A factory reset removes downloaded apps, local photos and files, accounts on the phone and personal settings. Android and installed system updates generally remain; the phone does not necessarily return to the Android version it had when purchased. Existing online copies are not erased by resetting the phone. microSD cards and eSIM profiles may be handled differently depending on the device and selected options.\n\nA backup is a separate copy of data. Not all apps and files are automatically included. Local data without a copy may be permanently lost.", "A phone may contain photos, apps and accounts. If transferred from another owner, it may also contain that owner's account. After an authorized factory reset, these data are no longer available locally and initial setup begins. If device protection requires a previously synced Google account, the authorized owner must verify it. Resetting does not prove that the phone cannot be monitored.", "A factory reset removes user data and configuration from the storage allocated to them. It does not normally reinstall firmware, the software that controls the phone's components.", "On modern encrypted devices, reset involves removing user data and associated encryption keys, depending on implementation. System partitions, logical storage areas reserved for the operating system, generally remain intact. Factory Reset Protection (FRP) protects against unauthorized use after reset: under certain conditions Android may require screen-lock credentials or sign-in to a previously synced Google account. FRP is not an error and should not be bypassed.\n\nOnline synchronized data remains subject to account security. A reset can remove many unwanted apps but may not remedy compromised firmware, unauthorized account access or restoration of an unsafe app from backup.", "For example, a local photo without a backup is lost after reset, whereas a photo already backed up online may be recovered after signing in. A reset phone may remain FRP-locked if its previous owner has not completed an authorized transfer. If monitoring is suspected, resetting may destroy evidence and cannot certify that tracking is absent.")),
    "Opțiuni pentru dezvoltatori" to DetailedLesson(listOf("Opțiunile pentru dezvoltatori sunt setări Android destinate în principal construirii, testării și diagnosticării aplicațiilor.", "Imaginează-ți atelierul unui mecanic: instrumentele de măsurare au scopuri diferite de comenzile folosite în timpul unei călătorii. Aceste opțiuni pot afișa informații despre funcționarea telefonului sau pot modifica anumite comportamente pentru testare, la fel cum instrumentele din atelier ajută la observarea unui mecanism. Nu reprezintă un mod care face automat telefonul mai rapid. Unele opțiuni schimbă doar aspectul, altele influențează comunicarea cu instrumente externe. Efectele diferă între modele și versiuni.", "Un creator de aplicații poate observa cum se comportă o fereastră atunci când tranziția ei durează mai mult. Este asemănător cu urmărirea unei filmări cu încetinitorul pentru a înțelege o mișcare.", "Opțiunile pentru dezvoltatori reunesc instrumente de diagnosticare și configurare. Diagnosticarea înseamnă observarea comportamentului pentru a înțelege o problemă, nu repararea automată a acesteia.", "Unele setări afectează afișarea, altele colectarea informațiilor de diagnostic sau comunicarea cu instrumente de dezvoltare. Disponibilitatea și efectele depind de implementarea Android și de producător. Simpla afișare sau activare a categoriei nu acordă automat aplicațiilor drepturi suplimentare. Activarea depanării USB și schimbarea stării bootloaderului (componentă de pornire a sistemului) sunt operații distincte. Fiecare opțiune are propriul efect. Unele modificări pot afecta stabilitatea, consumul sau protecția datelor; altele schimbă numai prezentarea.", "Un dezvoltator poate compara două afișări ale aceleiași aplicații pentru a observa dacă elementele se suprapun în timpul unei tranziții. Rezultatul descrie comportamentul observat în condițiile testului, nu performanța generală a telefonului."), listOf("Developer options are Android settings mainly intended for building, testing and diagnosing apps.", "Imagine a mechanic's workshop: measuring instruments serve different purposes from controls used during a journey. These options may show information about phone behavior or change certain behaviors for testing, just as workshop instruments help observe a mechanism. They are not a mode that automatically makes a phone faster. Some options change appearance while others affect communication with external tools. Effects vary by model and version.", "An app creator may observe a window when its transition takes longer. This resembles watching slow-motion footage to understand movement.", "Developer options bring together diagnostic and configuration tools. Diagnosis means observing behavior to understand a problem, not automatically fixing it.", "Some settings affect display, others diagnostic information or communication with development tools. Availability and effects depend on Android implementation and manufacturer. Merely exposing or enabling the category does not automatically grant apps additional privileges. Enabling USB debugging and changing the state of the bootloader (a system startup component) are separate operations. Each option has its own effect. Some changes may affect stability, power consumption or data protection; others only change presentation.", "A developer may compare two displays of the same app to see whether elements overlap during a transition. The result describes behavior under test conditions, not overall phone performance.")),
    "Depanare USB" to DetailedLesson(listOf("Depanarea USB permite comunicarea telefonului cu instrumente de dezvoltare de pe un calculator prin USB.", "Imaginează-ți un aparat conectat la un instrument de diagnostic dintr-un atelier. Un cablu USB poate servi la încărcare sau transfer de fișiere. Depanarea este o funcție diferită, care permite anumite operații de testare și diagnostic. Calculatorul poate primi informații despre comportamentul unei aplicații. Această comunicare poate avea acces mai larg decât transferul obișnuit de fotografii și este supusă autorizării.", "Un creator de aplicații poate consulta mesaje de diagnostic pentru a înțelege de ce propria aplicație s-a închis neașteptat. Telefonul și calculatorul îndeplinesc roluri diferite: unul execută aplicația, celălalt ajută la observarea ei.", "Android Debug Bridge, prescurtat ADB, este un sistem de comunicare între instrumentele de dezvoltare și dispozitiv. Depanarea USB este una dintre modalitățile prin care această comunicare poate avea loc.", "Pe dispozitivele moderne, autorizarea calculatorului folosește mecanisme bazate pe chei criptografice, adică informații matematice care permit verificarea identității calculatorului autorizat. Accesul efectiv depinde de versiune, configurație și drepturile serviciului de depanare. ADB nu înseamnă automat acces root, adică drepturi administrative de nivel înalt în sistem. Un calculator autorizat poate efectua operații precum instalarea unor aplicații, consultarea informațiilor de diagnostic sau executarea unor comenzi în limitele drepturilor ADB. Autorizarea poate fi memorată, astfel încât reconectarea să nu solicite mereu o confirmare nouă. Blocarea ecranului nu garantează întreruperea unei sesiuni deja autorizate. Încărcarea obișnuită nu necesită depanare USB.", "Un jurnal de diagnostic poate conține ora unui eveniment și descrierea unei erori. Un dezvoltator poate corela închiderea aplicației cu mesajele disponibile. Accesul la jurnale și date este limitat de regulile sistemului."), listOf("USB debugging enables communication between a phone and development tools on a computer over USB.", "Imagine a device connected to a diagnostic instrument in a workshop. A USB cable can charge a phone or transfer files. Debugging is a different function allowing certain testing and diagnostic operations. A computer may receive information about app behavior. This communication may have broader access than ordinary photo transfer and is subject to authorization.", "An app creator may inspect diagnostic messages to understand why their own app closed unexpectedly. The phone runs the app while the computer helps observe it.", "Android Debug Bridge, abbreviated ADB, is a communication system between development tools and a device. USB debugging is one way this communication can take place.", "On modern devices, computer authorization uses cryptographic key mechanisms, mathematical information used to verify the identity of the authorized computer. Actual access depends on version, configuration and debugging service privileges. ADB does not automatically mean root access, or high-level administrative privileges in the system. An authorized computer may install apps, inspect diagnostic information or execute commands within ADB privileges. Authorization may be remembered, so reconnecting does not always require fresh confirmation. Locking the screen does not guarantee termination of an already authorized session. Ordinary charging does not require USB debugging.", "A diagnostic log may contain an event time and error description. A developer can correlate an app closure with available messages. Access to logs and data is limited by system rules.")),
    "Animații" to DetailedLesson(listOf("Animațiile telefonului sunt treceri vizuale între diferite stări ale interfeței.", "Imaginează-ți o ușă care se deschide treptat în loc să apară brusc deschisă. Când deschizi o fereastră, aceasta poate crește, aluneca sau apărea treptat. Mișcarea ajută uneori la înțelegerea legăturii dintre ecrane. Durata animației este diferită de timpul necesar telefonului pentru a încărca informațiile. Unele aplicații folosesc propriile animații.", "O fotografie poate apărea printr-o tranziție de o jumătate de secundă. Dacă tranziția durează mai puțin, fotografia poate părea că se deschide mai repede, chiar dacă citirea fișierului durează la fel.", "Android oferă factori de scalare pentru anumite animații ale ferestrelor, tranzițiilor și animațiilor realizate prin mecanisme software numite animatori. Un factor poate modifica durata unei animații care respectă setarea respectivă.", "Durata unei animații și rata de reîmprospătare a ecranului sunt lucruri distincte. Prima descrie timpul mișcării, iar a doua numărul de actualizări ale afișajului într-o secundă. O animație mai scurtă poate reduce durata unei tranziții, dar nu mărește puterea procesorului și nu accelerează automat citirea fișierelor, conexiunea la internet sau calculele. Unele animații se desfășoară simultan cu încărcarea, deci duratele nu se adună obligatoriu. Reducerea mișcării poate fi utilă și pentru confortul vizual.", "Într-un model ideal, o animație de 400 milisecunde durează 200 milisecunde la factorul 0,5 și 800 la factorul 2. Aceste valori descriu doar animația, nu durata totală a deschiderii unei aplicații."), listOf("Phone animations are visual transitions between different interface states.", "Imagine a door opening gradually instead of suddenly appearing open. When a window opens, it may grow, slide or fade in. Motion sometimes helps explain relationships between screens. Animation duration differs from the time needed to load information. Some apps use their own animations.", "A photo may appear through a half-second transition. A shorter transition may make it seem to open faster even if reading the file takes the same time.", "Android provides scaling factors for certain window animations, transitions and animations created through software mechanisms called animators. A factor can change the duration of an animation that respects that setting.", "Animation duration and screen refresh rate are distinct. The former describes movement time and the latter display updates per second. A shorter animation may reduce transition time, but it does not increase processor power or automatically speed up file reading, internet access or computation. Some animations run concurrently with loading, so durations do not necessarily add up. Reduced motion may also improve visual comfort.", "In an ideal model, a 400 millisecond animation lasts 200 milliseconds at factor 0.5 and 800 at factor 2. These values describe animation only, not total app opening time.")),
    "Bootloader" to DetailedLesson(listOf("Bootloaderul este software care pregătește încărcarea sistemului de operare înainte ca Android să devină disponibil.", "Imaginează-ți un responsabil care pregătește deschiderea unei clădiri și verifică dacă accesul respectă regulile stabilite. Când telefonul pornește, mai multe componente software lucrează succesiv. Bootloaderul ajută la pregătirea și încărcarea sistemului. Pe dispozitivele compatibile, verificările de pornire contribuie la identificarea modificărilor neautorizate ale componentelor protejate. Bootloaderul nu este ecranul de pornire și nici o aplicație obișnuită.", "Când apeși butonul de pornire, telefonul poate afișa sigla producătorului înainte de apariția ecranului de blocare. În acest interval se desfășoară mai multe etape de inițializare. Sigla nu arată singură ce verificări au avut loc.", "Bootloaderul face parte din lanțul de pornire, o succesiune de componente care pregătesc încărcarea sistemului. Android Verified Boot (pornire verificată) folosește verificări criptografice, adică mecanisme matematice de verificare a autenticității și integrității componentelor protejate, pe dispozitivele care îl implementează.", "O stare blocată a bootloaderului limitează încărcarea software-ului neautorizat conform regulilor dispozitivului. O stare deblocată poate schimba aceste garanții. Comportamentul exact depinde de producător, iar schimbarea stării poate implica ștergerea datelor. Verificarea pornirii nu garantează absența tuturor vulnerabilităților. Blocarea bootloaderului este diferită de blocarea ecranului: prima privește software-ul care poate porni, a doua accesul utilizatorului. Opțiunea de permitere a deblocării OEM (OEM desemnează producătorul echipamentului original) permite, unde este disponibilă, inițierea unei proceduri distincte; nu reprezintă deblocarea propriu-zisă. Un bootloader deblocat nu înseamnă automat root. Schimbarea stării poate șterge datele și poate afecta funcții care depind de integritatea dispozitivului. Disponibilitatea diferă între modele.", "Într-o schemă simplificată, o componentă de pornire verifică următoarea componentă înainte de a-i transfera controlul. Dacă verificarea nu corespunde regulilor, dispozitivul poate refuza pornirea sau afișa un avertisment, în funcție de implementare."), listOf("The bootloader is software that prepares operating system loading before Android becomes available.", "Imagine a caretaker preparing a building to open and checking whether access follows established rules. When a phone starts, several software components work in sequence. The bootloader helps prepare and load the system. On compatible devices, boot checks help identify unauthorized changes to protected components. The bootloader is not the startup screen or an ordinary app.", "When you press the power button, a manufacturer logo may appear before the lock screen. Several initialization stages occur during this interval. The logo alone does not reveal which checks took place.", "The bootloader is part of the boot chain, a sequence of components preparing system loading. Android Verified Boot uses cryptographic checks, mathematical mechanisms for verifying the authenticity and integrity of protected components, on devices implementing it.", "A locked bootloader restricts unauthorized software loading according to device rules. An unlocked state may change those guarantees. Exact behavior depends on manufacturer, and changing state may erase data. Verified boot does not guarantee absence of all vulnerabilities. Bootloader locking differs from screen locking: the former concerns software allowed to boot, the latter user access. The option to allow OEM unlocking (OEM means original equipment manufacturer) allows a separate procedure to be initiated where available; it is not itself unlocking. An unlocked bootloader does not automatically mean root. Changing state may erase data and affect features depending on device integrity. Availability varies by model.", "In a simplified diagram, a boot component verifies the next component before transferring control. If verification does not meet the rules, the device may refuse startup or display a warning, depending on implementation.")),
    "Cache" to DetailedLesson(listOf("Cache-ul păstrează temporar copii ale informațiilor sau rezultate reutilizabile, pentru a reduce munca repetată.", "Imaginează-ți sertarul cu obiecte folosite frecvent, aproape de birou. Un browser poate păstra imagini deja descărcate, iar o aplicație poate păstra rezultate ale unor calcule. Cache-ul poate exista în memoria RAM (memoria de lucru) sau în memoria de stocare. Nu este același lucru cu toate datele unei aplicații. Unele informații expiră sau sunt înlocuite atunci când nu mai sunt utile.", "Dacă deschizi din nou o pagină, browserul poate reutiliza o imagine păstrată anterior, dacă regulile de păstrare permit acest lucru. Astfel poate evita o descărcare repetată. Imaginea poate fi actualizată dacă versiunea păstrată nu mai este valabilă.", "Un cache păstrează copii sau rezultate reutilizabile. O găsire reușită se numește cache hit, iar lipsa rezultatului se numește cache miss. În al doilea caz, programul poate obține informația dintr-o altă sursă sau o poate calcula din nou.", "Regulile de expirare și înlocuire ajută la gestionarea spațiului și a informațiilor vechi. Cache-ul poate reduce timpul de acces, dar ocupă resurse și nu garantează accelerarea fiecărei operații. Lecția Memorie cache din categoria Memorie și stocare aprofundează acest concept. Ștergerea cache-ului diferă de ștergerea datelor aplicației, care poate elimina preferințe, sesiuni și informații locale. Cache-ul se poate reface, iar prima accesare ulterioară poate dura mai mult sau consuma date mobile. Dimensiunea cache-ului nu dovedește existența unei probleme.", "Dacă 8 din 10 căutări găsesc informația în cache, rata de găsire este 80%. Celelalte două necesită o altă sursă sau un calcul."), listOf("A cache temporarily retains copies of information or reusable results to reduce repeated work.", "Imagine a drawer of frequently used objects close to your desk. A browser may retain downloaded images and an app may retain calculation results. A cache can exist in RAM (working memory) or storage. It is not the same as all app data. Some information expires or is replaced when no longer useful.", "When reopening a page, a browser may reuse a previously stored image if retention rules allow it. This may avoid a repeated download. The image may be refreshed if the stored version is no longer valid.", "A cache holds reusable copies or results. A successful lookup is called a cache hit and an absent result a cache miss. In the latter case the program may obtain information from another source or calculate it again.", "Expiration and replacement rules help manage space and old information. Caching can reduce access time but uses resources and does not guarantee faster performance for every operation. The Cache memory lesson in Memory and storage explores this concept further. Clearing cache differs from clearing app data, which may remove preferences, sessions and local information. Cache may be rebuilt, and the next access may take longer or use mobile data. Cache size does not prove a problem exists.", "If 8 out of 10 lookups find information in the cache, the hit rate is 80%. The other two need another source or calculation.")),
    "Dimensiunea textului" to DetailedLesson(listOf("Dimensiunea textului reprezintă mărimea caracterelor afișate pe ecran, pe care aplicațiile o pot adapta preferințelor utilizatorului.", "Imaginează-ți două ediții ale aceleiași cărți, cu litere mici și mari. Povestea rămâne aceeași. Când literele devin mai mari, cuvintele pot ocupa mai mult loc și pot trece pe rândul următor. Uneori vezi mai puține informații deodată, dar le poți citi mai ușor. Dimensiunea textului este diferită de dimensiunea afișajului, care poate modifica și pictogramele sau alte elemente. Nu toate aplicațiile răspund identic la aceste preferințe.", "Un mesaj care încape pe două rânduri cu litere mici poate ocupa trei sau patru rânduri cu litere mari. Mesajul nu se schimbă și nu pierde cuvinte dacă aplicația își adaptează corect spațiul.", "Scalarea textului este adaptarea dimensiunii literelor la preferințele utilizatorului. Android permite aplicațiilor să exprime dimensiunile textului în unități numite sp, care țin cont de preferința de mărime a literelor. Dimensiunile altor elemente sunt adesea exprimate în dp, unități care țin cont de densitatea ecranului, adică de cât de apropiați sunt pixelii. Unitățile sp țin cont și de preferința de dimensiune a textului.", "Aplicația trebuie să permită textului să se reașeze, fără să îl taie sau să suprapună butoanele. Versiunile recente Android pot aplica o scalare neliniară (creștere în proporții diferite), astfel încât titlurile mari și textul mic să nu crească în aceeași proporție. Mărirea literelor nu schimbă rezoluția fizică a ecranului.", "De exemplu, într-un model liniar, un text de 16 unități devine 20 la o creștere liniară de 25%. Un titlu de 24 ar deveni 30 în același model. Android poate utiliza alte proporții în practică; exemplul explică doar principiul scalării."), listOf("Text size is the size of characters displayed on screen, which apps can adapt to user preferences.", "Imagine two editions of the same book, with small and large print. The story stays the same. Larger letters take more room and words may wrap onto another line. Sometimes less information fits at once, but it may be easier to read. Text size differs from display size, which may also change icons and other elements. Apps do not all respond identically to these preferences.", "A message fitting on two lines in small print may occupy three or four lines in large print. The message does not change or lose words if the app adapts its layout correctly.", "Font scaling adapts letter sizes to user preferences. Android lets apps express text sizes in units called sp, which account for font size preferences. Other elements often use dp, units that account for screen density, meaning how closely pixels are packed. The sp units also account for the user's text size preference.", "Apps need to let text reflow without clipping it or overlapping buttons. Recent Android versions may use nonlinear font scaling (growth in different proportions), so large headings and small text do not necessarily grow by the same proportion. Enlarging letters does not change physical screen resolution.", "For example, in a linear model, text sized 16 units becomes 20 with a linear 25% increase. A heading of 24 becomes 30 in the same model. Android may use different proportions in practice; this illustrates scaling only.")),
    "TalkBack" to DetailedLesson(listOf("TalkBack este un cititor de ecran care descrie vocal elementele interfeței și ajută persoanele nevăzătoare sau cu vedere redusă să folosească telefonul.", "Imaginează-ți că cineva îți descrie pagina unei cărți și îți spune unde se află fiecare capitol. TalkBack poate anunța numele unui buton, textul unui mesaj sau starea unei opțiuni. Când utilizatorul explorează ecranul, TalkBack poate focaliza un element pentru a-l descrie, fără să îl activeze imediat. Focalizarea indică elementul aflat în atenția cititorului de ecran. Gesturile de navigare pot fi diferite de cele obișnuite. Funcția nu este același lucru cu un asistent vocal care răspunde la întrebări.", "Pe un ecran cu un buton numit Trimite, TalkBack poate anunța numele și rolul elementului, de exemplu: Trimite, buton. Formularea exactă poate varia. Utilizatorul poate afla ce element se află acolo înainte de a decide dacă îl activează.", "Semantica de accesibilitate este ansamblul informațiilor despre rolul, numele și starea elementelor interfeței. TalkBack folosește aceste informații, nu doar aspectul vizual.", "Focalizarea de accesibilitate indică elementul explorat și poate fi diferită de locul în care se introduce text. Un buton cu o pictogramă are nevoie de o descriere potrivită dacă sensul nu este deja disponibil. Ordinea de navigare și starea elementelor contează. Sinteza vocală transformă textul în sunet; suportul limbilor depinde de motorul vocal disponibil.", "Două butoane pot avea aceeași pictogramă de săgeată, dar unul înseamnă Înapoi și celălalt Trimite. Descrierile corecte permit cititorului de ecran să comunice scopurile diferite, chiar dacă formele grafice seamănă."), listOf("TalkBack is a screen reader that describes interface elements aloud and helps blind and low-vision people use the phone.", "Imagine someone describing a book page and telling you where each chapter is. TalkBack can announce a button name, message text or option state. As a user explores the screen, TalkBack may focus on an element to describe it without activating it immediately. Focus identifies the element currently receiving the screen reader's attention. Navigation gestures may differ from ordinary gestures. This is not the same as a voice assistant answering questions.", "On a screen with a Send button, TalkBack may announce its name and role, for example: Send, button. The exact wording may vary. The user can learn what is there before deciding whether to activate it.", "Accessibility semantics is information about the role, name and state of interface elements. TalkBack uses this information, not just visual appearance.", "Accessibility focus identifies the explored element and may differ from text input focus. An icon button needs a suitable description if its meaning is not already available. Navigation order and element states matter. Speech synthesis turns text into sound; language support depends on the available speech engine.", "Two buttons may use similar arrow icons, but one means Back and the other Send. Correct descriptions let a screen reader communicate their different purposes even when their shapes look alike.")),
    "Mărirea ecranului" to DetailedLesson(listOf("Mărirea ecranului este o funcție de accesibilitate care prezintă conținutul la o scară mai mare, ca printr-o lupă, fără să modifice fișierele originale.", "Imaginează-ți o lupă așezată deasupra unei fotografii. Detaliile apar mai mari, fără să schimbi fotografia. Sistemul poate mări întregul ecran sau o porțiune, în funcție de dispozitiv și versiune. Când imaginea este mărită, o parte mai mică din conținut poate încăpea în zona vizibilă. Utilizatorul poate explora alte porțiuni. Spre deosebire de mărirea textului, această funcție poate mări și fotografii, pictograme și alte detalii.", "O fotografie conține o etichetă cu scris mic. Mărirea ecranului poate face eticheta mai vizibilă, fără să modifice fișierul fotografiei. Dacă fotografia este neclară, mărirea nu poate recupera automat detaliile care lipsesc.", "Mărirea ecranului schimbă scara la care sistemul prezintă conținutul. Aplicația nu trebuie neapărat să își recalculeze dimensiunile elementelor, spre deosebire de adaptarea la text mai mare.", "Android poate oferi mărire pe întregul ecran sau într-o fereastră, în funcție de versiune. Sistemul adaptează și interacțiunea cu zona mărită. Rezoluția ecranului (numărul de pixeli ai afișajului) și cantitatea de informație din imagine rămân limitate; mărirea nu garantează detalii suplimentare.", "Într-un model geometric simplu, la o mărire de două ori pe fiecare direcție, o zonă vizibilă de 400 pe 800 de unități corespunde unei porțiuni originale de 200 pe 400. Se vede un sfert din suprafața inițială, la o scară mai mare. Proporția descrie modelul geometric de decupare, nu o măsurătoare a telefonului."), listOf("Screen magnification is an accessibility feature that presents content at a larger scale, like a magnifying glass, without modifying original files.", "Imagine a magnifying glass over a photograph. Details appear larger without changing the photograph. The system may enlarge the entire screen or a portion, depending on device and version. When enlarged, less content may fit in the visible area. The user can explore other portions. Unlike text enlargement, this feature can enlarge photographs, icons and other details too.", "A photograph contains a label with small writing. Screen magnification may make it more visible without changing the photo file. If the photograph is blurry, enlargement cannot automatically recover missing detail.", "Screen magnification changes the scale at which the system presents content. The app does not necessarily need to recalculate element dimensions, unlike adapting to larger text.", "Android may offer full-screen or window magnification depending on version. The system also adapts interaction with the magnified area. Screen resolution (the display pixel count) and information in the image remain limited; enlargement does not guarantee additional detail.", "In a simple geometric model, doubling scale in both directions means a visible area of 400 by 800 units corresponds to an original portion of 200 by 400. One quarter of the original area is visible at a larger scale. This proportion describes the geometric cropping model, not a measurement of the phone.")),
    "Subtitrări" to DetailedLesson(listOf("Subtitrările prezintă informația din vorbire și, în cazul subtitrărilor de accesibilitate, unele sunete relevante sub formă de text, astfel încât conținutul să poată fi urmărit și fără a auzi fiecare cuvânt.", "Imaginează-ți un film în care dialogul apare scris în partea de jos a imaginii. Unele subtitrări sunt pregătite în avans, iar altele sunt generate automat din vorbire. Subtitrările pentru accesibilitate pot include și descrieri ale sunetelor importante, precum o sonerie sau muzică. Traducerea într-o altă limbă este o funcție distinctă. Disponibilitatea depinde de conținut, aplicație și telefon.", "Într-un videoclip, o persoană spune Trenul pleacă la ora opt. Textul poate apărea pe ecran în același timp. O persoană cu dificultăți de auz sau cineva aflat într-un loc zgomotos poate urmări astfel informația.", "Subtitrările pregătite conțin fragmente de text asociate unor intervale de timp. Cele automate pot folosi recunoașterea vorbirii, adică un program care estimează cuvintele din semnalul audio.", "Recunoașterea poate greși din cauza zgomotului, accentelor sau vocilor suprapuse. Unele dispozitive pot genera subtitrări local, adică pe telefon, iar alte servicii pot procesa audio online. Funcțiile precum Live Caption (subtitrare automată) depind de model, versiune și limbă. Textul automat nu garantează o transcriere exactă.", "Un fragment pregătit poate afișa textul între secunda 5 și secunda 8. Un sistem automat poate afișa același text cu o întârziere de procesare sau poate confunda un cuvânt. Sincronizarea înseamnă apariția textului la momentul potrivit, iar exactitatea înseamnă redarea corectă a informației. Sunt caracteristici distincte."), listOf("Captions present spoken information and, in accessibility captions, certain relevant sounds as text so content can be followed without hearing every word.", "Imagine a film with dialogue written at the bottom of the picture. Some captions are prepared in advance while others are generated automatically from speech. Accessibility captions may also describe important sounds such as a doorbell or music. Translation into another language is a separate function. Availability depends on content, app and phone.", "In a video someone says The train leaves at eight. The text may appear on screen at the same time. A person with hearing difficulties or someone in a noisy place can follow the information this way.", "Prepared captions contain text segments associated with time intervals. Automatic captions may use speech recognition, software that estimates words from audio signals.", "Recognition may make errors due to noise, accents or overlapping voices. Some devices generate captions locally while other services may process audio online. Features such as Live Caption depend on model, version and language. Automatic text does not guarantee an accurate transcript.", "A prepared segment may display text between seconds 5 and 8. An automatic system may display the same text after a processing delay or confuse a word. Synchronization means displaying text at the appropriate time, while accuracy means representing the information correctly. They are separate characteristics.")),
    "Actualizările Android" to DetailedLesson(listOf("O actualizare Android modifică sau înlocuiește anumite programe ale sistemului de operare, adică software-ul care coordonează funcțiile telefonului, fără a înlocui telefonul.", "Imaginează-ți o locuință în care instalațiile sunt reparate sau îmbunătățite periodic. Unele actualizări repară erori, altele adaugă funcții sau îmbunătățesc protecția. Nu toate schimbă aspectul ecranului. Actualizarea sistemului este diferită de actualizarea unei aplicații, așa cum renovarea instalației electrice este diferită de înlocuirea unui aparat din casă. Disponibilitatea depinde de model și producător.", "După o actualizare, telefonul poate afișa aceleași meniuri, dar o problemă care provoca închiderea unei funcții poate fi remediată. Faptul că nu observi o schimbare vizuală nu înseamnă că actualizarea nu a schimbat nimic.", "O actualizare de sistem înlocuiește sau modifică anumite componente software. OTA (over-the-air) desemnează livrarea pachetului prin rețea, fără conectarea prin cablu la un calculator.", "Telefonul verifică semnătura digitală a pachetului, un mecanism matematic care ajută la verificarea originii autorizate și integrității sale (absența modificărilor neautorizate). Unele dispozitive folosesc două seturi de partiții de sistem, numite A/B. Partițiile sunt zone logice ale memoriei de stocare, rezervate unor componente software. Sistemul rulează dintr-un set, iar o versiune nouă poate fi pregătită în celălalt înainte de repornire. Alte componente pot fi actualizate separat. Metoda exactă diferă între modele.", "De exemplu, un pachet de 500 MB poate modifica doar anumite componente ale unui sistem mult mai mare. Dimensiunea descărcării nu este neapărat spațiul suplimentar ocupat după instalare, deoarece unele fișiere vechi sunt înlocuite."), listOf("An Android update modifies or replaces parts of the operating system software, which coordinates the phone's functions, without replacing the phone.", "Imagine a home where installations are periodically repaired or improved. Some updates fix errors, others add features or improve protection. Not all change the screen appearance. Updating the system differs from updating an app, just as repairing household wiring differs from replacing an appliance. Availability depends on model and manufacturer.", "After an update, the menus may look the same while a problem that caused a feature to close has been fixed. No visible change does not mean nothing changed.", "A system update replaces or modifies software components. OTA (over-the-air) means delivering the package over a network without connecting the phone to a computer by cable.", "The phone checks the package's digital signature, a mathematical mechanism that helps verify authorized origin and integrity (absence of unauthorized changes). Some devices use two sets of system partitions, called A/B. Partitions are logical storage areas reserved for software components. The system runs from one set while a new version can be prepared in the other before restarting. Other components may update separately. The exact method varies by model.", "For example, a 500 MB package may modify only certain parts of a much larger system. Download size is not necessarily extra storage occupied after installation because some old files are replaced.")),
    "Actualizări de securitate" to DetailedLesson(listOf("Actualizările de securitate modifică programele telefonului pentru a elimina sau limita slăbiciuni cunoscute care pot permite acțiuni neautorizate.", "Imaginează-ți o încuietoare cu un defect descoperit după montare. Repararea ei poate îmbunătăți protecția fără să schimbe aspectul ușii, așa cum arată comparația celor două încuietori. O slăbiciune a unui program care poate permite o acțiune neautorizată se numește vulnerabilitate. O actualizare poate corecta acea slăbiciune. Nu înseamnă că telefonul a fost deja atacat și nici că toate riscurile dispar. Unele remedieri sunt invizibile în utilizarea obișnuită.", "O componentă care deschide imagini poate avea o eroare în modul de interpretare a unui fișier. O actualizare poate corecta eroarea. Fotografiile și meniurile pot arăta la fel, deși programul care le interpretează a fost îmbunătățit.", "O remediere de securitate, numită patch, schimbă codul pentru a elimina sau limita o vulnerabilitate cunoscută (o slăbiciune exploatabilă). Poate viza Android, componentele producătorului sau programele care controlează piesele telefonului.", "Nivelul actualizării de securitate este o dată asociată unui set de remedieri declarate pentru dispozitiv. Nu este data la care telefonul a fost verificat pentru toate amenințările posibile. Componentele pot avea calendare diferite de actualizare, iar unele remedieri sunt distribuite separat prin sistemul Google Play.", "De exemplu, două telefoane cu Android 14 pot avea niveluri de securitate diferite: 01.09.2025 și 01.10.2025. Numărul versiunii descrie generația sistemului, în timp ce nivelul de securitate indică un set de remedieri. Niciunul nu reprezintă o garanție absolută."), listOf("Security updates modify phone software to remove or limit known weaknesses that may permit unauthorized actions.", "Imagine a lock with a defect discovered after installation. Repairing it can improve protection without changing the door's appearance, as shown by the comparison of the two locks. A software weakness that may allow unauthorized action is called a vulnerability. An update can correct that weakness. It does not mean the phone has already been attacked or that every risk disappears. Some fixes are invisible in everyday use.", "A component that opens images may have an error in how it interprets a file. An update can correct it. Photos and menus may look the same even though the program interpreting them has improved.", "A security fix, called a patch, changes code to remove or limit a known vulnerability (an exploitable weakness). It may affect Android, manufacturer components or software controlling phone parts.", "The security patch level is a date associated with a declared set of fixes for the device. It is not the date the phone was checked for every possible threat. Components may have different update schedules, and some fixes arrive separately through Google Play system updates.", "For example, two phones running Android 14 may have different security patch levels: September 1, 2025 and October 1, 2025. The version describes the system generation, while the patch level indicates a set of fixes. Neither is an absolute guarantee.")),
    "Firmware" to DetailedLesson(listOf("Firmware-ul este software care controlează direct funcționarea unor componente electronice ale telefonului, precum modemul care comunică cu rețeaua mobilă.", "Imaginează-ți instrucțiunile interne ale unei mașini de spălat, care coordonează umplerea cu apă și rotirea tamburului. Telefonul conține mai multe componente, precum modemul care comunică cu rețeaua mobilă. Unele au propriile instrucțiuni software. Firmware-ul poate coordona funcționarea lor, iar Android comunică cu aceste componente. Nu este același lucru cu o aplicație pe care o deschizi din meniul telefonului.", "Când efectuezi un apel, modemul participă la comunicarea cu rețeaua operatorului. Firmware-ul modemului contribuie la controlul acestei activități. O actualizare a lui poate schimba comportamentul comunicației fără să schimbe aspectul aplicației Telefon.", "Firmware-ul este software apropiat de componentele fizice. Poate fi stocat în memoria nevolatilă (care păstrează datele fără alimentare) sau încărcat într-o componentă la pornire.", "Un driver este un program care permite sistemului de operare să comunice cu o componentă. Firmware-ul poate executa instrucțiuni în interiorul componentei: de exemplu, modemul poate procesa semnale conform propriilor instrucțiuni. Granița dintre ele depinde de arhitectură. Actualizările firmware pot necesita compatibilitate cu versiunea hardware (a componentelor fizice) și cu alte componente software.", "Un modem poate avea o versiune firmware diferită de versiunea Android. O actualizare poate înlocui firmware-ul modemului fără să schimbe generația Android. Cele două versiuni descriu părți diferite ale aceluiași telefon."), listOf("Firmware is software that directly controls electronic phone components, such as the modem that communicates with the mobile network.", "Imagine the internal instructions of a washing machine coordinating water intake and drum rotation. A phone contains components such as the modem communicating with the mobile network. Some have their own software instructions. Firmware can coordinate their operation while Android communicates with them. It is not the same as an app you open from the phone menu.", "During a call, the modem participates in communication with the carrier network. Its firmware helps control this activity. Updating it may change communication behavior without changing the Phone app's appearance.", "Firmware is software closely tied to physical components. It may be stored in nonvolatile memory (which retains data without power) or loaded into a component at startup.", "A driver is software allowing the operating system to communicate with a component. Firmware may execute instructions within that component: for example, the modem may process signals according to its own instructions. The boundary depends on architecture. Firmware updates may require compatibility with hardware versions (physical component versions) and other software.", "A modem may have a firmware version different from the Android version. An update may replace modem firmware without changing the Android generation. These versions describe different parts of the same phone.")),
    "Google Play Services" to DetailedLesson(listOf("Google Play Services este o componentă software care oferă funcții comune aplicațiilor de pe dispozitivele Android compatibile.", "Imaginează-ți o clădire în care mai multe birouri folosesc aceeași recepție, în loc să aibă fiecare una proprie. Unele aplicații solicită funcții comune prin această componentă, de exemplu autentificarea (confirmarea identității unui utilizator) sau localizarea (estimarea poziției). Google Play Services nu este același lucru cu magazinul Google Play, unde găsești aplicații. Este o componentă software care poate funcționa în fundal. Nu toate telefoanele Android o includ și nu toate aplicațiile depind de ea.", "Două aplicații diferite pot folosi serviciile de localizare oferite prin Google Play Services. Fiecare afișează informația în propriul mod. Folosirea unui serviciu comun nu înseamnă că aplicațiile primesc automat acces la toate datele celeilalte.", "Google Play Services oferă interfețe prin care aplicațiile pot solicita anumite funcții. O asemenea interfață se numește API: un set de reguli prin care programele comunică și solicită operații sau informații.", "Componenta poate fi actualizată separat de versiunea Android. Funcțiile sale pot depinde de permisiuni, conturi, conexiune sau alte condiții. Unele operații sunt locale, iar altele comunică cu servicii online. Google Play Services oferă funcții aplicațiilor, magazinul Google Play distribuie aplicații, iar actualizările de sistem Google Play pot actualiza separat anumite componente ale sistemului de operare. Acestea sunt trei noțiuni distincte.", "O aplicație poate solicita o estimare a poziției printr-o interfață de localizare. Serviciul poate combina informații din mai multe surse disponibile, respectând condițiile de acces aplicabile. Aplicația primește rezultatul permis, nu automat toate informațiile brute folosite pentru estimare."), listOf("Google Play services is a software component providing shared functions to apps on compatible Android devices.", "Imagine a building where several offices share a reception desk instead of each having its own. Some apps request shared functions through this component, for example authentication (confirming a user's identity) or location (estimating position). Google Play services is not the Google Play Store where you find apps. It is software that may operate in the background. Not every Android phone includes it, and not every app depends on it.", "Two different apps may use location features provided through Google Play services. Each displays information in its own way. Using a shared service does not automatically give apps access to all each other's data.", "Google Play services offers interfaces through which apps can request certain functions. Such an interface is called an API: a set of rules through which programs communicate and request operations or information.", "The component can update separately from Android. Features may depend on permissions, accounts, connectivity or other conditions. Some operations are local while others communicate with online services. Google Play services provides functions to apps, the Play Store distributes apps, and Google Play system updates can separately update certain operating system components. These are three distinct concepts.", "An app may request a location estimate through a location interface. The service may combine information from available sources, subject to applicable access conditions. The app receives the permitted result, not automatically all raw information used to estimate it.")),
    "Notificarea" to DetailedLesson(listOf("O notificare este o informare pe care telefonul o prezintă în numele unei aplicații sau al sistemului. Poate anunța un eveniment ori starea unei activități, fără să fie necesară deschiderea aplicației.", "Imaginează-ți o cutie poștală în care aplicațiile lasă bilețele digitale. Un mesaj nou, un memento din calendar sau o informare despre baterie pot apărea în zona de notificări. Android organizează aceste informări și, în funcție de setări, le poate însoți de sunet, vibrație sau o afișare pe ecranul blocat. Notificarea nu este aplicația însăși, ci o informație prezentată în numele ei. Unele notificări anunță un eveniment, altele arată că o activitate continuă.", "De exemplu, ai o programare la ora 15:00. Calendarul poate afișa un memento la 14:30, chiar dacă nu ai calendarul deschis. Dacă îndepărtezi mementoul din zona de notificări, programarea rămâne în calendar. Este ca atunci când arunci un bilețel care îți amintea de o întâlnire: întâlnirea nu dispare.", "Android oferă aplicațiilor un mecanism comun pentru prezentarea notificărilor. Aplicația furnizează titlul, textul și eventualele acțiuni, adică opțiuni disponibile direct din notificare. Sistemul stabilește prezentarea conform regulilor și preferințelor utilizatorului.", "O aplicație poate actualiza sau înlocui o notificare existentă, de exemplu pentru a afișa progresul unei activități, fără să adauge o notificare separată. Android folosește identificatori (etichete interne) pentru a diferenția notificările unei aplicații. Începând cu Android 13, majoritatea notificărilor aplicațiilor necesită o permisiune de afișare, cu anumite excepții. Accesul la notificările altor aplicații este o autorizare separată. Afișarea unei notificări nu dovedește că aplicația este permanent activă.", "O aplicație care descarcă un document poate actualiza aceeași notificare de la 20% la 60%, apoi la 100%. Utilizatorul vede progresul unei singure activități, nu trei descărcări diferite. Notificarea reflectă informația furnizată de aplicație, nu o măsurătoare independentă a sistemului."), listOf("A notification is information the phone presents on behalf of an app or the system. It can announce an event or the status of an activity without requiring the app to be opened.", "Imagine a mailbox where apps leave digital notes. A new message, calendar reminder or battery notice can appear in the notification area. Android organizes these notices and, depending on settings, may accompany them with sound, vibration or a lock-screen display. A notification is not the app itself but information presented on its behalf. Some announce events; others show ongoing activity.", "For example, you have an appointment at 3 PM. The calendar may display a reminder at 2:30 PM even when it is not open. Dismissing the reminder does not remove the appointment. It is like throwing away a note reminding you of a meeting: the meeting remains.", "Android provides a common mechanism for presenting notifications. The app supplies a title, text and possible actions, meaning options available directly from the notification. The system determines presentation according to rules and user preferences.", "An app can update or replace an existing notification, for example to show activity progress, without adding a separate notification. Android uses identifiers (internal labels) to distinguish an app's notifications. Starting with Android 13, most app notifications require a posting permission, with some exceptions. Access to other apps' notifications is a separate authorization. Displaying a notification does not prove an app is continuously active.", "An app downloading a document may update one notification from 20% to 60%, then 100%. The user sees progress of one activity, not three downloads. The notification reflects information supplied by the app, not an independent system measurement.")),
    "Canale de notificări" to DetailedLesson(listOf("Canalele de notificări sunt categorii prin care o aplicație separă informările după scop, astfel încât acestea să poată avea comportamente diferite.", "Imaginează-ți un dulap cu sertare separate pentru mesaje, comenzi și oferte. În schema educativă, fiecare sertar reprezintă un canal, iar cifrele reprezintă exemple de număr de notificări, nu numărul canalelor. O aplicație poate trimite atât mesaje importante, cât și noutăți sau promoții. Android permite ca aceste categorii să aibă comportamente diferite. Notificările unui canal pot fi însoțite de sunet, iar cele ale altui canal pot apărea fără sunet. Canalele sunt definite de aplicație, iar denumirile și numărul lor diferă de la o aplicație la alta.", "O aplicație de cumpărături poate avea un canal pentru starea comenzilor și altul pentru oferte. În exemplul informativ, o notificare despre livrare este însoțită de sunet, în timp ce o ofertă apare fără sunet. Ambele provin din aceeași aplicație, dar aparțin unor categorii diferite.", "Începând cu Android 8, canalele sunt categorii configurabile de notificări. Un identificator de canal este o etichetă internă prin care sistemul recunoaște categoria asociată unei notificări.", "Canalul are un nivel de importanță, care influențează modul de prezentare. Importanța nu este o evaluare automată a adevărului sau urgenței mesajului. Utilizatorul poate modifica anumite comportamente ale canalului, iar sistemul ține cont și de alte reguli, cum ar fi modul Nu deranja. Canalul este diferit de gruparea vizuală a mai multor notificări.", "O aplicație poate avea două canale și poate afișa cinci notificări: două despre comenzi și trei despre oferte. Există două categorii, nu cinci canale. Dacă notificările sunt grupate vizual, numărul elementelor afișate poate fi diferit de numărul mesajelor individuale."), listOf("Notification channels are categories through which an app separates notices by purpose so they can behave differently.", "Imagine a cabinet with separate drawers for messages, orders and offers. In the educational diagram, each drawer represents a channel, and the numbers illustrate notification counts, not channel counts. An app may send important messages as well as news or promotions. Android lets these categories behave differently. Notifications in one channel may be accompanied by sound, while those in another may appear silently. Apps define their channels, so their names and number vary.", "A shopping app may have a channel for order status and another for offers. In the illustrative example, a delivery notice is accompanied by sound while an offer appears silently. Both come from the same app but belong to different categories.", "Starting with Android 8, channels are configurable notification categories. A channel identifier is an internal label by which the system recognizes the category associated with a notification.", "A channel has an importance level that influences presentation. Importance is not an automatic assessment of truth or urgency. Users can change certain channel behaviors, and the system also considers rules such as Do Not Disturb. A channel differs from visual grouping of notifications.", "An app may have two channels and display five notifications: two about orders and three about offers. There are two categories, not five channels. If notices are visually grouped, the number of displayed items may differ from the number of individual messages.")),
    "Notificări silențioase" to DetailedLesson(listOf("O notificare silențioasă este o informare prezentată fără alertă sonoră. Ea poate rămâne disponibilă în zona de notificări.", "Imaginează-ți o scrisoare lăsată în cutia poștală fără ca cineva să sune la ușă. Telefonul poate afișa o informare în zona de notificări fără să întrerupă activitatea prin sunet. În funcție de setări, pot exista diferențe privind vibrația, pictograma și afișarea pe ecranul blocat. O notificare silențioasă nu este neapărat mai puțin utilă. Lipsa sunetului nu înseamnă că notificarea este absentă sau că aplicația este ascunsă.", "În timp ce citești o carte, aplicația meteo poate afișa temperatura actualizată fără să emită sunet. Când deschizi zona de notificări, informația este acolo. Este aceeași idee ca o notă lăsată pe masă, pe care o observi când ai timp.", "Comportamentul silențios rezultă din regulile de prezentare Android, inclusiv importanța canalului (nivelul care influențează vizibilitatea informării și măsura în care aceasta întrerupe activitatea) și preferințele utilizatorului. Sunetul, vibrația și vizibilitatea sunt caracteristici distincte.", "Modul Nu deranja poate limita întreruperile fără a împiedica neapărat apariția notificărilor. Excepțiile și comportamentul exact depind de configurare și de versiunea sistemului. O notificare silențioasă nu dovedește că aplicația consumă mai puțină energie: activitatea care a produs informația este separată de modul în care aceasta este prezentată.", "Două aplicații pot afișa aceeași temperatură, una cu sunet și cealaltă fără. Ambele pot efectua aceeași descărcare de date. Diferența de prezentare nu permite deducerea cantității de date transferate sau a energiei consumate."), listOf("A silent notification is information presented without an audible alert. It may remain available in the notification area.", "Imagine a letter left in your mailbox without anyone ringing the doorbell. Your phone may display a notice in the notification area without interrupting you with sound. Depending on settings, vibration, icons and lock-screen display may differ. A silent notification is not necessarily less useful. The absence of sound does not mean the notification is absent or the app is hidden.", "While you read a book, a weather app may display an updated temperature without making a sound. When you open the notification area, the information is there. It is like a note left on a table for you to notice when you have time.", "Silent behavior follows Android presentation rules, including channel importance (the level influencing a notice's visibility and how much it interrupts an activity) and user preferences. Sound, vibration and visibility are separate characteristics.", "Do Not Disturb may limit interruptions without necessarily preventing notifications from appearing. Exceptions and exact behavior depend on settings and system version. A silent notification does not prove an app uses less energy: the activity producing the information is separate from its presentation.", "Two apps may display the same temperature, one with sound and the other without. Both may perform the same data download. Presentation differences do not establish how much data or energy was used.")),
    "Notificări push" to DetailedLesson(listOf("Notificările push sunt informări care pot fi afișate ca urmare a datelor trimise telefonului de un serviciu online, fără ca aplicația să verifice periodic dacă există un eveniment nou.", "Imaginează-ți diferența dintre verificarea repetată a cutiei poștale și primirea unui semnal când sosește o scrisoare. O aplicație de mesagerie nu trebuie neapărat să întrebe serverul în fiecare secundă dacă există mesaje noi. Un serviciu de livrare poate primi informația și o poate transmite telefonului printr-o conexiune de rețea. Schema notificărilor push compară direcția verificărilor inițiate de telefon cu direcția livrării inițiate de serviciu. Telefonul poate apoi afișa o notificare. Nu toate notificările sunt push: un memento local poate fi generat fără internet.", "Un prieten îți trimite un mesaj când aplicația de mesagerie nu este deschisă pe ecran. Serviciul online poate anunța telefonul despre mesaj, iar Android poate afișa o informare, în funcție de permisiuni și de regulile de prezentare. În schimb, alarma unui calendar salvat local poate apărea fără o comunicare cu un server.", "Push descrie livrarea inițiată de serviciul online, spre deosebire de polling, adică verificările periodice inițiate de aplicație. Firebase Cloud Messaging (FCM) este un serviciu de livrare a mesajelor folosit pe multe telefoane Android. Un mesaj push nu produce obligatoriu o notificare vizibilă.", "Un serviciu comun poate menține o conexiune de rețea disponibilă pentru mai multe aplicații, reducând nevoia unor verificări separate. Mesajul push poate conține informații pentru afișare sau date pe care aplicația le prelucrează. Livrarea poate fi întârziată de lipsa conexiunii, economisirea energiei sau regulile sistemului. Primirea datelor și afișarea notificării sunt operații distincte.", "De exemplu, dacă o aplicație verifică serverul la fiecare minut, efectuează 60 de verificări într-o oră. Dacă în acea oră apar doar două evenimente, un mecanism push poate transmite două informări despre ele, pe lângă traficul necesar menținerii conexiunii. Exemplul explică diferența de principiu, nu consumul real de energie."), listOf("Push notifications are notices that may be displayed following data sent to the phone by an online service, without the app periodically checking for a new event.", "Imagine the difference between repeatedly checking your mailbox and receiving a signal when a letter arrives. A messaging app does not necessarily need to ask its server every second whether new messages exist. A delivery service can receive information and forward it to the phone over a network connection. The push notification diagram compares the direction of checks initiated by the phone with delivery initiated by the service. The phone may then display a notification. Not every notification is push: a local reminder can be generated without internet.", "A friend sends you a message while the messaging app is not open on screen. The online service may inform the phone, and Android may display a notice, depending on permissions and presentation rules. In contrast, a locally stored calendar alarm may appear without communicating with a server.", "Push describes delivery initiated by an online service, unlike polling, periodic checks initiated by an app. Firebase Cloud Messaging (FCM) is a message delivery service used on many Android phones. A push message does not necessarily produce a visible notification.", "A shared service can maintain an available network connection for multiple apps, reducing the need for separate checks. A push message may contain display information or data for an app to process. Delivery can be delayed by connectivity loss, power saving or system rules. Receiving data and displaying a notification are distinct operations.", "For example, if an app checks its server every minute, it makes 60 checks in an hour. If only two events occur, a push mechanism may deliver two event notices, in addition to connection-maintenance traffic. This explains the principle, not actual energy consumption.")),
    "Wi-Fi" to DetailedLesson(listOf("Wi-Fi este o tehnologie prin care telefonul și alte dispozitive comunică fără cablu, prin unde radio, într-o rețea locală. Nu este sinonim cu internetul. Routerul de acasă poate conecta telefonul la imprimantă sau la alte dispozitive chiar dacă legătura furnizorului de internet este întreruptă.", "Imaginează-ți două drumuri succesive: unul între telefon și router, altul între router și serviciul online. Telefonul și punctul de acces schimbă pachete de date prin unde radio. Pereții, distanța și alte rețele pot influența calitatea semnalului. Benzile de 2,4 GHz, 5 GHz și, pe dispozitive compatibile, 6 GHz au proprietăți diferite. Viteza afișată a legăturii radio nu este identică cu viteza de descărcare de pe internet.", "Telefonul poate afișa semnal Wi-Fi puternic și totuși să nu deschidă o pagină dacă legătura routerului cu furnizorul este întreruptă. O imprimantă locală poate rămâne accesibilă. Schema Wi-Fi și internet arată aceste două legături separat: telefon–router și router–internet. Prima poate funcționa chiar dacă a doua este întreruptă.", "Wi-Fi folosește standardele IEEE 802.11, reguli comune de comunicație radio. Telefonul se conectează la un punct de acces, iar datele circulă în cadre, adică unități de informație radio. DHCP este un mecanism care poate atribui automat telefonului o adresă IP (adresa folosită pentru comunicarea în rețea) și alte informații de conectare.", "Canalul radio este partajat. Interferențele (semnale care perturbă comunicația), retransmisiile (repetarea datelor), lățimea canalului, modulația (reprezentarea datelor prin unde radio) și fluxurile simultane influențează debitul, adică volumul transmis pe secundă. WPA2 și WPA3 sunt standarde de securitate care protejează legătura radio când sunt configurate corespunzător, nu întregul traseu până la serviciul online.", "Într-un model simplificat, legătura radio poate transporta util 100 Mb/s, iar conexiunea furnizorului 40 Mb/s. Transferul online nu poate depăși limita de 40 Mb/s în aceste condiții. Un fișier de 100 MB necesită ideal 20 secunde la această rată, fără întârzieri suplimentare."), listOf("Wi-Fi is a technology that lets a phone and other devices communicate wirelessly over radio waves within a local network. It is not synonymous with the internet. A home router may connect a phone to a printer or other devices even when its internet uplink fails.", "Imagine two successive roads: phone to router, then router to online service. The phone and access point exchange data packets over radio. Walls, distance and other networks affect signal quality. The 2.4 GHz, 5 GHz and, on compatible devices, 6 GHz bands have different properties. Displayed radio link speed differs from internet download speed.", "A phone may show strong Wi-Fi while failing to open a website because the router's internet uplink is down. A local printer may remain reachable. The Wi-Fi and internet diagram shows these two links separately: phone to router and router to internet. The first can work even when the second is interrupted.", "Wi-Fi uses IEEE 802.11 standards, common rules for radio communication. The phone connects to an access point and data travels in frames, units of radio information. DHCP can automatically assign the phone an IP address (an address used for network communication) and other connection settings.", "The radio channel is shared. Interference (disruptive signals), retransmissions (repeated data), channel width, modulation (representing data through radio waves) and simultaneous streams affect throughput, the amount transferred per second. WPA2 and WPA3 are security standards that protect the radio link when properly configured, not the entire path to an online service.", "In a simplified model the radio link delivers 100 Mb/s while the provider connection delivers 40 Mb/s. Online transfer cannot exceed 40 Mb/s under these conditions. A 100 MB file ideally takes 20 seconds at that rate, excluding additional delays.")),
    "Bluetooth" to DetailedLesson(listOf("Bluetooth permite schimbul de date între dispozitive apropiate fără cablu. Este folosit pentru căști, ceasuri, tastaturi și senzori. O conexiune Bluetooth nu necesită automat internet.", "Imaginează-ți două persoane care comunică direct în aceeași încăpere, fără să trimită mesajul printr-un serviciu îndepărtat. Dispozitivele pot descoperi servicii și stabili o conexiune. Asocierea stabilește o relație între dispozitive, care poate fi memorată pentru conectări ulterioare. Transferul efectiv al datelor este o etapă distinctă. Bluetooth Classic și Bluetooth Low Energy sunt familii de tehnologii cu caracteristici diferite. Consumul depinde de activitatea radio și de implementare, nu doar de faptul că Bluetooth este activ.", "Căștile pot reda o melodie stocată local pe telefon chiar fără internet. Telefonul transmite sunetul prin Bluetooth, iar căștile îl transformă în unde sonore. Dacă melodia provine dintr-un serviciu online, internetul și Bluetooth îndeplinesc roluri separate.", "Bluetooth operează în banda de 2,4 GHz. Bluetooth Classic folosește profiluri, adică reguli pentru anumite funcții, precum A2DP pentru audio. BLE (Bluetooth Low Energy) folosește frecvent GATT, un model de organizare a datelor în servicii și caracteristici. LE Audio are mecanisme proprii pentru sunet.", "Schimbarea frecvențelor și adaptarea canalelor ajută dispozitivele să comunice în prezența altor semnale radio. BLE poate alterna activitatea cu repausul. Latența audio (întârzierea sunetului) depinde de codec (metoda de codare și decodare), buffere (zone temporare de date) și procesare. Asocierea poate negocia chei criptografice; verificarea identității depinde de metoda folosită.", "De exemplu, un senzor transmite 20 de octeți o dată pe secundă: 1.200 de octeți de informație pe minut, fără datele suplimentare de protocol. O transmisie audio de 128 kb/s transportă 960.000 octeți utili pe minut. Aceste sarcini diferite explică de ce profilul și ritmul comunicației contează."), listOf("Bluetooth exchanges data between nearby devices without cables. It serves headphones, watches, keyboards and sensors. A Bluetooth connection does not automatically require internet.", "Imagine two people communicating directly in the same room without sending a message through a distant service. Devices can discover services and establish connections. Pairing establishes a relationship between devices that can be remembered for later connections. Actual data transfer is a separate step. Bluetooth Classic and Bluetooth Low Energy have different characteristics. Power use depends on radio activity and implementation, not simply whether Bluetooth is enabled.", "Headphones can play a locally stored song without internet. The phone sends audio through Bluetooth and headphones turn it into sound. For online music, internet and Bluetooth perform separate roles.", "Bluetooth operates in the 2.4 GHz band. Bluetooth Classic uses profiles, rules for particular functions, such as A2DP for audio. BLE (Bluetooth Low Energy) commonly uses GATT, a model organizing data into services and characteristics. LE Audio has its own audio mechanisms.", "Frequency hopping and channel adaptation help devices coexist with other radio signals. BLE may alternate activity and sleep. Audio latency (sound delay) depends on codecs (encoding and decoding methods), buffers (temporary data areas) and processing. Pairing may negotiate cryptographic keys; identity verification depends on the method used.", "For example, a sensor sends 20 bytes once per second: 1,200 bytes of information per minute, excluding additional protocol data. Audio at 128 kb/s carries 960,000 payload bytes per minute. Different workloads explain why communication profiles and timing matter.")),
    "NFC" to DetailedLesson(listOf("NFC este o tehnologie de comunicație fără fir la distanțe foarte mici, de obicei câțiva centimetri. Poate fi folosită pentru citirea etichetelor, validarea biletelor și plăți fără contact. Apropierea fizică nu este echivalentă cu autorizarea unei tranzacții.", "Imaginează-ți apropierea unui bilet de un cititor, fără a introduce biletul într-un aparat. Un dispozitiv poate genera un câmp electromagnetic care permite comunicarea cu un alt dispozitiv sau cu o etichetă pasivă. Eticheta pasivă poate primi energia necesară din câmp, fără baterie proprie. Datele citite pot reprezenta o adresă sau un identificator. Aplicația interpretează datele în funcție de context.", "O etichetă NFC de pe un obiect poate conține un text. Telefonul o citește când este suficient de aproape. Dacă eticheta conține o adresă web, citirea adresei și accesarea paginii sunt două operații distincte. Internetul poate fi necesar pentru a doua, nu pentru prima.", "NFC folosește cuplaj inductiv la 13,56 MHz: un câmp magnetic variabil permite schimbul de informații între antene foarte apropiate. Poate funcționa ca cititor de etichete sau poate emula un card, adică se poate prezenta unui cititor asemenea unui card compatibil.", "NDEF este un format de organizare a informațiilor din etichete. Emularea cardului poate utiliza un element securizat (componentă izolată pentru operații sensibile) sau Host Card Emulation (emulare gestionată prin software). Plățile folosesc reguli și verificări suplimentare. Distanța mică nu garantează singură confidențialitatea.", "La o plată contactless, terminalul și telefonul schimbă date prin NFC. Aplicația de plată și infrastructura financiară pot verifica separat acreditările și tranzacția. O etichetă simplă cu text utilizează același principiu radio, dar nu același protocol de autorizare."), listOf("NFC is wireless communication over very short distances, usually a few centimeters. It can be used to read tags, validate tickets and make contactless payments. Physical proximity is not equivalent to transaction authorization.", "Imagine bringing a ticket close to a reader without inserting it into a machine. A device can generate an electromagnetic field enabling communication with another device or passive tag. A passive tag may draw energy from the field without its own battery. Read data may represent an address or identifier. An app interprets it in context.", "An NFC tag on an object may contain text. The phone reads it when close enough. If it contains a web address, reading the address and visiting the page are separate operations. Internet may be needed for the latter, not the former.", "NFC uses inductive coupling at 13.56 MHz: a changing magnetic field enables information exchange between antennas very close to each other. It can read tags or emulate a card, presenting itself to a reader like a compatible card.", "NDEF is a format for organizing tag information. Card emulation may use a secure element (an isolated component for sensitive operations) or Host Card Emulation (software-managed emulation). Payments use additional rules and checks. Short range alone does not guarantee confidentiality.", "During contactless payment the terminal and phone exchange data through NFC. The payment app and financial infrastructure may separately verify credentials and transaction. A simple text tag uses the same radio principle but not the same authorization protocol.")),
    "GPS" to DetailedLesson(listOf("GPS este un sistem de navigație prin satelit. Telefonul recepționează semnale și estimează poziția. GPS este unul dintre sistemele globale de navigație prin satelit (GNSS), alături de Galileo și altele. Recepția semnalelor satelitare nu necesită transmiterea poziției către sateliți.", "Imaginează-ți că estimezi locul în care te afli folosind distanțele față de mai multe repere cunoscute. Semnalele conțin informații despre timp și poziția sateliților. Receptorul folosește informațiile despre momentul transmiterii și momentul recepției pentru a estima distanțele. Schema GPS ilustrează patru semnale și zona de incertitudine a poziției estimate. Clădirile, reflexiile și vizibilitatea cerului pot afecta precizia. Harta, poziția și calculul traseului sunt funcții diferite. O hartă online poate necesita internet chiar dacă poziția este calculată local.", "Un telefon cu o hartă salvată local poate afișa poziția în aer liber fără date mobile. Într-o clădire, poziția poate fi mai puțin precisă. Exemplul arată diferența dintre recepția semnalelor de navigație și descărcarea informațiilor cartografice.", "GNSS este denumirea generală a sistemelor de navigație prin satelit. Receptorul estimează pseudodistanțe, adică distanțe aparente calculate din timpul de propagare al semnalelor, afectate inclusiv de eroarea ceasului. Modelul obișnuit necesită cel puțin patru măsurători independente pentru trei coordonate și eroarea ceasului receptorului.", "Poziția relativă a sateliților, atmosfera și semnalele reflectate de obstacole influențează rezultatul. A-GNSS (navigație asistată) poate furniza informații auxiliare prin rețea pentru obținerea mai rapidă a poziției. Android poate combina GNSS cu Wi-Fi, rețele celulare și senzori. Estimarea preciziei nu garantează că poziția reală se află într-un anumit cerc.", "În vid, lumina și semnalele radio parcurg aproximativ 300 de metri într-o microsecundă (o milionime de secundă). O eroare temporală de 10 nanosecunde corespunde aproximativ la 3 metri de pseudodistanță. Aceasta nu este direct eroarea poziției finale, care depinde de toate măsurătorile și geometria lor."), listOf("GPS is a satellite navigation system. A phone receives signals and estimates position. GPS is one global navigation satellite system (GNSS), alongside Galileo and others. Receiving satellite signals does not require sending position to satellites.", "Imagine estimating your location using distances from several known landmarks. Signals contain timing and satellite position information. The receiver uses transmission and reception timing information to estimate distances. The GPS diagram illustrates four signals and the uncertainty around the estimated position. Buildings, reflections and sky visibility affect accuracy. Maps, position and route calculation are distinct functions. Online maps may need internet even when position is calculated locally.", "A phone with an offline map may display position outdoors without mobile data. Inside a building position may be less accurate. This distinguishes navigation signal reception from map downloads.", "GNSS is the general name for satellite navigation systems. The receiver estimates pseudoranges, apparent distances calculated from signal travel time and affected by clock error. The usual model needs at least four independent measurements for three coordinates and receiver clock error.", "Relative satellite positions, the atmosphere and signals reflected by obstacles influence the result. A-GNSS (assisted navigation) may provide network assistance data to obtain a position faster. Android may combine GNSS with Wi-Fi, cellular networks and sensors. An accuracy estimate does not guarantee the true position lies within a particular circle.", "In a vacuum, light and radio signals travel about 300 meters in one microsecond (one millionth of a second). A timing error of 10 nanoseconds corresponds to about 3 meters of pseudorange. This is not directly final position error, which depends on all measurements and geometry.")),
    "Date mobile" to DetailedLesson(listOf("Datele mobile permit telefonului să comunice prin rețeaua celulară a operatorului. Telefonul schimbă semnale cu o stație de bază, iar rețeaua operatorului poate transporta informațiile către internet. Barele de semnal nu măsoară direct viteza internetului.", "Imaginează-ți un drum comun pe care circulă mai multe vehicule: viteza și cantitatea transportată sunt lucruri diferite. Rețeaua împarte resursele radio între utilizatori. Distanța, obstacolele, frecvența și numărul dispozitivelor active influențează performanța. 4G și 5G reprezintă generații de tehnologii, nu viteze garantate. Volumul datelor, exprimat în MB (megaocteți) sau GB (gigaocteți), arată cantitatea transferată. Debitul, exprimat în Mb/s (megabiți pe secundă), arată ritmul transferului.", "Un videoclip poate consuma 300 MB indiferent dacă este descărcat în două minute sau zece minute, dacă fișierul este identic. Viteza schimbă durata, nu automat volumul. Streamingul adaptiv poate însă modifica rezoluția și cantitatea de date.", "LTE și 5G NR sunt tehnologii de comunicație celulară. Rețeaua alocă resurse radio dispozitivelor și transportă datele prin infrastructura sa centrală. SIM (cartela de abonat) sau eSIM (profilul digital de abonat) conține informații folosite pentru identificarea și autentificarea abonamentului; sesiunile de date permit comunicația prin rețea.", "Calitatea radio depinde de puterea semnalului în raport cu interferențele și zgomotul. Debitul depinde și de lățimea de bandă, modulație (reprezentarea datelor prin unde radio), alocarea resurselor și infrastructură. Latența este întârzierea comunicației. Trecerea între celule (zone deservite de rețea) poate menține conexiunea, dar nu elimină toate întreruperile.", "Un flux constant de 5 Mb/s timp de 10 minute transferă ideal 375 MB de date utile, deoarece opt biți formează un octet. Antetele și variațiile fluxului pot schimba volumul măsurat. Exemplul informativ cu două cursoare arată cantitatea cumulată la un debit constant ales, pe durata selectată; nu estimează automat consumul unui fișier de dimensiune fixă."), listOf("Mobile data lets a phone communicate through a carrier's cellular network. The phone exchanges signals with a base station and the carrier network can transport information to the internet. Signal bars do not directly measure internet speed.", "Imagine a shared road carrying many vehicles: speed and the amount carried are different things. Radio resources are shared among users. Distance, obstacles, frequency and active devices influence performance. 4G and 5G are technology generations, not guaranteed speeds. Data volume in MB (megabytes) or GB (gigabytes) describes the amount transferred. Throughput in Mb/s (megabits per second) describes the transfer rate.", "A video may consume 300 MB whether downloaded in two or ten minutes if the file is identical. Speed changes duration, not automatically volume. Adaptive streaming may change resolution and data volume.", "LTE and 5G NR are cellular communication technologies. The network allocates radio resources to devices and carries data through its core infrastructure. A SIM (subscriber card) or eSIM (digital subscriber profile) contains information used to identify and authenticate the subscription; data sessions enable network communication.", "Radio quality depends on signal power relative to interference and noise. Throughput also depends on bandwidth, modulation (representing data through radio waves), resource allocation and infrastructure. Latency is communication delay. Handover between cells (areas served by the network) may maintain connectivity but does not eliminate every interruption.", "A constant 5 Mb/s stream for ten minutes ideally transfers 375 MB of payload, since eight bits form a byte. Headers and stream variation may change measured volume. The illustrative example with two sliders shows cumulative volume at a chosen constant rate for a selected duration; it does not automatically predict usage for a fixed-size file.")),
    "Hotspot" to DetailedLesson(listOf("Un hotspot permite telefonului să ofere altor dispozitive acces la o conexiune de rețea. De obicei telefonul creează o rețea Wi-Fi locală și partajează datele mobile. Unele dispozitive acceptă și alte forme de partajare.", "Imaginează-ți telefonul ca pe o punte între laptop și rețeaua operatorului. Telefonul îndeplinește două roluri: comunică cu dispozitivele conectate și transmite datele către rețeaua care îi furnizează conexiunea, de exemplu rețeaua operatorului. O conexiune la hotspot nu garantează internet dacă legătura telefonului cu internetul nu funcționează. Mai multe dispozitive pot împărți aceeași capacitate. Activitatea radio și procesarea pot crește consumul bateriei.", "Un laptop conectat la hotspot poate descărca un document prin conexiunea mobilă a telefonului. Laptopul comunică local prin Wi-Fi, iar telefonul transmite traficul către operator. Dacă laptopul descarcă 100 MB, traficul mobil poate include acea cantitate și date suplimentare de protocol.", "Tetheringul înseamnă partajarea conexiunii prin Wi-Fi, USB sau Bluetooth. Android poate configura legătura locală, atribui adrese de rețea și ruta datele, adică decide pe ce legătură sunt trimise mai departe.", "În IPv4, partajarea folosește frecvent NAT, traducerea adreselor de rețea între legătura locală și cea externă. IPv6 poate folosi alte mecanisme. Debitul depinde de ambele legături și de cererea dispozitivelor. Operatorul și implementarea telefonului pot limita funcția. Criptarea Wi-Fi protejează segmentul local, nu automat întregul traseu.", "Dacă legătura mobilă oferă 30 Mb/s utili și trei clienți transferă simultan, o împărțire ideală egală ar fi 10 Mb/s fiecare. Distribuția reală poate fi inegală din cauza protocoalelor, semnalului și cererii fiecărui client."), listOf("A hotspot lets a phone share network connectivity with other devices. Usually it creates a local Wi-Fi network and shares mobile data. Some devices support other sharing methods.", "Imagine the phone as a bridge between a laptop and the carrier network. The phone has two roles: communicating with connected devices and forwarding data to the network that provides its connection, such as the carrier network. Joining a hotspot does not guarantee internet if the phone's internet connection fails. Multiple devices may share capacity. Radio activity and processing can increase battery use.", "A laptop connected to a hotspot can download a document through the phone's mobile connection. The laptop communicates locally over Wi-Fi and the phone forwards traffic to the carrier. A 100 MB download may contribute that amount plus protocol traffic to mobile usage.", "Tethering means sharing connectivity over Wi-Fi, USB or Bluetooth. Android may configure the local link, assign network addresses and route data, deciding which link carries it onward.", "In IPv4, sharing often uses NAT, network address translation between local and external links. IPv6 may use other mechanisms. Throughput depends on both links and device demand. Carrier policies and phone implementation may limit the feature. Wi-Fi encryption protects the local segment, not automatically the entire path.", "If mobile connectivity delivers 30 Mb/s of useful throughput and three clients transfer simultaneously, ideal equal sharing would be 10 Mb/s each. Actual distribution may be unequal due to protocols, signal and client demand.")),
    "DNS" to DetailedLesson(listOf("DNS este sistemul care asociază numele site-urilor cu informații de rețea, inclusiv adresele IP. El ajută telefonul să găsească adresa numerică a unui serviciu.", "Imaginează-ți că internetul are o agendă de contacte, asemănătoare celei din telefonul tău. Când vrei să suni pe cineva, cauți numele persoanei, fără să memorezi numărul. La fel, când scrii numele unui site, DNS ajută telefonul să afle adresa IP, adică adresa numerică folosită în comunicația prin rețea. Uneori există mai multe adrese pentru același nume. Telefonul poate păstra temporar rezultatul pentru a evita căutările repetate. DNS nu descarcă pagina și nu confirmă că site-ul este de încredere.", "Când scrii site.example în browser, telefonul poate căuta adresa asociată, de exemplu 192.0.2.10 în schema cu agenda de contacte. Apoi încearcă să contacteze serviciul. Dacă nu află adresa, pagina poate să nu se deschidă chiar dacă Wi-Fi funcționează. Numele și adresa sunt fictive, rezervate documentației.", "DNS este un sistem distribuit de asociere a numelor cu informații de rețea. DNS funcționează ca o agendă împărțită între mai multe sisteme. Un serviciu numit resolver caută răspunsul pentru telefon. Dacă nu îl are deja, poate întreba alte servere, până ajunge la sursa responsabilă pentru domeniul respectiv.", "Răspunsul poate include o adresă IPv4 sau IPv6, două formate de adrese de rețea. Rezultatul are o durată de păstrare numită TTL, adică intervalul pentru care răspunsul memorat poate fi reutilizat fără o nouă căutare. DNSSEC permite verificarea autenticității datelor semnate. DNS over TLS și DNS over HTTPS pot proteja întrebările și răspunsurile pe legătura către resolver. Aceste protecții nu dovedesc că site-ul este legitim.", "Dacă o adresă poate fi păstrată 300 de secunde, după două minute mai rămân trei minute. În acest interval, un sistem care respectă durata poate folosi răspunsul memorat. De aceea, o schimbare a adresei unui site nu devine neapărat vizibilă imediat tuturor."), listOf("DNS is a system that associates website names with network information, including IP addresses. It helps your phone find the numerical address of a service.", "Imagine the internet has a contact directory, much like the one on your phone. When calling someone, you look up their name rather than memorizing their number. Similarly, when you type a website name, DNS helps find its IP address, the numerical address used for network communication. A name can have multiple addresses. Your phone may temporarily remember results to avoid repeated lookups. DNS does not download the page or establish that a website is trustworthy.", "When you type site.example into a browser, your phone may look up its associated address, such as 192.0.2.10 in the contact-list diagram. It then attempts to contact the service. If the lookup fails, the page may not open even when Wi-Fi works. Both examples are reserved for documentation.", "DNS is a distributed system associating names with network information. DNS works like a directory shared across multiple systems. A service called a resolver looks up answers for your phone. If it does not already have the answer, it can ask other servers until it reaches the source responsible for the domain.", "An answer may include an IPv4 or IPv6 address, two network address formats. Results have a retention period called TTL, the interval during which a cached answer can be reused without a new lookup. DNSSEC can verify authenticity of signed data. DNS over TLS and DNS over HTTPS can protect queries and responses on the connection to the resolver. These protections do not establish website legitimacy.", "If an address may be retained for 300 seconds, after two minutes three minutes remain. During that interval a system respecting the retention period may reuse the stored answer. This explains why a website address change may not become visible to everyone immediately.")),
    "Phishing" to DetailedLesson(listOf("Phishingul este o formă de înșelăciune în care un mesaj, un apel sau o pagină pretinde că provine dintr-o sursă de încredere. Scopul poate fi obținerea unor informații, a unor bani sau a accesului la un cont. Nu presupune obligatoriu exploatarea unei defecțiuni a telefonului: deseori mecanismul principal este manipularea încrederii.", "Imaginează-ți un document care imită aspectul unui document autentic, fără să provină de la instituția indicată. Aspectul unui mesaj și identitatea reală a expeditorului sunt lucruri diferite. O siglă, un nume cunoscut sau o formulare oficială pot fi imitate. Presiunea timpului și promisiunile pot influența evaluarea situației. Un mesaj poate conduce către o pagină care seamănă cu un serviciu real, fără să aparțină acelui serviciu. Două pagini pot arăta la fel, chiar dacă adresele lor sunt diferite.", "O persoană primește un e-mail despre o presupusă problemă a contului. Pagina indicată seamănă cu pagina serviciului cunoscut, dar aparține altei entități. Simpla recepționare a mesajului nu înseamnă că parola a fost divulgată. Exemplul separă comunicarea înșelătoare de eventualele consecințe ale interacțiunii.", "Phishingul aparține ingineriei sociale, adică influențării deciziilor umane pentru a obține un rezultat neautorizat. Poate combina imitarea identității, trimiterea către o altă destinație și colectarea datelor.", "În comunicațiile web, numele domeniului (numele folosit în adresa web), operatorul serviciului (entitatea care îl administrează) și aspectul paginii reprezintă niveluri distincte. HTTPS, protocolul care protejează conexiunea web, poate proteja transportul către un server fără să garanteze legitimitatea activității acelui server. Verificarea tehnică a domeniului expeditorului de e-mail poate reduce anumite falsificări, dar nu dovedește adevărul mesajului. Phishingul direcționat către persoane sau grupuri specifice este numit spear phishing.", "Două pagini pot afișa același logo și pot avea conexiuni HTTPS valide, dar pot aparține unor domenii diferite. Certificatul conexiunii nu demonstrează că cele două organizații sunt identice. Exemplul ilustrează diferența dintre protecția transportului, identitatea serviciului și încrederea în conținut."), listOf("Phishing is deception in which a message, call or page claims to come from a trusted source. Its goal may be information, money or account access. It does not necessarily exploit a phone defect: manipulation of trust is often central.", "Imagine a document imitating an authentic document without coming from the named institution. Message appearance and actual sender identity are distinct. Logos, familiar names and official language may be imitated. Time pressure and promises can influence judgment. A message may lead to a page resembling a real service without belonging to it. Two pages can look identical even when their addresses differ.", "Someone receives an email about an alleged account problem. The indicated page resembles the known service but belongs to another entity. Merely receiving a message does not mean a password has been disclosed. This separates deceptive communication from possible consequences of interaction.", "Phishing is a form of social engineering, influencing human decisions to achieve unauthorized outcomes. It may combine impersonation, directing someone to another destination and collecting data.", "In web communication, the domain (the name used in a web address), service operator (the entity running it) and page appearance are distinct layers. HTTPS, the protocol securing web connections, may protect transport to a server without guaranteeing the legitimacy of its activity. Technical verification of the sender's email domain can reduce some forms of impersonation but cannot prove a message is truthful. Phishing targeting specific individuals or groups is called spear phishing.", "Two pages can display the same logo and have valid HTTPS connections while belonging to different domains. Connection certificates do not establish that the organizations are identical. This illustrates the difference between transport protection, service identity and trust in content.")),
    "Smishing" to DetailedLesson(listOf("Smishingul este phishing realizat prin SMS sau mesaje text. Denumirea combină SMS și phishing. Mesajul poate pretinde că vine de la o instituție, un curier sau un serviciu cunoscut, iar scopul poate fi obținerea unor date ori inițierea unei plăți.", "Imaginează-ți un bilețel care poartă numele unei firme, fără să știi cine l-a scris. Un SMS este un mesaj transportat printr-un sistem de comunicații. Textul său reprezintă afirmațiile expeditorului, nu o dovadă independentă a identității. Pe unele sisteme, identificatorul afișat poate fi imitat. Mesajele scurte au puțin spațiu pentru context, iar ecranul telefonului poate afișa doar o parte dintr-o adresă. Un link este un text sau un element care indică o adresă, nu pagina către care conduce. În schema formelor de phishing, SMS-ul este canalul prin care ajunge mesajul înșelător.", "Un mesaj pretinde că un colet așteaptă o taxă suplimentară. Existența unui colet real nu demonstrează că mesajul este autentic. Mesajul, firma de transport și pagina de plată sunt trei elemente distincte. O solicitare falsă poate exista chiar atunci când persoana așteaptă într-adevăr o livrare.", "Smishingul folosește mesageria pentru inginerie socială, adică manipularea deciziilor. SMS este serviciul de mesaje scurte, RCS este un standard de mesagerie cu funcții suplimentare, iar aplicațiile de mesagerie prin internet folosesc propriile servicii. Aceste canale au mecanisme diferite de identificare.", "Identificatorul expeditorului nu este echivalent cu o semnătură criptografică verificată a conținutului (o dovadă matematică a originii și integrității datelor, atunci când cheia este de încredere). Aplicațiile pot grupa mesajele după identificator, iar filtrarea spamului produce estimări, nu verdicte infailibile. Deschiderea unei adrese poate implica rezoluție DNS (aflarea adresei de rețea asociate unui nume), conexiune și redirecționări (treceri către alte adrese). Riscul diferă între simpla recepție, accesarea destinației și divulgarea datelor.", "De exemplu, două mesaje apar sub același nume comercial. Unul aparține unui flux legitim, celălalt nu. Asemănarea afișării nu stabilește aceeași origine. Un filtru poate clasifica diferit cele două mesaje, dar clasificarea nu reprezintă dovadă absolută."), listOf("Smishing is phishing through SMS or text messages. The term combines SMS and phishing. Messages may impersonate institutions, couriers or familiar services to obtain data or initiate payments.", "Imagine a note bearing a company's name without knowing who wrote it. An SMS travels through a communication system. Its text contains sender claims, not independent proof of identity. On some systems displayed sender identifiers may be imitated. Short messages offer little context and small screens can truncate addresses. A link is text or an element pointing to an address, not the page it leads to. In the phishing diagram, SMS is the channel carrying the deceptive message.", "A message claims a parcel requires an extra fee. A real pending parcel does not establish the authenticity of that message. The message, delivery company and payment page are distinct. A false request can coincide with a genuine delivery.", "Smishing uses messaging for social engineering, meaning manipulation of decisions. SMS is the short message service, RCS is a messaging standard with additional features, and internet messaging apps use their own services. These channels have different identity mechanisms.", "A sender identifier is not equivalent to a verified cryptographic signature of content (mathematical evidence of origin and integrity when the key is trusted). Apps may group messages by identifier, while spam filters provide estimates rather than infallible judgments. Opening an address may involve DNS resolution (finding the network address associated with a name), connections and redirects (transitions to other addresses). Risk differs between receipt, visiting a destination and disclosing information.", "For example, two messages appear under one commercial name. One belongs to a legitimate flow and the other does not. Similar display does not establish common origin. A filter may classify them differently, but classification is not absolute proof.")),
    "Vishing" to DetailedLesson(listOf("Vishingul este o formă de înșelăciune prin apeluri sau conversații vocale, bazată pe manipularea încrederii. Apelantul poate pretinde că reprezintă o organizație sau o persoană cunoscută. Vocea, numărul afișat și identitatea reală nu sunt același lucru.", "Imaginează-ți o persoană care se prezintă la interfon drept reprezentantul unei instituții. Prezentarea nu este în sine o dovadă a identității. Conversația permite adaptarea mesajului la răspunsurile interlocutorului. Tonul, autoritatea pretinsă și urgența pot influența deciziile. Un apel poate fi înșelător fără ca telefonul să fie infectat. Identificarea apelantului afișează informațiile despre numărul transmis prin rețea, dar nu confirmă întotdeauna cine vorbește. În schema formelor de phishing, vishingul este ramura comunicării vocale.", "Un apelant pretinde că există o problemă bancară. Ecranul poate afișa un număr familiar, dar acest fapt nu confirmă identitatea interlocutorului. Cunoașterea numelui persoanei apelate nu demonstrează nici ea că apelantul reprezintă banca. Exemplul evidențiază diferența dintre informații cunoscute și autoritate reală.", "Vishingul combină comunicația vocală cu manipularea socială. Spoofingul identității apelantului înseamnă falsificarea identității afișate la apel, astfel încât aceasta să nu reflecte fidel originea.", "Rețelele telefonice și serviciile VoIP (telefonie prin rețele care folosesc protocolul internet) transportă semnalizare (informații de control ale apelului) și conținut vocal. Mecanismele de validare a identității apelurilor depind de infrastructură și regiune. Chiar și validarea unui număr nu demonstrează că afirmațiile persoanei sunt adevărate. Sinteza vocală (generarea artificială a vocii) poate adăuga o imitație a vocii; autentificarea transportului și autentificarea vorbitorului rămân probleme separate.", "Două apeluri pot afișa același identificator, dar pot proveni din contexte diferite. Un apel autentic poate transmite informații greșite, iar unul cu identitate falsificată poate include detalii adevărate. Aceste situații demonstrează că identitatea, conținutul și autorizarea sunt dimensiuni distincte."), listOf("Vishing is deception through calls or voice conversations, based on manipulating trust. A caller may claim to represent an organization or familiar person. Voice, displayed number and actual identity are not identical.", "Imagine someone introducing themselves over an intercom as an institution's representative. The introduction is not itself proof of identity. Conversation allows messages to adapt to responses. Tone, claimed authority and urgency can influence decisions. A call may be deceptive without infecting the phone. Caller identification displays information about the number supplied by the network, but does not always confirm who is speaking. In the phishing diagram, vishing is the voice communication branch.", "A caller claims there is a banking problem. The screen may show a familiar number, but this does not confirm the speaker's identity. Knowing the recipient's name does not establish that the caller represents the bank. Known information differs from actual authority.", "Vishing combines voice communication with social manipulation. Caller ID spoofing means falsifying the displayed caller identity so that it does not faithfully reflect the origin.", "Telephone networks and VoIP services (telephony over networks using the Internet Protocol) carry signaling (call-control information) and voice content. Caller identity validation depends on infrastructure and region. Even validating a number does not prove a speaker's claims are true. Voice synthesis (artificial generation of speech) may add impersonation; transport authentication and speaker authentication remain separate.", "Two calls may display the same identifier but arise from different contexts. An authentic call may contain incorrect information, and a spoofed call may contain true details. Identity, content and authorization are distinct dimensions.")),
    "Coduri QR frauduloase" to DetailedLesson(listOf("Un cod QR este o reprezentare vizuală a unor date. Poate conține text, o adresă web sau alte informații. Un cod fraudulos folosește această reprezentare pentru a conduce utilizatorul către un context înșelător.", "Codul seamănă cu o etichetă care poate fi citită automat. Forma sa nu dovedește cine l-a creat. Camera și aplicația de scanare interpretează modelul de pătrate, apoi pot afișa datele sau propune o acțiune. Scanarea, deschiderea unei pagini și efectuarea unei plăți sunt etape distincte. Nu orice cod necunoscut este fraudulos. În schema formelor de phishing, quishingul folosește codul QR drept mijloc de orientare către conținut înșelător.", "Pe un afiș de plată poate apărea un autocolant care acoperă codul original. Codul nou poate fi perfect lizibil, dar poate indica o altă destinație. Aspectul afișului rămâne familiar, în timp ce informația codificată s-a schimbat. Exemplul separă validitatea tehnică a codului de autenticitatea destinației.", "Codurile QR folosesc module, adică pătrățele care reprezintă informații, și mecanisme de corectare a erorilor, care pot permite citirea datelor chiar dacă o parte a codului este deteriorată. Corectarea erorilor nu este autentificare criptografică: nu dovedește cine a creat codul.", "Scannerul decodează datele, adică transformă modelul vizual în informația reprezentată, și poate delega interpretarea unui browser sau unei aplicații. O adresă codificată poate avea redirecționări, iar comportamentul ulterior depinde de aplicație și sistem. Quishingul este phishingul care utilizează coduri QR. Un cod lizibil, o conexiune criptată și o destinație legitimă sunt proprietăți independente.", "Două coduri pot fi decodificate fără erori și pot reprezenta două adrese diferite. Unul indică serviciul legitim, celălalt o pagină care îl imită. Corectarea erorilor poate ajuta citirea ambelor coduri, dar nu decide care destinație aparține organizației reale."), listOf("A QR code visually represents data. It may contain text, a web address or other information. A fraudulent code uses that representation to direct a user into a deceptive context.", "A code resembles a machine-readable label. Its shape does not prove who created it. A camera and scanner interpret its square pattern, then may display data or propose an action. Scanning, opening a page and making a payment are distinct stages. Not every unfamiliar code is fraudulent. In the phishing diagram, quishing uses a QR code as a way of directing someone to deceptive content.", "A payment sign may have a sticker covering the original code. The replacement may be perfectly readable but point elsewhere. The sign remains familiar while encoded information changes. Technical code validity differs from destination authenticity.", "QR codes use modules, small squares representing information, and error correction, which may allow reading even when part of the code is damaged. Error correction is not cryptographic authentication: it does not prove who created the code.", "A scanner decodes data, converting the visual pattern into the represented information, and may delegate interpretation to a browser or app. Encoded addresses may redirect, and subsequent behavior depends on the app and system. Quishing is phishing using QR codes. Readability, encrypted connections and legitimate destinations are independent properties.", "Two codes may decode without errors and represent different addresses. One points to a legitimate service, the other to an imitation. Error correction helps read both but does not establish which destination belongs to the real organization.")),
    "Deepfake" to DetailedLesson(listOf("Un deepfake este un material audio sau vizual sintetizat ori modificat cu tehnici de inteligență artificială pentru a crea o reprezentare aparent autentică. Poate imita vocea, fața sau mișcările unei persoane. Materialele sintetice pot avea utilizări legitime, iar existența lor nu implică automat fraudă.", "Imaginează-ți un actor care imită vocea unei alte persoane. În cazul unui deepfake, asemănarea vocii sau a aspectului poate fi produsă prin software, fără participarea persoanei imitate. O înregistrare nu este întotdeauna dovada că persoana reprezentată a spus sau a făcut ceea ce apare în ea. Calitatea variază, iar defectele vizibile sau sonore nu sunt criterii infailibile. Un material autentic poate avea defecte din cauza compresiei (reducerii dimensiunii fișierului) sau iluminării. O simulare cu două grile de câte 100 de materiale arată că un detector poate greși în ambele direcții: poate marca un material autentic drept fals sau poate rata unul sintetic.", "Un mesaj vocal pare să provină de la o persoană cunoscută. Vocea seamănă cu a acesteia, dar mesajul poate fi sintetizat. Asemănarea sunetului nu demonstrează originea înregistrării. Exemplul explică diferența dintre recunoașterea unei caracteristici și verificarea autenticității unui mesaj.", "Modelele generative sunt sisteme de inteligență artificială care pot produce materiale noi pe baza unor tipare învățate. Ele pot sintetiza sunete și imagini care reproduc caracteristici ale unei persoane. Modificarea poate afecta întregul material sau numai anumite porțiuni.", "Detectarea poate utiliza artefacte statistice (tipare neobișnuite în date), informații de proveniență (despre originea și istoricul materialului) și context. Compresia și transformările ulterioare pot modifica indiciile, iar detectoarele pot produce rezultate fals pozitive (material autentic marcat ca fals) și fals negative (material sintetic nedetectat). Semnăturile de proveniență pot documenta anumite etape, dar absența lor nu dovedește falsificarea. Autenticitatea unui fișier și adevărul afirmațiilor sale sunt aspecte distincte.", "În exemplul simulat V14, cu 100 de materiale autentice și 100 sintetice, un detector marchează 5 autentice și 90 sintetice. Rezultă 5% alarme false dintre materialele autentice, 90% sensibilitate (proporția materialelor sintetice detectate) și 10 materiale sintetice nedetectate. Cele două valori ale simulării pot varia independent. Valorile nu sunt performanțe reale și nu garantează rezultate similare pe alte materiale."), listOf("A deepfake is audio or visual material synthesized or altered using AI techniques to create an apparently authentic representation. It may imitate someone's voice, face or movements. Synthetic media can have legitimate uses and is not automatically fraudulent.", "Imagine an actor imitating another person's voice. With a deepfake, software may reproduce a person's voice or appearance without their participation. A recording is not always proof that the represented person said or did what appears in it. Quality varies, and visible or audible defects are not infallible criteria. Authentic media can have defects from compression (reducing file size) or lighting. A simulation with two grids of 100 items each shows that a detector can make errors in both directions: flag authentic material as fake or miss synthetic material.", "A voice message seems to come from someone familiar. It sounds like them, but may be synthesized. Similar sound does not prove recording origin. This distinguishes recognizing a characteristic from verifying message authenticity.", "Generative models are AI systems that can produce new material based on learned patterns. They can synthesize sounds and images reproducing characteristics of a person. Manipulation may affect the whole material or selected portions.", "Detection may use statistical artifacts (unusual patterns in data), provenance information (about the material's origin and history) and context. Compression and later transformations may alter evidence, and detectors can return false positives (authentic material flagged as fake) and false negatives (synthetic material missed). Provenance signatures can document some stages, but their absence does not prove fabrication. File authenticity and the truth of its claims are distinct.", "In the V14 simulation, with 100 authentic and 100 synthetic items, a detector flags 5 authentic and 90 synthetic items. This gives a 5% false alarm rate among authentic items, 90% sensitivity (the proportion of synthetic items detected), and 10 missed synthetic items. The two simulation values can vary independently. These are not real performance results and do not guarantee similar results elsewhere.")),
    "Blocarea ecranului" to DetailedLesson(listOf("Blocarea ecranului este mecanismul care restricționează accesul la interfața telefonului până la autentificare. Telefonul poate continua să primească apeluri sau notificări chiar când este blocat. Blocarea nu înseamnă oprirea sistemului și nici întreruperea tuturor aplicațiilor.", "Imaginează-ți o locuință cu ușa încuiată, în care instalațiile continuă să funcționeze. Android verifică identitatea printr-un PIN, o parolă, un model sau o metodă biometrică acceptată. Informațiile vizibile înainte de deblocare depind de configurarea telefonului. Blocarea ecranului și criptarea datelor sunt mecanisme complementare, dar distincte. După prima deblocare de la pornire, unele date pot rămâne disponibile serviciilor autorizate chiar dacă ecranul se blochează din nou.", "Un telefon blocat primește un mesaj. Sistemul poate afișa doar numele aplicației, conținutul mesajului sau nicio notificare, în funcție de configurare. Persoana care vede ecranul nu primește automat acces la conversație. După autentificare, utilizatorul poate deschide aplicația. Exemplul arată diferența dintre informațiile afișate pe ecranul blocat și accesul la sesiunea utilizatorului.", "Android folosește Keyguard, interfața care controlează accesul la sesiunea utilizatorului. Verificarea acreditărilor, adică a informațiilor care dovedesc dreptul de acces, poate implica hardware securizat, în funcție de telefon.", "Gatekeeper sau mecanisme echivalente pot verifica acreditările și limita încercările. Android poate utiliza tokenuri de autentificare (dovezi digitale ale unei verificări reușite) pentru autorizarea operațiilor cu chei criptografice. În criptarea bazată pe fișiere, datele disponibile înainte de prima deblocare diferă de datele protejate prin acreditările utilizatorului. Blocarea ulterioară a ecranului nu implică automat eliminarea tuturor cheilor din memorie. Politicile de autentificare și acces depind de versiunea Android și de implementarea hardware.", "După repornire, o aplicație compatibilă cu Direct Boot (funcționare limitată înainte de prima deblocare) poate primi evenimente și utiliza date din spațiul protejat la nivel de dispozitiv. Datele din spațiul protejat prin acreditări devin disponibile după prima deblocare. Dacă utilizatorul blochează apoi ecranul, unele servicii pot continua să lucreze. Exemplul diferențiază starea de pornire, autentificarea inițială și blocarea interfeței."), listOf("Screen lock restricts access to the phone interface until authentication. Calls and notifications can still arrive while locked. Locking does not shut down the operating system or stop every app.", "Imagine a locked house whose utilities continue operating. Android verifies identity through a PIN, password, pattern or accepted biometric method. Information visible before unlocking depends on configuration. Screen locking and encryption are complementary but distinct. After the first unlock following startup, some data may remain available to authorized services even when the screen locks again.", "A locked phone receives a message. Depending on settings, it may display the app name, message content or no notification. Someone viewing the screen does not automatically gain access to the conversation. After authentication the user can open the app. This distinguishes lock-screen information from access to the user session.", "Android uses Keyguard, the interface controlling access to the user session. Credential verification, checking information establishing access rights, may involve secure hardware depending on the phone.", "Gatekeeper or equivalent mechanisms can verify credentials and throttle attempts. Android may use authentication tokens (digital evidence of a successful check) to authorize cryptographic key operations. With file-based encryption, data available before first unlock differs from credential-protected data. Relocking does not automatically evict all keys from memory. Authentication and access policies depend on Android version and hardware implementation.", "After restart, a app supporting Direct Boot (limited operation before first unlock) may receive events and use device-protected storage. Credential-protected storage becomes available after first unlock. If the user then locks the screen, some services can continue working. This distinguishes startup state, initial authentication and interface locking.")),
    "Criptare" to DetailedLesson(listOf("Criptarea transformă informațiile într-o reprezentare care nu poate fi interpretată în mod normal fără cheia potrivită. Datele nu dispar, ci sunt protejate printr-o transformare matematică reversibilă cu cheia necesară.", "Imaginează-ți un document păstrat într-un seif. Criptarea poate proteja fișierele stocate sau informațiile transmise prin internet. În primul caz, protecția vizează datele de pe dispozitiv. În al doilea, protecția vizează comunicația dintre punctele care folosesc protocolul. Criptarea de la un capăt la altul urmărește ca mesajul să poată fi citit la capetele autorizate, nu de intermediarii serviciului. Aceste mecanisme nu sunt identice și nu împiedică toate formele de acces la informații.", "De exemplu, o fotografie stocată pe telefon și trimisă printr-un serviciu de mesagerie. Copia locală poate fi protejată prin criptarea dispozitivului, iar transmisia printr-un protocol criptat. Dacă serviciul folosește criptare de la un capăt la altul, conținutul mesajului este protejat și față de intermediari, în limitele implementării. Fotografia poate fi totuși vizibilă pe telefonul destinatarului după decriptare.", "Criptarea folosește algoritmi, adică reguli matematice, și chei, valori care controlează transformarea datelor originale (text clar) în date criptate (text cifrat). Criptarea simetrică folosește aceeași cheie secretă pentru criptare și decriptare. Criptografia asimetrică folosește perechi de chei cu roluri distincte.", "Android modern utilizează criptarea bazată pe fișiere pe dispozitivele compatibile, cu clase de stocare protejate diferit. Android Keystore, mecanismul de administrare a cheilor, poate proteja cheile și poate utiliza hardware securizat. Protocoalele TLS (reguli de protejare a conexiunilor) protejează comunicația între capetele conexiunii, dar serverul poate avea acces la conținut. Criptarea autentificată poate proteja și integritatea datelor. Protecția depinde de gestionarea cheilor, implementare și starea dispozitivului; criptarea nu ascunde automat toate metadatele, precum momentul comunicării.", "Într-un serviciu obișnuit cu TLS, mesajul poate fi decriptat la server și criptat din nou către destinatar. Într-un sistem cu criptare de la un capăt la altul, serverul poate retransmite textul cifrat fără cheia de decriptare a mesajului. În ambele cazuri, dispozitivele finale pot afișa textul clar. Exemplul evidențiază locul unde se termină protecția criptografică."), listOf("Encryption transforms information into a representation that cannot normally be interpreted without the appropriate key. Data does not disappear; it is protected through a mathematical transformation reversible with the necessary key.", "Imagine a document kept in a safe. Encryption can protect stored files or information transmitted over the internet. The first protects device data, while the second protects communication between protocol endpoints. End-to-end encryption aims to keep messages readable at authorized endpoints rather than by service intermediaries. These mechanisms differ and do not prevent every form of information access.", "For example, a photo stored on a phone and sent through messaging. The local copy may be protected by device encryption and transmission by an encrypted protocol. With end-to-end encryption, message content is also protected from intermediaries within implementation limits. The recipient can still view the decrypted photo.", "Encryption uses algorithms, mathematical rules, and keys, values controlling the transformation of original data (plaintext) into encrypted data (ciphertext). Symmetric encryption uses the same secret key for encryption and decryption. Asymmetric cryptography uses key pairs with distinct roles.", "Modern Android uses file-based encryption on compatible devices, with differently protected storage classes. Android Keystore, the key-management mechanism, can protect keys and use secure hardware. TLS (a protocol for securing connections) protects communication between connection endpoints, but servers may access content. Authenticated encryption can also protect integrity. Protection depends on key management, implementation and device state; encryption does not automatically hide all metadata, such as communication timing.", "In an ordinary TLS-based service, a message may be decrypted at the server and encrypted again toward the recipient. In an end-to-end encrypted system, the server may relay ciphertext without the message decryption key. Both systems can display plaintext on final devices. This illustrates where cryptographic protection ends.")),
    "Autentificare în doi pași" to DetailedLesson(listOf("Autentificarea în doi pași presupune două etape de verificare înainte de acordarea accesului. Etapele pot utiliza o parolă și o confirmare pe alt dispozitiv. Scopul este reducerea dependenței de un singur secret.", "Imaginează-ți intrarea într-o clădire unde prezinți un permis și confirmi separat dreptul de acces. Factorii de autentificare pot reprezenta ceva ce știi, ceva ce deții sau o caracteristică biometrică. Două etape nu înseamnă neapărat doi factori independenți: două parole aparțin aceleiași categorii. Codurile temporare, confirmările și cheile de securitate funcționează diferit. Protecția depinde și de modul în care serviciul verifică identitatea și permite recuperarea contului.", "O persoană introduce parola unui cont, iar serviciul solicită și confirmarea pe telefon. Cunoașterea parolei nu este suficientă pentru finalizarea autentificării dacă a doua verificare nu este îndeplinită. Dacă sesiunea este deja autorizată, serviciul poate să nu repete verificarea la fiecare accesare. Exemplul separă autentificarea inițială de utilizarea unei sesiuni existente.", "Autentificarea multifactor combină dovezi din categorii distincte: ceva ce știi, ceva ce deții sau o caracteristică biometrică. Verificarea în doi pași descrie ordinea verificărilor, fără a garanta că dovezile aparțin unor categorii diferite.", "TOTP, un mecanism de parole temporare bazate pe timp, generează coduri pe baza unui secret comun și a timpului. Confirmările push pot asocia o solicitare cu un dispozitiv înregistrat. WebAuthn, un standard de autentificare web, utilizează criptografie cu chei publice și poate lega autentificarea de originea serviciului, reducând anumite riscuri de phishing. Codurile introduse manual nu oferă automat aceeași protecție. Recuperarea contului, tokenurile de sesiune (dovezi digitale ale unei sesiuni autorizate) și înregistrarea dispozitivelor fac parte din modelul de securitate.", "Un serviciu verifică o parolă și un cod temporar, iar altul verifică o semnătură criptografică legată de originea site-ului. Ambele pot implica verificări suplimentare, dar proprietățile lor diferă. Un cod poate fi transmis manual către altă pagină, în timp ce verificarea originii limitează utilizarea unei semnături pentru un domeniu diferit. Exemplul arată de ce metodele nu sunt echivalente."), listOf("Two-step verification requires two verification stages before access is granted. They may use a password and confirmation on another device. The aim is to reduce dependence on a single secret.", "Imagine entering a building where you present a pass and separately confirm your access rights. Authentication factors can represent something you know, something you possess or a biometric characteristic. Two steps do not necessarily mean two independent factors: two passwords belong to the same category. Temporary codes, confirmations and security keys work differently. Protection also depends on identity verification and account recovery.", "A person enters an account password and the service requests phone confirmation. Knowing the password is insufficient if the second check is not completed. An already authorized session may not require repeated verification on every visit. This separates initial authentication from existing session use.", "Multifactor authentication combines evidence from distinct categories: something you know, something you possess or a biometric characteristic. Two-step verification describes the sequence of checks without guaranteeing that evidence comes from different categories.", "TOTP, a time-based one-time password mechanism, generates codes from a shared secret and time. Push confirmations can associate requests with enrolled devices. WebAuthn, a web authentication standard, uses public-key cryptography and can bind authentication to the service origin, reducing certain phishing risks. Manually entered codes do not automatically offer equivalent protection. Account recovery, session tokens (digital evidence of an authorized session) and device enrollment are part of the security model.", "One service verifies a password and temporary code, while another verifies a cryptographic signature bound to the website origin. Both may involve additional checks but have different properties. A code can be manually relayed to another page, while origin verification limits signature use for a different domain. The methods are not equivalent.")),
    "Biometrie" to DetailedLesson(listOf("Biometria utilizează caracteristici fizice pentru verificarea identității, precum amprenta sau trăsăturile feței. Telefonul compară măsurătorile cu un model înregistrat anterior. Rezultatul este o estimare a potrivirii, nu o certitudine absolută.", "Imaginează-ți compararea unei amprente cu un model de referință, fără a presupune că două măsurători vor fi perfect identice. Senzorii de amprentă pot utiliza tehnologii capacitive, optice sau ultrasonice. Recunoașterea facială poate utiliza imagini sau informații de profunzime, în funcție de dispozitiv. Sistemul extrage caracteristici și le compară cu modelul biometric. Lumina, poziția, umezeala sau alte condiții pot influența rezultatul. Metodele biometrice diferă ca precizie și nivel de securitate.", "Un utilizator își deblochează telefonul cu amprenta în condiții obișnuite, dar senzorul poate respinge aceeași amprentă când degetul este umed. Respingerea nu înseamnă automat că modelul înregistrat a dispărut. După repornire, sistemul poate solicita PIN-ul înainte de a permite utilizarea biometriei. Aceste situații reflectă atât limitele măsurării, cât și regulile de autentificare.", "Sistemele biometrice extrag caracteristici măsurabile și calculează un scor de asemănare față de un șablon, adică un model numeric de referință. Pragul de acceptare este limita de la care sistemul consideră potrivirea suficientă.", "Acceptarea falsă înseamnă acceptarea unei persoane neautorizate, iar respingerea falsă înseamnă respingerea unei persoane autorizate. Modificarea pragului poate schimba compromisul dintre ele. Detectarea prezentărilor frauduloase și protejarea șabloanelor sunt aspecte distincte. Android clasifică metodele biometrice în funcție de cerințe de securitate; BiometricPrompt, interfața Android de autentificare biometrică, permite aplicațiilor să solicite autentificare fără acces direct la șablonul biometric. Implementarea depinde de hardware și de versiunea sistemului.", "De exemplu, într-un test cu 1.000 de încercări legitime, 20 sunt respinse, rezultând o rată de respingere de 2%. Într-un test separat cu 10.000 de încercări nelegitime, una este acceptată, rezultând 0,01%. Aceste valori sunt ilustrative, nu specificații ale telefonului. Ele arată de ce confortul utilizării și rezistența la acceptări eronate trebuie evaluate separat."), listOf("Biometrics uses physical characteristics such as fingerprints or facial features to verify identity. The phone compares measurements with a previously enrolled template. The result is an estimate of similarity, not absolute certainty.", "Imagine comparing a fingerprint with a reference pattern, without assuming two measurements will be perfectly identical. Fingerprint sensors may use capacitive, optical or ultrasonic technology. Facial recognition may use images or depth information depending on hardware. The system extracts features and compares them with a template. Lighting, position, moisture and other conditions can affect results. Biometric methods differ in accuracy and security.", "A user unlocks a phone with a fingerprint under ordinary conditions, but the sensor may reject the same finger when wet. Rejection does not automatically mean the template disappeared. After restart, the system may require a PIN before allowing biometrics. These situations reflect measurement limits and authentication rules.", "Biometric systems extract measurable features and calculate a similarity score against a template, a numerical reference model. The acceptance threshold is the boundary at which the system considers a match sufficient.", "False acceptance means accepting an unauthorized person; false rejection means rejecting an authorized person. Changing the threshold can alter their tradeoff. Presentation attack detection and template protection are separate concerns. Android classifies biometrics according to security requirements; BiometricPrompt, Android's biometric authentication interface, lets apps request authentication without direct access to biometric templates. Implementation depends on hardware and system version.", "For example, in a test of 1,000 legitimate attempts, 20 are rejected, giving a 2% rejection rate. In a separate test of 10,000 illegitimate attempts, one is accepted, giving 0.01%. These are illustrative figures, not phone specifications. They show why convenience and resistance to erroneous acceptance are evaluated separately.")),
    "Parolă și PIN" to DetailedLesson(listOf("Parola și PIN-ul sunt informații secrete utilizate pentru verificarea accesului. PIN-ul este format din cifre, iar parola poate include litere, cifre și alte caractere. Un cod de deblocare local și parola unui cont online au roluri diferite.", "Imaginează-ți un lacăt cu rotițe numerotate: fiecare poziție suplimentară mărește numărul combinațiilor posibile. Pentru parole, diversitatea caracterelor poate mări și ea numărul combinațiilor. Totuși, oamenii nu aleg întotdeauna combinații cu aceeași probabilitate. Sistemele pot limita încercările și pot introduce întârzieri. De aceea, numărul matematic de combinații nu indică singur rezistența reală a unui telefon sau cont. Un PIN poate participa și la protejarea accesului la chei criptografice, în funcție de implementare.", "Un PIN de patru cifre are 10.000 de combinații dacă sunt permise toate secvențele, inclusiv cele care încep cu zero. Un PIN de șase cifre are un milion. Diferența este de o sută de ori în spațiul combinațiilor, dar nu înseamnă automat că un telefon poate fi compromis într-un timp calculat direct din aceste valori. Regulile de verificare și alegerea codului contează.", "Pentru un secret ales aleatoriu, cu toate simbolurile la fel de probabile și alegeri independente, dacă există N simboluri disponibile pentru fiecare dintre cele L poziții, numărul combinațiilor este N la puterea L. Entropia ideală exprimă incertitudinea alegerii în biți și este logaritmul în baza doi al numărului combinațiilor. Un bit suplimentar dublează spațiul posibil în acest model.", "Distribuția reală a secretelor poate fi neuniformă. Verificarea locală poate implica hardware securizat și limitarea încercărilor. Serviciile online pot utiliza funcții de derivare a cheilor (transformări matematice ale parolei), valori salt (date suplimentare, de regulă aleatorii, care diferențiază rezultatele pentru parole identice) și politici de autentificare. Aceste mecanisme diferă de simpla stocare a parolei în clar. Rezistența depinde de modelul de amenințare, implementare și posibilitatea verificării încercărilor online sau offline.", "Un PIN uniform de șase cifre are aproximativ 19,93 biți de entropie ideală, iar unul de opt cifre aproximativ 26,58 biți. Diferența este de aproximativ 6,64 biți, corespunzând unui spațiu de o sută de ori mai mare. Dacă alegerea nu este uniformă, entropia efectivă poate fi mai mică. Exemplul descrie proprietăți matematice, nu o estimare a timpului de compromitere."), listOf("Passwords and PINs are secrets used to verify access. A PIN consists of digits, while a password may contain letters, digits and other characters. A local unlock code and an online account password serve different roles.", "Imagine a lock with numbered wheels: each additional position increases the number of possible combinations. For passwords, character diversity can also increase the number of combinations. People do not always choose combinations with equal probability. Systems may throttle attempts and introduce delays. Mathematical combination counts alone therefore do not establish actual phone or account resistance. A PIN may also help protect access to cryptographic keys depending on implementation.", "A four-digit PIN has 10,000 combinations if all sequences are allowed, including leading zeros. A six-digit PIN has one million. The combination space is one hundred times larger, but this does not automatically establish a time to compromise a phone. Verification rules and code selection matter.", "For a random secret with equally likely symbols and independent choices, if N symbols are available for each of L positions, the number of combinations is N raised to L. Ideal entropy expresses uncertainty in bits and is the base-two logarithm of the combination count. One additional bit doubles the possibility space in this model.", "Real secret distributions can be nonuniform. Local verification may involve secure hardware and throttling. Online services may use key derivation functions (mathematical transformations of passwords), salts (additional, usually random values distinguishing results for identical passwords) and authentication policies. These differ from storing plaintext passwords. Resistance depends on the threat model, implementation and whether attempts can be verified online or offline.", "A uniform six-digit PIN has about 19.93 bits of ideal entropy, while an eight-digit PIN has about 26.58 bits. The difference is about 6.64 bits, corresponding to a hundredfold larger space. Nonuniform choices may have lower effective entropy. This describes mathematical properties, not time to compromise.")),
    "Permisiunile aplicațiilor" to DetailedLesson(listOf("Permisiunile sunt reguli prin care Android controlează accesul aplicațiilor la informații și componente ale telefonului. De exemplu, accesul la microfon permite captarea sunetului în condițiile stabilite de sistem. O permisiune acordată nu dovedește că funcția este utilizată permanent și nici că datele sunt transmise altcuiva.", "Imaginează-ți o clădire în care fiecare încăpere are propria cheie. O aplicație primește acces la anumite încăperi, nu automat la întreaga clădire. Unele drepturi sunt acordate la instalare, altele necesită o confirmare, iar accesările speciale au reguli separate. În funcție de versiunea Android, locația poate fi aproximativă sau precisă, iar accesul poate fi limitat la perioada utilizării aplicației. Accesul la o fotografie aleasă prin selectorul sistemului poate fi diferit de accesul la întreaga colecție. Permisiunile descriu posibilități de acces, nu intențiile dezvoltatorului.", "O aplicație de navigație poate utiliza locația pentru a afișa poziția pe hartă. O aplicație de mesagerie poate utiliza microfonul când înregistrezi un mesaj vocal. În ambele cazuri, existența permisiunii nu spune cât de des este folosită. Pe versiunile compatibile, indicatorii de confidențialitate și istoricul accesărilor oferă informații despre anumite utilizări efective. Transmiterea datelor prin rețea este o operație distinctă de captarea lor.", "Android separă aplicațiile folosind identități Linux distincte, un spațiu izolat numit sandbox și politici SELinux, adică reguli suplimentare de control al accesului. Manifestul este documentul de configurare al aplicației care declară permisiunile solicitate. Sistemul decide accesul în funcție de tipul permisiunii, versiunea Android instalată și versiunea vizată de aplicație.", "Permisiunile normale sunt în general acordate automat, cele numite tehnic periculoase (care protejează accesul la date sau funcții sensibile) pot necesita acord în timpul execuției, iar permisiunile de semnătură depind de identitatea criptografică sau alte condiții definite de platformă. Drepturile de acces speciale, precum afișarea peste alte aplicații, urmează mecanisme distincte. AppOps, un mecanism de control al operațiilor, poate controla sau înregistra anumite operații suplimentar verificărilor de permisiuni. Dreptul de acces, operația efectivă și transferul ulterior al datelor sunt trei niveluri distincte de analiză. O listă de permisiuni nu constituie un jurnal complet al comportamentului.", "Două aplicații declară acces la cameră. Prima are permisiunea acordată și deschide camera în timpul unei fotografii; a doua nu a primit acordul și solicitarea ei poate fi respinsă. Chiar dacă ambele primesc ulterior acordul, lista permisiunilor nu indică numărul fotografiilor realizate. Un selector foto poate furniza unei a treia aplicații acces la un fișier ales fără acces general la cameră. Exemplul separă declarația, autorizarea și operația efectivă."), listOf("Permissions are rules through which Android controls app access to phone information and components. Microphone access, for example, enables audio capture under system-defined conditions. A granted permission does not prove continuous use or transmission of data.", "Imagine a building where each room has its own key. An app receives access to particular rooms, not automatically the entire building. Some rights are granted at installation, others require confirmation, and special access follows separate rules. Depending on Android version, location can be approximate or precise and access may be limited to app use. Access to a selected photo through the system picker differs from access to an entire collection. Permissions describe access capabilities, not developer intentions.", "A navigation app may use location to display a position on a map. A messaging app may use the microphone when recording a voice message. Neither permission establishes how often it is used. On compatible versions, privacy indicators and access history provide information about certain actual uses. Network transmission is distinct from capturing data.", "Android separates apps using distinct Linux identities, an isolated environment called a sandbox, and SELinux policies, additional access-control rules. The manifest is the app configuration document declaring requested permissions. The system determines access according to permission type, installed Android version and the version targeted by the app.", "Normal permissions are generally granted automatically, permissions technically called dangerous (protecting access to sensitive data or functions) may require runtime consent, and signature permissions depend on signing identity or other platform-defined conditions. Special access rights such as drawing over apps follows distinct mechanisms. AppOps, an operation-control mechanism, can control or record certain operations in addition to permission checks. Access rights, actual operations and subsequent data transfers are separate analytical layers. A permission list is not a complete behavior log.", "Two apps declare camera access. The first has permission and opens the camera for a photograph; the second has not received consent and its request may be rejected. Even if both later receive permission, their permission lists do not reveal how many photos were taken. A photo picker can provide a third app access to a selected file without general camera access. This separates declaration, authorization and actual operation.")),
    "APK" to DetailedLesson(listOf("Un APK este un pachet de instalare Android, asemănător unei cutii care conține componentele unei aplicații. Include cod, imagini, texte și informații despre cerințele aplicației. Fișierul APK nu este același lucru cu aplicația deja instalată.", "Android citește informațiile pachetului, verifică semnătura digitală și compatibilitatea, apoi pregătește aplicația pentru utilizare. Unele aplicații sunt distribuite prin mai multe pachete complementare, adaptate dispozitivului. Semnătura permite verificarea integrității și a continuității identității între versiuni, dar nu certifică singură că aplicația este sigură. Magazinul de aplicații și sistemul de instalare pot aplica verificări suplimentare.", "Un APK de 30 MB poate ocupa după instalare mai mult spațiu, deoarece aplicația poate genera fișiere și date suplimentare. O actualizare poate avea aceeași identitate de pachet, dar cod diferit. Dacă semnătura nu este compatibilă cu cea a aplicației instalate, Android poate refuza actualizarea. Dimensiunea și numele fișierului nu demonstrează identitatea dezvoltatorului.", "APK este un pachet bazat pe formatul de arhivă ZIP. Poate conține AndroidManifest.xml (documentul de configurare), fișiere DEX (instrucțiuni pentru mediul Android), resurse pregătite pentru utilizare și biblioteci native (cod pentru procesorul dispozitivului). Android App Bundle este un format de publicare din care se pot genera pachete APK adaptate telefonului.", "Package Manager, componenta Android care gestionează instalările, verifică structura, semnătura și cerințele de instalare. Schemele moderne de semnare protejează integritatea pachetului; actualizările necesită o identitate de semnare compatibilă, inclusiv mecanisme acceptate de schimbare controlată a cheilor de semnare. Pachetele complementare, numite split APK, pot separa resursele după limbă, arhitectură sau densitate. Semnătura nu reprezintă o analiză a comportamentului codului. Compatibilitatea depinde și de versiunea sistemului și de componentele native.", "Un pachet de bază de 20 MB și două pachete complementare de 5 MB și 8 MB însumează 33 MB de fișiere distribuite. Spațiul instalat poate diferi din cauza compresiei, optimizării și datelor generate. Un alt dispozitiv poate primi alte pachete complementare pentru arhitectura sa. Exemplul explică diferența dintre dimensiunea descărcării și amprenta locală."), listOf("An APK is an Android installation package, like a box containing app components. It includes code, images, text and app requirements. An APK file is not the same as an installed app.", "Android reads package information, verifies digital signatures and compatibility, and prepares the app. Some apps use multiple complementary packages tailored to the device. Signing verifies integrity and identity continuity across versions but does not alone certify safety. App stores and installation systems may perform additional checks.", "A 30 MB APK may occupy more space after installation because the app can generate additional files and data. An update may retain the same package identity while changing code. Android may reject an update with an incompatible signature. File size and filename do not establish developer identity.", "An APK is a package based on the ZIP archive format. It may contain AndroidManifest.xml (the configuration document), DEX files (instructions for the Android runtime), prepared resources and native libraries (code for the device processor). Android App Bundle is a publishing format from which device-specific APKs can be generated.", "Package Manager, the Android component managing installations, checks structure, signatures and installation requirements. Modern signing schemes protect package integrity; updates require compatible signing identity, including supported controlled signing-key changes. Complementary packages, called split APKs, can separate resources by language, architecture or density. Signing does not analyze code behavior. Compatibility also depends on system version and native components.", "A 20 MB base package and two splits of 5 MB and 8 MB total 33 MB of distributed files. Installed size can differ because of compression, optimization and generated data. Another device may receive different architecture-specific splits. This distinguishes download size from local footprint.")),
    "Procese în fundal" to DetailedLesson(listOf("O aplicație poate continua anumite activități chiar dacă nu este vizibilă. Un proces păstrat în memorie nu înseamnă însă că execută permanent operații. Android diferențiază aplicațiile active de cele inactive și gestionează resursele în funcție de necesități.", "Imaginează-ți o bucătărie în care un cuptor continuă să funcționeze, iar o carte de rețete rămâne deschisă pe masă fără ca cineva să o folosească. Redarea muzicii, sincronizarea și descărcările sunt exemple de activități care pot continua în fundal. Sistemul limitează unele activități pentru a reduce consumul de energie. O aplicație poate rămâne în RAM fără să utilizeze semnificativ procesorul. În alte situații, sistemul poate programa o sarcină pentru mai târziu, când sunt îndeplinite anumite condiții. Comportamentul diferă în funcție de versiunea Android și de producător.", "Asculți muzică și stingi ecranul. Redarea poate continua, în timp ce o aplicație de știri rămasă în memorie nu efectuează neapărat activități. O sincronizare poate porni ulterior pentru câteva secunde. Toate aceste aplicații pot apărea în statistici diferite, dar prezența lor în memorie nu indică același consum de energie.", "Android clasifică importanța proceselor (programe aflate în execuție sau păstrate în memorie) după componentele active și relația cu utilizatorul. Un serviciu foreground susține o activitate perceptibilă, cum ar fi redarea muzicii, chiar dacă fereastra aplicației nu este vizibilă. Sarcinile programate și procesele cached, păstrate pentru reutilizare rapidă, au reguli diferite.", "JobScheduler (serviciu Android) și WorkManager (bibliotecă pentru programarea sarcinilor) permit programarea unor activități amânabile. Doze și App Standby, mecanisme de economisire a energiei, limitează anumite operații în condiții specifice. Serviciile foreground sunt supuse cerințelor de notificare și restricțiilor dependente de versiune. Un proces cached poate fi eliminat sub presiune de memorie. Timpul CPU, activitatea rețelei și menținerea dispozitivului treaz sunt indicatori diferiți de memoria ocupată.", "De exemplu, într-un interval de 60 de minute, o sarcină execută șase sincronizări de câte 5 secunde, însumând 30 secunde de activitate. Un player audio poate funcționa pe tot intervalul. Durata nu permite singură calcularea energiei consumate, deoarece puterea procesorului, rețeaua și componentele active diferă. Exemplul separă timpul de existență al procesului de activitatea sa."), listOf("An app can continue certain activities while not visible. A process retained in memory does not necessarily execute continuously. Android distinguishes active and inactive apps and manages resources according to demand.", "Imagine a kitchen where an oven keeps working while a recipe book remains open on the table without anyone using it. Music playback, synchronization and downloads can continue in the background. The system limits some activities to reduce energy use. An app can remain in RAM without significant CPU activity. Other tasks may be scheduled for later when conditions are met. Behavior varies by Android version and manufacturer.", "You listen to music and turn off the screen. Playback may continue while a news app retained in memory does not necessarily perform work. Synchronization may start later for a few seconds. These apps can appear in different statistics, but memory presence does not imply equal energy use.", "Android classifies process importance (programs running or retained in memory) according to active components and their relationship to the user. A foreground service supports a perceptible activity, such as music playback, even when the app window is not visible. Scheduled tasks and cached processes, retained for quick reuse, follow different rules.", "JobScheduler (an Android service) and WorkManager (a task-scheduling library) support deferrable tasks. Doze and App Standby, energy-saving mechanisms, restrict certain operations under specific conditions. Foreground services have notification requirements and version-dependent restrictions. Cached processes can be removed under memory pressure. CPU time, network activity and keeping the device awake differ from occupied memory.", "For example, in a 60-minute interval a task performs six five-second synchronizations, totaling 30 seconds of activity. An audio player may operate throughout. Duration alone cannot establish energy consumption because processor power, network and active components differ. This separates process lifetime from actual activity.")),
    "Aplicații de sistem" to DetailedLesson(listOf("Aplicațiile de sistem sunt aplicații incluse în zonele de stocare ale sistemului Android. Ele pot oferi funcții precum setările, apelurile sau administrarea interfeței. Nu orice aplicație preinstalată este o aplicație de sistem și nu toate au aceleași drepturi.", "Imaginează-ți o locuință livrată cu instalația electrică și cu un aparat de radio: ambele sunt prezente de la început, dar au roluri diferite. Unele aplicații fac parte din imaginea sistemului (ansamblul fișierelor sistemului de operare), iar altele sunt instalate de producător sau operator prin mecanisme diferite. O aplicație de sistem poate primi actualizări fără înlocuirea întregului Android. Posibilitatea de dezactivare sau eliminare diferă între componente. Preinstalarea nu demonstrează automat nici siguranța, nici existența unor privilegii speciale.", "Telefonul poate avea o aplicație Setări și o aplicație de muzică preinstalată. Prima coordonează interfețe pentru configurarea sistemului, iar a doua poate avea un rol asemănător unei aplicații instalate ulterior. Ambele pot apărea ca preinstalate, dar funcțiile și drepturile lor diferă. O actualizare a aplicației de muzică nu implică automat o actualizare a întregului sistem.", "Android distinge aplicațiile incluse în partițiile de sistem (zone logice de stocare care conțin componentele sistemului) de aplicațiile instalate în partiția de date. Aplicațiile privilegiate formează o categorie distinctă, care poate primi anumite drepturi suplimentare numai în condițiile stabilite de platformă.", "Permisiunile privilegiate pot necesita includerea în locații și liste de autorizare specifice (liste de aplicații eligibile). Permisiunile de semnătură depind de identitatea de semnare sau condiții speciale. O actualizare a unei aplicații de sistem poate fi instalată în partiția de date, în timp ce versiunea originală rămâne în imaginea sistemului (ansamblul fișierelor sistemului de operare). Identitatea Linux, SELinux și verificările serviciilor continuă să limiteze accesul.", "Două pachete preinstalate declară aceeași permisiune privilegiată. Unul îndeplinește condițiile de autorizare ale platformei, celălalt nu. Simplul fapt că ambele sunt preinstalate nu le acordă drepturi identice. Dacă primul primește o actualizare compatibilă, codul utilizat poate proveni din partiția de date fără ca pachetul să își piardă automat statutul de aplicație de sistem."), listOf("System apps are apps included in Android system storage areas. They may provide settings, calling or interface management. Not every preinstalled app is a system app, and they do not all have the same rights.", "Imagine a home supplied with electrical wiring and a radio: both are present from the beginning, but serve different roles. Some apps are part of the system image (the collection of operating system files), while others are installed by manufacturers or carriers through different mechanisms. A system app can receive updates without replacing all of Android. Disabling or removal options vary. Preinstallation alone proves neither safety nor special privileges.", "A phone may include Settings and a preinstalled music app. Settings coordinates system configuration interfaces, while the music app may have a role similar to a later-installed app. Both are preinstalled but their functions and rights differ. Updating the music app does not automatically update the whole system.", "Android distinguishes apps included in system partitions (logical storage areas containing system components) from apps installed in the data partition. Privileged apps form a distinct category that may receive certain additional rights only under platform-defined conditions.", "Privileged permissions may require specific locations and allowlists (lists of eligible apps). Signature permissions depend on signing identity or special conditions. A system app update may reside in the data partition while its original version remains in the system image (the collection of operating system files). Linux identity, SELinux and service checks continue to constrain access.", "Two preinstalled packages declare the same privileged permission. One meets platform authorization conditions while the other does not. Preinstallation alone does not give them identical rights. A compatible update to the first may run from the data partition without automatically losing system-app status.")),
    "Dezinstalare" to DetailedLesson(listOf("Dezinstalarea elimină o aplicație pentru utilizatorul respectiv și, în mod obișnuit, datele sale private locale. Nu este identică cu ștergerea contului online, a tuturor fișierelor partajate sau a copiilor de rezervă.", "Imaginează-ți o bibliotecă în care returnezi un catalog, dar documentele păstrate în altă clădire rămân acolo. Aplicația poate stoca date pe telefon și pe servere externe. Eliminarea aplicației afectează în principal instalarea locală. Fișierele exportate în spații partajate pot rămâne, iar datele online sunt administrate separat. Dezactivarea unei aplicații de sistem și arhivarea unei aplicații sunt operații diferite de dezinstalare.", "O aplicație de mesagerie ocupă 200 MB prin cod și date private, iar utilizatorul a exportat fotografii într-un album partajat. După dezinstalare, spațiul privat poate fi eliberat, dar albumul poate rămâne. Contul și mesajele păstrate pe server pot exista în continuare. La reinstalare, unele date pot fi restaurate prin mecanisme de sincronizare sau backup, în funcție de serviciu.", "Package Manager, componenta Android care gestionează pachetele de aplicații, controlează instalarea și eliminarea lor pentru utilizatorii telefonului. Datele private ale aplicației sunt în mod obișnuit eliminate la dezinstalare, cu excepții care depind de mecanismul utilizat și de platformă.", "Android poate avea mai mulți utilizatori sau profiluri, iar eliminarea pentru unul nu implică automat eliminarea pentru ceilalți. Fișierele din colecții partajate pot avea un ciclu de viață independent. Copiile de rezervă (backup) și sincronizarea pot păstra date în alte locații. Pentru aplicațiile de sistem, eliminarea actualizărilor poate readuce versiunea inclusă în imaginea sistemului. Dezinstalarea nu garantează ștergerea fizică imediată a tuturor urmelor din memoria flash (stocarea care păstrează datele fără alimentare).", "De exemplu, un pachet ocupă 80 MB de cod, 120 MB de date private și are 300 MB de fotografii exportate în spațiul partajat. Eliminarea obișnuită poate elibera aproximativ 200 MB, nu neapărat 500 MB. Dacă pachetul este utilizat și într-un alt profil, codul poate rămâne instalat. Cifrele reale depind de sistem și de organizarea datelor."), listOf("Uninstallation removes an app for the relevant user and ordinarily its private local data. It is not identical to deleting an online account, all shared files or backups.", "Imagine returning a library catalog while documents stored in another building remain there. Apps may store data on the phone and external servers. Removal primarily affects local installation. Exported shared files may remain and online data is managed separately. Disabling a system app and archiving an app differ from uninstallation.", "A messaging app occupies 200 MB in code and private data, and the user exported photos to a shared album. Uninstallation may release private space while the album remains. The account and server-stored messages may still exist. Reinstallation may restore some data through synchronization or backup depending on the service.", "Package Manager, the Android component managing app packages, controls their installation and removal for phone users. Private app data is ordinarily removed during uninstallation, with exceptions depending on the mechanism and platform.", "Android can have multiple users or profiles, and removal for one does not automatically remove the app for others. Shared collection files can have independent lifecycles. Backup (saved copies) and synchronization may retain data elsewhere. Removing system-app updates may restore the system-image version. Uninstallation does not guarantee immediate physical erasure of every trace in flash memory (storage retaining data without power).", "For example, a package occupies 80 MB of code, 120 MB of private data and has 300 MB of photos exported to shared storage. Ordinary removal may release about 200 MB, not necessarily 500 MB. If another profile uses the package, code may remain installed. Actual figures depend on the system and data organization.")),
    "Ecran tactil" to DetailedLesson(listOf("Ecranul tactil combină două funcții diferite: afișarea imaginilor și detectarea poziției degetelor. Panoul de afișare produce imaginea, iar stratul sensibil la atingere transmite sistemului informații despre contact. De aceea, imaginea poate rămâne vizibilă chiar dacă atingerea nu mai funcționează corect.", "Imaginează-ți o fereastră transparentă care poate detecta locul în care o atingi, așezată peste o imagine. Majoritatea telefoanelor folosesc atingerea capacitivă. O rețea de electrozi creează un câmp electric, iar apropierea degetului modifică măsurătorile locale. Controlerul estimează poziția contactului și transmite coordonatele către Android. Sistemul direcționează evenimentele către aplicația potrivită, care interpretează apăsarea, deplasarea sau gesturile cu mai multe degete. Apa, mănușile și anumite folii pot influența detectarea, în funcție de tehnologia dispozitivului. Rata de actualizare a imaginii și frecvența detectării atingerilor sunt proprietăți distincte.", "Imaginează-ți că deschizi o hartă și apropii două degete pentru a micșora imaginea. Controlerul urmărește două puncte de contact, iar aplicația calculează modificarea distanței dintre ele. Dacă deplasezi ambele degete în aceeași direcție, harta se poate deplasa în loc să își schimbe scara. Aceeași suprafață fizică permite astfel operații diferite, în funcție de interpretarea software. Este asemănător unui dirijor ale cărui gesturi sunt interpretate după reguli cunoscute.", "Digitizorul capacitiv este stratul care transformă atingerea în coordonate digitale. Electrozii, elemente conductoare, permit măsurarea capacității electrice, adică a modului în care se poate acumula sarcină electrică. Degetul modifică aceste măsurători. Controlerul estimează pozițiile, iar Android transmite evenimente cu poziții, identificatori și momente de timp.", "Controlerul filtrează zgomotul și poate aplica algoritmi de respingere a contactelor accidentale. Sistemul transformă coordonatele în funcție de orientare și distribuie evenimentele către ferestre. Aplicația interpretează succesiunea evenimentelor pentru a recunoaște gesturi. Latența totală, timpul dintre atingere și răspunsul vizibil, include măsurarea, procesarea, pregătirea imaginii (randarea) și afișarea. Frecvența de actualizare a panoului nu este identică cu frecvența de eșantionare tactilă. O rată ridicată nu garantează singură o latență mică.", "De exemplu, considerăm un digitizor de 120 Hz și un panou de 60 Hz. Intervalele nominale sunt aproximativ 8,3 ms și 16,7 ms. O atingere poate fi detectată între două actualizări ale imaginii, iar rezultatul devine vizibil după procesarea și randarea cadrului. Aceste intervale nu se adună automat într-o latență fixă, deoarece etapele pot fi suprapuse. Dacă aplicația întârzie randarea, răspunsul poate fi mai lent chiar cu un digitizor rapid."), listOf("A touchscreen combines two distinct functions: displaying images and detecting finger positions. The display panel produces the image while the touch-sensitive layer reports contact. An image may therefore remain visible even when touch detection malfunctions.", "Imagine a transparent window that detects where you touch it, placed over an image. Most phones use capacitive touch. A network of electrodes creates an electric field, and a nearby finger changes local measurements. The controller estimates contact positions and sends coordinates to Android. The system routes events to the appropriate app, which interprets taps, movement and multi-finger gestures. Water, gloves and some screen protectors may affect detection depending on device technology. Display refresh rate and touch sampling frequency are distinct properties.", "Imagine opening a map and bringing two fingers together to zoom out. The controller tracks two contacts and the app calculates their changing distance. Moving both fingers in the same direction may pan the map instead. The same physical surface supports different operations through software interpretation, much like a conductor's gestures interpreted according to familiar rules.", "A capacitive digitizer is the layer converting touch into digital coordinates. Electrodes, conductive elements, allow measurements of capacitance, the ability to store electric charge. A finger changes these measurements. The controller estimates positions, and Android sends events with positions, identifiers and timestamps.", "The controller filters noise and may reject accidental contacts. The system transforms coordinates according to orientation and distributes events to windows. Apps interpret event sequences to recognize gestures. Total latency, the time from touch to visible response, includes sampling, processing, image preparation (rendering) and display. Panel refresh rate differs from touch sampling frequency. A high rate alone does not guarantee low latency.", "For example, consider a 120 Hz digitizer and a 60 Hz panel. Nominal intervals are about 8.3 ms and 16.7 ms. Touch may be detected between display updates, with results visible after processing and rendering. These intervals do not automatically add to a fixed latency because stages may overlap. Delayed app rendering can slow responses even with a fast digitizer.")),
    "Camera foto" to DetailedLesson(listOf("Camera telefonului transformă lumina în imagini digitale. Obiectivul direcționează lumina către un senzor, care o transformă în semnale electrice. Software-ul prelucrează aceste semnale pentru a obține fotografia. Calitatea nu depinde numai de numărul de megapixeli, ci și de lumină, obiectiv, senzor și procesare.", "Camera seamănă cu un ochi care trimite informații despre lumină către un sistem de prelucrare. În timpul fotografierii, camera reglează focalizarea și expunerea. Expunerea depinde de cantitatea de lumină captată, inclusiv durata captării. În lumină slabă, telefonul poate amplifica semnalul sau combina mai multe cadre. Amplificarea poate face zgomotul mai vizibil, iar expunerile mai lungi pot produce neclaritate dacă subiectul se mișcă. Culorile și contrastul sunt ajustate prin procesare. Zoomul digital decupează și poate interpola imaginea, spre deosebire de schimbarea optică a câmpului vizual.", "Imaginează-ți că fotografiezi aceeași persoană afară, ziua, și apoi într-o cameră slab iluminată. Afară, camera poate folosi o expunere scurtă și surprinde mișcarea clar. În interior, poate avea nevoie de mai mult timp pentru captare sau de amplificare. Dacă persoana își mișcă mâna, fotografia poate deveni neclară, chiar dacă rezoluția este aceeași. Telefonul poate combina cadre pentru a reduce zgomotul, dar mișcarea complică această operație. Megapixelii descriu numărul de puncte ale imaginii, nu cantitatea de lumină captată.", "Un senzor CMOS este un circuit sensibil la lumină. Fotodiodele transformă fotonii (particule de lumină) în sarcină electrică, apoi semnalul este citit și convertit în numere. Multe camere folosesc filtre de culoare și demosaicizare, adică reconstruirea culorilor din măsurătorile vecine. ISP este procesorul specializat care prelucrează imaginea înainte de salvare.", "Zgomotul fotonic este legat de natura statistică a luminii, iar zgomotul de citire provine din electronica senzorului. Raportul semnal-zgomot, comparația dintre informația utilă și variațiile nedorite, depinde de numărul de fotoni și de alte surse de zgomot. Procesarea poate include reducerea zgomotului, balansul de alb, corecții optice și combinarea cadrelor HDR pentru păstrarea detaliilor din zone luminoase și întunecate. Stabilizarea optică sau electronică poate compensa anumite mișcări ale camerei, dar nu elimină automat mișcarea subiectului. Rezoluția finală poate diferi de numărul fotositurilor (elementele sensibile la lumină), inclusiv prin gruparea pixelilor.", "Într-un model ideal dominat de zgomot fotonic, 100 de fotoni detectați au o fluctuație statistică de aproximativ 10, iar 400 au aproximativ 20. Raportul semnal-zgomot crește de la 10 la 20, nu de patru ori. Dacă durata expunerii crește de la 1/100 la 1/25 secundă, lumina captată poate crește de patru ori în condiții identice, dar și deplasarea unui subiect în timpul expunerii crește. Exemplul ilustrează compromisul dintre zgomot și neclaritate."), listOf("A phone camera converts light into digital images. The lens directs light to a sensor that converts it into electrical signals. Software processes these signals into a photograph. Quality depends not only on megapixels but also on light, optics, sensor and processing.", "A camera resembles an eye sending light information to a processing system. During photography the camera adjusts focus and exposure. Exposure depends on captured light, including capture duration. In dim light the phone may amplify signals or combine frames. Amplification can make noise more visible, and longer exposures may blur moving subjects. Processing adjusts colors and contrast. Digital zoom crops and may interpolate an image, unlike an optical change in field of view.", "Imagine photographing the same person outdoors in daylight and then in a dim room. Outdoors the camera may use a short exposure and capture motion clearly. Indoors it may need longer capture or amplification. A moving hand may blur despite identical resolution. Combining frames can reduce noise but motion complicates the process. Megapixels describe image sample count, not captured light.", "A CMOS sensor is a light-sensitive circuit. Photodiodes convert photons (particles of light) into electric charge, then signals are read and converted into numbers. Many cameras use color filters and demosaicing, reconstructing colors from neighboring measurements. The ISP is a specialized processor that processes the image before saving.", "Photon noise reflects the statistical nature of light, while read noise originates in sensor electronics. Signal-to-noise ratio, comparing useful information with unwanted variations, depends on photon count and other noise sources. Processing may include noise reduction, white balance, optical corrections and HDR frame fusion to retain detail in bright and dark areas. Optical or electronic stabilization can compensate for some camera movement but does not automatically eliminate subject motion. Output resolution may differ from the number of photosites (light-sensitive elements), including through pixel binning.", "In an ideal photon-noise-dominated model, 100 detected photons have a statistical fluctuation of about 10, while 400 have about 20. Signal-to-noise ratio rises from 10 to 20, not fourfold. Increasing exposure from 1/100 to 1/25 second can capture four times as much light under identical conditions, but also increases subject displacement during exposure. This illustrates the noise-versus-blur tradeoff.")),
    "Microfon" to DetailedLesson(listOf("Microfonul transformă variațiile de presiune produse de sunet în semnale electrice. Telefonul transformă apoi semnalul în date digitale pentru apeluri, înregistrări sau filmări. Unele telefoane au mai multe microfoane, amplasate în zone diferite, pentru a capta sunetul în condiții variate.", "Imaginează-ți o membrană foarte mică, asemănătoare pielii unei tobe, care reacționează la vibrațiile aerului. Sunetul este o vibrație care se propagă prin aer. Circuitele și software-ul pot ajusta nivelul semnalului, reduce anumite zgomote și limita ecoul. Rezultatul depinde de distanța față de sursă, orientare, vânt și acustica încăperii. Microfonul nu separă perfect vocea de toate celelalte sunete. Android controlează accesul aplicațiilor la captarea audio prin permisiuni și reguli care depind de versiunea sistemului.", "Imaginează-ți un apel într-o cameră liniștită și apoi pe o stradă aglomerată. În cameră, vocea este mai ușor de separat de fundal. Pe stradă, microfonul captează și mașini, vânt sau alte voci. Telefonul poate utiliza mai multe microfoane și algoritmi pentru a reduce zgomotul, dar unele sunete pot rămâne sau vocea poate părea modificată. Într-o filmare, aplicația poate utiliza alt profil audio decât în apel. Același microfon poate produce rezultate diferite fără să fie defect.", "Microfoanele MEMS folosesc structuri mecanice foarte mici, sensibile la presiune. Semnalul analogic, care variază continuu, este transformat în eșantioane digitale, adică măsurători succesive reprezentate prin numere. Numărul măsurătorilor pe secundă, precizia lor și sensibilitatea la diferite frecvențe influențează reprezentarea sunetului.", "Conform teoremei de eșantionare, un semnal care conține doar frecvențe până la o anumită limită poate fi reconstruit ideal dacă frecvența de eșantionare depășește de două ori frecvența maximă. Filtrele antialiasing reduc frecvențele care ar fi reprezentate greșit după eșantionare. Procesarea poate include control automat al câștigului (ajustarea amplificării semnalului), anularea ecoului și reducerea zgomotului. Mai multe microfoane pot permite estimarea direcției sunetului prin diferențe de timp și fază. Compresia audio și profilul aplicației pot modifica semnalul transmis sau salvat.", "O înregistrare PCM (eșantioane numerice necomprimate), mono (un singur canal), la 48.000 eșantioane pe secundă și 16 biți pe eșantion produce 768.000 biți pe secundă, adică 96.000 octeți pe secundă. Un minut ocupă aproximativ 5,76 MB înainte de antet sau compresie. Un fișier comprimat poate ocupa mai puțin, fără ca microfonul să fi captat mai puține eșantioane inițial. Exemplul separă captarea, reprezentarea digitală și codificarea fișierului."), listOf("A microphone converts sound pressure variations into electrical signals. The phone converts these into digital data for calls, recordings and videos. Some phones have multiple microphones in different locations to capture sound under varying conditions.", "Imagine a tiny membrane, like a drum skin, responding to air vibrations. Sound is a vibration traveling through air. Circuits and software may adjust signal level, reduce some noise and limit echo. Results depend on source distance, orientation, wind and room acoustics. A microphone cannot perfectly separate speech from every other sound. Android controls app access to audio capture through permissions and rules that vary by system version.", "Imagine a call in a quiet room and then on a busy street. Speech is easier to distinguish from background sound indoors. Outside the microphone also captures traffic, wind and other voices. Multiple microphones and algorithms may reduce noise, but some sounds may remain or speech may sound altered. A video app may use a different audio profile from a call. The same microphone can produce different results without being faulty.", "MEMS microphones use tiny mechanical structures sensitive to pressure. The analog signal, which varies continuously, is converted into digital samples, successive measurements represented by numbers. Measurements per second, their precision and sensitivity to different frequencies influence sound representation.", "Under the sampling theorem, a signal containing only frequencies up to a certain limit can ideally be reconstructed when sampling frequency exceeds twice its highest frequency. Antialiasing filters reduce frequencies that would be misrepresented after sampling. Processing may include automatic gain control (adjusting signal amplification), echo cancellation and noise reduction. Multiple microphones can enable direction estimation using timing and phase differences. Audio compression and app profiles can modify transmitted or stored signals.", "Mono (single-channel) PCM (uncompressed numerical samples) at 48,000 samples per second and 16 bits per sample produces 768,000 bits per second, or 96,000 bytes per second. One minute occupies about 5.76 MB before headers or compression. A compressed file may occupy less without the microphone initially capturing fewer samples. This separates capture, digital representation and file encoding.")),
    "Android" to DetailedLesson(listOf("Android este sistemul de operare care face legătura dintre componentele fizice ale telefonului și aplicațiile utilizate. El gestionează ecranul, memoria, conexiunile și accesul la date. Interfața poate arăta diferit în funcție de producător, chiar dacă telefoanele folosesc aceeași versiune Android.", "Imaginează-ți administratorul unei clădiri, care coordonează accesul la încăperi și utilități. Când deschizi o aplicație, aceasta nu controlează direct toate componentele telefonului. Solicită servicii sistemului, care verifică drepturile de acces și distribuie resursele. Android gestionează și trecerea aplicațiilor în fundal, notificările și salvarea stării interfeței. Interfața producătorului, precum One UI, adaugă propriile funcții peste sistemul Android.", "Imaginează-ți că primești un apel în timp ce urmărești un film. Sistemul poate întrerupe sunetul filmului, afișa interfața apelului și direcționa vocea către microfon și difuzor. După apel, aplicația video poate relua redarea. Dacă între timp procesul a fost închis, aplicația poate restaura poziția salvată. Aceste operații implică mai multe servicii coordonate, nu doar aplicația de telefonie.", "Android este o platformă software construită peste nucleul Linux, partea centrală care gestionează resursele. Include servicii de sistem, ART (mediul care execută codul aplicațiilor) și un cadru de programare, adică instrumente comune pentru aplicații. Binder este unul dintre mecanismele prin care componentele software comunică.", "Nucleul gestionează procesele, memoria și driverele (programele care comunică cu componentele fizice). Straturile de abstractizare hardware (interfețe între sistem și componente) oferă modalități comune de comunicare cu componentele specifice dispozitivului. Serviciile de sistem coordonează activitățile, ferestrele, permisiunile și energia. Aplicațiile rulează de regulă cu identități Linux distincte și acces limitat la datele altor aplicații. ART execută codul aplicațiilor prin mecanisme de interpretare și compilare. Serviciile Google nu sunt identice cu sistemul Android și nu există pe toate dispozitivele.", "Când o aplicație solicită o fotografie, poate folosi interfața camerei sau un selector de imagini. În primul caz, serviciul camerei verifică accesul și comunică prin straturile hardware; în al doilea, sistemul poate acorda acces doar la fișierul ales. Aplicația primește datele prin interfețe controlate. Exemplul arată diferența dintre accesul la o componentă și accesul la un document selectat."), listOf("Android is the operating system connecting phone hardware and applications. It manages the display, memory, connections and data access. Manufacturer interfaces can differ even on the same Android version.", "Imagine a building manager coordinating access to rooms and utilities. Apps request system services rather than controlling every component directly. Android checks access rights, allocates resources, manages background activity, notifications and interface state. Manufacturer interfaces such as One UI add features on top of Android.", "Imagine receiving a call while watching a film. The system may pause audio, display the call interface and route voice through the microphone and speaker. Afterwards the video app may resume playback or restore its saved position if its process was ended. Multiple coordinated services are involved.", "Android is a software platform built on the Linux kernel, the central part managing resources. It includes system services, ART (the environment executing app code) and an application framework, a shared set of tools for apps. Binder is one mechanism allowing software components to communicate.", "The kernel manages processes, memory and drivers. Hardware abstraction layers (interfaces between the system and components) provide common interfaces to device-specific components. System services coordinate activities, windows, permissions and power. Apps generally run under distinct Linux identities with restricted access to other apps' data. ART executes app code using interpretation and compilation. Google services are not identical to Android and are not present on every device.", "When an app requests a photo it may use a camera interface or an image picker. In the first case camera services check access and communicate with hardware layers; in the second the system may grant access only to the chosen file. The app receives data through controlled interfaces, illustrating component access versus access to a selected document.")),
    "Procesor" to DetailedLesson(listOf("Procesorul execută instrucțiunile necesare funcționării telefonului. El efectuează calcule, interpretează date și coordonează operații. Telefoanele includ de obicei mai multe nuclee și componente specializate pentru grafică, imagini și comunicații.", "Imaginează-ți o echipă de lucru în care fiecare membru poate îndeplini anumite sarcini. Nucleele pot lucra simultan la sarcini diferite. Unele sunt optimizate pentru consum redus, altele pentru performanță. Frecvența se poate modifica în funcție de sarcină și temperatură. Un telefon rapid nu depinde numai de procesor: memoria, stocarea și software-ul influențează răspunsul.", "Când deschizi o fotografie mare, stocarea furnizează fișierul, procesorul sau un accelerator îl decodează, memoria RAM păstrează datele temporare, iar componenta grafică ajută la afișare. Dacă apoi editezi fotografia, solicitarea crește. Într-o sesiune lungă, temperatura poate determina reducerea performanței. O întârziere nu dovedește singură că procesorul este defect.", "CPU este procesorul central care execută instrucțiuni conform unui set de reguli, de exemplu arhitectura Arm. SoC (sistem pe cip) poate integra CPU, GPU (procesor grafic), procesor de imagine, acceleratoare pentru sarcini specializate și modem. Performanța depinde de organizarea internă, ritmul de lucru, posibilitatea de a executa operații simultan și accesul la memorie.", "Nucleele folosesc cache-uri pentru reducerea latenței și pot executa mai multe operații în paralel. Planificatorul sistemului distribuie firele de execuție, adică secvențele de instrucțiuni care pot fi executate separat. Mecanismele DVFS (ajustarea dinamică a tensiunii și frecvenței) ajustează tensiunea și frecvența în funcție de sarcină și limite termice. GPU este eficient pentru anumite calcule paralele, dar nu înlocuiește CPU în toate sarcinile. Frecvența în GHz nu măsoară direct numărul de instrucțiuni utile executate pe secundă.", "De exemplu, într-un model simplificat, o sarcină durează 10 secunde, dintre care 6 pot fi paralelizate perfect și 4 sunt secvențiale. Cu două nuclee identice, durata ideală devine 4 + 6/2 = 7 secunde, nu 5. Cu patru nuclee devine 5,5 secunde. Costurile de sincronizare și acces la memorie pot reduce câștigul real. Exemplul explică de ce numărul nucleelor nu garantează o accelerare proporțională."), listOf("The processor executes instructions needed for phone operation. It calculates, interprets data and coordinates operations. Phones usually include multiple cores and specialized graphics, imaging and communication components.", "Imagine a team in which each member can perform certain tasks. Cores can work on different tasks simultaneously. Some prioritize efficiency and others performance. Frequency can change with workload and temperature. Memory, storage and software also influence responsiveness.", "Opening a large photo involves storage supplying the file, a processor or accelerator decoding it, RAM retaining temporary data and graphics hardware helping display it. Editing increases demand. During a long session temperature may reduce performance. A delay alone does not establish a faulty processor.", "The CPU is the central processor executing instructions according to a set of rules, such as the Arm architecture. An SoC (system on chip) may integrate a CPU, GPU (graphics processor), image processor, specialized accelerators and modem. Performance depends on internal design, operating rate, simultaneous execution and memory access.", "Cores use caches to reduce latency and may execute operations in parallel. The scheduler distributes threads, sequences of instructions that can execute separately. DVFS (dynamic voltage and frequency scaling) adjusts voltage and frequency according to workload and thermal limits. GPUs are efficient for some parallel computations but do not replace CPUs for all tasks. GHz does not directly measure useful instructions per second.", "For example, in a simplified model a task takes 10 seconds, with 6 perfectly parallelizable and 4 sequential. Two identical cores ideally take 4 + 6/2 = 7 seconds, not 5. Four take 5.5 seconds. Synchronization and memory costs may reduce actual gains. Core count does not guarantee proportional acceleration.")),
    "Senzori" to DetailedLesson(listOf("Senzorii sunt componente care măsoară proprietăți fizice precum mișcarea, lumina sau apropierea unui obiect. Telefonul transformă măsurătorile în informații utile pentru sistem și aplicații. Nu toate telefoanele au aceiași senzori.", "Senzorii seamănă cu instrumentele de măsurare ale unei stații meteo: furnizează valori, iar software-ul le interpretează. Accelerometrul măsoară accelerația specifică, adică răspunsul la forțele care acționează asupra senzorului; în repaus pe o masă, acesta indică aproximativ valoarea accelerației gravitaționale; giroscopul măsoară viteza de rotație. Senzorul de lumină poate ajuta la reglarea luminozității, iar cel de proximitate poate detecta apropierea telefonului de față. Sistemul poate combina măsurători pentru a estima orientarea. Senzorii nu înțeleg singuri contextul: software-ul interpretează valorile, care pot conține erori.", "În timpul unui apel, apropii telefonul de ureche. Pe un dispozitiv cu funcție de proximitate, sistemul poate stinge ecranul pentru a evita atingerile accidentale. Când îndepărtezi telefonul, ecranul poate reveni. Dacă rotești telefonul în timpul vizionării unui film, sistemul poate schimba orientarea imaginii. Aceste reacții provin din măsurători și reguli software, nu din recunoașterea intenției tale.", "Senzorii MEMS (sisteme microelectromecanice) folosesc structuri mecanice foarte mici pentru măsurători precum accelerația și rotația. Android oferă aplicațiilor acces la senzori fizici și la senzori virtuali, ale căror valori sunt calculate din alte măsurători. Disponibilitatea, precizia și numărul măsurătorilor pe secundă depind de dispozitiv.", "Accelerometrul raportează valori pe trei axe, iar giroscopul viteze unghiulare. Adunarea rotației măsurate în timp estimează unghiul total, dar erorile se pot acumula. Fuziunea senzorilor, adică folosirea împreună a mai multor măsurători, poate combina accelerometrul, giroscopul și magnetometrul pentru estimări mai stabile. Câmpurile magnetice locale pot perturba busola. Filtrarea reduce zgomotul, cu posibile întârzieri. Frecvența de eșantionare influențează rezoluția temporală și consumul.", "La 50 de măsurători pe secundă, intervalul nominal este 20 ms. O rotație constantă de 90 grade pe secundă timp de două secunde ar produce ideal 180 grade. O eroare constantă de 1 grad pe secundă ar adăuga 2 grade estimării. În practică, mișcarea și erorile variază, iar fuziunea senzorilor poate corecta parțial deriva."), listOf("Sensors measure physical properties such as motion, light and proximity. The phone converts measurements into useful information. Not all phones have the same sensors.", "Sensors resemble weather station instruments: they supply readings, and software interprets them. An accelerometer measures specific acceleration, reflecting forces acting on the sensor; at rest on a table it reads approximately gravitational acceleration; a gyroscope measures rotation rate. A light sensor can help adjust brightness and proximity sensing can detect a phone near the face. Software combines measurements to estimate orientation. Sensors do not understand context themselves and readings can contain errors.", "During a call you bring the phone to your ear. A device with proximity sensing may turn off the display to avoid accidental touches, then restore it when moved away. Rotating the phone during a film may change display orientation. These reactions arise from measurements and software rules, not recognition of your intentions.", "MEMS (microelectromechanical systems) sensors use tiny mechanical structures for measurements such as acceleration and rotation. Android exposes physical sensors and virtual sensors whose readings are calculated from other measurements. Availability, resolution and sampling frequency depend on the device.", "Accelerometers report three-axis values and gyroscopes angular rates. Accumulating angular rate over time estimates total rotation but errors can accumulate. Sensor fusion, combining multiple measurements, may combine accelerometer, gyroscope and magnetometer for more stable estimates. Local magnetic fields can disturb compass readings. Filtering reduces noise with possible delay. Sampling frequency affects temporal resolution and power use.", "At 50 samples per second the nominal interval is 20 ms. A constant rotation of 90 degrees per second for two seconds ideally gives 180 degrees. A constant error of one degree per second adds two degrees. Actual motion and errors vary, and sensor fusion may partly correct drift.")),
    "Memoria RAM" to DetailedLesson(listOf("RAM este memoria de lucru a telefonului. Aici sunt păstrate temporar instrucțiunile și datele de care sistemul și aplicațiile au nevoie în timpul funcționării. Spre deosebire de spațiul de stocare, memoria RAM obișnuită pierde informațiile atunci când alimentarea este întreruptă. Capacitatea RAM influențează câte activități pot rămâne pregătite pentru utilizare, dar nu determină singură viteza telefonului.", "Imaginează-ți un birou și un dulap cu dosare. Biroul reprezintă RAM, iar dulapul reprezintă stocarea internă. Când lucrezi cu un document, îl aduci pe birou; când nu mai ai loc, unele dosare trebuie puse deoparte. Android gestionează automat această memorie. Un proces este un program sau o parte a acestuia aflată în execuție. O aplicație pe care ai părăsit-o poate rămâne în RAM pentru a se redeschide mai repede. Memoria ocupată de asemenea aplicații nu înseamnă neapărat că telefonul are o problemă. Dacă sistemul are nevoie de spațiu, poate elibera memoria unor procese mai puțin importante. Datele nesalvate pot dispărea dacă un proces este închis, dar fișierele salvate rămân în stocare.", "Deschizi o hartă, apoi camera foto și o pagină web. Când revii la hartă, aceasta poate fi afișată imediat dacă procesul a rămas în RAM. Dacă între timp camera și browserul au necesitat multă memorie, Android poate închide procesul hărții. La revenire, aplicația se încarcă din nou și poate restaura poziția anterioară dacă a salvat-o. Nu înseamnă că harta a fost dezinstalată sau că fotografiile au fost șterse. Este diferența dintre memoria de lucru și informațiile păstrate permanent.", "RAM este memoria fizică de lucru, numită volatilă deoarece pierde datele fără alimentare. Sistemul împarte memoria în porțiuni numite pagini. Android, bazat pe Linux, oferă fiecărui proces propriile adrese de memorie, pe care le asociază cu paginile fizice. Nucleul, partea centrală a sistemului, și componentele grafice folosesc și ele RAM.", "Unele pagini sunt comune mai multor procese, de exemplu instrucțiunile unor biblioteci software, iar altele sunt private. Paginile asociate fișierelor pot fi eliberate și reîncărcate. Datele fără un fișier sursă pot fi comprimate în zRAM, o zonă de memorie comprimată, pe dispozitivele configurate astfel. Când RAM devine insuficientă, mecanismul lmkd (serviciul Android care gestionează lipsa memoriei) poate închide procese mai puțin importante. RSS (Resident Set Size) numără paginile prezente în RAM pentru un proces, inclusiv cele comune; PSS (Proportional Set Size) atribuie fiecărui proces doar partea sa din paginile comune. Însumarea RSS poate număra aceeași memorie de mai multe ori.", "De exemplu, două procese folosesc fiecare 100 MiB de pagini private și partajează 60 MiB de cod. RSS poate indica 160 MiB pentru fiecare, deși totalul fizic al acestor pagini este 260 MiB, nu 320 MiB. PSS ar atribui fiecăruia 130 MiB în acest exemplu simplificat. Într-un telefon real există și memorie a nucleului, resurse grafice și alte procese. Exemplul explică de ce cifrele afișate de instrumente diferite nu coincid întotdeauna."), listOf("RAM is the phone's working memory. It temporarily holds instructions and data needed by the system and apps while they run. Unlike storage, ordinary RAM loses information when power is removed. RAM capacity affects how many activities can remain ready to use, but does not alone determine phone speed.", "Imagine a desk and a filing cabinet. The desk represents RAM and the cabinet represents internal storage. Documents are brought onto the desk when needed; when space runs out, some must be put away. Android manages this memory automatically. A process is a running program or part of one. An app you leave may remain in RAM so it opens faster. Memory occupied by such apps does not necessarily indicate a problem. When space is needed, the system can reclaim memory from less important processes. Unsaved data may disappear when a process ends, while saved files remain in storage.", "You open a map, then the camera and a web page. Returning to the map may be immediate if its process remains in RAM. If the camera and browser required substantial memory, Android may have ended the map process. It then loads again and may restore its previous position if saved. The map has not been uninstalled and photos have not been deleted. This illustrates working memory versus persistent information.", "RAM is physical working memory, called volatile because it loses data without power. The system divides memory into portions called pages. Android, based on Linux, gives each process its own memory addresses, which it maps to physical pages. The kernel, the central part of the system, and graphics components also use RAM.", "Some pages are shared by processes, such as software library instructions, while others are private. File-backed pages can be released and reloaded. Data without a source file can be compressed in zRAM, a compressed memory area, on suitably configured devices. When RAM becomes scarce, the lmkd mechanism (Android's low-memory management service) may terminate less important processes. RSS (Resident Set Size) counts pages present in RAM for a process, including shared pages; PSS (Proportional Set Size) assigns each process only its share of common pages. Adding RSS may count the same memory more than once.", "For example, two processes each use 100 MiB of private pages and share 60 MiB of code. RSS may report 160 MiB each, although these pages occupy 260 MiB physically, not 320 MiB. PSS would attribute 130 MiB to each in this simplified example. Real phones also have kernel memory, graphics resources and other processes. This explains why different tools may report different figures.")),
    "Memorie internă" to DetailedLesson(listOf("Memoria internă este spațiul în care telefonul păstrează sistemul Android, aplicațiile, fotografiile, videoclipurile și alte fișiere. Este nevolatilă: informațiile salvate rămân disponibile după oprirea telefonului. Capacitatea ei este exprimată de obicei în gigaocteți, GB, și nu trebuie confundată cu memoria RAM.", "Imaginează-ți un dulap cu dosare: documentele rămân acolo chiar și când nu lucrezi cu ele. O parte din capacitatea totală este ocupată de sistem și componentele preinstalate. Aplicațiile ocupă spațiu atât prin fișierele de instalare, cât și prin datele create ulterior. Un album foto sau un videoclip descărcat poate ocupa spațiu fără să fie deschis. Spre deosebire de RAM, stocarea nu trebuie alimentată continuu pentru a păstra datele. Totuși, nu este indestructibilă și nu înlocuiește o copie de rezervă. Spațiul liber afișat poate varia după actualizări, descărcări și activități ale aplicațiilor. Unitățile de măsură și modul de raportare pot explica unele diferențe între capacitatea de pe ambalaj și cea afișată.", "De exemplu, un telefon de 128 GB are 24 GB ocupați de sistem, 30 GB de aplicații și datele lor, 40 GB de fotografii și videoclipuri și 10 GB de alte fișiere. Dacă aceste categorii nu se suprapun, rămân 24 GB. O filmare de 4 GB ar reduce spațiul liber la 20 GB. Repornirea telefonului nu eliberează automat acei 4 GB, deoarece filmarea este un fișier persistent. În schimb, memoria RAM folosită pentru realizarea filmării poate fi reutilizată după închiderea procesului.", "Stocarea internă modernă folosește de regulă memorie flash NAND, un tip de memorie care păstrează informațiile fără alimentare. Un controler, circuitul care gestionează memoria, comunică prin interfețe precum eMMC sau UFS. Celulele păstrează informația prin stări electrice distincte. Sistemul de fișiere organizează datele, iar controlerul asociază adresele folosite de sistem cu locațiile fizice.", "Memoria NAND se scrie și se șterge în grupuri de dimensiuni diferite. Controlerul distribuie uzura și recuperează blocuri reutilizabile. Performanța depinde de accesul secvențial (date consecutive) sau aleatoriu (locații diferite), dimensiunea operațiilor, ocupare și controler. Android separă datele private de spațiile partajate, conform versiunii sistemului. Criptarea bazată pe fișiere poate proteja datele pe dispozitive compatibile. 1 GB înseamnă un miliard de octeți, iar 1 GiB (gibioctet) înseamnă 1.073.741.824 octeți.", "128 GB zecimali reprezintă aproximativ 119,2 GiB înainte de a scădea spațiul rezervat sistemului. Dacă un instrument raportează GiB și altul GB, cifrele pot fi diferite fără să lipsească fizic memorie. Pentru un fișier de 2 GB, o viteză secvențială de 100 MB/s ar da aproximativ 20 de secunde de transfer, ignorând alte întârzieri. Copierea multor fișiere mici cu același volum total poate dura diferit, deoarece implică operații suplimentare asupra metadatelor (informații despre fișiere) și acces aleatoriu."), listOf("Internal storage holds Android, apps, photos, videos and other files. It is nonvolatile: saved information remains after the phone is turned off. Its capacity is usually expressed in gigabytes, GB, and should not be confused with RAM.", "Imagine a filing cabinet: documents remain there even when you are not working with them. Part of total capacity is occupied by the system and preinstalled components. Apps use space for installation files and data created later. A photo album or downloaded video occupies space even when not open. Unlike RAM, storage does not require continuous power to retain data. It is not indestructible and does not replace a backup. Reported free space can vary after updates, downloads and app activities. Measurement units and reporting methods can explain differences between advertised and displayed capacity.", "For example, in a 128 GB phone, the system occupies 24 GB, apps and their data 30 GB, photos and videos 40 GB, and other files 10 GB. If categories do not overlap, 24 GB remains. Recording a 4 GB video reduces free space to 20 GB. Restarting does not automatically release those 4 GB because the video is persistent. RAM used while recording can instead be reused after the process ends.", "Modern internal storage generally uses NAND flash, a type of memory retaining information without power. A controller, the circuit managing memory, communicates through interfaces such as eMMC or UFS. Cells retain information through distinct electrical states. The file system organizes data, and the controller maps system addresses to physical locations.", "NAND is written and erased in differently sized groups. The controller distributes wear and reclaims reusable blocks. Performance depends on sequential access (consecutive data) or random access (different locations), operation size, occupancy and controller. Android separates private data from shared spaces according to system version. File-based encryption can protect data on compatible devices. One GB is one billion bytes, while one GiB (gibibyte) is 1,073,741,824 bytes.", "128 decimal GB is approximately 119.2 GiB before subtracting system reservations. Tools reporting GiB and GB can therefore show different numbers without physical memory being missing. A 2 GB file transferred at a sequential speed of 100 MB/s takes about 20 seconds, ignoring other delays. Copying many small files of the same total size may take a different time because of metadata operations (information about files) and random access.")),
    "Memorie cache" to DetailedLesson(listOf("Memoria cache păstrează copii ale unor informații sau rezultate care ar putea fi necesare din nou. Scopul este reducerea timpului și a resurselor necesare pentru acces. Cache-ul nu este un singur loc din telefon: există cache în procesor, în memoria de lucru și în fișierele temporare ale aplicațiilor. Când Android afișează dimensiunea cache-ului unei aplicații, se referă în general la datele temporare de stocare ale acesteia.", "Imaginează-ți un sertar apropiat în care păstrezi obiectele folosite des. O aplicație poate salva local imagini, miniaturi sau rezultate deja calculate pentru a nu repeta aceeași operație la fiecare deschidere. Copiile pot deveni vechi, iar aplicația decide când trebuie actualizate. Cache-ul poate crește sau scădea pe parcursul utilizării. Eliminarea copiilor temporare poate determina reconstruirea lor la următoarea deschidere, cu timp sau trafic suplimentar. Datele permanente ale aplicației, precum preferințele și documentele, sunt o categorie diferită, deși comportamentul exact depinde de aplicație.", "Deschizi o galerie cu sute de fotografii. La prima afișare, aplicația poate genera miniaturi pentru fiecare fotografie. Dacă acestea sunt păstrate în cache, la următoarea vizită lista se poate afișa mai repede. Presupunem 200 de miniaturi de câte 50 KB: aproximativ 10 MB de copii temporare. Dacă ele dispar, fotografiile originale nu dispar din acest motiv; galeria poate genera miniaturile din nou. Într-o aplicație online, reconstruirea cache-ului poate necesita și o conexiune la internet. Exemplul arată de ce spațiul temporar poate avea un rol util.", "Un cache este un mecanism de reutilizare a datelor. Folosește identificatori numiți chei, reguli care stabilesc dacă informația mai este valabilă și reguli de înlocuire. Un rezultat găsit în cache se numește hit, iar unul negăsit se numește miss. Cache-ul poate exista în hardware, RAM sau stocare.", "Expirarea, invalidarea (marcarea unei copii ca nevalabilă) și eliminarea limitează datele vechi și consumul de resurse. Cache-ul procesorului reduce latența, adică timpul de așteptare pentru acces. Cache-ul de fișiere poate evita interpretarea sau transferul repetat. Un cache HTTP, folosit pentru comunicații web, poate verifica valabilitatea cu informații de la server. Android poate recupera fișiere din directoarele de cache când spațiul este insuficient; acestea nu sunt destinate să fie singurul loc al datelor indispensabile. Cache-ul echilibrează spațiul, timpul, energia și actualitatea informației.", "De exemplu, 80 din 100 de cereri sunt satisfăcute local în 10 ms, iar 20 necesită 200 ms fiecare, incluzând costul verificării. Latența medie este 0,8 × 10 + 0,2 × 200 = 48 ms. Dacă toate ar necesita 200 ms, media ar fi 200 ms. Avantajul depinde de rata de hit și de costurile reale. Dacă datele se schimbă frecvent, invalidarea poate reduce rata de hit; păstrarea necontrolată a copiilor ar putea furniza informații depășite."), listOf("A cache retains copies of information or results that may be needed again. Its purpose is to reduce access time and resource use. A phone has multiple caches: processor caches, working-memory caches and temporary app files. When Android reports an app's cache size, it generally refers to its temporary storage data.", "Imagine a nearby drawer holding frequently used objects. An app may retain images, thumbnails or calculated results locally rather than repeating an operation every time it opens. Copies can become outdated, and the app determines when to refresh them. Cache size can grow or shrink during use. Removing temporary copies may require rebuilding them later, with additional time or network traffic. Permanent app data such as preferences and documents is a different category, although exact behavior depends on the app.", "You open a gallery with hundreds of photos. On the first visit it may generate thumbnails. If cached, the list may appear faster next time. Assume 200 thumbnails of 50 KB each, about 10 MB of temporary copies. If they disappear, the original photos do not disappear for that reason; the gallery can generate thumbnails again. In an online app, rebuilding a cache may also require internet access. This shows why temporary storage can be useful.", "A cache is a mechanism for reusing data. It uses identifiers called keys, rules determining whether information is still valid, and replacement rules. A result found in cache is a hit, and an absent result is a miss. Caches may exist in hardware, RAM or storage.", "Expiration, invalidation (marking a copy as no longer valid) and eviction limit stale data and resource use. Processor caches reduce latency, the waiting time for access. File caches may avoid repeated decoding or transfer. An HTTP cache, used for web communication, can check validity using server information. Android may reclaim files in cache directories when storage is scarce; these are not intended as the only location for indispensable data. Caching balances space, time, energy and freshness.", "For example, 80 of 100 requests are served locally in 10 ms, while 20 require 200 ms each including lookup overhead. Average latency is 0.8 × 10 + 0.2 × 200 = 48 ms. If all required 200 ms, the average would be 200 ms. Benefits depend on hit rate and actual costs. Frequently changing data may reduce hit rate through invalidation; retaining copies without validation could return outdated information.")),
    "Card microSD" to DetailedLesson(listOf("Un card microSD este un suport de stocare mic și detașabil, disponibil pentru telefoanele care au un slot compatibil. Poate păstra fotografii, videoclipuri, muzică și alte fișiere. Nu este memorie RAM și nu mărește automat capacitatea disponibilă pentru instalarea tuturor aplicațiilor. Compatibilitatea depinde de modelul telefonului și de software.", "Imaginează-ți un album foto detașabil pe care îl poți muta între dispozitive compatibile. Cardul păstrează informații în memorie flash, la fel ca alte dispozitive de stocare. Telefonul îl poate utiliza ca spațiu portabil sau, pe anumite dispozitive, ca stocare adoptată și integrată în sistem. Aceste moduri au proprietăți diferite. Un card portabil poate fi citit de alte dispozitive compatibile, în timp ce unul adoptat poate fi criptat și legat de telefonul care l-a configurat. Viteza cardului influențează cât durează citirea și scrierea fișierelor. Capacitatea mare nu garantează viteza mare. Cardurile pot avea erori sau se pot uza, iar existența unei singure copii pe card nu reprezintă o copie de rezervă.", "Un telefon compatibil are 10 GB liberi intern și un card cu 50 GB liberi. O aplicație foto care permite salvarea pe card poate înregistra acolo un videoclip de 3 GB. În acest caz, cardul rămâne cu aproximativ 47 GB, iar spațiul intern poate rămâne aproape neschimbat, exceptând datele auxiliare. O altă aplicație poate continua să folosească exclusiv stocarea internă. Astfel, cei 50 GB de pe card nu devin automat spațiu disponibil pentru orice operație. Dacă un fișier există numai pe card, scoaterea cardului îl face indisponibil telefonului până la reconectare.", "microSD este un format de card cu memorie flash și controler integrat, adică un circuit care gestionează citirea și scrierea. SDHC și SDXC sunt familii cu intervale de capacitate și cerințe de compatibilitate diferite. Performanța depinde de magistrală (calea de comunicare), controler, memorie și tipul operațiilor. Clasele video și cele pentru aplicații descriu proprietăți diferite.", "V30 indică o viteză minimă de scriere secvențială, adică a datelor consecutive, de 30 MB/s în condițiile standardului. A1 și A2 includ cerințe pentru operații în locații diferite, relevante pentru aplicații; A2 depinde și de suportul telefonului. Sistemul de fișiere și modul în care cardul este conectat logic determină accesul. Android poate aplica reguli pentru stocarea partajată, iar integrarea cardului ca stocare adoptată depinde de producător. Memoria flash suportă un număr limitat de operații de scriere și ștergere, gestionate parțial de controler.", "De exemplu, un flux video de 80 Mb/s înseamnă 10 MB/s, deoarece un octet are opt biți. În zece minute, fluxul ar produce aproximativ 6 GB, fără a include variațiile și datele auxiliare. Un card V30 are o clasă de scriere secvențială peste această rată, dar rezultatul real depinde de telefon, compatibilitate, card și condițiile de utilizare. Această comparație nu prezice viteza la deschiderea multor fișiere mici, care implică alte caracteristici."), listOf("A microSD card is a small removable storage medium for phones with a compatible slot. It can hold photos, videos, music and other files. It is not RAM and does not automatically increase space available for installing every app. Compatibility depends on the phone and its software.", "Imagine a removable photo album that can be moved between compatible devices. The card retains information in flash memory. A phone may use it as portable storage or, on some devices, adopted storage integrated with the system. These modes differ. Portable cards can be read by other compatible devices, while adopted cards may be encrypted and tied to the configuring phone. Card speed affects reading and writing time. Large capacity does not guarantee high speed. Cards can develop errors or wear out, and a single copy on a card is not a backup.", "A compatible phone has 10 GB free internally and 50 GB free on a card. A camera app supporting card storage may record a 3 GB video there. The card then has about 47 GB free while internal space may remain nearly unchanged apart from auxiliary data. Another app may still use internal storage exclusively. The card's 50 GB is therefore not automatically available for every operation. A file existing only on the card becomes unavailable to the phone when the card is removed until it is reconnected.", "microSD is a flash memory card format with an integrated controller, a circuit managing reading and writing. SDHC and SDXC are families with different capacity ranges and compatibility requirements. Performance depends on the bus (communication path), controller, memory and operation type. Video and application performance classes describe different properties.", "V30 indicates a minimum sequential write speed, writing consecutive data, of 30 MB/s under standard conditions. A1 and A2 include requirements for operations at different locations, relevant to apps; A2 also depends on phone support. The file system and logical mounting mode determine access. Android may enforce shared-storage rules, and adopted storage depends on the manufacturer. Flash memory supports a limited number of write and erase operations, partly managed by the controller.", "For example, an 80 Mb/s video stream equals 10 MB/s because a byte contains eight bits. In ten minutes it would produce about 6 GB, excluding variations and auxiliary data. A V30 card has a sequential write class above this rate, but actual results depend on the phone, compatibility, card and conditions. This comparison does not predict performance when opening many small files, which involves other characteristics.")),
    "Memorie virtuală" to DetailedLesson(listOf("Memoria virtuală este un mecanism prin care sistemul de operare organizează memoria utilizată de programe. Nu este pur și simplu o cantitate suplimentară de RAM. Fiecare aplicație lucrează cu propriile adrese de memorie, iar sistemul stabilește unde se află datele corespunzătoare. Unele telefoane oferă și funcții comerciale numite extensie RAM sau RAM Plus, care pot folosi mecanisme diferite în funcție de model.", "Imaginează-ți o bibliotecă în care fiecare cititor are un catalog propriu. Numărul din catalog nu trebuie să fie identic cu poziția fizică a cărții. Sistemul gestionează această corespondență și separă datele aplicațiilor. Când RAM devine insuficientă, Android poate comprima anumite date în RAM, poate recupera pagini reutilizabile sau poate închide procese mai puțin importante. Unele configurații folosesc și stocarea ca spațiu de schimb. Stocarea este în general mai lentă decât RAM, iar compresia necesită procesare. O extensie de memorie nu transformă fizic un telefon de 4 GB RAM într-unul de 8 GB RAM.", "Presupunem un telefon cu 4 GB RAM și o opțiune de extensie afișată ca 4 GB. Deschizi un browser, o hartă și mai multe aplicații. Sistemul poate păstra unele date inactive comprimate sau într-un spațiu de schimb, în funcție de implementare. La revenirea într-o aplicație, datele pot necesita decomprimare ori citire din stocare. Această operație poate fi mai lentă decât accesul direct la RAM. Dacă presiunea rămâne ridicată, Android poate totuși închide aplicații. Cifra 4 + 4 nu garantează aceeași performanță ca 8 GB RAM fizică.", "Memoria virtuală oferă fiecărui proces propriul sistem de adrese. Tabelele de pagini asociază aceste adrese cu porțiuni de memorie fizică, iar MMU (unitatea de gestionare a memoriei) este componenta hardware care ajută la traducerea adreselor și verificarea accesului. Spațiul virtual rezervat nu este egal cu RAM ocupată; paginile pot fi alocate când devin necesare.", "Un page fault este un eveniment care apare când accesul la o pagină necesită intervenția sistemului, de exemplu pentru alocare sau încărcare. Swap este un spațiu folosit pentru păstrarea unor pagini în afara zonei lor obișnuite de lucru. zRAM oferă un dispozitiv de stocare virtual comprimat în RAM, folosit frecvent ca swap. Compresia reduce uneori spațiul necesar, dar consumă procesare și memorie pentru informații auxiliare (metadate). Datele deja comprimate pot beneficia puțin. Swap în stocare poate adăuga întârzieri și scrieri. Android combină aceste mecanisme cu eliberarea memoriei și închiderea proceselor când spațiul este insuficient. Numele comerciale nu dezvăluie singure implementarea exactă.", "De exemplu, 600 MiB de pagini anonime (date fără un fișier sursă) se comprimă într-un raport de 2:1. Ele ar ocupa aproximativ 300 MiB de date comprimate, plus metadate, eliberând mai puțin de 300 MiB net. La acces, paginile trebuie decomprimate. Dacă aceleași date se comprimă slab, economia este mult mai mică. Exemplul arată că o capacitate logică de swap de 600 MiB nu reprezintă 600 MiB de RAM fizică suplimentară și că performanța depinde de tipul datelor și de frecvența accesului."), listOf("Virtual memory is a mechanism by which the operating system organizes memory used by programs. It is not simply additional RAM. Each app works with its own memory addresses, and the system determines where corresponding data resides. Some phones also offer commercial features called RAM extension or RAM Plus, which may use different mechanisms depending on the model.", "Imagine a library where each reader has a separate catalog. A catalog number need not equal a book's physical location. The system manages this mapping and separates app data. When RAM is scarce, Android may compress some data in RAM, reclaim reusable pages or terminate less important processes. Some configurations also use storage as swap. Storage is generally slower than RAM, and compression requires processing. Memory extension does not physically turn a 4 GB RAM phone into an 8 GB RAM phone.", "Assume a phone with 4 GB RAM and an extension option labeled 4 GB. You open a browser, a map and several apps. Depending on implementation, the system may retain inactive data compressed or in swap. Returning to an app may require decompression or reading from storage, which can be slower than direct RAM access. If pressure remains high, Android may still terminate apps. The figure 4 + 4 does not guarantee the same performance as 8 GB of physical RAM.", "Virtual memory gives each process its own address system. Page tables map these addresses to portions of physical memory, and the MMU (memory management unit) is hardware helping translate addresses and check access. Reserved virtual space is not equal to occupied RAM; pages may be allocated when needed.", "A page fault is an event occurring when page access requires system intervention, for example allocation or loading. Swap is space used to retain some pages outside their usual working area. zRAM provides a compressed virtual storage device in RAM, frequently used as swap. Compression may reduce required space but costs processing and memory for auxiliary information (metadata). Already compressed data may benefit little. Storage-backed swap can add delays and writes. Android combines these mechanisms with memory reclamation and process termination when space is scarce. Commercial names alone do not reveal the exact implementation.", "For example, 600 MiB of anonymous pages (data without a backing file) compress at a 2:1 ratio. They would occupy about 300 MiB of compressed data plus metadata, releasing less than 300 MiB net. On access, pages must be decompressed. If the same data compresses poorly, savings are much smaller. This illustrates why 600 MiB of logical swap is not 600 MiB of extra physical RAM and why performance depends on data type and access frequency.")),
    "Bateria" to DetailedLesson(listOf("Bateria este componenta care permite telefonului să funcționeze fără a fi conectat permanent la o priză. Ea păstrează energie sub formă chimică și o transformă în energie electrică atunci când telefonul are nevoie de ea. Majoritatea telefoanelor moderne utilizează baterii reîncărcabile din familia litiu-ion.\n\nImaginează-ți bateria ca pe un rezervor de energie pe care îl poți umple din nou.", "În timpul încărcării, energia furnizată de încărcător este folosită pentru a modifica starea chimică a materialelor din baterie. În timpul utilizării, procesul se desfășoară în sens invers, iar energia electrică alimentează ecranul, procesorul, memoria și celelalte componente. Telefonul conține circuite care monitorizează tensiunea, curentul și temperatura. Indicatorul procentual este o estimare a nivelului de încărcare, nu o măsurare directă a numărului de ore rămase. Autonomia depinde atât de energia disponibilă, cât și de ritmul consumului.\n\nChiar și când ecranul este stins, anumite componente pot continua să funcționeze: modemul poate comunica cu rețeaua, iar sistemul poate executa activități programate.", "Imaginează-ți două zile în care pleci de acasă cu telefonul încărcat la 100%. În prima zi citești câteva mesaje și lași telefonul în buzunar cea mai mare parte a timpului. În a doua zi folosești navigația GPS, filmezi și urmărești videoclipuri. La aceeași oră, nivelul bateriei poate fi mult mai mic în a doua zi, fără ca bateria să se fi deteriorat peste noapte. Diferența provine din consumul componentelor. Este asemănător unui rezervor care se golește mai repede atunci când debitul este mai mare.", "O celulă litiu-ion este un sistem electrochimic cu doi electrozi (componente active), electrolit (mediul prin care circulă ionii) și separator (bariera dintre electrozi). Energia electrică rezultă din diferența de potențial dintre electrozi și reacțiile electrochimice reversibile. Capacitatea electrică se exprimă în Ah, iar energia în Wh.", "La descărcare, ionii de litiu se deplasează prin electrolit între electrozi, iar electronii circulă prin circuitul exterior. La încărcare, o sursă externă impune deplasarea în sens invers. Separatorul permite transportul ionic, limitând contactul electric direct dintre electrozi. Circuitele de protecție monitorizează limitele de funcționare, iar circuitele de management energetic convertesc tensiunea bateriei la valorile necesare componentelor.\n\nEstimarea stării de încărcare poate combina adunarea curentului pe durata utilizării, tensiunea și modele ale celulei. Tensiunea depinde și de temperatură, sarcină și îmbătrânire, astfel încât nu există o corespondență universală simplă între tensiune și procent. Puterea instantanee este produsul tensiunii și curentului, iar energia consumată este puterea acumulată în timp.", "De exemplu, o baterie de 5 Ah are tensiunea nominală de 3,85 V. Energia nominală este aproximativ 19,25 Wh. Dacă un telefon consumă în medie 2 W măsurați la baterie, modelul ideal oferă 9,6 ore. Dacă solicitarea crește la 5 W, estimarea devine 3,85 ore. În realitate, tensiunea variază, iar energia utilizabilă depinde de pragurile de protecție și de condițiile de funcționare. Exemplul arată de ce capacitatea nominală singură nu poate prezice autonomia și de ce măsurarea consumului energetic este importantă."), listOf("The battery allows a phone to operate without being permanently connected to a power outlet. It stores energy chemically and converts it into electrical energy when the phone needs it. Most modern phones use rechargeable lithium-ion batteries.\n\nImagine the battery as a refillable energy reservoir.", "During charging, energy supplied by the charger changes the chemical state of materials inside the battery. During use, the process reverses and electrical energy powers the display, processor, memory and other components. Circuits monitor voltage, current and temperature. The percentage indicator estimates charge level rather than directly measuring remaining hours. Runtime depends on both available energy and the rate of consumption.\n\nEven when the display is off, some components may continue working: the modem may communicate with the network and the system may execute scheduled activities.", "Imagine two days when you leave home with a fully charged phone. On the first day you read a few messages and keep the phone in your pocket most of the time. On the second day you use GPS navigation, record video and watch films. At the same time of day, the battery level may be much lower on the second day without the battery having deteriorated overnight. The difference comes from component consumption, like a reservoir emptying faster when the flow rate increases.", "A lithium-ion cell is an electrochemical system with two electrodes (active components), an electrolyte (the medium through which ions move) and a separator (the barrier between electrodes). Electrical energy results from the potential difference between electrodes and reversible electrochemical reactions. Charge capacity is expressed in Ah and energy in Wh.", "During discharge, lithium ions travel through the electrolyte between electrodes while electrons flow through the external circuit. Charging reverses this movement using an external source. The separator permits ionic transport while limiting direct electrical contact between electrodes. Protection circuits monitor operating limits and power management circuits convert battery voltage to levels needed by components.\n\nState-of-charge estimation may combine accumulating current over time, voltage and cell models. Voltage also depends on temperature, load and aging, so there is no universal simple voltage-to-percentage relationship. Instantaneous power is voltage multiplied by current, and consumed energy is power accumulated over time.", "For example, consider a 5 Ah battery with nominal voltage of 3.85 V. Nominal energy is about 19.25 Wh. If a phone draws an average of 2 W measured at the battery, an ideal model gives 9.6 hours. At 5 W the estimate becomes 3.85 hours. Actual voltage varies and usable energy depends on protection thresholds and operating conditions. This shows why nominal capacity alone cannot predict runtime and why energy consumption matters.")),
    "Cicluri de încărcare" to DetailedLesson(listOf("Un ciclu echivalent de încărcare și descărcare descrie utilizarea cumulată a unei cantități de energie sau sarcină corespunzătoare aproximativ unei capacități complete a bateriei. Nu este același lucru cu numărul de conectări la încărcător. Mai multe perioade de utilizare între încărcări pot însuma un ciclu echivalent.\n\nImaginează-ți că bei jumătate dintr-o sticlă cu apă, o umpli din nou și mai bei jumătate. Ai consumat echivalentul unei sticle întregi.", "Telefonul poate fi încărcat în mai multe reprize. Dacă folosești jumătate din capacitate, reîncarci bateria și apoi folosești încă jumătate, ai consumat în total aproximativ o capacitate completă. Procentele sunt estimări, iar metoda exactă de contabilizare depinde de producător.\n\nCiclurile sunt utile pentru descrierea utilizării acumulate, dar nu sunt un ceas care prezice exact durata de viață. Bateria îmbătrânește și când telefonul nu este folosit. Temperatura, vechimea și condițiile de încărcare influențează degradarea. Două baterii cu același număr de cicluri pot avea capacități actuale diferite.", "Imaginează-ți că luni folosești telefonul de la 100% la 60%, apoi îl încarci. Marți consumi 35%, iar miercuri încă 25%. Ai conectat telefonul de trei ori la încărcător, dar consumul cumulat este 40 + 35 + 25 = 100%: aproximativ un ciclu echivalent. Dacă în alte trei zile consumi doar câte 10%, vei acumula aproximativ 0,3 cicluri. Este ca un contor care adună cantitățile utilizate, nu numărul vizitelor la priză. Acest exemplu simplifică estimările reale ale telefonului.", "Un ciclu complet echivalent (EFC) compară utilizarea acumulată cu o capacitate de referință. O convenție posibilă folosește sarcina totală descărcată împărțită la capacitatea de referință. Alte convenții folosesc energia sau contabilizează atât încărcarea, cât și descărcarea cu normalizarea corespunzătoare.", "Prin adunarea curentului de descărcare pe durata utilizării se poate estima sarcina transferată. Raportarea la capacitatea nominală sau la o altă referință produce un indicator comparabil în cadrul aceleiași metode. Adâncimea descărcării, rata de încărcare, temperatura și starea de încărcare influențează mecanismele electrochimice de uzură. De aceea, același EFC nu implică automat aceeași degradare.\n\nÎmbătrânirea calendaristică și cea ciclică se suprapun. Indicatorii de sănătate pot include atât capacitatea rămasă, cât și rezistența internă, adică opoziția bateriei la trecerea curentului. Numărul de cicluri nu permite singur calcularea acestor valori.", "Pentru o capacitate de referință de 5 Ah, presupunem descărcări succesive de 1,5 Ah, 2 Ah și 1,5 Ah. Sarcina cumulată este 5 Ah, deci EFC = 5 / 5 = 1. Dacă două celule acumulează fiecare 100 EFC, una la temperaturi moderate și alta în condiții termice mai solicitante, capacitățile lor măsurate pot fi diferite. Numărul de cicluri descrie cantitatea utilizată, nu toate condițiile electrochimice ale utilizării."), listOf("An equivalent charge-discharge cycle describes cumulative use of an amount of charge or energy approximately equal to one full battery capacity. It is not the number of times a charger is connected. Several periods of use between charges can add up to one equivalent cycle.\n\nImagine drinking half a bottle of water, refilling it, then drinking another half. You have consumed the equivalent of one full bottle.", "A phone can be charged in several sessions. If you use half its capacity, recharge it and then use another half, you have consumed approximately one full capacity in total. Percentages are estimates and exact accounting depends on the manufacturer.\n\nCycles describe accumulated use but do not precisely predict lifetime. Batteries age even when unused. Temperature, age and charging conditions influence degradation. Two batteries with the same cycle count can have different current capacities.", "Imagine using your phone from 100% to 60% on Monday, then charging it. On Tuesday you consume 35% and on Wednesday another 25%. You connected the charger three times, but cumulative consumption is 40 + 35 + 25 = 100%, approximately one equivalent cycle. If you consume only 10% on each of three other days, you accumulate about 0.3 cycles. It is like a meter adding amounts used rather than counting visits to an outlet. This example simplifies actual phone estimates.", "An equivalent full cycle (EFC) compares accumulated use with a reference capacity. One convention divides total discharged charge by reference capacity. Other conventions use energy or count both charge and discharge with appropriate normalization.", "Accumulating discharge current over time estimates transferred charge. Dividing by nominal capacity or another reference produces a metric comparable within the same method. Depth of discharge, charging rate, temperature and state of charge influence electrochemical aging mechanisms. Equal EFC therefore does not automatically imply equal degradation.\n\nCalendar and cycle aging overlap. Health indicators may include remaining capacity and internal resistance, the battery's opposition to current flow. Cycle count alone cannot calculate these values.", "For a reference capacity of 5 Ah, assume successive discharges of 1.5 Ah, 2 Ah and 1.5 Ah. Cumulative charge is 5 Ah, so EFC = 5 / 5 = 1. If two cells each accumulate 100 EFC, one at moderate temperatures and the other under more demanding thermal conditions, their measured capacities may differ. Cycle count describes quantity used, not all electrochemical conditions of use.")),
    "Încărcare rapidă" to DetailedLesson(listOf("Încărcarea rapidă este o tehnologie care permite unui telefon compatibil să primească energie la o putere mai mare decât în anumite moduri obișnuite de încărcare. Puterea descrie ritmul transferului de energie și se exprimă în wați. Valoarea înscrisă pe încărcător reprezintă o capacitate maximă în anumite condiții, nu puterea primită permanent de baterie.\n\nImaginează-ți două robinete care umplu recipiente identice. Unul poate furniza mai multă apă într-un minut.", "Telefonul, încărcătorul și uneori cablul comunică pentru a stabili un mod de alimentare compatibil. Circuitele telefonului transformă energia primită și controlează încărcarea bateriei. Pe măsură ce bateria se umple, puterea poate scădea. Temperatura și utilizarea telefonului în timpul încărcării influențează și ele viteza.\n\nUn încărcător de putere mai mare nu obligă automat un telefon compatibil cu standardele respective să accepte întreaga putere. Telefonul are propriile limite. În plus, o parte din energia primită poate alimenta componentele active, iar o parte se pierde prin conversie sub formă de căldură.", "Imaginează-ți că două telefoane identice pornesc de la 20%. Unul folosește un încărcător compatibil de putere mai mare, iar celălalt un mod de încărcare mai lent. Primul poate ajunge mai repede la 60%, dar diferența de viteză se poate reduce aproape de 100%. Este asemănător umplerii unui recipient printr-un robinet al cărui debit este redus treptat aproape de final. Dacă telefonul rulează și un joc, o parte din energie alimentează jocul, iar temperatura poate modifica viteza. Puterea maximă nu permite singură calcularea timpului total.", "Încărcarea rapidă mărește puterea de intrare disponibilă prin combinații de tensiune și curent compatibile cu dispozitivul. Seturi de reguli de comunicare, numite protocoale, precum USB Power Delivery permit negocierea parametrilor sursei, iar PPS permite ajustări în limitele convenite pe echipamente compatibile.", "Puterea electrică este P = U × I. Puterea la portul USB diferă de puterea absorbită de celulă din cauza conversiei, pierderilor și consumului sistemului. Controlul încărcării celulelor litiu-ion include frecvent o etapă cu curent controlat urmată de o etapă cu tensiune controlată, în care curentul scade. Telefoanele moderne pot utiliza profiluri mai complexe și limitări termice.\n\nPuterea maximă negociată nu este o medie pe întreaga sesiune. Temperatura, opoziția internă a celulei la trecerea curentului, starea de încărcare și limitele componentelor determină profilul real. Încărcarea rapidă trebuie înțeleasă ca un sistem de control dinamic, nu ca un transfer constant la valoarea de pe ambalaj.", "Presupunem că portul primește 9 V și 2 A, adică 18 W. Dacă randamentul conversiei este de 90% în acest exemplu, rămân 16,2 W după conversie. Dacă sistemul consumă 2 W din această putere, bateria primește aproximativ 14,2 W. Pentru a adăuga 10 Wh la putere constantă, modelul ideal estimează aproximativ 42 de minute. Dacă puterea scade în apropierea limitei de tensiune, durata reală crește. Acest calcul ilustrează diferența dintre puterea la port și energia stocată, nu performanța garantată a unui anumit telefon."), listOf("Fast charging allows a compatible phone to receive energy at higher power than certain ordinary charging modes. Power describes the rate of energy transfer and is expressed in watts. The number printed on a charger represents a maximum capability under specified conditions, not the power constantly received by the battery.\n\nImagine two taps filling identical containers. One can supply more water per minute.", "The phone, charger and sometimes cable communicate to establish a compatible power mode. Phone circuits convert incoming energy and control battery charging. Power may decrease as the battery fills. Temperature and phone use during charging also influence speed.\n\nA higher-power charger does not automatically force a phone compatible with the relevant standards to accept its full power. The phone has its own limits. Some incoming energy may power active components, and some is lost as heat during conversion.", "Imagine two identical phones starting at 20%. One uses a compatible higher-power charger and the other a slower charging mode. The first may reach 60% sooner, but the speed difference may shrink near 100%. It resembles filling a container with a tap whose flow gradually decreases near the end. If the phone is also running a game, some energy powers the game and temperature may change charging speed. Maximum power alone cannot determine total charging time.", "Fast charging increases available input power through voltage and current combinations compatible with the device. Communication rules, called protocols, such as USB Power Delivery negotiate source parameters, while PPS allows adjustments within agreed limits on compatible equipment.", "Electrical power is P = U × I. USB port power differs from cell input power because of conversion, losses and system consumption. Lithium-ion charging control frequently includes a controlled-current stage followed by a controlled-voltage stage in which current decreases. Modern phones may use more complex profiles and thermal limits.\n\nMaximum negotiated power is not the average over an entire session. Temperature, the cell's internal opposition to current flow, state of charge and component limits determine the actual profile. Fast charging is a dynamic control system rather than a constant transfer at the value printed on packaging.", "Assume the port receives 9 V and 2 A, or 18 W. With conversion efficiency of 90% in this example, 16.2 W remains after conversion. If the system consumes 2 W of that power, the battery receives approximately 14.2 W. Adding 10 Wh at constant power would ideally take about 42 minutes. If power falls near the voltage limit, actual time increases. This calculation illustrates the difference between port power and stored energy, not guaranteed performance of a particular phone.")),
    "Capacitate (mAh)" to DetailedLesson(listOf("Capacitatea bateriei exprimată în miliamperi-oră descrie cantitatea de sarcină electrică pe care bateria o poate furniza în anumite condiții de măsurare. Nu reprezintă direct numărul de ore în care telefonul va funcționa. Două telefoane cu aceeași capacitate pot avea autonomii diferite.\n\nImaginează-ți două recipiente de dimensiuni diferite. Cel mai mare poate păstra o rezervă mai mare.", "Capacitatea descrie rezerva, iar consumul componentelor determină cât de repede se golește. Ecranul, procesorul și modemul consumă diferit în funcție de activitate. Luminozitatea, semnalul mobil și temperatura pot schimba consumul chiar dacă folosești aceeași aplicație. Capacitatea nominală nu este identică întotdeauna cu cea disponibilă: îmbătrânirea și condițiile de măsurare influențează rezultatul.", "De exemplu, două telefoane au baterii de 5.000 mAh. Primul consumă în medie 500 mA, iar al doilea 1.000 mA. Într-un model simplificat, primul funcționează aproximativ zece ore, iar al doilea cinci ore. În realitate consumul variază continuu: vizionarea unui film, un apel și repausul nu solicită aceleași componente. Identitatea capacității nu garantează identitatea autonomiei.", "Capacitatea electrică Q reprezintă sarcina electrică transferată, calculată prin acumularea curentului în timp. Un amper-oră corespunde la 3.600 coulombi, unități de sarcină electrică. Energia, exprimată în wați-oră (Wh), depinde și de tensiunea bateriei.", "Pentru a estima energia nominală se înmulțește capacitatea în Ah cu tensiunea nominală. Energia efectiv livrată depinde de variația tensiunii în timpul descărcării, temperatură, curent și pragurile circuitului de protecție. Consumul telefonului este mai bine descris energetic atunci când se compară dispozitive cu tensiuni diferite. Circuitele de conversie introduc și pierderi.", "O baterie de 5 Ah la 3,85 V are o energie nominală de aproximativ 19,25 Wh. Dacă telefonul solicită în medie 2 W de la baterie, modelul ideal estimează 9,6 ore. La 4 W, estimarea scade la 4,8 ore. Aceste valori nu sunt măsurători reale: tensiunea, randamentul și energia utilizabilă pot modifica rezultatul."), listOf("Battery capacity in milliamp-hours describes the electric charge a battery can deliver under specified measurement conditions. It does not directly represent hours of phone use. Two phones with equal capacity can have different runtimes.\n\nImagine two containers of different sizes. The larger one can hold a larger reserve.", "Capacity describes the reserve, while component consumption determines how quickly it empties. The display, processor and modem consume different amounts depending on activity. Brightness, mobile signal and temperature can change consumption even within one app. Nominal capacity is not always identical to available capacity: aging and measurement conditions affect it.", "For example, two phones have 5,000 mAh batteries. The first draws an average of 500 mA and the second 1,000 mA. A simplified model gives about ten hours and five hours respectively. Actual consumption varies continuously: watching a film, calling and standby demand different components. Equal capacity does not guarantee equal runtime.", "Electric charge capacity Q is the electric charge transferred, calculated by accumulating current over time. One ampere-hour equals 3,600 coulombs, units of electric charge. Energy in watt-hours (Wh) also depends on battery voltage.", "Nominal energy can be estimated by multiplying capacity in Ah by nominal voltage. Delivered energy depends on voltage variation during discharge, temperature, current and protection thresholds. Energy is a better basis for comparing devices with different battery voltages. Conversion circuits also introduce losses.", "A 5 Ah battery at 3.85 V has nominal energy of about 19.25 Wh. If the phone draws an average of 2 W from the battery, the ideal estimate is 9.6 hours. At 4 W it falls to 4.8 hours. These are not actual measurements: voltage, efficiency and usable energy can change the result.")),
    "Degradarea bateriei" to DetailedLesson(listOf("Degradarea bateriei este procesul natural prin care bateria pierde treptat capacitatea de a stoca energie și de a furniza putere. Nu înseamnă neapărat că telefonul este defect. Chiar și o baterie utilizată normal îmbătrânește în timp.\n\nImaginează-ți un recipient care, după ani de utilizare, poate păstra mai puțină apă decât la început.", "În interiorul bateriei au loc reacții chimice la fiecare încărcare și descărcare. O parte dintre aceste reacții modifică lent materialele interne. Temperatura, timpul și ciclurile de încărcare influențează ritmul schimbărilor.\n\nNivelul de încărcare și sănătatea bateriei sunt lucruri diferite. Nivelul arată ce proporție din capacitatea actuală mai este încărcată, iar sănătatea poate descrie capacitatea actuală comparată cu cea inițială. De aceea, o baterie veche poate afișa 100% fără să mai stocheze la fel de mult ca atunci când era nouă.", "Imaginează-ți un telefon cu o baterie nouă de 5.000 mAh care oferă zece ore de utilizare într-un anumit scenariu. După câțiva ani, presupunem că mai păstrează 4.000 mAh, adică 80% din capacitatea inițială. Ambele baterii pot afișa 100%, dar cea veche are o rezervă mai mică. Dacă toate celelalte condiții rămân identice, autonomia ar putea fi aproximativ opt ore. Este ca diferența dintre două recipiente pline, unul de cinci litri și altul de patru litri. Autonomia reală depinde și de consum și de condițiile de utilizare.", "Degradarea litiu-ion reprezintă schimbarea treptată a proprietăților chimice și electrice, cu reducerea capacității disponibile și adesea creșterea rezistenței interne, adică opoziția la trecerea curentului.", "Ionii de litiu se deplasează între electrozi, componentele active ale bateriei. Reacțiile secundare pot consuma litiu disponibil. Stratul SEI, o peliculă de la suprafața electrodului negativ, este necesar funcționării, însă creșterea sa poate contribui la pierderea capacității. Îmbătrânirea calendaristică apare odată cu timpul, iar cea ciclică este asociată încărcărilor și descărcărilor. Rezistența internă mai mare poate provoca încălzire și căderi de tensiune sub sarcină.", "Pentru o capacitate inițială de 5.000 mAh și una măsurată de 4.000 mAh, indicatorul sănătății bazat pe capacitate este 4.000 / 5.000 × 100 = 80%. În timpul filmării, curentul solicitat poate fi mai mare decât în repaus. Rezistența internă crescută poate determina o cădere de tensiune mai mare și, în anumite condiții, oprirea telefonului înainte ca indicatorul să ajungă la zero. Capacitatea și puterea disponibilă sunt deci aspecte diferite ale degradării."), listOf("Battery aging is the natural process by which a battery gradually loses its ability to store energy and deliver power. It does not necessarily mean the phone is faulty. Even a normally used battery ages over time.\n\nImagine a container that after years of use can hold less water than before.", "Chemical reactions occur inside the battery whenever it charges or discharges. Some reactions slowly alter its internal materials. Temperature, time and charge cycles influence the rate.\n\nCharge level and battery health are different. Charge level describes the fraction of current capacity still charged, whereas health can describe current capacity relative to original capacity. An older battery can therefore show 100% without storing as much as it did when new.", "Imagine a new 5,000 mAh phone battery providing ten hours of use in a particular scenario. Years later, suppose it retains 4,000 mAh, or 80% of its original capacity. Both batteries can display 100%, but the older one has a smaller reserve. With all other conditions identical, runtime might be about eight hours. It is like two full containers holding five and four litres respectively. Actual runtime also depends on consumption and operating conditions.", "Lithium-ion aging is a gradual change in chemical and electrical properties, involving reduced available capacity and often increased internal resistance, the opposition to current flow.", "Lithium ions move between electrodes, the active battery components. Side reactions can consume available lithium. The SEI layer, a film on the negative electrode, is necessary for operation, but its growth can contribute to capacity loss. Calendar aging occurs with time; cycle aging is associated with charging and discharging. Increased internal resistance can cause heating and voltage drops under load.", "For an original capacity of 5,000 mAh and a measured capacity of 4,000 mAh, capacity-based health is 4,000 / 5,000 × 100 = 80%. Recording video can demand more current than idle operation. Increased internal resistance can cause a larger voltage drop and, under some conditions, shutdown before the indicator reaches zero. Capacity and available power are therefore distinct aspects of aging."))
)

@Composable
private fun EducationalLibrary(english: Boolean, category: Int, topic: Int, onCategory: (Int) -> Unit, onTopic: (Int) -> Unit,
    onBack: () -> Unit, contextualBack: FoniWiseReturnOrigin?) {
    var query by rememberSaveable { mutableStateOf("") }
    var advanced by rememberSaveable(category, topic) { mutableStateOf(false) }
    val entry = educationEntries.getOrNull(category)
    fun words(lesson: LibraryLesson) = if (english) lesson.en else lesson.ro
    fun matches(value: String): Boolean {
        fun normalize(text: String) = Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
        return normalize(value).contains(normalize(query.trim()))
    }
    val lessons = if (category == 11) libraryLessons.sortedBy { words(it)[0].lowercase(Locale.ROOT) } else libraryLessons.filter { it.category == category }
    val lesson = lessons.getOrNull(topic)
    if (entry == null) {
        Text(if (english) "Learn about your phone" else "Învață despre telefon", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = navy)
        Text(if (english) "Educational library" else "Bibliotecă educativă")
        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text(if (english) "Search topics" else "Caută un subiect") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (query.isBlank()) {
            educationEntries.forEachIndexed { index, item ->
                val title = if (english) item.en[0] else item.ro[0]
                EducationTile(item.icon, title, "") { onCategory(index) }
            }
        } else {
            val results = libraryLessons.filter { words(it).any(::matches) || matches(if (english) educationEntries[it.category].en[0] else educationEntries[it.category].ro[0]) }
            if (results.isEmpty()) Text(if (english) "No results" else "Niciun rezultat")
            results.forEach { result ->
                val index = libraryLessons.filter { it.category == result.category }.indexOf(result)
                val target = if (result.category == 11) libraryLessons.sortedBy { words(it)[0].lowercase(Locale.ROOT) }.indexOf(result) else index
                EducationTile(educationEntries[result.category].icon, words(result)[0], if (english) educationEntries[result.category].en[0] else educationEntries[result.category].ro[0]) { onCategory(result.category); onTopic(target) }
            }
        }
    } else {
        FoniWiseNeonTextButton(onClick = onBack) {
            Icon(Icons.Filled.ArrowBack, contentDescription = null)
            Text(when (contextualBack) {
                FoniWiseReturnOrigin.RECOMMENDATIONS -> if (english) "Back to recommendations" else "Înapoi la recomandări"
                FoniWiseReturnOrigin.AUTONOMY -> if (english) "Back to battery life assistant" else "Înapoi la asistentul pentru autonomie"
                null -> if (english) "Back" else "Înapoi"
            })
        }
        Text(if (english) entry.en[0] else entry.ro[0], style = MaterialTheme.typography.titleLarge, color = navy)
        if (lesson == null) {
            lessons.forEachIndexed { index, item -> EducationTile(educationEntries[item.category].icon, words(item)[0], "") { onTopic(index) } }
        } else {
            val content = words(lesson)
            Icon(educationEntries[lesson.category].icon, contentDescription = null, tint = green, modifier = Modifier.size(48.dp))
            Text(content[0], style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = navy)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FoniWiseNeonFilterChip(selected = !advanced, onClick = { advanced = false }, label = { Text(if (english) "In simple terms" else "Pe înțelesul tuturor", fontWeight = FontWeight.SemiBold) }, colors = FilterChipDefaults.filterChipColors(containerColor = paleGreen, labelColor = navy, selectedContainerColor = green, selectedLabelColor = Color.White), focusBackground = paleGreen, selectedFocusBackground = green, modifier = Modifier.weight(1f).heightIn(min = 48.dp))
                FoniWiseNeonFilterChip(selected = advanced, onClick = { advanced = true }, label = { Text(if (english) "Learn more" else "Află mai multe", fontWeight = FontWeight.SemiBold) }, colors = FilterChipDefaults.filterChipColors(containerColor = paleGreen, labelColor = navy, selectedContainerColor = green, selectedLabelColor = Color.White), focusBackground = paleGreen, selectedFocusBackground = green, modifier = Modifier.weight(1f).heightIn(min = 48.dp))
            }
            Card(colors = CardDefaults.cardColors(containerColor = paleGreen), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (english) "Definition" else "Definiție", fontWeight = FontWeight.Bold, color = navy)
                    val detail = detailedLessons[lesson.ro[0]]
                    val sections = if (english) detail?.en else detail?.ro
                    val offset = if (advanced) 3 else 0
                    if (sections != null) {
                        Text(sections[offset])
                        Text(if (english) "How it works" else "Cum funcționează?", fontWeight = FontWeight.Bold, color = navy)
                        Text(sections[offset + 1])
                        FoniWiseLessonVisual(lesson.ro[0], english, advanced)
                        FoniWiseLegacyVisuals(lesson.ro[0], english)
                        if (lesson.ro[0] == "Revenirea la setările din fabrică") FoniWiseResetVisual(english)
                        if (lesson.ro[0] == "Copii de siguranță (Backup)") FoniWiseBackupVisual(english)
                        Text(if (english) "Practical example" else "Exemplu practic", fontWeight = FontWeight.Bold, color = navy)
                        Text(sections[offset + 2])
                    } else {
                        Text(content[1])
                        if (advanced) {
                            Text(if (english) "How it works" else "Cum funcționează?", fontWeight = FontWeight.Bold, color = navy)
                            Text(content[2])
                        }
                        Text(if (english) "Practical example" else "Exemplu practic", fontWeight = FontWeight.Bold, color = navy)
                        Text(content[3])
                    }
                }
            }
            Text(if (english) "Related topics" else "Subiecte conexe", fontWeight = FontWeight.Bold, color = navy)
            lessons.withIndex().filter { it.index != topic && it.value.category == lesson.category }.take(4).forEach { related ->
                EducationTile(educationEntries[related.value.category].icon, words(related.value)[0], "") { onTopic(related.index) }
            }
        }
    }
}

@Composable
internal fun EducationTile(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    FoniWiseNeonSurface(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 78.dp), shape = RoundedCornerShape(16.dp), color = paleGreen, border = BorderStroke(1.dp, Color(0xFFC5E9B6))) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(48.dp).background(green, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = navy)
                if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = navy)
        }
    }
}
