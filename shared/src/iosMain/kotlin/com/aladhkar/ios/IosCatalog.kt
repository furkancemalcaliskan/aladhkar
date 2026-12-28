@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package com.aladhkar.ios

import com.aladhkar.core.*
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import okio.Buffer
import okio.GzipSource
import okio.Path.Companion.toPath
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.dataTaskWithURL
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.preferredLanguages
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class IosCatalog(contentBaseUrl: String?) {
    private val platform = ApplePlatform(contentBaseUrl ?: DEFAULT_CONTENT_BASE_URL)
    private val store = CatalogStore(platform, platform::readPackagedResource)
    private var downloadJob: Job? = null
    private val progress = MutableStateFlow(-1)
    val downloadProgress: Int get() = progress.value

    val locale get() = platform.locale
    val appVersion get() = platform.appVersion
    val canDownload get() = platform.canDownload

    fun initialPreferences() = UserSettings()
    fun language(preferences: UserSettings) = appLanguageCode(preferences.language.ifEmpty { locale })
    fun label(label: Label, language: String) = label.inLanguage(language)
    fun languageName(code: String) = platform.languageName(code)
    fun shortDateTime(epochMillis: Long) = platform.shortDateTime(epochMillis)
    fun reading(startup: CatalogStartup, preferences: UserSettings) =
        ReadingCatalog(startup.arabic, startup.selected, language(preferences))

    @Throws(Exception::class)
    suspend fun startup(): CatalogStartup = store.startup()

    @Throws(Exception::class)
    suspend fun save(preferences: UserSettings) = store.save(preferences)

    @Throws(Exception::class)
    suspend fun translations(known: Inventory?, refresh: Boolean): TranslationCatalog =
        store.translationCatalog(known, refresh)

    @Throws(Exception::class)
    suspend fun select(catalog: TranslationCatalog, language: String, preferences: UserSettings): CatalogStartup {
        val (arabic, selected) = store.load(catalog.installed, language)
        return CatalogStartup(preferences.copy(contentLanguage = selected.language), catalog, arabic, selected)
    }

    @Throws(Exception::class)
    suspend fun install(pack: PackageDescriptor) = coroutineScope {
        val job = currentCoroutineContext()[Job]
        downloadJob = job
        progress.value = 0
        try {
            store.installTranslation(pack) { progress.value = it }
        } finally {
            if (downloadJob === job) downloadJob = null
            progress.value = -1
        }
    }

    fun cancelDownload() { downloadJob?.cancel() }

    @Throws(Exception::class)
    suspend fun remove(language: String) = store.deleteTranslation(language)

    fun setLanguage(settings: UserSettings, language: String) = settings.copy(language = language)
    fun setContentLanguage(settings: UserSettings, language: String) = settings.copy(contentLanguage = language)
    fun finishSetup(settings: UserSettings) = settings.copy(setupComplete = true)
    fun setHorizontal(settings: UserSettings, horizontal: Boolean) = settings.copy(readerHorizontal = horizontal)
    fun setTheme(settings: UserSettings, mode: Int) =
        settings.copy(appTheme = mode, appAccent = if (settings.appAccent < 0 && settings.appTheme == 3) 1 else settings.appAccent)
    fun setAccent(settings: UserSettings, accent: Int) = settings.copy(appAccent = accent)
    fun setReaderTheme(settings: UserSettings, theme: Int) = settings.copy(readerTheme = theme)
    fun setTextSize(settings: UserSettings, arabic: Boolean, size: Int) =
        if (arabic) settings.copy(arabicSize = size.coerceIn(10, 40))
        else settings.copy(translationSize = size.coerceIn(8, 32))

    fun recordReading(settings: UserSettings, key: String) = settings.recordReading(key)
    fun favorite(settings: UserSettings, route: String, active: Boolean) = settings.setFavorite(route, active)
    fun bookmark(settings: UserSettings, key: String, active: Boolean) = settings.setBookmark(key, active)
    fun bookmarkNote(settings: UserSettings, key: String, note: String) = settings.setBookmarkNote(key, note)
    fun removeHistory(settings: UserSettings, key: String) = settings.copy(history = settings.history - key)
    fun clearHistory(settings: UserSettings) = settings.copy(history = emptyList())
    fun clearBookmarks(settings: UserSettings) = settings.copy(bookmarks = emptyList(), bookmarkNotes = emptyMap())
    fun collectionMembership(settings: UserSettings, index: Int, key: String, active: Boolean) =
        settings.setCollectionMembership(index, key, active)
    fun saveCollection(settings: UserSettings, index: Int, name: String, description: String, color: String?, icon: String?) =
        settings.saveCollection(index, name, description, color, icon)
    fun removeCollection(settings: UserSettings, index: Int) =
        settings.copy(collections = settings.collections.filterIndexed { offset, _ -> offset != index })
}

private class ApplePlatform(contentBaseUrl: String) : AdhkarPlatform {
    fun readPackagedResource(path: String): ByteArray {
        val directory = checkNotNull(NSBundle.mainBundle.resourcePath)
        return fileSystem.read(directory.toPath() / path) { readByteArray() }
    }

    private val base = contentBaseUrl.trimEnd('/')
    override val storage = (NSHomeDirectory() + "/Library/Application Support/AlAdhkar").toPath()
    val locale = (NSLocale.preferredLanguages.firstOrNull() as? String)?.substringBefore('-') ?: "en"
    val appVersion: String
        get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    fun shortDateTime(epochMillis: Long): String = NSDateFormatter().apply {
        dateStyle = NSDateFormatterShortStyle
        timeStyle = NSDateFormatterShortStyle
    }.stringFromDate(NSDate.dateWithTimeIntervalSince1970(epochMillis / 1000.0))

    override val canDownload = Regex("https://[A-Za-z0-9./_-]+").matches(base)

    override suspend fun download(path: String, limit: Int, onBytes: (Int) -> Unit): ByteArray = suspendCancellableCoroutine { continuation ->
        val url = NSURL.URLWithString("$base/$path")
        if (!canDownload || url == null) {
            continuation.resumeWithException(IllegalArgumentException("Invalid content endpoint"))
            return@suspendCancellableCoroutine
        }
        val task = NSURLSession.sharedSession.dataTaskWithURL(url) { data, response, error ->
            val http = response as? NSHTTPURLResponse
            if (error != null || http?.statusCode != 200L || http.URL?.host != url.host ||
                http.URL?.scheme != "https" || data == null || data.length > limit.toULong()) {
                continuation.resumeWithException(IllegalStateException("Content download failed"))
            } else {
                val bytes = data.bytesCopy()
                onBytes(bytes.size)
                continuation.resume(bytes)
            }
        }
        continuation.invokeOnCancellation { task.cancel() }
        task.resume()
    }

    override fun gunzip(bytes: ByteArray, limit: Int): ByteArray {
        require(bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte())
        val gzip = GzipSource(Buffer().write(bytes))
        try {
            val result = Buffer()
            while (gzip.read(result, 8192) != -1L) {
                check(result.size <= limit.toLong()) { "GZIP data exceeds limit" }
            }
            return result.readByteArray()
        } finally {
            gzip.close()
        }
    }

    fun languageName(code: String): String =
        NSLocale(localeIdentifier = code).displayNameForKey(platform.Foundation.NSLocaleIdentifier, code) ?: code

}

private fun NSData.bytesCopy(): ByteArray = ByteArray(length.toInt()).also { result ->
    if (result.isNotEmpty()) result.usePinned { memcpy(it.addressOf(0), bytes, length) }
}
