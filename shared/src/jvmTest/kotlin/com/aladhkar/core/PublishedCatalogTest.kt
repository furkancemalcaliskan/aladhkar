@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
package com.aladhkar.core

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.io.path.createTempDirectory
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.protobuf.ProtoBuf
import okio.ByteString.Companion.toByteString
import okio.Path.Companion.toOkioPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PublishedCatalogTest {
    private val inventoryPath = "inventory/versions/resources.pb.gz"

    private fun readResource(path: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream("/$path")) { "Missing test resource: $path" }
            .use { it.readBytes() }

    private fun readPackagedResource(path: String): ByteArray =
        readResource(path.removePrefix("files/catalog/"))

    private fun gunzip(bytes: ByteArray): ByteArray =
        GZIPInputStream(bytes.inputStream()).use { it.readBytes() }

    private fun decodeInventory(bytes: ByteArray): Inventory =
        ProtoBuf.decodeFromByteArray(Inventory.serializer(), gunzip(bytes))

    private fun encodeInventory(inventory: Inventory): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use {
            it.write(ProtoBuf.encodeToByteArray(Inventory.serializer(), inventory))
        }
        return output.toByteArray()
    }

    @Test fun arabicShipsWithTheAppAndTranslationsRequireDownload() = runBlocking {
        val directory = createTempDirectory("aladhkar-catalog-").toFile()
        try {
            val requested = mutableListOf<String>()
            val published = decodeInventory(readResource("published/$inventoryPath"))
            val arabic = published.packages.single { it.language == "ar" }
            val remoteTranslations = published.packages.filterNot { it.language == "ar" }
            var remote = published.copy(packages = remoteTranslations + arabic.copy(contentVersion = arabic.contentVersion + 1))
            var online = true
            val platform = object : AdhkarPlatform {
                override val storage = directory.toOkioPath()
                override val canDownload get() = online

                override suspend fun download(path: String, limit: Int, onBytes: (Int) -> Unit): ByteArray {
                    check(online)
                    val bytes = if (path == inventoryPath) encodeInventory(remote) else readResource("published/$path")
                    assertTrue(bytes.size <= limit)
                    requested += path
                    onBytes(bytes.size)
                    return bytes
                }

                override fun gunzip(bytes: ByteArray, limit: Int): ByteArray =
                    this@PublishedCatalogTest.gunzip(bytes).also { assertTrue(it.size <= limit) }

            }
            val store = CatalogStore(platform) { readPackagedResource(it) }
            assertEquals(false, store.settings().setupComplete)
            val unfinished = UserSettings(language = "tr", setupComplete = false)
            store.save(unfinished)
            assertEquals(unfinished, store.settings())
            store.save(unfinished.copy(setupComplete = true))
            assertEquals(unfinished.copy(setupComplete = true), store.settings())
            store.save(UserSettings(language = "tr"))
            assertEquals(unfinished.copy(setupComplete = true), store.settings())

            val fresh = store.translationCatalog()
            assertEquals(listOf("ar"), fresh.installed.packages.map { it.language })
            assertEquals(fresh.installed, fresh.available)
            val offlineArabic = store.load(fresh.installed, "tr")
            assertEquals("ar", offlineArabic.second.language)
            assertEquals(offlineArabic.first, offlineArabic.second)
            assertTrue(requested.isEmpty())

            val withRemoteArabic = store.translationCatalog(refresh = true)
            assertEquals(arabic, withRemoteArabic.available.packages.single { it.language == "ar" })
            remote = published.copy(packages = remoteTranslations)
            val available = store.translationCatalog(refresh = true)
            assertEquals(withRemoteArabic, available)
            val turkish = available.available.packages.single { it.language == "tr" }
            store.installTranslation(turkish) {}
            val installed = store.translationCatalog()
            val translated = store.load(installed.installed, "tr")
            assertEquals(offlineArabic.first, translated.first)
            assertEquals("tr", translated.second.language)
            assertEquals(listOf(inventoryPath, inventoryPath, "translations/tr.pb.gz"), requested)
            assertTrue(directory.resolve("tr-${turkish.contentVersion}.pb.gz").isFile)

            online = false
            val reopened = CatalogStore(platform) { readPackagedResource(it) }
            assertEquals(translated, reopened.load(reopened.translationCatalog(refresh = true).installed, "tr"))
            val firstEntry = DuaCatalogIndex(translated.first).chapters.first { it.category == DuaCategory.General }.duas.first()
            val saved = UserSettings(contentLanguage = "tr", setupComplete = true)
                .setBookmark(firstEntry.readingKey, true)
                .setBookmarkNote(firstEntry.readingKey, "Offline bookmark")
                .recordReading(firstEntry.readingKey)
            store.save(saved)
            val startup = reopened.startup()
            assertEquals(saved, startup.preferences)
            val nativeReading = ReadingCatalog(startup.arabic, startup.selected, "tr")
            val indexed = assertNotNull(nativeReading.index.savedDua(firstEntry.readingKey))
            val rendered = nativeReading.dua(indexed)
            assertTrue(rendered.arabic.isNotEmpty())
            assertTrue(rendered.translation.any { it.role == "translation" })
            assertTrue(rendered.copyText.startsWith(indexed.reference))

            store.deleteTranslation("tr")
            val deleted = store.translationCatalog()
            assertEquals(listOf("ar"), deleted.installed.packages.map { it.language })
            assertEquals(offlineArabic, store.load(deleted.installed, "tr"))
            val recovered = reopened.startup()
            assertEquals("ar", recovered.selected.language)
            assertEquals(saved.copy(contentLanguage = "ar"), recovered.preferences)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun englishOpeningArticlesUseThePublishedEditionBoundary() {
        val introduction = Paragraph(text = "Introduction", role = "heading", sourceAnchor = "en-p7-t5")
        val remembrance = Paragraph(
            text = "The virtue of remembering Allāh",
            role = "heading",
            sourceAnchor = "en-p9-t5",
        )
        val english = Bundle(
            language = "en",
            edition = Edition(itemId = "39062"),
            frontMatter = listOf(introduction, remembrance),
        )

        assertEquals(listOf(introduction), english.openingParagraphs(OpeningArticle.Preface))
        assertEquals(listOf(remembrance), english.openingParagraphs(OpeningArticle.DhikrMerit))
    }

    private fun verifyArabicReaderFormatting(canonical: Bundle) {
        val entries = canonical.entries.associateBy { it.sourceNumber }
        fun reading(number: String, showsTranslation: Boolean): String =
            entries.getValue(number).readingParagraphs()
                .flatMap { it.arabicDisplayBlocks(showsTranslation) }
                .joinToString("\n") { it.text }

        val morningCue = "إِذا أَصْبَحَ"
        assertTrue(morningCue in reading("95", showsTranslation = false))
        assertTrue(morningCue !in reading("95", showsTranslation = true))
        assertTrue("أَوْ" in reading("92", showsTranslation = false))
        assertTrue("أَوْ" !in reading("92", showsTranslation = true))
        assertTrue("وَثَلاثِينَ" in reading("106", showsTranslation = false))
        assertTrue("وَثَلاثِينَ" !in reading("106", showsTranslation = true))

        val actualOr = reading("17", showsTranslation = true)
        assertTrue("أَوْ" in actualOr)
        assertEquals(reading("17", showsTranslation = false), actualOr)

        val istikhara = reading("74", showsTranslation = true)
        assertTrue("ثُمَّ لْيَقُلْ" in reading("74", showsTranslation = false))
        assertTrue("ثُمَّ لْيَقُلْ" !in istikhara)
        assertTrue("اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ" in istikhara)
        assertTrue("حَيَّ عَلَى" in reading("22", showsTranslation = false))
        assertTrue("حَيَّ عَلَى" !in reading("22", showsTranslation = true))
        assertTrue("يَقُولُ:" in reading("119", showsTranslation = false))
        assertTrue("يَقُولُ:" !in reading("119", showsTranslation = true))

        val verse = "﴿قُلْ هُوَ اللَّهُ أَحَدٌ﴾"
        val sample = Paragraph(text = ".{$verse}. ((رَبِّ اغْفِرْ لِي. وَارْحَمْنِي)).")
        for (showsTranslation in listOf(false, true)) {
            val blocks = sample.arabicDisplayBlocks(showsTranslation).map { it.text }
            assertEquals(listOf(verse, "رَبِّ اغْفِرْ لِي. وَارْحَمْنِي"), blocks)
        }

        val quranQuotation = Regex("﴿[^﴾]+﴾")
        for (entry in canonical.entries) {
            val expected = entry.readingParagraphs().flatMap { paragraph ->
                quranQuotation.findAll(paragraph.text).map { it.value }.toList()
            }
            for (showsTranslation in listOf(false, true)) {
                val actual = quranQuotation.findAll(reading(entry.sourceNumber, showsTranslation))
                    .map { it.value }.toList()
                assertEquals(expected, actual, entry.id)
            }
        }
    }

    @Test fun checkedInPacksReadWithTheMultiplatformSchema() {
        val packaged = decodeInventory(readPackagedResource("files/catalog/resources.pb.gz.bin"))
        validateInventory(packaged)
        val arabic = packaged.packages.single()
        assertEquals("ar", arabic.language)
        assertEquals(3, arabic.contentVersion)

        val published = decodeInventory(readResource("published/$inventoryPath"))
        validateInventory(published)
        assertEquals(arabic, published.packages.single { it.language == "ar" })
        val turkish = published.packages.single { it.language == "tr" }

        fun decodePackage(descriptor: PackageDescriptor, bytes: ByteArray, authority: Bundle? = null): Bundle {
            assertEquals(descriptor.size, bytes.size)
            assertEquals(descriptor.sha256, bytes.toByteString().sha256().hex())
            return ProtoBuf.decodeFromByteArray(Bundle.serializer(), gunzip(bytes)).also {
                validateBundle(it, descriptor, authority)
            }
        }

        val canonical = decodePackage(arabic, readPackagedResource("files/catalog/ar.pb.gz.bin"))
        val translation = decodePackage(turkish, readResource("published/${turkish.path}"), canonical)
        assertTrue(canonical.entries.any { it.repetitionCount > 0 })
        assertTrue(canonical.footnotes.isNotEmpty())
        verifyArabicReaderFormatting(canonical)
        val repeatTargets = canonical.entries.associate { entry ->
            entry.sourceNumber to entry.readerRepetitions().map { it.target }
        }
        assertEquals(listOf(3), repeatTargets["33"])
        assertEquals(listOf(33, 33, 33), repeatTargets["69"])
        assertEquals(listOf(33, 33, 34), repeatTargets["106"])
        assertEquals(listOf(3, 3), repeatTargets["114"])
        assertEquals(listOf(3, 7), repeatTargets["243"])
        assertEquals(listOf(100), repeatTargets["258"])
        assertTrue(repeatTargets.getValue("219").isEmpty())
        assertEquals(132, canonical.sections.size)
        assertEquals(267, canonical.entries.size)
        assertTrue(canonical.entries.all { entry -> entry.paragraphs.any { it.role == "original" } })
        assertTrue(translation.entries.none { entry -> entry.paragraphs.any { it.role == "original" } })
        assertEquals("حصن المسلم", ReadingCatalog(canonical, canonical, "ar").title)
        assertEquals("حصن المسلم", ReadingCatalog(canonical, translation, "tr").title)

        val index = DuaCatalogIndex(canonical)
        val waking = assertNotNull(index.chapter("hisn-section-001"))
        assertEquals("2:1", waking.reference)
        assertEquals("2:1:1", waking.duas.first().reference)
        val sleep = assertNotNull(index.chapter("hisn-section-028"))
        assertEquals("2:28:1", sleep.duas.first().reference)
        val introductionSections = OpeningArticle.entries.mapNotNull { it.sectionId }.toSet()
        assertEquals((129..132).map { "hisn-section-$it" }.toSet(), introductionSections)
        assertTrue(introductionSections.none { index.chapter(it) != null })

        val morningIndex = assertNotNull(index.chapter(DailyPeriod.Morning.route))
        val eveningIndex = assertNotNull(index.chapter(DailyPeriod.Evening.route))
        assertEquals("1:1:1", morningIndex.duas.first().reference)
        assertEquals("1:2:1", eveningIndex.duas.first().reference)
        val allDuas = index.chapters.flatMap { it.duas }
        val readerEntries = canonical.entries.filterNot { it.sectionId in introductionSections }
        assertEquals(readerEntries.map { it.id }.toSet(), allDuas.map { it.entry.id }.toSet())
        assertEquals(allDuas.size, allDuas.map { it.reference }.distinct().size)
        assertEquals(allDuas.size, allDuas.map { it.readingKey }.distinct().size)
        index.chapters.forEach { chapter ->
            assertEquals((1..chapter.duas.size).toList(), chapter.duas.map { it.number })
        }

        val morningDua = morningIndex.duas.first()
        val eveningDua = eveningIndex.duas.first { it.entry.id == morningDua.entry.id }
        assertEquals(morningDua, index.savedDua(morningDua.entry.id))
        assertEquals(eveningDua, index.savedDua(eveningDua.readingKey))
        val saved = index.numberSavedEntries(UserSettings(
            history = listOf(eveningDua.readingKey),
            bookmarks = listOf(morningDua.entry.id, morningDua.readingKey),
            bookmarkNotes = mapOf(morningDua.entry.id to "Morning"),
            collections = listOf(EntryCollection("Vird", listOf(eveningDua.readingKey))),
        ))
        assertEquals(listOf(morningDua.readingKey), saved.bookmarks)
        assertEquals("Morning", saved.bookmarkNotes[morningDua.readingKey])
        assertEquals(listOf(eveningDua.readingKey), saved.history)
        assertEquals(listOf(eveningDua.readingKey), saved.collections.single().entries)

        val indexSearch = DuaIndexSearch(index, translation) { it.tr }
        assertEquals(sleep.duas.first(), indexSearch.find("٢:٢٨:١").single().duas.single())
        assertEquals(waking, indexSearch.find("2:1").single().chapter)
        assertTrue((129..132).all { indexSearch.find("2:$it").isEmpty() })
        assertEquals(eveningDua, indexSearch.find(eveningDua.number.toString(), eveningIndex).single().duas.single())

        val morningSurahs = canonical.entries.single { it.id == "hisn-dua-076" }
            .paragraphs.flatMap(Paragraph::arabicReadingBlocks)
        assertEquals(3, morningSurahs.count { "﴿" in it.text })
        assertEquals(3, morningSurahs.count { "بِسْمِ" in it.text && "﴿" !in it.text })
        assertTrue(morningSurahs.last().noteMarkers.any { it.noteId == "note_102" })

        val morningSource = canonical.entries.single { it.id == "hisn-dua-076" }.paragraphs.single()
        val morningRepetition = "(ثَلاثَ مَرَّاتٍ)"
        assertTrue(morningRepetition in morningSource.text)
        val withoutRepeat = morningSource.withoutRepetitionInstructions()
        assertTrue(morningRepetition !in withoutRepeat.text)
        assertEquals(3, withoutRepeat.arabicReadingBlocks().count { "﴿" in it.text })
        val note102 = withoutRepeat.noteMarkers.single()
        assertEquals("note_102", note102.noteId)
        assertEquals("[102]", withoutRepeat.text.substring(note102.startUtf16, note102.endUtf16))

        val withoutCounter = canonical.entries.single { it.id == "hisn-dua-094" }
        assertEquals(0, withoutCounter.repetitionCount)
        val morningInstruction = "إِذا أَصْبَحَ)"
        assertTrue(withoutCounter.paragraphs.any { morningInstruction in it.text })
        assertTrue(withoutCounter.paragraphs.none { morningInstruction in it.withoutRepetitionInstructions().text })

        val throneVerse = canonical.entries.single { it.id == "hisn-dua-075" }.references
            .verifiedQuranReferences().single()
        assertEquals("note_101", throneVerse.noteId)
        assertEquals("2:255", throneVerse.quranLocation())
        val verseRange = translation.entries.single { it.id == "hisn-dua-101" }.references
            .verifiedQuranReferences().single()
        assertEquals("2:285–286", verseRange.quranLocation())

        val citedVariants = canonical.entries.single { it.id == "hisn-dua-019" }.paragraphs
            .single { paragraph -> paragraph.noteMarkers.any { it.noteId == "note_34" } }
            .arabicReadingBlocks()
        assertEquals(listOf("note_34", "note_35", "note_36"),
            citedVariants.map { block -> block.noteMarkers.single().noteId })
        val visibleVariants = citedVariants.mapNotNull(Paragraph::withoutInlineNotes)
        assertEquals(3, visibleVariants.size)
        assertTrue(visibleVariants.all { it.noteMarkers.isEmpty() })
        assertTrue(visibleVariants.none { "([34])" in it.text || "([35])" in it.text || "([36])" in it.text })
        val visibleMorning = morningSurahs.mapNotNull(Paragraph::withoutInlineNotes)
        assertEquals(3, visibleMorning.count { "﴿" in it.text })
        assertTrue(visibleMorning.any { morningRepetition in it.text })
        assertTrue(visibleMorning.none { "([102])" in it.text })

        for (paragraph in canonical.entries.flatMap { it.paragraphs }) {
            val blocks = paragraph.arabicReadingBlocks()
            assertEquals(paragraph.text.filterNot(Char::isWhitespace),
                blocks.joinToString("") { it.text }.filterNot(Char::isWhitespace), paragraph.sourceAnchor)

            val originalNotes = paragraph.noteMarkers.map { marker ->
                marker.noteId to paragraph.text.substring(marker.startUtf16, marker.endUtf16)
            }
            val displayedNotes = blocks.flatMap { block ->
                block.noteMarkers.map { marker ->
                    marker.noteId to block.text.substring(marker.startUtf16, marker.endUtf16)
                        .removeSurrounding("(", ")")
                }
            }
            assertEquals(originalNotes, displayedNotes, paragraph.sourceAnchor)
        }
        assertEquals(canonical.sections.size, translation.sections.size)
        assertEquals(canonical.entries.size, translation.entries.size)
        val postPrayer = translation.entries.single { it.id == "hisn-dua-071" }
        val morningEvening = translation.entries.single { it.id == "hisn-dua-075" }
        assertEquals(morningEvening.id, postPrayer.sharedTranslationEntryId)
        assertEquals("hisn-section-025", postPrayer.sectionId)
        assertEquals("hisn-section-027", morningEvening.sectionId)
        assertTrue(translation.footnotes.any { it.id == "note_96" })

        assertEquals(127, translation.generalSections().size)
        val openingSections = mapOf(
            "hisn-section-129" to OpeningArticle.Repentance,
            "hisn-section-130" to OpeningArticle.DhikrFormsMerit,
            "hisn-section-131" to OpeningArticle.ProphetsTasbih,
            "hisn-section-132" to OpeningArticle.GoodManners,
        )
        assertEquals(openingSections.keys.toList(), OpeningArticle.entries.mapNotNull { it.sectionId })
        for (bundle in listOf(canonical, translation)) {
            assertTrue(bundle.generalSections().none { it.id in openingSections })
            for ((id, article) in openingSections) {
                assertEquals(article, OpeningArticle.fromSectionId(id))
                val expected = bundle.entries.filter { it.sectionId == id }.flatMap { it.paragraphs }
                assertTrue(expected.isNotEmpty(), "${bundle.language} $id has no source text")
                assertTrue(bundle.openingParagraphs(article).containsAll(expected), "${bundle.language} $id lost source text")
            }
        }
        val heading = Section(title = "1 - İFTARDA ALLAH'IN RIZÂSINI DİLEMEK:", sourceNumber = "1")
        assertEquals("İftarda Allah'ın Rızâsını Dilemek", heading.localizedCatalogTitle("tr"))
        val preface = translation.openingParagraphs(OpeningArticle.Preface)
        val virtue = translation.openingParagraphs(OpeningArticle.DhikrMerit)
        assertEquals("p1", preface.first().sourceAnchor)
        assertEquals("HISNUL-MUSLİM\n\nKur'an ve Sünnette Müslümanın Sığınağı\n", preface.first().text)
        assertEquals("p141", preface.last().sourceAnchor)
        assertEquals("p2", virtue.first().sourceAnchor)
        assertEquals(translation.frontMatter, preface + virtue)

        val morning = canonical.dailyEntries(DailyPeriod.Morning)
        val evening = canonical.dailyEntries(DailyPeriod.Evening)
        assertEquals(setOf("93", "94", "95"), morning.map { it.sourceNumber }.toSet() - evening.map { it.sourceNumber }.toSet())
        assertEquals(setOf("97"), evening.map { it.sourceNumber }.toSet() - morning.map { it.sourceNumber }.toSet())
        assertTrue(evening.all { it.paragraphs.isNotEmpty() })
        val vocalizedEveningReadings = mapOf(
            "77" to "أَمْسَيْنَا وَأَمْسَى",
            "78" to "بِكَ أَمْسَيْنَا",
            "80" to "أَمْسَيْتُ",
            "81" to "أَمْسَى بِي",
            "89" to "خَيْرَ هَذِهِ",
            "90" to "أَمْسَيْنَا عَلَى فِطْرَةِ",
        )
        vocalizedEveningReadings.forEach { (number, wording) ->
            val entry = evening.single { it.sourceNumber == number }
            assertTrue(entry.paragraphs.any { wording in it.text }, "Missing vocalized evening wording for $number")
        }
        val translatedEvening = translation.dailyEntries(DailyPeriod.Evening)
        val variants = mapOf("77" to "akşamladık", "78" to "ile akşamlarız", "80" to "akşamladım",
            "81" to "akşama çıkan", "89" to "bu gecenin iyiliğini")
        variants.forEach { (number, witness) ->
            val entry = translatedEvening.single { it.sourceNumber == number }
            assertTrue(entry.paragraphs.any { witness in it.text.replace(Regex("""\[\d+\]"""), "") },
                "Missing evening wording for $number")
        }
        assertTrue(translatedEvening.single { it.sourceNumber == "90" }.paragraphs.isEmpty())
        for (entry in evening + translatedEvening) for (paragraph in entry.paragraphs) for (marker in paragraph.noteMarkers) {
            val markerText = paragraph.text.substring(marker.startUtf16, marker.endUtf16)
            assertTrue(markerText.startsWith("[") && markerText.endsWith("]"), marker.noteId)
        }
    }
}
