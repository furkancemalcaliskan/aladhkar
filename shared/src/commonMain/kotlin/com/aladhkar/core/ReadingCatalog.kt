package com.aladhkar.core

import kotlinx.coroutines.CancellationException

data class ReadingArticle(
    val language: String,
    val paragraphs: List<Paragraph>,
    val notes: Map<String, Footnote>,
)

data class ReadingDua(
    val arabic: List<Paragraph>,
    val translation: List<Paragraph>,
    val notes: Map<String, Footnote>,
    val references: List<SourceReference>,
    val repetitions: List<DuaRepetition>,
    val copyText: String,
    val eveningTranslationMissing: Boolean,
)

class ReadingCatalog(val arabic: Bundle, val selected: Bundle, appLanguage: String) {
    val index = DuaCatalogIndex(arabic)
    private val search = DuaIndexSearch(index, selected) { it.inLanguage(appLanguage) }
    private val selectedSections = selected.sections.associateBy { it.id }
    private val selectedNotes = selected.footnotes.associateBy { it.id }
    private val arabicNotes = arabic.footnotes.associateBy { it.id }
    val title get() = READER_BOOK_TITLE
    val articles get() = OpeningArticle.entries.toList()

    fun title(chapter: IndexedDuaChapter): String = search.title(chapter)
    fun find(query: String, chapter: IndexedDuaChapter? = null): List<DuaChapterMatch> = search.find(query, chapter)

    fun introduction(chapter: IndexedDuaChapter): ReadingArticle {
        val paragraphs = if (chapter.period != null) emptyList()
        else (selectedSections[chapter.source.id] ?: chapter.source).introduction
        return ReadingArticle(selected.language, paragraphs, selectedNotes)
    }

    fun article(article: OpeningArticle): ReadingArticle {
        val localized = selected.openingParagraphs(article)
        return if (localized.isEmpty()) ReadingArticle(arabic.language, arabic.openingParagraphs(article), arabicNotes)
        else ReadingArticle(selected.language, localized, selectedNotes)
    }

    fun noteReferences(note: Footnote): List<SourceReference> =
        buildList {
            if (arabicNotes[note.id] == note) addAll(arabic.entries.flatMap { it.references })
            if (selectedNotes[note.id] == note) addAll(selected.entries.flatMap { it.references })
        }.filter { it.noteId == note.id }.verifiedQuranReferences()

    fun dua(dua: IndexedDua): ReadingDua {
        val original = dua.entry.readingParagraphs()
        val localized = search.translation(dua)?.takeUnless { selected.language == "ar" }
        val linked = search.linkedTranslation(dua, localized)
        val translation = translatedReadingParagraphs(localized, linked)
        val refs = dua.entry.references + localized?.references.orEmpty() + linked?.references.orEmpty()
        return ReadingDua(
            original.visibleArabicParagraphs(translation),
            translation, selectedNotes, refs.verifiedQuranReferences(), dua.entry.readerRepetitions(),
            dua.reference + "\n\n" + (original + translation).joinToString("\n\n") { it.text },
            selected.language != "ar" && index.chapter(dua.route)?.period == DailyPeriod.Evening &&
                localized?.paragraphs?.none { it.role == "translation" } != false,
        )
    }
}

data class CatalogStartup(
    val preferences: UserSettings,
    val catalog: TranslationCatalog,
    val arabic: Bundle,
    val selected: Bundle,
)

suspend fun CatalogStore.startup(): CatalogStartup {
    val stored = settings()
    val catalog = translationCatalog()
    val (arabic, selected) = try {
        load(catalog.installed, stored.contentLanguage)
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        load(catalog.installed, "ar")
    }
    val migrated = DuaCatalogIndex(arabic).numberSavedEntries(stored).copy(contentLanguage = selected.language)
    return CatalogStartup(migrated, catalog, arabic, selected)
}

fun translatedReadingParagraphs(translation: Supplication?, linked: Supplication?): List<Paragraph> =
    (translation?.readingParagraphs().orEmpty() + linked?.readingParagraphs().orEmpty())
        .filter { it.role != "original" }

fun List<Paragraph>.visibleArabicParagraphs(translation: List<Paragraph>): List<Paragraph> {
    val translated = translation.any { it.role == "translation" && it.text.isNotBlank() }
    return flatMap { it.arabicDisplayBlocks(translated) }
}
