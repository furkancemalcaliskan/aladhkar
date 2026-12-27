@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
package com.aladhkar.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import okio.Path
import org.jetbrains.compose.resources.ExperimentalResourceApi
import com.aladhkar.resources.Res

const val DEFAULT_CONTENT_BASE_URL = "https://raw.githubusercontent.com/furkancemalcaliskan/aladhkar-content/main"
const val MAX_PACK_BYTES = 16 * 1024 * 1024
private const val INVENTORY_PATH = "inventory/versions/resources.pb.gz"
private const val INSTALLED_INVENTORY = "installed-translations.pb"
private const val CANON = "hisnul-muslim-islamhouse-2522-v1"

@Serializable
data class EntryCollection(
    @ProtoNumber(1) val name: String,
    @ProtoNumber(2) val entries: List<String> = emptyList(),
    @ProtoNumber(3) val description: String = "",
    @ProtoNumber(4) val color: String? = null,
    @ProtoNumber(5) val icon: String? = null,
    @ProtoNumber(6) val updatedAt: Long = 0,
)

@Serializable
data class UserSettings(
    @ProtoNumber(1) val language: String = "",
    @ProtoNumber(2) val contentLanguage: String = "ar",
    @ProtoNumber(3) val appTheme: Int = 0,
    @ProtoNumber(4) val readerTheme: Int = 0,
    @ProtoNumber(5) val arabicSize: Int = 20,
    @ProtoNumber(6) val translationSize: Int = 16,
    // Field 7 was the Arabic typeface preference.
    // Field 8 was the pin list.
    @ProtoNumber(9) val collections: List<EntryCollection> = emptyList(),
    // Field 10 was the persisted repetition counts.
    @ProtoNumber(11) val appAccent: Int = -1,
    @ProtoNumber(12) val readerHorizontal: Boolean = false,
    // Field 13 was the reader text display mode.
    @ProtoNumber(14) val bookmarks: List<String> = emptyList(),
    @ProtoNumber(15) val history: List<String> = emptyList(),
    @ProtoNumber(16) val dynamicColor: Boolean = false,
    @ProtoNumber(17) val bookmarkNotes: Map<String, String> = emptyMap(),
    @ProtoNumber(18) val favoriteChapterIds: List<String> = emptyList(),
    @ProtoNumber(19) val setupComplete: Boolean? = null,
)

interface AdhkarPlatform {
    val storage: Path
    val locale: String
    val appVersion: String get() = ""
    fun shortDateTime(epochMillis: Long): String = ""
    val fileSystem: FileSystem get() = FileSystem.SYSTEM
    val canDownload: Boolean
    suspend fun download(path: String, limit: Int, onBytes: (Int) -> Unit = {}): ByteArray
    fun gunzip(bytes: ByteArray, limit: Int): ByteArray
    fun languageName(code: String): String = code
    fun openQuran(surah: Int, first: Int, last: Int): Boolean
}

internal fun validateInventory(inventory: Inventory, requireArabic: Boolean = true) {
    require(inventory.schemaVersion == 1 && inventory.canonId == CANON)
    require(!requireArabic || inventory.packages.any { it.language == "ar" })
    require(inventory.packages.distinctBy { it.language }.size == inventory.packages.size)
    require(inventory.packages.all {
        Regex("[a-z][a-z0-9-]{1,15}").matches(it.language) &&
            it.path == "translations/${it.language}.pb.gz" &&
            Regex("[0-9a-f]{64}").matches(it.sha256) &&
            it.size in 1..MAX_PACK_BYTES &&
            it.contentVersion > 0 && it.sectionCount > 0 && it.entryCount > 0
    })
}

internal fun validateBundle(bundle: Bundle, descriptor: PackageDescriptor, authority: Bundle?) {
    require(bundle.schemaVersion == 1 && bundle.canonId == CANON)
    require(bundle.language == descriptor.language && bundle.contentVersion == descriptor.contentVersion)
    require(bundle.edition?.itemId == descriptor.editionId)
    require(bundle.sections.size == descriptor.sectionCount && bundle.entries.size == descriptor.entryCount)
    val sections = bundle.sections.map { it.id }.toSet()
    val entries = bundle.entries.associateBy { it.id }
    val notes = bundle.footnotes.map { it.id }.toSet()
    require(sections.size == bundle.sections.size && entries.size == bundle.entries.size && notes.size == bundle.footnotes.size)
    require(bundle.sections.all { it.title.isNotBlank() })
    require(bundle.entries.all {
        it.sectionId in sections && it.paragraphs.isNotEmpty() &&
            (it.repetitionCount == 0 || it.repetitionEvidence.isNotBlank()) &&
            it.references.all { reference -> reference.noteId.isEmpty() || reference.noteId in notes }
    })
    for (entry in bundle.entries) {
        if (entry.sharedTranslationEntryId.isEmpty()) continue
        val shared = entries[entry.sharedTranslationEntryId]
        require(bundle.language != "ar" && shared != null && shared.id != entry.id && shared.sharedTranslationEntryId.isEmpty())
        require(shared.paragraphs.any { it.role == "translation" && it.text.any(Char::isLetter) })
    }
    for (paragraph in bundle.frontMatter + bundle.backMatter + bundle.sections.flatMap { it.introduction } +
        bundle.entries.flatMap { it.paragraphs }) {
        require(paragraph.noteMarkers.all { it.noteId in notes && it.startUtf16 in 0 until it.endUtf16 && it.endUtf16 <= paragraph.text.length })
    }
    if (authority != null) {
        require(sections == authority.sections.map { it.id }.toSet())
        require(bundle.entries.associate { it.id to it.sectionId } == authority.entries.associate { it.id to it.sectionId })
    }
}

internal data class TranslationCatalog(
    val installed: Inventory,
    val available: Inventory,
)

@OptIn(ExperimentalResourceApi::class)
class CatalogStore internal constructor(
    private val platform: AdhkarPlatform,
    private val readPackagedResource: suspend (String) -> ByteArray,
) {
    constructor(platform: AdhkarPlatform) : this(platform, { Res.readBytes(it) })

    private val mutex = Mutex()
    private val fs = platform.fileSystem
    private val root = platform.storage

    suspend fun settings(): UserSettings = mutex.withLock {
        try {
            val stored = ProtoBuf.decodeFromByteArray<UserSettings>(fs.read(root / "settings.pb") { readByteArray() })
            stored.copy(setupComplete = stored.setupComplete ?: true)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            UserSettings(setupComplete = false)
        }
    }

    suspend fun save(settings: UserSettings) = mutex.withLock {
        writeAtomic(root / "settings.pb", ProtoBuf.encodeToByteArray(UserSettings.serializer(), settings))
    }

    internal suspend fun translationCatalog(
        known: Inventory? = null,
        refresh: Boolean = false,
    ): TranslationCatalog = withContext(Dispatchers.Default) {
        mutex.withLock {
            val packaged = packagedInventory()
            val installed = installedInventory(packaged)
            val previous = known ?: readInventory("resources.pb.gz")
            val available = previous?.let { merge(installed, it) } ?: installed
            val remote = if (refresh && platform.canDownload) {
                decodeInventory(platform.download(INVENTORY_PATH, MAX_PACK_BYTES), requireArabic = false)
            } else null
            TranslationCatalog(
                installed,
                remote?.let { merge(available, it) } ?: available,
            )
        }
    }

    internal suspend fun installTranslation(descriptor: PackageDescriptor, onProgress: (Int) -> Unit) =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                check(platform.canDownload && descriptor.language != "ar")
                val installed = installedInventory(packagedInventory())
                val current = installed.packages.firstOrNull { it.language == descriptor.language }
                require(current == null || descriptor.contentVersion > current.contentVersion)
                val updated = merge(installed, installed.copy(packages = listOf(descriptor)))
                validateInventory(updated)
                val authority = readCanonical(installed)
                val bytes = platform.download(descriptor.path, descriptor.size) {
                    onProgress((it * 100L / descriptor.size).toInt().coerceIn(0, 100))
                }
                decodeBundle(descriptor, bytes, authority)
                currentCoroutineContext().ensureActive()
                writeAtomic(packagePath(descriptor), bytes)
                saveInstalled(updated)
            }
        }

    internal suspend fun deleteTranslation(language: String) = withContext(Dispatchers.Default) {
        mutex.withLock {
            require(language != "ar")
            val installed = installedInventory(packagedInventory())
            val descriptor = installed.packages.firstOrNull { it.language == language } ?: return@withLock
            saveInstalled(installed.copy(packages = installed.packages.filterNot { it.language == language }))
            fs.delete(packagePath(descriptor), mustExist = false)
        }
    }

    suspend fun load(inventory: Inventory, language: String): Pair<Bundle, Bundle> = withContext(Dispatchers.Default) {
        mutex.withLock {
            validateInventory(inventory)
            val authority = readCanonical(inventory)
            val localized = inventory.packages.firstOrNull { it.language == language && language != "ar" }
            authority to if (localized == null) authority else {
                decodeBundle(localized, fs.read(packagePath(localized)) { readByteArray() }, authority)
            }
        }
    }

    private suspend fun packagedInventory(): Inventory =
        decodeInventory(readPackagedResource("files/catalog/resources.pb.gz.bin"))

    private suspend fun readCanonical(inventory: Inventory): Bundle {
        val descriptor = inventory.packages.first { it.language == "ar" }
        return decodeBundle(descriptor, readPackagedResource("files/catalog/ar.pb.gz.bin"), null)
    }

    private fun installedInventory(packaged: Inventory): Inventory {
        val downloads = readInventory(INSTALLED_INVENTORY) ?: readInventory("resources.pb.gz")
        val installed = downloads?.packages.orEmpty().filter { it.language != "ar" && fs.exists(packagePath(it)) }
        return packaged.copy(packages = packaged.packages.filter { it.language == "ar" } + installed)
    }

    private fun readInventory(name: String): Inventory? = try {
        decodeInventory(fs.read(root / name) { readByteArray() }, compressed = name != INSTALLED_INVENTORY)
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private fun saveInstalled(inventory: Inventory) {
        writeAtomic(root / INSTALLED_INVENTORY, ProtoBuf.encodeToByteArray(Inventory.serializer(), inventory))
    }

    private fun merge(older: Inventory, newer: Inventory): Inventory {
        val packages = older.packages.associateBy { it.language }.toMutableMap()
        for (item in newer.packages) {
            if (item.language == "ar") continue
            val old = packages[item.language]
            if (old == null || item.contentVersion > old.contentVersion) packages[item.language] = item
        }
        return older.copy(packages = packages.values.sortedBy { it.language })
    }

    private fun decodeInventory(
        bytes: ByteArray,
        compressed: Boolean = true,
        requireArabic: Boolean = true,
    ): Inventory {
        val raw = if (compressed) platform.gunzip(bytes, MAX_PACK_BYTES) else bytes
        return ProtoBuf.decodeFromByteArray<Inventory>(raw).also { validateInventory(it, requireArabic) }
    }

    private fun packagePath(descriptor: PackageDescriptor): Path =
        root / "${descriptor.language}-${descriptor.contentVersion}.pb.gz"

    private fun decodeBundle(descriptor: PackageDescriptor, bytes: ByteArray, authority: Bundle?): Bundle {
        require(bytes.size == descriptor.size && bytes.toByteString().sha256().hex() == descriptor.sha256)
        return ProtoBuf.decodeFromByteArray<Bundle>(platform.gunzip(bytes, MAX_PACK_BYTES)).also {
            validateBundle(it, descriptor, authority)
        }
    }

    private fun writeAtomic(path: Path, bytes: ByteArray) {
        fs.createDirectories(root)
        val temporary = root / (path.name + ".tmp")
        fs.write(temporary) { write(bytes) }
        fs.atomicMove(temporary, path)
    }
}
