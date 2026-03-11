@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.alcint.paranoia

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    RU("ru"),
    EN("en")
}

enum class SpoofProfile(
    @StringRes val titleResId: Int,
    val userAgent: String?,
    val platform: String?,
    val memory: Int?,
    val concurrency: Int?
) {
    DEFAULT(R.string.spoof_default, null, null, null, null),
    ANDROID_CHROME(R.string.spoof_android, "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36", "Linux armv81", 8, 8),
    WINDOWS_CHROME(R.string.spoof_windows, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36", "Win32", 8, 16),
    MAC_SAFARI(R.string.spoof_mac, "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Safari/605.1.15", "MacIntel", 8, 8),
    LINUX_FIREFOX(R.string.spoof_linux, "Mozilla/5.0 (X11; Linux x86_64; rv:109.0) Gecko/20100101 Firefox/115.0", "Linux x86_64", 4, 8)
}

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("paranoia_settings", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        set(value) = prefs.edit().putString("theme", value.name).apply()

    var isAmoled: Boolean
        get() = prefs.getBoolean("amoled", false)
        set(value) = prefs.edit().putBoolean("amoled", value).apply()

    var isMonet: Boolean
        get() = prefs.getBoolean("monet", true)
        set(value) = prefs.edit().putBoolean("monet", value).apply()

    var language: AppLanguage
        get() = AppLanguage.valueOf(prefs.getString("language", AppLanguage.SYSTEM.name) ?: AppLanguage.SYSTEM.name)
        set(value) = prefs.edit().putString("language", value.name).apply()

    var spoofProfile: SpoofProfile
        get() = SpoofProfile.valueOf(prefs.getString("spoof_profile", SpoofProfile.DEFAULT.name) ?: SpoofProfile.DEFAULT.name)
        set(value) = prefs.edit().putString("spoof_profile", value.name).apply()

    var isWebRtcBlocked: Boolean
        get() = prefs.getBoolean("webrtc_blocked", true)
        set(value) = prefs.edit().putBoolean("webrtc_blocked", value).apply()

    var isFullScreen: Boolean
        get() = prefs.getBoolean("full_screen", false)
        set(value) = prefs.edit().putBoolean("full_screen", value).apply()

    var lastUrl: String
        get() = prefs.getString("last_url", "https://scp-wiki.wikidot.com/") ?: "https://scp-wiki.wikidot.com/"
        set(value) = prefs.edit().putString("last_url", value).apply()

    var fandomsList: List<Pair<String, String>>
        get() {
            val str = prefs.getString("custom_fandoms", "") ?: ""
            if (str.isEmpty()) return emptyList()
            return str.split(";;").mapNotNull {
                val parts = it.split("|")
                if (parts.size == 2) parts[0] to parts[1] else null
            }
        }
        set(value) {
            val str = value.joinToString(";;") { "${it.first}|${it.second}" }
            prefs.edit().putString("custom_fandoms", str).apply()
        }
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("paranoia_settings", Context.MODE_PRIVATE)
        val langName = prefs.getString("language", AppLanguage.SYSTEM.name) ?: AppLanguage.SYSTEM.name
        val code = AppLanguage.valueOf(langName).code

        if (code != "system") {
            val locale = Locale(code)
            Locale.setDefault(locale)
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            super.attachBaseContext(newBase.createConfigurationContext(config))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appSettings = AppSettings(this)
        setContent {
            ParanoiaApp(appSettings)
        }
    }
}

@Composable
fun ParanoiaTheme(
    themeMode: ThemeMode,
    isAmoled: Boolean,
    isMonet: Boolean,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        isMonet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }

    val finalColorScheme = if (darkTheme && isAmoled) {
        colorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceVariant = Color(0xFF121212)
        )
    } else {
        colorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            window.decorView.setBackgroundColor(finalColorScheme.background.toArgb())
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialExpressiveTheme(
        colorScheme = finalColorScheme,
        motionScheme = MotionScheme.expressive(),
        content = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                content()
            }
        }
    )
}

sealed class Screen(val route: String, @StringRes val titleResId: Int, val iconId: Int) {
    object View : Screen("view", R.string.tab_view, R.drawable.ic_gate)
    object List : Screen("list", R.string.tab_fandoms, R.drawable.ic_package2)
    object Settings : Screen("settings", R.string.tab_settings, R.drawable.ic_settings)
}

@Composable
fun ParanoiaApp(appSettings: AppSettings) {
    val navController = rememberNavController()
    val context = LocalContext.current

    var currentUrl by remember { mutableStateOf(appSettings.lastUrl) }
    var themeMode by remember { mutableStateOf(appSettings.themeMode) }
    var isAmoled by remember { mutableStateOf(appSettings.isAmoled) }
    var isMonet by remember { mutableStateOf(appSettings.isMonet) }
    var language by remember { mutableStateOf(appSettings.language) }
    var spoofProfile by remember { mutableStateOf(appSettings.spoofProfile) }
    var isWebRtcBlocked by remember { mutableStateOf(appSettings.isWebRtcBlocked) }
    var isFullScreen by remember { mutableStateOf(appSettings.isFullScreen) }
    var fandomsList by remember { mutableStateOf(appSettings.fandomsList) }

    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val globalWebView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.setSupportZoom(true)
            settings.cacheMode = WebSettings.LOAD_DEFAULT
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as Activity).window
        LaunchedEffect(isFullScreen) {
            val windowInsetsController = WindowCompat.getInsetsController(window, view)
            if (isFullScreen) {
                windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
                windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    ParanoiaTheme(themeMode = themeMode, isAmoled = isAmoled, isMonet = isMonet) {
        Scaffold(
            bottomBar = { BottomNavigationBar(navController = navController) }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.List.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.View.route) {
                    WebViewScreen(
                        webView = globalWebView,
                        url = currentUrl,
                        appSettings = appSettings,
                        isDarkTheme = isDarkTheme,
                        isAmoled = isAmoled,
                        onUrlChange = { newUrl ->
                            currentUrl = newUrl
                            appSettings.lastUrl = newUrl
                        }
                    )
                }
                composable(Screen.List.route) {
                    FandomListScreen(
                        fandomsList = fandomsList,
                        onAddFandom = { name, url ->
                            val updatedList = fandomsList + (name to url)
                            fandomsList = updatedList
                            appSettings.fandomsList = updatedList
                        },
                        onDeleteFandom = { fandom ->
                            val updatedList = fandomsList - fandom
                            fandomsList = updatedList
                            appSettings.fandomsList = updatedList
                        },
                        onFandomSelected = { url ->
                            currentUrl = url
                            appSettings.lastUrl = url
                            navController.navigate(Screen.View.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        themeMode = themeMode,
                        onThemeModeChange = {
                            themeMode = it
                            appSettings.themeMode = it
                        },
                        isAmoled = isAmoled,
                        onAmoledChange = {
                            isAmoled = it
                            appSettings.isAmoled = it
                        },
                        isMonet = isMonet,
                        onMonetChange = {
                            isMonet = it
                            appSettings.isMonet = it
                        },
                        language = language,
                        onLanguageChange = {
                            language = it
                            appSettings.language = it
                            (context as? Activity)?.recreate()
                        },
                        isFullScreen = isFullScreen,
                        onFullScreenChange = {
                            isFullScreen = it
                            appSettings.isFullScreen = it
                        },
                        spoofProfile = spoofProfile,
                        onSpoofProfileChange = {
                            spoofProfile = it
                            appSettings.spoofProfile = it
                        },
                        isWebRtcBlocked = isWebRtcBlocked,
                        onWebRtcBlockedChange = {
                            isWebRtcBlocked = it
                            appSettings.isWebRtcBlocked = it
                        },
                        fandomsList = fandomsList,
                        onFandomsListChange = {
                            fandomsList = it
                            appSettings.fandomsList = it
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(Screen.View, Screen.List, Screen.Settings)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar {
        items.forEach { screen ->
            NavigationBarItem(
                icon = { Icon(painter = painterResource(id = screen.iconId), contentDescription = stringResource(id = screen.titleResId)) },
                label = { Text(stringResource(id = screen.titleResId)) },
                selected = currentRoute == screen.route,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(
    webView: WebView,
    url: String,
    appSettings: AppSettings,
    isDarkTheme: Boolean,
    isAmoled: Boolean,
    onUrlChange: (String) -> Unit
) {
    var isLoading by remember { mutableStateOf(false) }

    BackHandler(enabled = webView.canGoBack()) {
        webView.goBack()
    }

    val webClient = remember(isDarkTheme, isAmoled, appSettings.spoofProfile) {
        object : WebViewClient() {
            override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                super.onPageStarted(view, pageUrl, favicon)
                isLoading = true
                if (pageUrl != null) onUrlChange(pageUrl)

                val profile = appSettings.spoofProfile
                if (profile != SpoofProfile.DEFAULT) {
                    val js = "Object.defineProperty(navigator, 'platform', {get: function() {return '${profile.platform}';}});" +
                            "Object.defineProperty(navigator, 'deviceMemory', {get: function() {return ${profile.memory};}});" +
                            "Object.defineProperty(navigator, 'hardwareConcurrency', {get: function() {return ${profile.concurrency};}});"
                    view?.evaluateJavascript(js, null)
                }
            }

            override fun onPageFinished(view: WebView?, pageUrl: String?) {
                super.onPageFinished(view, pageUrl)
                isLoading = false

                if (isDarkTheme) {
                    val bgColor = if (isAmoled) "#000000" else "#121212"
                    val textColor = if (isAmoled) "#8C8C8C" else "#E0E0E0"
                    val accentColor = "#B3261E"

                    val cssInjection = """
                        javascript:(function() {
                            var style = document.createElement('style');
                            style.type = 'text/css';
                            style.innerHTML = `
                                html, body, div, p, span, h1, h2, h3, h4, h5, h6, table, td, tr, th, ul, li, nav, header, footer, aside, section, article { 
                                    background-color: $bgColor !important; 
                                    color: $textColor !important; 
                                    border-color: #222222 !important; 
                                } 
                                a, a * { 
                                    color: $accentColor !important; 
                                    text-decoration: none !important;
                                } 
                                img, video, iframe, canvas { 
                                    filter: brightness(0.65) grayscale(20%) !important; 
                                }
                            `;
                            document.head.appendChild(style);
                        })();
                    """.trimIndent()
                    view?.loadUrl(cssInjection)
                }
            }
        }
    }

    val chromeClient = remember {
        object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                isLoading = newProgress < 100
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                webView.apply {
                    (parent as? android.view.ViewGroup)?.removeView(this)
                }
            },
            update = { view ->
                view.webChromeClient = chromeClient
                view.webViewClient = webClient

                val profile = appSettings.spoofProfile
                if (profile != SpoofProfile.DEFAULT && profile.userAgent != null) {
                    view.settings.userAgentString = profile.userAgent
                } else {
                    view.settings.userAgentString = WebSettings.getDefaultUserAgent(view.context)
                }

                view.settings.mediaPlaybackRequiresUserGesture = appSettings.isWebRtcBlocked

                if ((view.url == null || (view.url != url && view.originalUrl != url)) && url.isNotBlank()) {
                    view.loadUrl(url)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isLoading) {
            LoadingIndicator(
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
fun FandomListScreen(
    fandomsList: List<Pair<String, String>>,
    onAddFandom: (String, String) -> Unit,
    onDeleteFandom: (Pair<String, String>) -> Unit,
    onFandomSelected: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(fandomsList) { fandom ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable { onFandomSelected(fandom.second) },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            AsyncImage(
                                model = "https://www.google.com/s2/favicons?domain=${fandom.second}&sz=128",
                                contentDescription = null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = fandom.first,
                                fontSize = 20.sp
                            )
                        }
                        IconButton(onClick = { onDeleteFandom(fandom) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(id = R.string.desc_delete_fandom),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(painter = painterResource(id = R.drawable.ic_add), contentDescription = stringResource(id = R.string.desc_add_fandom))
        }
    }

    if (showDialog) {
        val defaultUrl = stringResource(id = R.string.url_prefix)
        LaunchedEffect(showDialog) {
            if (showDialog && newUrl.isEmpty()) newUrl = defaultUrl
        }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(stringResource(id = R.string.add_fandom_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(id = R.string.fandom_name)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.padding(8.dp))
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        label = { Text(stringResource(id = R.string.fandom_url)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank() && newUrl.isNotBlank()) {
                            onAddFandom(newName, newUrl)
                            newName = ""
                            newUrl = ""
                            showDialog = false
                        }
                    }
                ) {
                    Text(stringResource(id = R.string.btn_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(id = R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    isAmoled: Boolean,
    onAmoledChange: (Boolean) -> Unit,
    isMonet: Boolean,
    onMonetChange: (Boolean) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    isFullScreen: Boolean,
    onFullScreenChange: (Boolean) -> Unit,
    spoofProfile: SpoofProfile,
    onSpoofProfileChange: (SpoofProfile) -> Unit,
    isWebRtcBlocked: Boolean,
    onWebRtcBlockedChange: (Boolean) -> Unit,
    fandomsList: List<Pair<String, String>>,
    onFandomsListChange: (List<Pair<String, String>>) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    val msgLogsSaved = stringResource(id = R.string.toast_logs_saved)
    val msgLogsError = stringResource(id = R.string.toast_logs_error)

    val exportLogsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        val process = Runtime.getRuntime().exec("logcat -d")
                        process.inputStream.copyTo(output)
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, msgLogsSaved, Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, msgLogsError, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            Text(
                text = stringResource(id = R.string.tab_settings),
                fontSize = 28.sp,
                modifier = Modifier.padding(bottom = 24.dp, top = 16.dp)
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.settings_appearance),
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    val modes = listOf(
                        ThemeMode.SYSTEM to stringResource(id = R.string.theme_system),
                        ThemeMode.LIGHT to stringResource(id = R.string.theme_light),
                        ThemeMode.DARK to stringResource(id = R.string.theme_dark)
                    )

                    modes.forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (themeMode == mode),
                                    onClick = { onThemeModeChange(mode) }
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (themeMode == mode),
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(text = label, fontSize = 18.sp)
                        }
                    }

                    Spacer(modifier = Modifier.padding(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = stringResource(id = R.string.amoled_title), fontSize = 18.sp)
                            Text(
                                text = stringResource(id = R.string.amoled_desc),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isAmoled,
                            onCheckedChange = onAmoledChange,
                            enabled = themeMode != ThemeMode.LIGHT
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = stringResource(id = R.string.monet_title), fontSize = 18.sp)
                            Text(
                                text = stringResource(id = R.string.monet_desc),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isMonet,
                            onCheckedChange = onMonetChange,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = stringResource(id = R.string.fullscreen_title), fontSize = 18.sp)
                            Text(
                                text = stringResource(id = R.string.fullscreen_desc),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isFullScreen,
                            onCheckedChange = onFullScreenChange
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.language_title),
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    val langs = listOf(
                        AppLanguage.SYSTEM to stringResource(id = R.string.lang_system),
                        AppLanguage.RU to stringResource(id = R.string.lang_ru),
                        AppLanguage.EN to stringResource(id = R.string.lang_en)
                    )

                    langs.forEach { (lang, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (language == lang),
                                    onClick = { onLanguageChange(lang) }
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (language == lang),
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(text = label, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.spoofing_title),
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    SpoofProfile.values().forEach { profile ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (spoofProfile == profile),
                                    onClick = { onSpoofProfileChange(profile) }
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (spoofProfile == profile),
                                onClick = null
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(text = stringResource(id = profile.titleResId), fontSize = 18.sp)
                                if (profile != SpoofProfile.DEFAULT && profile.memory != null && profile.concurrency != null) {
                                    Text(
                                        text = stringResource(id = R.string.spoof_hardware, profile.memory, profile.concurrency),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.padding(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = stringResource(id = R.string.webrtc_title), fontSize = 18.sp)
                            Text(
                                text = stringResource(id = R.string.webrtc_desc),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isWebRtcBlocked,
                            onCheckedChange = onWebRtcBlockedChange
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                val msgExportSuccess = stringResource(id = R.string.toast_export_success)
                val msgExportEmpty = stringResource(id = R.string.toast_export_empty)

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.data_title),
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val exportString = fandomsList.joinToString(";;") { "${it.first}|${it.second}" }
                                if (exportString.isNotEmpty()) {
                                    clipboardManager.setText(AnnotatedString(exportString))
                                    Toast.makeText(context, msgExportSuccess, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, msgExportEmpty, Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(text = stringResource(id = R.string.export_title), fontSize = 18.sp)
                        Text(
                            text = stringResource(id = R.string.export_desc),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.padding(4.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showImportDialog = true }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(text = stringResource(id = R.string.import_title), fontSize = 18.sp)
                        Text(
                            text = stringResource(id = R.string.import_desc),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                val msgLogsFetchError = stringResource(id = R.string.toast_logs_fetch_error)
                val shareChooserTitle = stringResource(id = R.string.share_logs_chooser)

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.debug_title),
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    val apiLevel = Build.VERSION.SDK_INT
                    val deviceName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
                    val cpu = Build.HARDWARE
                    val arch = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown"

                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                        Text(text = stringResource(id = R.string.debug_info), fontSize = 18.sp, modifier = Modifier.padding(bottom = 8.dp))
                        Text(text = stringResource(id = R.string.debug_device, deviceName), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = stringResource(id = R.string.debug_api, apiLevel), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = stringResource(id = R.string.debug_cpu, cpu), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = stringResource(id = R.string.debug_arch, arch), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                exportLogsLauncher.launch("paranoia_logs.txt")
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(text = stringResource(id = R.string.save_logs_title), fontSize = 18.sp)
                        Text(
                            text = stringResource(id = R.string.save_logs_desc),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.padding(4.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                coroutineScope.launch(Dispatchers.IO) {
                                    try {
                                        val process = Runtime.getRuntime().exec("logcat -d")
                                        val fullLogs = process.inputStream.bufferedReader().readText()
                                        val logsToShare = fullLogs.takeLast(150000)

                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, logsToShare)
                                        }
                                        withContext(Dispatchers.Main) {
                                            context.startActivity(Intent.createChooser(intent, shareChooserTitle))
                                        }
                                    } catch (e: Exception) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, msgLogsFetchError, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(text = stringResource(id = R.string.share_logs_title), fontSize = 18.sp)
                        Text(
                            text = stringResource(id = R.string.share_logs_desc),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 40.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.contacts_title),
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/alcint"))
                                context.startActivity(intent)
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(text = stringResource(id = R.string.contact_pm_title), fontSize = 18.sp)
                        Text(
                            text = stringResource(id = R.string.contact_pm_desc),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.padding(4.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/comalcint"))
                                context.startActivity(intent)
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(text = stringResource(id = R.string.contact_channel_title), fontSize = 18.sp)
                        Text(
                            text = stringResource(id = R.string.contact_channel_desc),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        val msgImportSuccess = stringResource(id = R.string.toast_import_success)
        val msgImportError = stringResource(id = R.string.toast_import_error)

        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(stringResource(id = R.string.import_title)) },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text(stringResource(id = R.string.import_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val importedList = importText.split(";;").mapNotNull {
                            val parts = it.split("|")
                            if (parts.size == 2) parts[0] to parts[1] else null
                        }
                        if (importedList.isNotEmpty()) {
                            onFandomsListChange(importedList)
                            Toast.makeText(context, msgImportSuccess, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, msgImportError, Toast.LENGTH_SHORT).show()
                        }
                        importText = ""
                        showImportDialog = false
                    }
                ) {
                    Text(stringResource(id = R.string.btn_restore))
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(stringResource(id = R.string.btn_cancel))
                }
            }
        )
    }
}