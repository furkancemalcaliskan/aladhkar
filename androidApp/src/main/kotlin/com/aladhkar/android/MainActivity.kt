package com.aladhkar.android

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.aladhkar.core.AdhkarPlatform
import com.aladhkar.core.DEFAULT_CONTENT_BASE_URL
import com.aladhkar.ui.AdhkarApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.Path.Companion.toOkioPath
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import java.net.HttpURLConnection
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream

class MainActivity : ComponentActivity() {
    private var appliedDarkMode: Boolean? = null
    private var appliedSplashTheme: Int? = null
    private val splashPreferences by lazy { getSharedPreferences("splash_theme", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            setTheme(splashTheme(splashPreferences.getInt("mode", 0), splashPreferences.getInt("accent", 0)))
        }
        val startingScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        var initialContentReady = false
        startingScreen.setKeepOnScreenCondition { !initialContentReady }
        enableEdgeToEdge()
        val platform = AndroidPlatform(this)
        setContent {
            AdhkarApp(
                platform,
                onThemeChanged = ::applyTheme,
                onStartupReady = { initialContentReady = true },
            ) { enabled, onBack -> BackHandler(enabled, onBack) }
        }
    }

    private fun applyTheme(dark: Boolean, mode: Int, accent: Int) {
        applyBarTheme(dark)
        val theme = splashTheme(mode, accent)
        if (theme == appliedSplashTheme) return
        appliedSplashTheme = theme
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setSplashScreenTheme(theme)
        } else {
            splashPreferences.edit().putInt("mode", mode).putInt("accent", accent).apply()
        }
    }

    private fun applyBarTheme(dark: Boolean) {
        if (appliedDarkMode == dark) return
        appliedDarkMode = dark
        val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
        else SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
    }
}

// Mode and accent indices match the common app theme preferences.
private val splashThemes = arrayOf(
    intArrayOf(
        R.style.Theme_AlAdhkar_Splash,
        R.style.Theme_AlAdhkar_Splash_Green,
        R.style.Theme_AlAdhkar_Splash_Red,
        R.style.Theme_AlAdhkar_Splash_Purple,
        R.style.Theme_AlAdhkar_Splash_Violet,
        R.style.Theme_AlAdhkar_Splash_Yellow,
        R.style.Theme_AlAdhkar_Splash_Mono,
        R.style.Theme_AlAdhkar_Splash_ClassicGreen,
    ),
    intArrayOf(
        R.style.Theme_AlAdhkar_Splash_Light,
        R.style.Theme_AlAdhkar_Splash_Light_Green,
        R.style.Theme_AlAdhkar_Splash_Light_Red,
        R.style.Theme_AlAdhkar_Splash_Light_Purple,
        R.style.Theme_AlAdhkar_Splash_Light_Violet,
        R.style.Theme_AlAdhkar_Splash_Light_Yellow,
        R.style.Theme_AlAdhkar_Splash_Light_Mono,
        R.style.Theme_AlAdhkar_Splash_Light_ClassicGreen,
    ),
    intArrayOf(
        R.style.Theme_AlAdhkar_Splash_Dark,
        R.style.Theme_AlAdhkar_Splash_Dark_Green,
        R.style.Theme_AlAdhkar_Splash_Dark_Red,
        R.style.Theme_AlAdhkar_Splash_Dark_Purple,
        R.style.Theme_AlAdhkar_Splash_Dark_Violet,
        R.style.Theme_AlAdhkar_Splash_Dark_Yellow,
        R.style.Theme_AlAdhkar_Splash_Dark_Mono,
        R.style.Theme_AlAdhkar_Splash_Dark_ClassicGreen,
    ),
)

private fun splashTheme(mode: Int, accent: Int): Int {
    val choices = splashThemes.getOrElse(mode) { splashThemes.first() }
    return choices.getOrElse(accent) { choices.first() }
}

internal class AndroidPlatform(private val context: Context) : AdhkarPlatform {
    override val storage = context.filesDir.resolve("aladhkar").toOkioPath()
    val locale: String get() = context.resources.configuration.locales[0].language
    val appVersion: String get() = BuildConfig.VERSION_NAME

    fun shortDateTime(epochMillis: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, context.resources.configuration.locales[0])
            .format(Date(epochMillis))
    fun readPackagedResource(path: String): ByteArray =
        context.assets.open(path).use { it.readBytes() }

    private val contentBaseUrl = (BuildConfig.CONTENT_BASE_URL ?: DEFAULT_CONTENT_BASE_URL).trimEnd('/')
    override val canDownload = contentBaseUrl.isNotBlank()

    override suspend fun download(path: String, limit: Int, onBytes: (Int) -> Unit): ByteArray = withContext(Dispatchers.IO) {
        check(canDownload)
        val connection = (URL("$contentBaseUrl/$path")
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = false
        }
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
            val downloadContext = currentCoroutineContext()
            connection.inputStream.use {
                it.readBounded(limit) { count ->
                    downloadContext.ensureActive()
                    onBytes(count)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    override fun gunzip(bytes: ByteArray, limit: Int): ByteArray =
        GZIPInputStream(bytes.inputStream()).use { it.readBounded(limit) }

    fun languageName(code: String): String {
        val language = Locale.forLanguageTag(code)
        return language.getDisplayName(language).ifBlank { code }
    }

    fun openQuran(surah: Int, first: Int, last: Int): Boolean {
        if (surah !in 1..114 || first !in 1..286 || last !in first..286) return false
        val verses = if (first == last) first.toString() else "$first-$last"
        val popup = Intent("com.alkitab.android.action.SHOW_POPUP")
            .setPackage("com.alkitab.android")
            .putExtra("chapterNo", surah)
            .putExtra("verses", verses)
        return startReferenceActivity(popup) ||
            startReferenceActivity(Intent(Intent.ACTION_VIEW, "https://quran.com/$surah/$verses".toUri()))
    }

    private fun startReferenceActivity(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun InputStream.readBounded(limit: Int, onBytes: (Int) -> Unit = {}): ByteArray {
    val result = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val read = read(buffer)
        if (read < 0) return result.toByteArray()
        check(result.size() <= limit - read) { "Content size limit exceeded" }
        result.write(buffer, 0, read)
        onBytes(result.size())
    }
}
