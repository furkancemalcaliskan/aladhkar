@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package com.aladhkar.ios

import androidx.compose.ui.window.ComposeUIViewController
import com.aladhkar.core.AdhkarPlatform
import com.aladhkar.core.DEFAULT_CONTENT_BASE_URL
import com.aladhkar.ui.AdhkarApp
import com.aladhkar.zlib.gzclose
import com.aladhkar.zlib.gzopen
import com.aladhkar.zlib.gzread
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import okio.Buffer
import okio.Path.Companion.toPath
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSUUID
import platform.UIKit.UIViewController
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

fun MainViewController(contentBaseUrl: String? = null): UIViewController {
    val platform = ApplePlatform(contentBaseUrl ?: DEFAULT_CONTENT_BASE_URL)
    return ComposeUIViewController { AdhkarApp(platform) }
}

private class ApplePlatform(contentBaseUrl: String) : AdhkarPlatform {
    private val base = contentBaseUrl.trimEnd('/')
    override val storage = (NSHomeDirectory() + "/Library/Application Support/AlAdhkar").toPath()
    override val locale = (NSLocale.preferredLanguages.firstOrNull() as? String)?.substringBefore('-') ?: "en"
    override val appVersion: String
        get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    override fun shortDateTime(epochMillis: Long): String = NSDateFormatter().apply {
        dateStyle = NSDateFormatterShortStyle
        timeStyle = NSDateFormatterShortStyle
    }.stringFromDate(NSDate(timeIntervalSince1970 = epochMillis / 1000.0))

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
                val bytes = ByteArray(data.length.toInt())
                if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
                onBytes(bytes.size)
                continuation.resume(bytes)
            }
        }
        continuation.invokeOnCancellation { task.cancel() }
        task.resume()
    }

    override fun gunzip(bytes: ByteArray, limit: Int): ByteArray {
        require(bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte())
        val temporary = NSTemporaryDirectory().toPath() / NSUUID().UUIDString
        fileSystem.write(temporary) { write(bytes) }
        try {
            val gzip = checkNotNull(gzopen(temporary.toString(), "rb"))
            try {
                val result = Buffer()
                val scratch = ByteArray(8192)
                while (true) {
                    val read = scratch.usePinned { gzread(gzip, it.addressOf(0).reinterpret(), scratch.size.toUInt()) }
                    check(read >= 0 && result.size + read <= limit.toLong()) { "GZIP data is corrupt or exceeds limit" }
                    if (read == 0) return result.readByteArray()
                    result.write(scratch, 0, read)
                }
            } finally {
                check(gzclose(gzip) == 0)
            }
        } finally {
            fileSystem.delete(temporary)
        }
    }

    override fun languageName(code: String): String =
        NSLocale(localeIdentifier = code).displayNameForKey(platform.Foundation.NSLocaleIdentifier, code) ?: code

    override fun openQuran(surah: Int, first: Int, last: Int) = false
}
